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
import java.io.IOException;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import com.diffplug.spotless.FileSignature;
import com.diffplug.spotless.ForeignExe;
import com.diffplug.spotless.FormatterFunc;
import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.ProcessRunner;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;

public final class RustfmtStep {
	public static String name() {
		return "rustfmt";
	}

	public static String defaultVersion() {
		return "1.11.0";
	}

	private final String version;
	private final @Nullable String pathToExe;
	private final @Nullable String edition;
	private final @Nullable File configFile;

	private RustfmtStep(String version, @Nullable String pathToExe, @Nullable String edition, @Nullable File configFile) {
		this.version = version;
		this.pathToExe = pathToExe;
		this.edition = edition;
		this.configFile = configFile;
	}

	public static RustfmtStep withVersion(String version) {
		return new RustfmtStep(version, null, null, null);
	}

	public RustfmtStep withPathToExe(String pathToExe) {
		return new RustfmtStep(version, pathToExe, edition, configFile);
	}

	/** The Rust edition to parse with, such as {@code 2021}. Without it, rustfmt takes the edition from its config file, or else uses 2015. */
	public RustfmtStep withEdition(String edition) {
		return new RustfmtStep(version, pathToExe, edition, configFile);
	}

	/** The {@code rustfmt.toml} to use. Without it, rustfmt looks for one starting from the directory of each file, and a change to it does not make the step out of date. */
	public RustfmtStep withConfigFile(File configFile) {
		return new RustfmtStep(version, pathToExe, edition, configFile);
	}

	public FormatterStep create() {
		return FormatterStep.createLazy(name(), this::createRoundtrip, RoundtripState::toEquality, EqualityState::toFunc);
	}

	private RoundtripState createRoundtrip() {
		final ForeignExe exe = ForeignExe.nameAndVersion("rustfmt", version)
				.pathToExe(pathToExe)
				.versionRegex(Pattern.compile("rustfmt ([\\d.]+)"))
				.fixCantFind(
						"You can install rustfmt with {@code rustup component add rustfmt} (https://rustup.rs) "
								+ "and, if it is not on your path, point Spotless to it with {@code pathToExe('/path/to/rustfmt')}")
				.fixWrongVersion(
						"You can tell Spotless to use the version you already have with {@code rustfmt('{versionFound}')} "
								+ "or you can switch to a Rust toolchain whose rustfmt is {version}.");
		return new RoundtripState(this, exe);
	}

	static class RoundtripState implements Serializable {
		private static final long serialVersionUID = 1L;

		final String version;
		final @Nullable String edition;
		final @Nullable FileSignature.Promised configFile;
		final ForeignExe exe;

		RoundtripState(RustfmtStep step, ForeignExe exe) {
			this.version = step.version;
			this.edition = step.edition;
			this.configFile = step.configFile == null ? null : FileSignature.promise(step.configFile);
			this.exe = exe;
		}

		private EqualityState toEquality() {
			return new EqualityState(version, edition, configFile == null ? null : configFile.get(), exe);
		}
	}

	@SuppressFBWarnings("SE_TRANSIENT_FIELD_NOT_RESTORED")
	static class EqualityState implements Serializable {
		private static final long serialVersionUID = 1L;
		// used for up-to-date checks and caching
		final String version;
		final @Nullable String edition;
		final @Nullable FileSignature configFile;
		final transient ForeignExe exe;
		// used for executing
		private transient @Nullable List<String> args;

		EqualityState(String version, @Nullable String edition, @Nullable FileSignature configFile, ForeignExe pathToExe) {
			this.version = version;
			this.edition = edition;
			this.configFile = configFile;
			this.exe = Objects.requireNonNull(pathToExe);
		}

		String format(ProcessRunner runner, String input, File file) throws IOException, InterruptedException {
			if (args == null) {
				final List<String> tmpArgs = new ArrayList<>();
				tmpArgs.add(exe.confirmVersionAndGetAbsolutePath());
				if (edition != null) {
					tmpArgs.add("--edition=" + edition);
				}
				if (configFile != null) {
					tmpArgs.add("--config-path=" + configFile.getOnlyFile().getAbsolutePath());
				}
				args = tmpArgs;
			}
			// rustfmt formats stdin when it is given no file, and then looks for rustfmt.toml starting from
			// its working directory, so running it next to the file finds the same config as `cargo fmt`
			return runner.exec(file.getParentFile(), null, input.getBytes(StandardCharsets.UTF_8), args).assertExitZero(StandardCharsets.UTF_8);
		}

		FormatterFunc.Closeable toFunc() {
			ProcessRunner runner = new ProcessRunner();
			return FormatterFunc.Closeable.of(runner, this::format);
		}
	}
}
