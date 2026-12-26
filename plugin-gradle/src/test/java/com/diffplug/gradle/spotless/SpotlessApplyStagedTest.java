/*
 * Copyright 2026 DiffPlug
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.diffplug.gradle.spotless;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.GradleRunner;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.diffplug.spotless.ClearGitConfig;
import com.diffplug.spotless.ProcessRunner;

@ClearGitConfig
class SpotlessApplyStagedTest extends GradleIntegrationHarness {
	@BeforeEach
	void initRepo() throws Exception {
		git("init");
		git("config", "user.name", "test");
		git("config", "user.email", "test@example.com");
		git("config", "commit.gpgsign", "false");
		git("config", "core.autocrlf", "false");
		git("config", "core.hooksPath", ".git/hooks");
		setFile(".gitattributes").toContent("* text=auto eol=lf\n*.crlf text eol=crlf\n");
		setFile("build.gradle").toLines(
				"plugins { id 'com.diffplug.spotless' }",
				"spotless {",
				"  format 'misc', {",
				"    target '*.txt', '*.crlf'",
				"    trimTrailingWhitespace()",
				"  }",
				"  format 'newline', {",
				"    target '*.txt'",
				"    endWithNewline()",
				"  }",
				"  java {",
				"    target '*.java'",
				"    forbidWildcardImports()",
				"    trimTrailingWhitespace()",
				"  }",
				"}");
	}

	@ParameterizedTest
	@ValueSource(booleans = {false, true})
	void partlyStagedFile(boolean configurationCache) throws Exception {
		if (configurationCache) {
			setFile("gradle.properties").toContent("org.gradle.configuration-cache=true");
		}
		setFile("partly staged.txt").toContent("staged  ");
		setFile("untracked.txt").toContent("untracked  ");
		git("add", "partly staged.txt");
		setFile("partly staged.txt").toContent("staged  \nnot staged  ");

		applyStaged().build();
		assertThat(staged("partly staged.txt")).isEqualTo("staged\n");
		assertFile("partly staged.txt").hasContent("staged  \nnot staged  ");
		assertFile("untracked.txt").hasContent("untracked  ");

		setFile("second.txt").toContent("second  ");
		git("add", "second.txt");
		applyStaged().build();
		assertThat(staged("second.txt")).isEqualTo("second\n");
		assertFile("second.txt").hasContent("second\n");
	}

	@Test
	void lineEndingsOfGitAttributes() throws Exception {
		setFile("windows.crlf").toContent("a  \nb\n");
		git("add", "windows.crlf");

		applyStaged().build();
		assertThat(staged("windows.crlf")).isEqualTo("a\nb\n");
		assertFile("windows.crlf").hasContent("a\r\nb\r\n");
	}

	@Test
	void crlfInTheRepository() throws Exception {
		setFile(".gitattributes").toContent("");
		setFile("a.txt").toContent("a  \r\nb\r\n");
		git("add", "a.txt");
		git("config", "core.autocrlf", "true");

		applyStaged().build();
		assertThat(staged("a.txt")).isEqualTo("a\r\nb\r\n");
		assertFile("a.txt").hasContent("a\r\nb\r\n");
	}

	@ParameterizedTest
	@ValueSource(strings = {"", "* text=auto", "* text=auto eol=crlf", "* text", "* text eol=crlf", "* -text"})
	void crlfOfPartlyStagedFileIsStagedLikeGitAdd(String gitAttributes) throws Exception {
		setFile(".gitattributes").toContent("");
		for (String path : List.of("a.txt", "expected.txt")) {
			setFile(path).toContent("a  \r\nb\r\n");
			git("add", path);
		}
		setFile(".gitattributes").toContent(gitAttributes);
		git("config", "core.autocrlf", "true");
		setFile("a.txt").toContent("a  \r\nb\r\nnot staged\r\n");
		setFile("expected.txt").toContent("a\r\nb\r\n");
		git("add", "expected.txt");

		applyStaged().build();
		assertThat(staged("a.txt")).isEqualTo(staged("expected.txt"));
		assertFile("a.txt").hasContent("a  \r\nb\r\nnot staged\r\n");
	}

	@Test
	void bufNeedsTheFileOnDisk() throws Exception {
		setFile("build.gradle").toLines(
				"plugins { id 'com.diffplug.spotless' }",
				"spotless { protobuf { buf(); toggleOffOn() } }");
		setFile("a.proto").toContent("syntax = \"proto3\";\n");
		git("add", "a.proto");
		setFile("a.proto").toContent("syntax = \"proto3\";\nmessage NotStaged {}\n");

		assertThat(applyStaged().buildAndFail().getOutput()).contains("a.proto has changes which are not staged");
	}

	@Test
	void onlyLintsOfTheStagedContentFail() throws Exception {
		setFile("A.java").toContent("import a.B;  \n");
		git("add", "A.java");
		setFile("A.java").toContent("import a.B;  \nimport c.*;\n");
		applyStaged().build();
		assertThat(staged("A.java")).isEqualTo("import a.B;\n");

		git("add", "A.java");
		BuildResult result = applyStaged().buildAndFail();
		assertThat(result.getOutput()).contains("There were 1 lint error(s)", "A.java:L2 forbidWildcardImports");
	}

	@Test
	void ratchetFrom() throws Exception {
		setFile("a.txt").toContent("baseline  \n");
		setFile("b.txt").toContent("baseline  \n");
		git("add", "a.txt", "b.txt");
		git("commit", "-m", "baseline");
		git("tag", "baseline");
		setFile("a.txt").toContent("changed\n");
		git("commit", "-a", "-m", "change");
		setFile("build.gradle").toContent(read("build.gradle").replace("spotless {", "spotless {\n  ratchetFrom 'baseline'"));

		setFile("a.txt").toContent("baseline  \n");
		setFile("b.txt").toContent("changed  \n");
		git("add", "a.txt", "b.txt");
		applyStaged().build();
		assertThat(staged("a.txt")).isEqualTo("baseline  \n");
		assertThat(staged("b.txt")).isEqualTo("changed\n");
	}

	@Test
	void projectsWithoutStagedFilesAreSkipped() throws Exception {
		setFile("settings.gradle").toContent("include 'a', 'b'");
		setFile("a/build.gradle").toContent(read("build.gradle"));
		setFile("b/build.gradle").toLines(
				"plugins { id 'com.diffplug.spotless' }",
				"spotless { java { target '*.java'; googleJavaFormat('0.0.0-does-not-exist') } }");
		setFile("a/test.txt").toContent("test  \n");
		setFile("b/Test.java").toContent("class Test {}\n");
		git("add", "a/test.txt");

		BuildResult result = applyStaged(":a:check").build();
		assertThat(staged("a/test.txt")).isEqualTo("test\n");
		assertThat(result.task(":b:spotlessJavaApplyStaged").getOutcome()).isEqualTo(TaskOutcome.SKIPPED);
	}

	@Test
	void temporaryIndexOfCommitAll() throws Exception {
		setFile("a.txt").toContent("a  \n");
		git("add", "a.txt");
		File commitIndex = newFile(".git/commit-index");
		Files.copy(newFile(".git/index").toPath(), commitIndex.toPath());
		Map<String, String> hookEnvironment = new HashMap<>(System.getenv());
		hookEnvironment.put("GIT_INDEX_FILE", commitIndex.getAbsolutePath());

		applyStaged().withEnvironment(hookEnvironment).build();
		assertThat(staged("a.txt")).isEqualTo("a  \n");
		assertFile("a.txt").hasContent("a\n");

		setFile("a.txt").toContent("a  \n");
		applyStaged().build();
		assertThat(staged("a.txt")).isEqualTo("a\n");

		Files.copy(commitIndex.toPath(), newFile(".git/index").toPath(), StandardCopyOption.REPLACE_EXISTING);
		assertThat(staged("a.txt")).isEqualTo("a\n");
	}

	@Test
	void nextRunRepairsLockedIndex() throws Exception {
		setFile("a.txt").toContent("a  \n");
		git("add", "a.txt");
		setFile(".git/index.lock").toContent("");
		assertThat(applyStaged().buildAndFail().getOutput()).contains("index.lock");

		Files.delete(newFile(".git/index.lock").toPath());
		applyStaged().build();
		assertThat(staged("a.txt")).isEqualTo("a\n");
		assertFile("a.txt").hasContent("a\n");
	}

	@ParameterizedTest
	@ValueSource(strings = {"--assume-unchanged", "--skip-worktree"})
	void filesThatGitAddDoesNotUpdate(String flag) throws Exception {
		setFile("a.txt").toContent("a  \n");
		git("add", "a.txt");
		git("update-index", flag, "a.txt");
		setFile("a.txt").toContent("local  \n");

		applyStaged().build();
		assertThat(staged("a.txt")).isEqualTo("a  \n");
		assertFile("a.txt").hasContent("local  \n");
	}

	@Test
	void otherRepositoriesAreSkipped() throws Exception {
		setFile("settings.gradle").toContent("include 'other'");
		setFile("other/build.gradle").toContent(read("build.gradle"));
		setFile("a.txt").toContent("a  \n");
		setFile("other/b.txt").toContent("b  \n");
		git("add", "a.txt");
		git("init", "other");
		git("-C", "other", "add", "b.txt");

		applyStaged().build();
		assertThat(staged("a.txt")).isEqualTo("a\n");
		assertThat(git("-C", "other", "cat-file", "blob", ":b.txt")).isEqualTo("b  \n");
	}

	private GradleRunner applyStaged(String... tasksBefore) throws IOException {
		List<String> arguments = new ArrayList<>(List.of(tasksBefore));
		arguments.addAll(List.of("spotlessApply", "--staged"));
		return gradleRunner().withArguments(arguments);
	}

	private String staged(String path) throws Exception {
		return git("cat-file", "blob", ":" + path);
	}

	private String git(String... args) throws Exception {
		List<String> command = new ArrayList<>(List.of("git"));
		command.addAll(List.of(args));
		try (ProcessRunner runner = new ProcessRunner()) {
			ProcessRunner.Result result = runner.exec(rootFolder(), null, null, command);
			assertThat(result.exitCode()).as(result.toString()).isZero();
			return result.stdOutUtf8();
		}
	}
}
