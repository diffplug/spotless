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
package com.diffplug.spotless.maven.rust;

import org.junit.jupiter.api.Test;

import com.diffplug.spotless.maven.MavenIntegrationHarness;
import com.diffplug.spotless.tag.RustfmtTest;

@RustfmtTest
class RustTest extends MavenIntegrationHarness {
	@Test
	void rustfmtWithConfigFile() throws Exception {
		writePomWithRustSteps("<rustfmt><configFile>${project.basedir}/config/custom.toml</configFile></rustfmt>");
		setFile("config/custom.toml").toResource("rust/rustfmt/with-config/rustfmt.toml");
		setFile("src/main.rs").toResource("rust/rustfmt/basic.dirty");
		mavenRunner().withArguments("spotless:apply").runNoError();
		assertFile("src/main.rs").sameAsResource("rust/rustfmt/with-config/basic.clean");
	}

	@Test
	void rustfmtWithEdition() throws Exception {
		writePomWithRustSteps("<rustfmt><version>1.11.0</version><edition>2018</edition></rustfmt>");
		setFile("src/main.rs").toResource("rust/rustfmt/edition2018.dirty");
		mavenRunner().withArguments("spotless:apply").runNoError();
		assertFile("src/main.rs").sameAsResource("rust/rustfmt/edition2018.clean");
	}
}
