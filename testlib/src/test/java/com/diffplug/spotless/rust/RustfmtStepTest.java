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
package com.diffplug.spotless.rust;

import java.io.File;

import org.junit.jupiter.api.Test;

import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.ResourceHarness;
import com.diffplug.spotless.SerializableEqualityTester;
import com.diffplug.spotless.StepHarnessWithFile;
import com.diffplug.spotless.tag.RustfmtTest;

@RustfmtTest
class RustfmtStepTest extends ResourceHarness {
	@Test
	void defaults() {
		try (StepHarnessWithFile harness = StepHarnessWithFile.forStep(this, RustfmtStep.withVersion(RustfmtStep.defaultVersion()).create())) {
			harness.testResource("src/main.rs", "rust/rustfmt/basic.dirty", "rust/rustfmt/basic.clean");
		}
	}

	@Test
	void rustfmtTomlAboveTheFile() {
		setFile("rustfmt.toml").toResource("rust/rustfmt/with-config/rustfmt.toml");
		try (StepHarnessWithFile harness = StepHarnessWithFile.forStep(this, RustfmtStep.withVersion(RustfmtStep.defaultVersion()).create())) {
			harness.testResource("src/main.rs", "rust/rustfmt/basic.dirty", "rust/rustfmt/with-config/basic.clean");
		}
	}

	@Test
	void configFile() {
		File configFile = setFile("config/custom.toml").toResource("rust/rustfmt/with-config/rustfmt.toml");
		try (StepHarnessWithFile harness = StepHarnessWithFile.forStep(this, RustfmtStep.withVersion(RustfmtStep.defaultVersion()).withConfigFile(configFile).create())) {
			harness.testResource("src/main.rs", "rust/rustfmt/basic.dirty", "rust/rustfmt/with-config/basic.clean");
		}
	}

	@Test
	void edition() {
		try (StepHarnessWithFile harness = StepHarnessWithFile.forStep(this, RustfmtStep.withVersion(RustfmtStep.defaultVersion()).withEdition("2018").create())) {
			harness.testResource("src/main.rs", "rust/rustfmt/edition2018.dirty", "rust/rustfmt/edition2018.clean");
		}
	}

	@Test
	void equality() {
		new SerializableEqualityTester() {
			String version = RustfmtStep.defaultVersion();
			String edition = "2018";
			File configFile = setFile("rustfmt.toml").toContent("tab_spaces = 2");

			@Override
			protected void setupTest(API api) {
				api.areDifferentThan();

				version = "1.8.0";
				api.areDifferentThan();

				edition = "2021";
				api.areDifferentThan();

				configFile = setFile("other.toml").toContent("tab_spaces = 8");
				api.areDifferentThan();
			}

			@Override
			protected FormatterStep create() {
				return RustfmtStep.withVersion(version).withEdition(edition).withConfigFile(configFile).create();
			}
		}.testEquals();
	}
}
