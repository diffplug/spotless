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
package com.diffplug.spotless.maven.generic;

import org.junit.jupiter.api.Test;

import com.diffplug.spotless.maven.MavenIntegrationHarness;

class EditorConfigTest extends MavenIntegrationHarness {
	@Test
	void changedFileIsNoticed() throws Exception {
		String path = "src/main/java/test.java";
		writePomWithFormatSteps("<editorConfig/>");
		setFile(".editorconfig").toLines("root = true", "[*.java]", "indent_style = tab");
		setFile(path).toResource("indent/IndentedWithSpace.test");
		mavenRunner().withArguments("spotless:apply").runNoError();
		assertFile(path).sameAsResource("indent/IndentedWithTab.test");
		mavenRunner().withArguments("spotless:check").runNoError();

		setFile(".editorconfig").toLines("root = true", "[*.java]", "indent_style = space");
		mavenRunner().withArguments("spotless:check").runHasError();
		mavenRunner().withArguments("spotless:apply").runNoError();
		assertFile(path).sameAsResource("indent/IndentedWithSpace.test");
	}
}
