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
package com.diffplug.spotless.glue.ktfmt;

import java.io.File;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.jetbrains.kotlinx.ktfmt.cli.EditorConfigResolver;
import org.jetbrains.kotlinx.ktfmt.format.FileType;
import org.jetbrains.kotlinx.ktfmt.format.Formatter;
import org.jetbrains.kotlinx.ktfmt.format.FormattingOptions;
import org.jetbrains.kotlinx.ktfmt.format.KotlinCode;

import com.diffplug.spotless.FormatterFunc;

public final class KtfmtEditorConfigFormatterFunc implements FormatterFunc.NeedsFile {

	@Nonnull
	private final KtfmtFormatterFunc formatterFunc;

	public KtfmtEditorConfigFormatterFunc(@Nullable KtfmtStyle style, @Nullable KtfmtFormattingOptions ktfmtFormattingOptions) {
		formatterFunc = new KtfmtFormatterFunc(style == null ? KtfmtStyle.META : style, ktfmtFormattingOptions);
	}

	@Nonnull
	@Override
	public String applyWithFile(@Nonnull String unix, @Nonnull File file) throws Exception {
		FormattingOptions baseOptions = formatterFunc.createFormattingOptions();
		FileType fileType = file.getName().endsWith("." + FileType.SCRIPT.getExtension()) ? FileType.SCRIPT : FileType.REGULAR;
		FormattingOptions options = EditorConfigResolver.INSTANCE.resolveFormattingOptions(file, baseOptions);
		return Formatter.format(options, KotlinCode.Companion.from(unix, fileType));
	}
}
