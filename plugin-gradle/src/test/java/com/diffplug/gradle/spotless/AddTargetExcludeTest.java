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

import java.io.IOException;

import org.junit.jupiter.api.Test;

/** {@code addTargetExclude*} accumulates, and is independent of {@code targetExclude*}. */
class AddTargetExcludeTest extends GradleIntegrationHarness {
	@Test
	void addTargetExcludeSurvivesLaterTargetExclude() throws IOException {
		setFile("build.gradle").toLines(
				"plugins { id 'com.diffplug.spotless' }",
				"spotless {",
				"  format 'toLower', {",
				"    target '**/*.md'",
				"    addTargetExclude 'generated/**'",
				"    targetExclude 'other/**'",
				"    addTargetExclude 'more/**'",
				"    custom 'lowercase', { str -> str.toLowerCase() }",
				"  }",
				"}");
		setFile("generated/a.md").toLines("A B C");
		setFile("other/a.md").toLines("A B C");
		setFile("more/a.md").toLines("A B C");
		setFile("manual.md").toLines("A B C");

		gradleRunner().withArguments("spotlessApply").build();

		assertFile("generated/a.md").hasLines("A B C");
		assertFile("other/a.md").hasLines("A B C");
		assertFile("more/a.md").hasLines("A B C");
		assertFile("manual.md").hasLines("a b c");
	}

	@Test
	void addTargetExcludeIfContentContainsAccumulates() throws IOException {
		setFile("build.gradle").toLines(
				"plugins { id 'com.diffplug.spotless' }",
				"spotless {",
				"  format 'toLower', {",
				"    target '**/*.md'",
				"    targetExcludeIfContentContains 'KEEP1'",
				"    addTargetExcludeIfContentContains 'KEEP2'",
				"    addTargetExcludeIfContentContainsRegex 'KEEP[3]'",
				"    custom 'lowercase', { str -> str.toLowerCase() }",
				"  }",
				"}");
		setFile("1.md").toLines("A KEEP1");
		setFile("2.md").toLines("A KEEP2");
		setFile("3.md").toLines("A KEEP3");
		setFile("4.md").toLines("A B");

		gradleRunner().withArguments("spotlessApply").build();

		assertFile("1.md").hasLines("A KEEP1");
		assertFile("2.md").hasLines("A KEEP2");
		assertFile("3.md").hasLines("A KEEP3");
		assertFile("4.md").hasLines("a b");
	}
}
