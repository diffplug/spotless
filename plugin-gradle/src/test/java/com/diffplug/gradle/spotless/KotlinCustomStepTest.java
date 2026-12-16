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

import static java.util.stream.Collectors.joining;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class KotlinCustomStepTest extends GradleIntegrationHarness {

	@ParameterizedTest
	@CsvSource({"true, true", "true, false", "false, true", "false, false"})
	void customFormatter(boolean configurationCache, boolean explicitSerializable) throws IOException {
		// Configuration cache needs a real script classpath to reload script-defined formatters.
		String classpath = gradleRunner().getPluginClasspath().stream()
				.map(file -> "\"" + file.getAbsolutePath().replace("\\", "\\\\").replace("\"", "\\\"") + "\"")
				.collect(joining(", "));
		setFile("build.gradle.kts").toLines(
				"import com.diffplug.gradle.spotless.SpotlessExtension",
				"import com.diffplug.spotless.FormatterFunc",
				"import java.io.Serializable",
				"buildscript { dependencies { classpath(files(" + classpath + ")) } }",
				"apply(plugin = \"com.diffplug.spotless\")",
				"configure<SpotlessExtension> {",
				"    format(\"misc\") {",
				"        target(\"README.md\")",
				explicitSerializable
						? "        val formatter: FormatterFunc = object : FormatterFunc, Serializable { override fun apply(input: String) = input.lowercase() }; custom(\"lowercase\", formatter)"
						: "        custom(\"lowercase\") { it.lowercase() }",
				"        bumpThisNumberIfACustomStepChanges(1)",
				"    }",
				"}");
		setFile("README.md").toContent("abc");
		String cacheArgument = configurationCache ? "--configuration-cache" : "--no-configuration-cache";
		gradleRunner().withGradleVersion(GradleVersionSupport.CUSTOM_STEPS.version)
				.withArguments("spotlessApply", cacheArgument, "--rerun-tasks", "--stacktrace").build();
		assertFile("README.md").hasContent("abc");
		String output = gradleRunner().withGradleVersion(GradleVersionSupport.CUSTOM_STEPS.version)
				.withArguments("spotlessApply", cacheArgument, "--rerun-tasks", "--stacktrace").build().getOutput();
		if (configurationCache) {
			assertThat(output).contains("Configuration cache entry reused.");
		}
		setFile("README.md").toContent("DEF");
		gradleRunner().withGradleVersion(GradleVersionSupport.CUSTOM_STEPS.version)
				.withArguments("spotlessApply", cacheArgument, "--rerun-tasks", "--stacktrace").build();
		assertFile("README.md").hasContent("def");
	}
}
