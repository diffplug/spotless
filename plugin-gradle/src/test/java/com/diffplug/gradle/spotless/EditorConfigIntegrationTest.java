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

import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EditorConfigIntegrationTest extends GradleIntegrationHarness {
	@ParameterizedTest
	@ValueSource(booleans = {false, true})
	void changedFilesAreNoticed(boolean configurationCache) throws IOException {
		setFile("gradle.properties").toContent("org.gradle.configuration-cache=" + configurationCache);
		setFile("settings.gradle").toContent("include 'sub'");
		setFile("sub/build.gradle").toLines(
				"plugins {",
				"  id 'com.diffplug.spotless'",
				"}",
				"repositories { mavenCentral() }",
				"spotless {",
				"  format 'test', {",
				"    target '*.txt'",
				"    editorConfig()",
				"  }",
				"}");
		setFile("sub/test.txt").toContent("\ta \n");
		assertCheck(TaskOutcome.SUCCESS);
		assertCheck(TaskOutcome.UP_TO_DATE);

		File parent = setFile(".editorconfig").toLines("[*.txt]", "indent_style = tab");
		assertCheck(TaskOutcome.SUCCESS);

		setFile(".editorconfig").toLines("[*.txt]", "indent_style = space", "indent_size = 2");
		gradleRunner().withArguments("spotlessCheck").buildAndFail();
		gradleRunner().withArguments("spotlessApply").build();
		assertFile("sub/test.txt").hasContent("  a \n");

		File project = setFile("sub/.editorconfig").toLines("[*.txt]", "trim_trailing_whitespace = true");
		gradleRunner().withArguments("spotlessApply").build();
		assertFile("sub/test.txt").hasContent("  a\n");

		setFile("sub/test.txt").toContent("\ta \n");
		gradleRunner().withArguments("spotlessCheck").buildAndFail();
		Files.delete(parent.toPath());
		Files.delete(project.toPath());
		assertCheck(TaskOutcome.SUCCESS);
	}

	private void assertCheck(TaskOutcome expected) throws IOException {
		assertThat(gradleRunner().withArguments("spotlessCheck").build().task(":sub:spotlessTest").getOutcome()).isEqualTo(expected);
	}
}
