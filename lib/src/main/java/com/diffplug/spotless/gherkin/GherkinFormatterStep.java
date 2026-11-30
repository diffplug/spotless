/*
 * Copyright 2021-2026 DiffPlug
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
package com.diffplug.spotless.gherkin;

import java.io.Serial;
import java.io.Serializable;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Objects;

import com.diffplug.spotless.FormatterFunc;
import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.JarState;
import com.diffplug.spotless.Provisioner;

public final class GherkinFormatterStep implements Serializable {
	@Serial
	private static final long serialVersionUID = 1L;
	private static final String MAVEN_COORDINATE = "io.cucumber:gherkin-formatter:";
	private static final String GHERKIN_MAVEN_COORDINATE = "io.cucumber:gherkin:";
	public static final String NAME = "gherkinFormatter";

	private final JarState.Promised jarState;
	private final GherkinFormatterConfig gherkinSimpleConfig;

	private GherkinFormatterStep(JarState.Promised jarState, GherkinFormatterConfig gherkinSimpleConfig) {
		this.jarState = jarState;
		this.gherkinSimpleConfig = gherkinSimpleConfig;
	}

	public static String defaultVersion() {
		return GherkinBuildConfig.VERSION_GHERKIN_FORMATTER;
	}

	public static FormatterStep create(GherkinFormatterConfig gherkinSimpleConfig,
			String formatterVersion, Provisioner provisioner) {
		Objects.requireNonNull(provisioner, "provisioner cannot be null");
		List<String> coordinates = List.of(
				MAVEN_COORDINATE + formatterVersion,
				GHERKIN_MAVEN_COORDINATE + GherkinBuildConfig.VERSION_GHERKIN);
		return FormatterStep.create(NAME,
				new GherkinFormatterStep(JarState.promise(() -> JarState.from(coordinates, provisioner)), gherkinSimpleConfig),
				GherkinFormatterStep::equalityState,
				GherkinFormatterStep.State::toFormatter);
	}

	private State equalityState() {
		return new State(jarState.get(), gherkinSimpleConfig);
	}

	private static final class State implements Serializable {
		@Serial
		private static final long serialVersionUID = 1L;

		private final GherkinFormatterConfig gherkinSimpleConfig;
		private final JarState jarState;

		State(JarState jarState, GherkinFormatterConfig gherkinSimpleConfig) {
			this.jarState = jarState;
			this.gherkinSimpleConfig = gherkinSimpleConfig;
		}

		FormatterFunc toFormatter() throws ClassNotFoundException, NoSuchMethodException, InvocationTargetException,
				InstantiationException, IllegalAccessException {
			Class<?> formatterFunc = jarState.getClassLoader().loadClass("com.diffplug.spotless.glue.gherkin.GherkinFormatterFormatterFunc");
			Constructor<?> constructor = formatterFunc.getConstructor(GherkinFormatterConfig.class);
			return (FormatterFunc) constructor.newInstance(gherkinSimpleConfig);
		}
	}
}
