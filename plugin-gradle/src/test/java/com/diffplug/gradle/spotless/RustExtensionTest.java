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

import com.diffplug.spotless.tag.RustfmtTest;

@RustfmtTest
class RustExtensionTest extends GradleIntegrationHarness {
	@Test
	void rustfmtWithConfigFile() throws IOException {
		setFile("build.gradle").toLines(
				"plugins {",
				"  id 'com.diffplug.spotless'",
				"}",
				"spotless {",
				"  rust {",
				"    target 'src/**/*.rs'",
				"    rustfmt().configFile('config/custom.toml')",
				"  }",
				"}");
		setFile("config/custom.toml").toResource("rust/rustfmt/with-config/rustfmt.toml");
		setFile("src/main.rs").toResource("rust/rustfmt/basic.dirty");
		gradleRunner().withArguments("spotlessApply").build();
		assertFile("src/main.rs").sameAsResource("rust/rustfmt/with-config/basic.clean");
	}

	@Test
	void rustfmtWithEdition() throws IOException {
		setFile("build.gradle").toLines(
				"plugins {",
				"  id 'com.diffplug.spotless'",
				"}",
				"spotless {",
				"  rust {",
				"    target 'src/**/*.rs'",
				"    rustfmt('1.11.0').edition('2018')",
				"  }",
				"}");
		setFile("src/main.rs").toResource("rust/rustfmt/edition2018.dirty");
		gradleRunner().withArguments("spotlessApply").build();
		assertFile("src/main.rs").sameAsResource("rust/rustfmt/edition2018.clean");
	}
}
