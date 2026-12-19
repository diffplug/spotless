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

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledForJreRange;
import org.junit.jupiter.api.condition.JRE;

import com.diffplug.spotless.FileSignature;
import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.ResourceHarness;
import com.diffplug.spotless.SerializableEqualityTester;
import com.diffplug.spotless.StepHarness;
import com.diffplug.spotless.StepHarnessWithFile;
import com.diffplug.spotless.TestProvisioner;

class KtfmtStepTest extends ResourceHarness {
	private static final String EDITOR_CONFIG = """
			root = true

			[*.kt]
			max_line_length = 40
			indent_size = 4
			ij_continuation_indent_size = 8
			""";

	@Test
	void behavior() throws Exception {
		FormatterStep step = KtfmtStep.create(TestProvisioner.mavenCentral());
		StepHarness.forStep(step).testResource("kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic.clean");
	}

	@Test
	void behaviorWithOptions() {
		KtfmtStep.KtfmtFormattingOptions options = new KtfmtStep.KtfmtFormattingOptions();
		options.setMaxWidth(100);
		FormatterStep step = KtfmtStep.create(KtfmtStep.defaultVersion(), TestProvisioner.mavenCentral(), KtfmtStep.Style.GOOGLE, options);
		StepHarness.forStep(step).testResource("kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic.clean");
	}

	@Test
	void behaviorWithOptions_0_61() {
		KtfmtStep.KtfmtFormattingOptions options = new KtfmtStep.KtfmtFormattingOptions();
		options.setMaxWidth(100);
		FormatterStep step = KtfmtStep.create("0.61", TestProvisioner.mavenCentral(), KtfmtStep.Style.GOOGLE, options);
		StepHarness.forStep(step).testResource("kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic.clean");
	}

	@Test
	void behavior_0_62() throws Exception {
		FormatterStep step = KtfmtStep.create("0.62", TestProvisioner.mavenCentral());
		StepHarness.forStep(step).testResource("kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic.clean");
	}

	@Test
	void behaviorWithOptions_0_62() {
		KtfmtStep.KtfmtFormattingOptions options = new KtfmtStep.KtfmtFormattingOptions();
		options.setMaxWidth(100);
		FormatterStep step = KtfmtStep.create("0.62", TestProvisioner.mavenCentral(), KtfmtStep.Style.GOOGLE, options);
		StepHarness.forStep(step).testResource("kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic.clean");
	}

	@Test
	void behavior_0_64() throws Exception {
		FormatterStep step = KtfmtStep.create("0.64", TestProvisioner.mavenCentral());
		StepHarness.forStep(step).testResource("kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic.clean");
	}

	@Test
	void behaviorWithOptions_0_64() {
		KtfmtStep.KtfmtFormattingOptions options = new KtfmtStep.KtfmtFormattingOptions();
		options.setMaxWidth(100);
		FormatterStep step = KtfmtStep.create("0.64", TestProvisioner.mavenCentral(), KtfmtStep.Style.GOOGLE, options);
		StepHarness.forStep(step).testResource("kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic.clean");
	}

	@Test
	void behaviorWithOptions_0_53() {
		KtfmtStep.KtfmtFormattingOptions options = new KtfmtStep.KtfmtFormattingOptions();
		options.setMaxWidth(100);
		FormatterStep step = KtfmtStep.create("0.53", TestProvisioner.mavenCentral(), KtfmtStep.Style.GOOGLE, options);
		StepHarness.forStep(step).testResource("kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic.clean");
	}

	@Test
	void behaviorWithOptions_0_56() {
		KtfmtStep.KtfmtFormattingOptions options = new KtfmtStep.KtfmtFormattingOptions();
		options.setMaxWidth(100);
		FormatterStep step = KtfmtStep.create("0.56", TestProvisioner.mavenCentral(), KtfmtStep.Style.GOOGLE, options);
		StepHarness.forStep(step).testResource("kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic.clean");
	}

	@Test
	@EnabledForJreRange(max = JRE.JAVA_24)
	void dropboxStyle_0_16() throws Exception {
		KtfmtStep.KtfmtFormattingOptions options = new KtfmtStep.KtfmtFormattingOptions();
		FormatterStep step = KtfmtStep.create("0.16", TestProvisioner.mavenCentral(), KtfmtStep.Style.DROPBOX, options);
		StepHarness.forStep(step).testResource("kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic-dropboxstyle.clean");
	}

	@Test
	@EnabledForJreRange(max = JRE.JAVA_24)
	void dropboxStyle_0_18() throws Exception {
		KtfmtStep.KtfmtFormattingOptions options = new KtfmtStep.KtfmtFormattingOptions();
		FormatterStep step = KtfmtStep.create("0.18", TestProvisioner.mavenCentral(), KtfmtStep.Style.DROPBOX, options);
		StepHarness.forStep(step).testResource("kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic-dropboxstyle.clean");
	}

	@Test
	@EnabledForJreRange(max = JRE.JAVA_24)
	void dropboxStyle_0_22() throws Exception {
		KtfmtStep.KtfmtFormattingOptions options = new KtfmtStep.KtfmtFormattingOptions();
		FormatterStep step = KtfmtStep.create("0.22", TestProvisioner.mavenCentral(), KtfmtStep.Style.DROPBOX, options);
		StepHarness.forStep(step).testResource("kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic-dropboxstyle.clean");
	}

	@Test
	void dropboxStyle_0_50() throws Exception {
		KtfmtStep.KtfmtFormattingOptions options = new KtfmtStep.KtfmtFormattingOptions();
		FormatterStep step = KtfmtStep.create("0.50", TestProvisioner.mavenCentral(), KtfmtStep.Style.DROPBOX, options);
		StepHarness.forStep(step).testResource("kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic-dropboxstyle.clean");
	}

	@Test
	void behaviorWithTrailingCommas() throws Exception {
		KtfmtStep.KtfmtFormattingOptions options = new KtfmtStep.KtfmtFormattingOptions();
		options.setTrailingCommaManagementStrategy(KtfmtStep.TrailingCommaManagementStrategy.COMPLETE);
		FormatterStep step = KtfmtStep.create("0.49", TestProvisioner.mavenCentral(), KtfmtStep.Style.DROPBOX, options);
		StepHarness.forStep(step).testResource("kotlin/ktfmt/trailing-commas.dirty", "kotlin/ktfmt/trailing-commas.clean");
	}

	@Test
	void behaviorWithTrailingCommaManagementStrategyOnlyAdd() {
		KtfmtStep.KtfmtFormattingOptions options = new KtfmtStep.KtfmtFormattingOptions();
		options.setTrailingCommaManagementStrategy(KtfmtStep.TrailingCommaManagementStrategy.ONLY_ADD);
		FormatterStep step = KtfmtStep.create("0.58", TestProvisioner.mavenCentral(), KtfmtStep.Style.KOTLINLANG, options);
		StepHarness.forStep(step).testResource(
				"kotlin/ktfmt/trailing-commas-only-add.dirty",
				"kotlin/ktfmt/trailing-commas-only-add.clean");
	}

	@Test
	void trailingCommaManagementStrategyOnlyAddUnsupportedBefore_0_57() {
		KtfmtStep.KtfmtFormattingOptions options = new KtfmtStep.KtfmtFormattingOptions();
		options.setTrailingCommaManagementStrategy(KtfmtStep.TrailingCommaManagementStrategy.ONLY_ADD);
		var step = KtfmtStep.create("0.56", TestProvisioner.mavenCentral(), KtfmtStep.Style.KOTLINLANG, options);

		assertThatThrownBy(() -> StepHarness.forStep(step))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("ONLY_ADD");
	}

	@Test
	void behaviorWithEditorConfig() throws Exception {
		setFile(".editorconfig").toContent(EDITOR_CONFIG);
		FormatterStep step = KtfmtStep.create(KtfmtStep.defaultVersion(), TestProvisioner.mavenCentral(), null, null, editorConfigSignature());
		StepHarnessWithFile.forStep(this, step).testResource("Basic.kt", "kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic-editorconfig.clean");
	}

	/** The `.editorconfig` wins over the style, but the style still supplies whatever `.editorconfig` doesn't set. */
	@Test
	void behaviorWithEditorConfigAndStyle() throws Exception {
		setFile(".editorconfig").toContent(EDITOR_CONFIG);
		FormatterStep step = KtfmtStep.create(KtfmtStep.defaultVersion(), TestProvisioner.mavenCentral(), KtfmtStep.Style.KOTLINLANG, null, editorConfigSignature());
		StepHarnessWithFile.forStep(this, step).testResource("Basic.kt", "kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic-editorconfig.clean");
	}

	/** Options set explicitly in the build file are the baseline, `.editorconfig` overrides them. */
	@Test
	void behaviorWithEditorConfigAndOptions() throws Exception {
		setFile(".editorconfig").toContent(EDITOR_CONFIG);
		KtfmtStep.KtfmtFormattingOptions options = new KtfmtStep.KtfmtFormattingOptions();
		options.setMaxWidth(120);
		options.setBlockIndent(2);
		FormatterStep step = KtfmtStep.create(KtfmtStep.defaultVersion(), TestProvisioner.mavenCentral(), null, options, editorConfigSignature());
		StepHarnessWithFile.forStep(this, step).testResource("Basic.kt", "kotlin/ktfmt/basic.dirty", "kotlin/ktfmt/basic-editorconfig.clean");
	}

	@Test
	void editorConfigUnsupportedBefore_0_65() throws Exception {
		setFile(".editorconfig").toContent(EDITOR_CONFIG);
		FormatterStep step = KtfmtStep.create("0.64", TestProvisioner.mavenCentral(), null, null, editorConfigSignature());

		assertThatThrownBy(() -> StepHarnessWithFile.forStep(this, step))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("0.65");
	}

	private FileSignature editorConfigSignature() throws IOException {
		return FileSignature.signAsList(newFile(".editorconfig"));
	}

	@Test
	void equality() throws Exception {
		new SerializableEqualityTester() {
			String version = "0.18";

			@Override
			protected void setupTest(API api) {
				// same version == same
				api.areDifferentThan();
				// change the version, and it's different
				version = KtfmtStep.defaultVersion();
				api.areDifferentThan();
			}

			@Override
			protected FormatterStep create() {
				String finalVersion = this.version;
				return KtfmtStep.create(finalVersion, TestProvisioner.mavenCentral());
			}
		}.testEquals();
	}
}
