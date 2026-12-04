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
package com.diffplug.gradle.spotless;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;

import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;

/** https://github.com/diffplug/spotless/issues/2097 */
class ExcludedSpotlessTaskTest extends GradleIntegrationHarness {
	private void writeBuildFile() throws IOException {
		setFile("build.gradle").toLines(
				"plugins {",
				"    id 'com.diffplug.spotless'",
				"}",
				"spotless {",
				"    format 'misc', {",
				"        target 'src/*.md'",
				"        custom 'lowercase', { str -> str.toLowerCase(Locale.ROOT) }",
				"    }",
				"}");
	}

	/** Runs the format task once, so that its output holds a formatted copy of the file, then edits the file. */
	private void formatThenEdit() throws IOException {
		writeBuildFile();
		setFile("src/test.md").toContent("ABC");
		gradleRunner().withArguments("spotlessMisc").build();
		assertFile("src/test.md").hasContent("ABC");
		setFile("src/test.md").toContent("XYZ");
	}

	@Test
	void applyDoesNotUseStaleOutputWhenFormatTaskIsExcluded() throws IOException {
		formatThenEdit();
		BuildResult result = gradleRunner().withArguments("spotlessApply", "-x", "spotlessMisc").build();
		assertThat(result.task(":spotlessMiscApply").getOutcome()).isEqualTo(TaskOutcome.SKIPPED);
		assertFile("src/test.md").hasContent("XYZ");
	}

	@Test
	void checkDoesNotUseStaleOutputWhenFormatTaskIsExcluded() throws IOException {
		formatThenEdit();
		BuildResult result = gradleRunner().withArguments("spotlessCheck", "-x", "spotlessMisc").build();
		assertThat(result.task(":spotlessMiscCheck").getOutcome()).isEqualTo(TaskOutcome.SKIPPED);
	}

	@Test
	void applyDoesNotUseStaleOutputWhenFormatTaskIsExcludedWithConfigurationCache() throws IOException {
		formatThenEdit();
		for (int i = 0; i < 2; ++i) {
			BuildResult result = gradleRunner().withArguments("--configuration-cache", "spotlessApply", "-x", "spotlessMisc").build();
			assertThat(result.task(":spotlessMiscApply").getOutcome()).isEqualTo(TaskOutcome.SKIPPED);
			assertFile("src/test.md").hasContent("XYZ");
		}
	}

	@Test
	void applyStillWorksWhenFormatTaskIsNotExcluded() throws IOException {
		formatThenEdit();
		gradleRunner().withArguments("spotlessApply").build();
		assertFile("src/test.md").hasContent("xyz");
	}
}
