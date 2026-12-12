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
package com.diffplug.gradle.spotless;

import java.io.IOException;

import org.assertj.core.api.Assertions;
import org.gradle.testkit.runner.BuildResult;
import org.junit.jupiter.api.Test;

/**
 * A file which the formatter cannot converge on is skipped with a warning, and {@code spotlessCheck}
 * passes even though the file was never checked. {@code failOnNotConverging()} makes such a file fail
 * the build instead. See https://github.com/diffplug/spotless/issues/3143
 */
class FailOnNotConvergingTest extends GradleIntegrationHarness {
	private void writeBuild(boolean failOnNotConverging) throws IOException {
		String flagLine = failOnNotConverging ? "        failOnNotConverging()" : "";
		setFile("build.gradle").toContent(String.join("\n",
				"plugins {",
				"    id 'com.diffplug.spotless'",
				"}",
				"spotless {",
				"    format 'misc', {",
				"        lineEndings 'UNIX'",
				"        target file('README.md')",
				flagLine,
				"        custom 'divergeStep', {",
				"            it + ' more'",
				"        }",
				"    } // format",
				"}     // spotless"));
	}

	@Test
	void skipsByDefault() throws Exception {
		writeBuild(false);
		setFile("README.md").toContent("unstable");
		// the file does not converge, but the check still passes (warning only)
		gradleRunner().withArguments("spotlessCheck").build();
		assertFile("README.md").hasContent("unstable");
	}

	@Test
	void failsWhenOptIn() throws Exception {
		writeBuild(true);
		setFile("README.md").toContent("unstable");
		BuildResult result = gradleRunner().withArguments("spotlessCheck").buildAndFail();
		Assertions.assertThat(result.getOutput()).contains("does not converge");
	}
}
