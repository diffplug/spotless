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
package com.diffplug.spotless.generic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.ResourceHarness;
import com.diffplug.spotless.SerializableEqualityTester;
import com.diffplug.spotless.StepHarnessWithFile;
import com.diffplug.spotless.TestProvisioner;

class EditorConfigStepTest extends ResourceHarness {
	@BeforeEach
	void hideFilesOutsideTheTestFolder() throws IOException {
		setFile(".editorconfig").toContent("root = true");
	}

	private FormatterStep step(String projectDir) {
		return EditorConfigStep.create(newFile(projectDir), TestProvisioner.mavenCentral());
	}

	private StepHarnessWithFile harness(String... editorConfig) throws IOException {
		setFile("parent/project/.editorconfig").toLines(editorConfig);
		return StepHarnessWithFile.forStep(this, step("parent/project"));
	}

	@Test
	void indentWithSpaces() throws IOException {
		harness("[*]", "indent_style = space", "indent_size = 2")
				.test("parent/project/a.txt", "\ta\n\t\tb\n   c\n \td", "  a\n    b\n   c\n  d");
	}

	@Test
	void indentWithTabsKeepsColumnsWhichDoNotFillATab() throws IOException {
		harness("[*]", "indent_style = tab", "indent_size = 4")
				.test("parent/project/a.txt", "    a\n      b\n  c\n     * d\n", "\ta\n\t  b\n  c\n\t * d\n");
	}

	@Test
	void indentWithTabsWiderThanTheIndentSize() throws IOException {
		harness("[*]", "indent_style = tab", "indent_size = 4", "tab_width = 8")
				.test("parent/project/a.txt", "    a\n        b\n            c\n", "    a\n\tb\n\t    c\n");
	}

	@Test
	void tabWidthDefaultsTo4() throws IOException {
		harness("[*]", "indent_style = tab", "[*.zero]", "tab_width = 0")
				.test("parent/project/a.txt", "    a\n", "\ta\n")
				.test("parent/project/a.zero", "    a\n", "\ta\n");
	}

	@Test
	void indentSizeOfOneSectionKeepsTabWidthOfAnother() throws IOException {
		harness("[*]", "indent_style = tab", "tab_width = 8", "[*.txt]", "indent_size = 4", "[*.unset]", "indent_size = unset")
				.test("parent/project/a.txt", "    a\n        b\n", "    a\n\tb\n")
				.test("parent/project/a.unset", "    a\n        b\n", "    a\n\tb\n");
		harness("[*]", "indent_style = space", "indent_size = 2", "[*.txt]", "indent_size = tab")
				.test("parent/project/a.txt", "\ta\n", "    a\n");
	}

	@Test
	void invalidValueIsIgnored() throws IOException {
		harness("[*]", "indent_style = space", "indent_size = 2", "[*.txt]", "indent_style = spaces")
				.test("parent/project/a.txt", "\ta\n", "  a\n");
	}

	@Test
	void syntaxErrorNamesTheFile() throws IOException {
		setFile("parent/project/.editorconfig").toLines("[*.txt", "indent_style = space");
		assertThatThrownBy(() -> step("parent/project").format("a", newFile("parent/project/a.txt")))
				.hasMessageContaining("parent/project/.editorconfig:1");
	}

	@Test
	void trimTrailingWhitespace() throws IOException {
		harness("[*]", "trim_trailing_whitespace = true")
				.test("parent/project/a.txt", "a \t\n  \n\tb ", "a\n\n\tb");
	}

	@Test
	void insertFinalNewline() throws IOException {
		harness("[*]", "insert_final_newline = true")
				.test("parent/project/a.txt", "a", "a\n")
				.testUnaffected("parent/project/blankLines.txt", "a\n\n\n")
				.testUnaffected("parent/project/empty.txt", "");
	}

	@Test
	void falseAndUnsetChangeNothing() throws IOException {
		harness("[*]", "indent_style = space", "trim_trailing_whitespace = true", "insert_final_newline = true",
				"[*.md]", "indent_style = unset", "trim_trailing_whitespace = false", "insert_final_newline = false")
				.testUnaffected("parent/project/a.md", "\ta  ")
				.testUnaffected("parent/project/b.md", "\ta  \n");
	}

	@Test
	void nearestFileWins() throws IOException {
		setFile("parent/.editorconfig").toLines("[*]", "indent_style = tab", "insert_final_newline = true",
				"[project/*.sql]", "trim_trailing_whitespace = true");
		harness("[*]", "indent_style = space")
				.test("parent/project/a.txt", "\ta ", "    a \n")
				.test("parent/project/a.sql", "\ta ", "    a\n");
	}

	@Test
	void rootHidesTheParents() throws IOException {
		setFile("parent/.editorconfig").toLines("[*]", "insert_final_newline = true");
		harness("root = true", "[*]", "trim_trailing_whitespace = true")
				.test("parent/project/a.txt", "a ", "a");
	}

	@Test
	void byteOrderMark() throws IOException {
		setFile("parent/.editorconfig").toLines("[*]", "insert_final_newline = true");
		harness("\uFEFFroot = true", "[*]", "trim_trailing_whitespace = true")
				.test("parent/project/a.txt", "a ", "a");
		harness("\uFEFF[*]", "trim_trailing_whitespace = true")
				.test("parent/project/a.txt", "a ", "a\n");
	}

	@Test
	void fileInSubdirectoryIsIgnored() throws IOException {
		setFile("parent/project/sub/.editorconfig").toLines("root = true", "[*]", "insert_final_newline = false", "trim_trailing_whitespace = true");
		harness("[*]", "insert_final_newline = true")
				.test("parent/project/sub/a.txt", "a ", "a \n");
	}

	@Test
	void fileOutsideTheProjectUsesOnlyItsParents() throws IOException {
		setFile("parent/.editorconfig").toLines("[*]", "trim_trailing_whitespace = true");
		harness("[*]", "insert_final_newline = true")
				.test("parent/other/a.txt", "a ", "a");
	}

	@Test
	void equality() throws IOException {
		setFile("spaces/.editorconfig").toLines("[*]", "indent_style = space");
		setFile("spacesInParent/.editorconfig").toLines("[*]", "indent_style = space");
		setFile("tabs/.editorconfig").toLines("[*]", "indent_style = tab");
		new SerializableEqualityTester() {
			String projectDir = "noEditorConfig";

			@Override
			protected void setupTest(API api) {
				api.areDifferentThan();

				projectDir = "spaces";
				api.areDifferentThan();

				projectDir = "spacesInParent/project";
				api.areDifferentThan();

				projectDir = "tabs";
				api.areDifferentThan();
			}

			@Override
			protected FormatterStep create() {
				return step(projectDir);
			}
		}.testEquals();
	}

	@Test
	void equalityDoesNotDependOnTheLocationOfTheProject() throws IOException {
		setFile("a/.editorconfig").toLines("root = true", "[*]", "indent_style = space");
		setFile("b/.editorconfig").toLines("root = true", "[*]", "indent_style = space");
		assertThat(step("a/project")).isEqualTo(step("b/project"));
	}
}
