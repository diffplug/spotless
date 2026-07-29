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
package com.diffplug.spotless.maven.kotlin;

import java.io.File;

import org.apache.maven.plugins.annotations.Parameter;

import com.diffplug.spotless.FileSignature;
import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.ThrowingEx;
import com.diffplug.spotless.kotlin.KtfmtStep;
import com.diffplug.spotless.kotlin.KtfmtStep.KtfmtFormattingOptions;
import com.diffplug.spotless.kotlin.KtfmtStep.Style;
import com.diffplug.spotless.kotlin.KtfmtStep.TrailingCommaManagementStrategy;
import com.diffplug.spotless.maven.FormatterStepConfig;
import com.diffplug.spotless.maven.FormatterStepFactory;

public class Ktfmt implements FormatterStepFactory {
	private static final File DEFAULT_EDITOR_CONFIG = new File(".editorconfig");

	@Parameter
	private String version;

	@Parameter
	private String style;

	@Parameter
	private Integer maxWidth;

	@Parameter
	private Integer blockIndent;

	@Parameter
	private Integer continuationIndent;

	@Parameter
	private Boolean removeUnusedImports;

	@Parameter
	private TrailingCommaManagementStrategy trailingCommaManagementStrategy;

	/**
	 * Equivalent of ktfmt's {@code --enable-editorconfig} flag (requires ktfmt {@code 0.65+}).
	 */
	@Parameter
	private boolean editorConfig;

	@Override
	public FormatterStep newFormatterStep(FormatterStepConfig config) {
		String version = this.version != null ? this.version : KtfmtStep.defaultVersion();
		Style style = this.style != null ? Style.valueOf(this.style) : null;
		KtfmtFormattingOptions options = new KtfmtFormattingOptions(maxWidth, blockIndent, continuationIndent, removeUnusedImports, trailingCommaManagementStrategy);
		FileSignature editorConfigSignature = null;
		if (editorConfig) {
			editorConfigSignature = ThrowingEx.get(() -> DEFAULT_EDITOR_CONFIG.exists()
					? FileSignature.signAsList(DEFAULT_EDITOR_CONFIG)
					: FileSignature.signAsList());
		}
		return KtfmtStep.create(version, config.getProvisioner(), style, options, editorConfigSignature);
	}
}
