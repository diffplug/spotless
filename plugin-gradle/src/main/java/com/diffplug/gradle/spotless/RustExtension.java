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

import java.util.Objects;

import javax.inject.Inject;

import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.rust.RustfmtStep;

public class RustExtension extends FormatExtension {
	static final String NAME = "rust";

	@Inject
	public RustExtension(SpotlessExtension spotless) {
		super(spotless);
	}

	/** Adds <a href="https://github.com/rust-lang/rustfmt">rustfmt</a>. */
	public RustfmtConfig rustfmt() {
		return rustfmt(RustfmtStep.defaultVersion());
	}

	/** Adds the specified version of <a href="https://github.com/rust-lang/rustfmt">rustfmt</a>. */
	public RustfmtConfig rustfmt(String version) {
		Objects.requireNonNull(version);
		return new RustfmtConfig(version);
	}

	public class RustfmtConfig {
		RustfmtStep stepCfg;

		RustfmtConfig(String version) {
			this.stepCfg = RustfmtStep.withVersion(version);
			addStep(createStep());
		}

		public RustfmtConfig pathToExe(String pathToExe) {
			stepCfg = stepCfg.withPathToExe(pathToExe);
			replaceStep(createStep());
			return this;
		}

		public RustfmtConfig edition(String edition) {
			stepCfg = stepCfg.withEdition(edition);
			replaceStep(createStep());
			return this;
		}

		public RustfmtConfig configFile(Object configFile) {
			stepCfg = stepCfg.withConfigFile(getProject().file(configFile));
			replaceStep(createStep());
			return this;
		}

		private FormatterStep createStep() {
			return stepCfg.create();
		}
	}

	@Override
	protected void setupTask(SpotlessTask task) {
		if (target == null) {
			throw noDefaultTargetException();
		}
		super.setupTask(task);
	}
}
