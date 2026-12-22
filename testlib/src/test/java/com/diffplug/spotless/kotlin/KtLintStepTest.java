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
package com.diffplug.spotless.kotlin;

import java.io.IOException;
import java.util.Collections;
import java.util.Map;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.diffplug.spotless.FileSignature;
import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.ResourceHarness;
import com.diffplug.spotless.SerializableEqualityTester;
import com.diffplug.spotless.StepHarnessWithFile;
import com.diffplug.spotless.TestProvisioner;

class KtLintStepTest extends ResourceHarness {
	private static final String INDENT_4 = "fun main() {\n    println()\n}\n";
	private static final String INDENT_2 = "fun main() {\n  println()\n}\n";

	@Test
	void works1_0_0() {
		FormatterStep step = KtLintStep.create("1.0.0", TestProvisioner.mavenCentral());
		StepHarnessWithFile.forStep(this, step)
				.testResource("kotlin/ktlint/basic.dirty", "kotlin/ktlint/basic.clean")
				.expectLintsOfResource("kotlin/ktlint/unsolvable.dirty").toBe("L1 ktlint(standard:no-empty-file) File 'unsolvable.dirty' should not be empty");
	}

	@Test
	void behavior() {
		FormatterStep step = KtLintStep.create(TestProvisioner.mavenCentral());
		StepHarnessWithFile.forStep(this, step)
				.testResource("kotlin/ktlint/basic.dirty", "kotlin/ktlint/basic.clean")
				.expectLintsOfResource("kotlin/ktlint/unsolvable.dirty").toBe("L1 ktlint(standard:no-empty-file) File 'unsolvable.dirty' should not be empty");
	}

	// https://github.com/diffplug/spotless/issues/1924
	@ParameterizedTest
	@ValueSource(strings = {"1.0.0", "1.8.0"})
	void editorConfigChangeIsPickedUp(String version) throws IOException {
		setFile(".editorconfig").toContent("root = true\n[*.kt]\nindent_size = 4\n");
		StepHarnessWithFile.forStep(this, KtLintStep.create(version, TestProvisioner.mavenCentral()))
				.test("Main.kt", INDENT_2, INDENT_4);
		// a new step still gets the same classloader from SpotlessCache, as it does in the next build of a Gradle daemon
		setFile(".editorconfig").toContent("root = true\n[*.kt]\nindent_size = 2\n");
		StepHarnessWithFile.forStep(this, KtLintStep.create(version, TestProvisioner.mavenCentral()))
				.test("Main.kt", INDENT_4, INDENT_2);
	}

	@Test
	void editorConfigChangeIsPickedUpAfterLint() throws IOException {
		String name = "ClassNameWhichIsLongerThanThirtyCharacters";
		String longLine = "class " + name + "\n";
		setFile(".editorconfig").toContent("root = true\n[*.kt]\nmax_line_length = 30\n");
		StepHarnessWithFile.forStep(this, KtLintStep.create(TestProvisioner.mavenCentral()))
				.expectLintsOfFileAndContent(name + ".kt", longLine).toBe("L1 ktlint(standard:max-line-length) Exceeded max line length (30)");
		setFile(".editorconfig").toContent("root = true\n[*.kt]\nmax_line_length = 60\n");
		StepHarnessWithFile.forStep(this, KtLintStep.create(TestProvisioner.mavenCentral()))
				.testUnaffected(name + ".kt", longLine);
	}

	@Test
	void editorConfigPathChangeIsPickedUp() throws IOException {
		setFile("config/ktlint.editorconfig").toContent("[*.kt]\nindent_size = 4\n");
		StepHarnessWithFile.forStep(this, createWithEditorConfigPath("config/ktlint.editorconfig"))
				.test("Main.kt", INDENT_2, INDENT_4);
		setFile("config/ktlint.editorconfig").toContent("[*.kt]\nindent_size = 2\n");
		StepHarnessWithFile.forStep(this, createWithEditorConfigPath("config/ktlint.editorconfig"))
				.test("Main.kt", INDENT_4, INDENT_2);
	}

	@Test
	void editorConfigPathChangeIsPickedUpAfterError() throws IOException {
		setFile("config/ktlint.editorconfig").toContent("[*.kt]\nindent_size = 4\n");
		FormatterStep invalid = createWithEditorConfigPath("config/ktlint.editorconfig", Map.of("ktlint_bad rule", "disabled"));
		Assertions.assertThatThrownBy(() -> invalid.format(INDENT_4, newFile("Main.kt"))).hasMessageContaining("bad rule");
		setFile("config/ktlint.editorconfig").toContent("[*.kt]\nindent_size = 2\n");
		StepHarnessWithFile.forStep(this, createWithEditorConfigPath("config/ktlint.editorconfig"))
				.test("Main.kt", INDENT_4, INDENT_2);
	}

	private FormatterStep createWithEditorConfigPath(String path) throws IOException {
		return createWithEditorConfigPath(path, Map.of());
	}

	private FormatterStep createWithEditorConfigPath(String path, Map<String, Object> editorConfigOverride) throws IOException {
		return KtLintStep.create(KtLintStep.defaultVersion(), TestProvisioner.mavenCentral(),
				FileSignature.signAsList(newFile(path)), editorConfigOverride, Collections.emptyList());
	}

	@Test
	void equality() {
		new SerializableEqualityTester() {
			String version = "1.0.0";

			@Override
			protected void setupTest(API api) {
				// same version == same
				api.areDifferentThan();
				// change the version, and it's different
				version = "1.0.1";
				api.areDifferentThan();
			}

			@Override
			protected FormatterStep create() {
				String finalVersion = this.version;
				return KtLintStep.create(finalVersion, TestProvisioner.mavenCentral());
			}
		}.testEquals();
	}
}
