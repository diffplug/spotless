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
package com.diffplug.spotless.maven.asciidoc;

import org.apache.maven.plugins.annotations.Parameter;

import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.asciidoc.AdocfmtConfig;
import com.diffplug.spotless.asciidoc.AdocfmtStep;
import com.diffplug.spotless.maven.FormatterStepConfig;
import com.diffplug.spotless.maven.FormatterStepFactory;

public class Adocfmt implements FormatterStepFactory {
	@Parameter
	private String version;

	@Parameter
	private Boolean normalizeSetextHeadings;

	@Parameter
	private Boolean collapseConsecutiveBlankLines;

	@Parameter
	private Boolean oneSentencePerLine;

	@Parameter
	private Boolean normalizeBlockDelimiters;

	@Parameter
	private Boolean removeTrailingHeaderEqualsSign;

	@Parameter
	private Boolean titleCase;

	@Parameter
	private Boolean removeTrailingWhitespace;

	@Parameter
	private Boolean normalizeListBullets;

	@Parameter
	private String listBullet;

	@Parameter
	private Boolean normalizeOrderedListMarkers;

	@Parameter
	private Boolean ensureHeadingBlankLines;

	@Parameter
	private Boolean ensureSourceDelimiters;

	@Parameter
	private Boolean formatTables;

	@Parameter
	private String tableLayout;

	@Parameter
	private Integer tableMaxLineWidth;

	@Parameter
	private String tableBlankLines;

	@Override
	public FormatterStep newFormatterStep(FormatterStepConfig config) {
		String version = this.version != null ? this.version : AdocfmtStep.defaultVersion();
		AdocfmtConfig adocfmtConfig = new AdocfmtConfig();
		if (normalizeSetextHeadings != null)
			adocfmtConfig.normalizeSetextHeadings = normalizeSetextHeadings;
		if (collapseConsecutiveBlankLines != null)
			adocfmtConfig.collapseConsecutiveBlankLines = collapseConsecutiveBlankLines;
		if (oneSentencePerLine != null)
			adocfmtConfig.oneSentencePerLine = oneSentencePerLine;
		if (normalizeBlockDelimiters != null)
			adocfmtConfig.normalizeBlockDelimiters = normalizeBlockDelimiters;
		if (removeTrailingHeaderEqualsSign != null)
			adocfmtConfig.removeTrailingHeaderEqualsSign = removeTrailingHeaderEqualsSign;
		if (titleCase != null)
			adocfmtConfig.titleCase = titleCase;
		if (removeTrailingWhitespace != null)
			adocfmtConfig.removeTrailingWhitespace = removeTrailingWhitespace;
		if (normalizeListBullets != null)
			adocfmtConfig.normalizeListBullets = normalizeListBullets;
		if (listBullet != null)
			adocfmtConfig.listBullet = listBullet;
		if (normalizeOrderedListMarkers != null)
			adocfmtConfig.normalizeOrderedListMarkers = normalizeOrderedListMarkers;
		if (ensureHeadingBlankLines != null)
			adocfmtConfig.ensureHeadingBlankLines = ensureHeadingBlankLines;
		if (ensureSourceDelimiters != null)
			adocfmtConfig.ensureSourceDelimiters = ensureSourceDelimiters;
		if (formatTables != null)
			adocfmtConfig.formatTables = formatTables;
		if (tableLayout != null)
			adocfmtConfig.tableLayout = tableLayout;
		if (tableMaxLineWidth != null)
			adocfmtConfig.tableMaxLineWidth = tableMaxLineWidth;
		if (tableBlankLines != null)
			adocfmtConfig.tableBlankLines = tableBlankLines;
		return AdocfmtStep.create(version, config.getProvisioner(), adocfmtConfig);
	}
}
