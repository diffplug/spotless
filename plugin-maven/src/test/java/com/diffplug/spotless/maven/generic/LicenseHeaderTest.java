/*
 * Copyright 2016-2026 DiffPlug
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
package com.diffplug.spotless.maven.generic;

import java.time.YearMonth;

import org.eclipse.jgit.api.Git;
import org.junit.jupiter.api.Test;

import com.diffplug.spotless.ClearGitConfig;
import com.diffplug.spotless.maven.MavenIntegrationHarness;

class LicenseHeaderTest extends MavenIntegrationHarness {
	private static final String NOW = String.valueOf(YearMonth.now().getYear());
	private static final String KEY_LICENSE = "license/TestLicense";
	private static final String KOTLIN_LICENSE_HEADER = "// Hello, I'm Kotlin license header";
	private static final String TEST_JAVA = "src/main/java/pkg/Test.java";
	private static final String CONTENT = "package pkg;\npublic class Test {}";

	@Test
	void fromFileJava() throws Exception {
		setFile("license.txt").toResource(KEY_LICENSE);
		writePomWithJavaSteps(
				"<licenseHeader>",
				"  <file>${basedir}/license.txt</file>",
				"</licenseHeader>");
		runTest();
	}

	/**
	 * When {@code onlyIfContentMatches} matches the file content, the license header is applied.
	 */
	@Test
	void onlyIfContentMatchesAppliesWhenPatternMatches() throws Exception {
		writePomWithJavaSteps(
				"<licenseHeader>",
				"  <content>/** New License Header */</content>",
				"  <onlyIfContentMatches>.+Test.+</onlyIfContentMatches>",
				"</licenseHeader>");

		setFile(TEST_JAVA).toContent(CONTENT);
		mavenRunner().withArguments("spotless:apply").runNoError();
		assertFile(TEST_JAVA).hasContent("/** New License Header */\n" + CONTENT);
	}

	/**
	 * When {@code onlyIfContentMatches} does not match the file content, the existing
	 * content (including any existing header) is left unchanged.
	 */
	@Test
	void onlyIfContentMatchesSkipsWhenPatternDoesNotMatch() throws Exception {
		writePomWithJavaSteps(
				"<licenseHeader>",
				"  <content>/** Should Not Be Applied */</content>",
				"  <onlyIfContentMatches>missingString</onlyIfContentMatches>",
				"</licenseHeader>");

		String existing = "/** This license header should be preserved */\n" + CONTENT;
		setFile(TEST_JAVA).toContent(existing);
		mavenRunner().withArguments("spotless:apply").runNoError();
		assertFile(TEST_JAVA).hasContent(existing);
	}

	/**
	 * Multiple named license-header steps with different {@code onlyIfContentMatches}
	 * patterns: the step whose pattern matches is applied (parity with Gradle
	 * {@code filterByContentPatternTest}).
	 */
	@Test
	void multipleNamedLicenseHeadersSelectByContentPattern() throws Exception {
		writePomWithJavaSteps(
				"<licenseHeader>",
				"  <name>PrimaryHeaderLicense</name>",
				"  <content>/** Base License Header */</content>",
				"  <onlyIfContentMatches>Best</onlyIfContentMatches>",
				"</licenseHeader>",
				"<licenseHeader>",
				"  <name>SecondaryHeaderLicense</name>",
				"  <content>/** Alternate License Header */</content>",
				"  <onlyIfContentMatches>.*Test.+</onlyIfContentMatches>",
				"</licenseHeader>");

		setFile(TEST_JAVA).toContent("/** 2003 */\n" + CONTENT);
		mavenRunner().withArguments("spotless:apply").runNoError();
		assertFile(TEST_JAVA).hasContent("/** Alternate License Header */\n" + CONTENT);
	}

	@Test
	void fromContentCpp() throws Exception {
		String cppLicense = "//my license";
		writePomWithCppSteps(
				"<includes><include>src/**</include></includes>",
				"<licenseHeader>",
				"  <content>",
				cppLicense,
				"  </content>",
				"</licenseHeader>");

		String path = "src/test/cpp/file.c++";
		String cppContent = "#include <whatsoever.h>";
		setFile(path).toContent(cppContent);
		mavenRunner().withArguments("spotless:apply").runNoError();
		assertFile(path).hasContent(cppLicense + '\n' + cppContent);
	}

	@Test
	void fromContentGroovy() throws Exception {
		writePomWithGroovySteps(
				"<licenseHeader>",
				"  <content>",
				"// If you can't trust a man's word",
				"// Does it help to have it in writing?",
				"  </content>",
				"</licenseHeader>");

		String path = "src/main/groovy/test.groovy";
		setFile(path).toResource("license/MissingLicense.test");
		mavenRunner().withArguments("spotless:apply").runNoError();
		assertFile(path).sameAsResource("license/HasLicense.test");
	}

	@Test
	void fromContentJava() throws Exception {
		writePomWithJavaSteps(
				"<licenseHeader>",
				"  <content>",
				"// If you can't trust a man's word",
				"// Does it help to have it in writing?",
				"  </content>",
				"</licenseHeader>");
		runTest();
	}

	@Test
	void fromFileGlobal() throws Exception {
		setFile("license.txt").toResource(KEY_LICENSE);
		writePom("<licenseHeader>",
				"  <file>${basedir}/license.txt</file>",
				"</licenseHeader>",
				"<java/>");

		runTest();
	}

	@Test
	void fromFileFormat() throws Exception {
		setFile("license.txt").toResource(KEY_LICENSE);
		writePomWithFormatSteps(
				"<licenseHeader>",
				"  <file>${basedir}/license.txt</file>",
				"  <delimiter>package</delimiter>",
				"</licenseHeader>");
		runTest();
	}

	@Test
	void fromContentFormat() throws Exception {
		writePomWithFormatSteps(
				"<licenseHeader>",
				"  <content>",
				"// If you can't trust a man's word",
				"// Does it help to have it in writing?",
				"  </content>",
				"  <delimiter>package</delimiter>",
				"</licenseHeader>");
		runTest();
	}

	@Test
	void fromContentKotlin() throws Exception {
		writePomWithKotlinSteps(
				"<licenseHeader>",
				"  <content>",
				KOTLIN_LICENSE_HEADER,
				"  </content>",
				"</licenseHeader>");

		String path = "src/main/kotlin/test.kt";
		String noLicenseHeader = getTestResource("kotlin/licenseheader/KotlinCodeWithoutHeader.test");

		setFile(path).toContent(noLicenseHeader);
		mavenRunner().withArguments("spotless:apply").runNoError();
		assertFile(path).hasContent(KOTLIN_LICENSE_HEADER + '\n' + noLicenseHeader);
	}

	@Test
	void unsupportedPackageInfo() throws Exception {
		testUnsupportedFile("package-info.java");
	}

	@Test
	void unsupportedModuleInfo() throws Exception {
		testUnsupportedFile("module-info.java");
	}

	private void runTest() throws Exception {
		String path = "src/main/java/test.java";
		setFile(path).toResource("license/MissingLicense.test");
		mavenRunner().withArguments("spotless:apply").runNoError();
		assertFile(path).sameAsResource("license/HasLicense.test");
	}

	@Test
	@ClearGitConfig
	void authorsFromGitHistory() throws Exception {
		try (Git git = Git.init().setDirectory(rootFolder()).call()) {
			commitAs(git, "Alice", "alice@example.com", CONTENT);
			commitAs(git, "Bob", "bob@example.com", CONTENT + "\n// updated");
		}

		writePomWithJavaSteps(
				"<licenseHeader>",
				"  <content>/** $YEAR $AUTHORS */</content>",
				"</licenseHeader>");

		mavenRunner().withArguments("spotless:apply").runNoError();
		assertFile(TEST_JAVA).hasContent("/** " + NOW + " Alice, Bob */\n" + CONTENT + "\n// updated");
	}

	@Test
	@ClearGitConfig
	void authorsWithCustomSeparatorAndFallback() throws Exception {
		try (Git git = Git.init().setDirectory(rootFolder()).call()) {
			// Spotless shells out to git, so the developer's own identity must not leak into
			// the fallback of a file which has no history
			git.getRepository().getConfig().setString("user", null, "name", "");
			git.getRepository().getConfig().save();
			commitAs(git, "Alice", "alice@example.com", CONTENT);
			commitAs(git, "Bob", "bob@example.com", CONTENT + "\n// updated");
		}

		// Other.java has no git history, so the fallback author is used
		writePomWithJavaSteps(
				"<licenseHeader>",
				"  <content>/** $YEAR $AUTHORS */</content>",
				"  <authorSeparator>|</authorSeparator>",
				"  <fallbackAuthor>Nobody</fallbackAuthor>",
				"</licenseHeader>");

		setFile("src/main/java/pkg/Other.java").toContent(CONTENT);
		mavenRunner().withArguments("spotless:apply").runNoError();
		assertFile(TEST_JAVA).hasContent("/** " + NOW + " Alice|Bob */\n" + CONTENT + "\n// updated");
		assertFile("src/main/java/pkg/Other.java").hasContent("/** " + NOW + " Nobody */\n" + CONTENT);
	}

	private void commitAs(Git git, String name, String email, String content) throws Exception {
		setFile(TEST_JAVA).toContent(content);
		git.add().addFilepattern(TEST_JAVA).call();
		git.commit()
				.setMessage("commit by " + name)
				.setAuthor(name, email)
				.setCommitter(name, email)
				.setSign(false)
				.call();
	}

	private void testUnsupportedFile(String file) throws Exception {
		writePomWithJavaSteps(
				"<licenseHeader>",
				"  <content>",
				"// Hello!",
				"  </content>",
				"</licenseHeader>");

		String path = "src/main/java/com/diffplug/spotless/" + file;
		setFile(path).toResource("license/" + file + ".test");

		mavenRunner().withArguments("spotless:apply").runNoError();

		// file should remain the same
		assertFile(path).sameAsResource("license/" + file + ".test");
	}
}
