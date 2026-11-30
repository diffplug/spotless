/*
 * Copyright 2023-2026 DiffPlug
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
package com.diffplug.spotless.glue.gherkin;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.diffplug.spotless.FormatterFunc;
import com.diffplug.spotless.gherkin.GherkinFormatterConfig;

import io.cucumber.gherkin.GherkinParser;
import io.cucumber.gherkin.formatter.GherkinDocumentFormatter;
import io.cucumber.messages.types.Envelope;
import io.cucumber.messages.types.GherkinDocument;
import io.cucumber.messages.types.Source;
import io.cucumber.messages.types.SourceMediaType;

public class GherkinFormatterFormatterFunc implements FormatterFunc {
	private static final Logger LOGGER = LoggerFactory.getLogger(GherkinFormatterFormatterFunc.class);

	private final GherkinDocumentFormatter formatter;

	public GherkinFormatterFormatterFunc(GherkinFormatterConfig gherkinSimpleConfig) {
		this.formatter = GherkinDocumentFormatter.builder()
				.indentation(" ".repeat(gherkinSimpleConfig.getIndentSpaces()))
				.build();
		;
	}

	// Follows https://github.com/cucumber/gherkin-formatter/tree/main/java#usage
	private GherkinDocument parse(String gherkin) {
		GherkinParser parser = GherkinParser
				.builder()
				.includeSource(false)
				.includePickles(false)
				.build();
		return parser.parse(Envelope.of(new Source("test.feature", gherkin, SourceMediaType.TEXT_X_CUCUMBER_GHERKIN_PLAIN)))
				.findFirst()
				.orElseThrow(() -> new IllegalArgumentException("No envelope"))
				.getGherkinDocument()
				.orElseThrow(() -> new IllegalArgumentException("No gherkin document"));
	}

	@Override
	public String apply(String inputString) {
		return formatter.format(parse(inputString));
	}
}
