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
package com.diffplug.spotless.maven.gherkin;

import org.apache.maven.plugins.annotations.Parameter;

import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.gherkin.GherkinFormatterStep;
import com.diffplug.spotless.maven.FormatterFactory;
import com.diffplug.spotless.maven.FormatterStepConfig;
import com.diffplug.spotless.maven.FormatterStepFactory;

/**
 * A {@link FormatterFactory} implementation that corresponds to {@code <gherkin><gherkinFormatter>...</gherkinFormatter></gherkin>} configuration element.
 */
public class GherkinFormatterConfig implements FormatterStepFactory {

	@Parameter
	private String version = GherkinFormatterStep.defaultVersion();

	@Parameter
	private int indentWithSpaces = com.diffplug.spotless.gherkin.GherkinFormatterConfig.defaultIndentSpaces();

	@Override
	public FormatterStep newFormatterStep(FormatterStepConfig stepConfig) {
		return GherkinFormatterStep.create(new com.diffplug.spotless.gherkin.GherkinFormatterConfig(indentWithSpaces), version, stepConfig.getProvisioner());
	}
}
