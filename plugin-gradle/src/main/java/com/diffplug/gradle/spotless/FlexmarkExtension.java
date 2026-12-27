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
package com.diffplug.gradle.spotless;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.inject.Inject;

import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.markdown.FlexmarkConfig;
import com.diffplug.spotless.markdown.FlexmarkStep;

public class FlexmarkExtension extends FormatExtension {
	static final String NAME = "flexmark";

	@Inject
	public FlexmarkExtension(SpotlessExtension spotless) {
		super(spotless);
	}

	public FlexmarkFormatterConfig flexmark() {
		return flexmark(FlexmarkStep.defaultVersion());
	}

	public FlexmarkFormatterConfig flexmark(String version) {
		return new FlexmarkFormatterConfig(version);
	}

	@Override
	protected void setupTask(SpotlessTask task) {
		// defaults to all markdown files
		if (target == null) {
			throw noDefaultTargetException();
		}
		super.setupTask(task);
	}

	public class FlexmarkFormatterConfig {

		private final String version;
		private final FlexmarkConfig config = new FlexmarkConfig();

		FlexmarkFormatterConfig(String version) {
			this.version = Objects.requireNonNull(version);
			addStep(createStep());
		}

		public FlexmarkFormatterConfig emulationProfile(String emulationProfile) {
			this.config.setEmulationProfile(emulationProfile);
			return this;
		}

		public FlexmarkFormatterConfig pegdownExtensions(int pegdownExtensions) {
			this.config.setPegdownExtensions(List.of(Integer.toString(pegdownExtensions)));
			return this;
		}

		public FlexmarkFormatterConfig pegdownExtensions(String... pegdownExtensions) {
			this.config.setPegdownExtensions(List.of(pegdownExtensions));
			return this;
		}

		public FlexmarkFormatterConfig extensions(String... extensions) {
			this.config.setExtensions(List.of(extensions));
			return this;
		}

		public FlexmarkFormatterConfig formatterOptions(Map<String, ?> formatterOptions) {
			// build scripts can pass values such as true or 120 without quoting them
			Map<String, String> converted = new LinkedHashMap<>();
			formatterOptions.forEach((key, value) -> converted.put(key, String.valueOf(value)));
			this.config.setFormatterOptions(converted);
			return this;
		}

		private FormatterStep createStep() {
			return FlexmarkStep.create(this.version, provisioner(), config);
		}
	}

}
