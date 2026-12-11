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

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.util.List;
import java.util.Set;

import org.gradle.api.Project;
import org.gradle.api.services.BuildServiceParameters;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.diffplug.spotless.JarState;
import com.diffplug.spotless.LineEnding;
import com.diffplug.spotless.ResourceHarness;
import com.diffplug.spotless.SpotlessCache;
import com.diffplug.spotless.TestProvisioner;
import com.diffplug.spotless.generic.ReplaceStep;

class FormatTaskTest extends ResourceHarness {
	private SpotlessTaskImpl spotlessTask;
	private SpotlessTaskService taskService;

	@BeforeEach
	void createTask() {
		Project project = TestProvisioner.gradleProject(rootFolder());
		spotlessTask = project.getTasks().create("spotlessTaskUnderTest", SpotlessTaskImpl.class);
		spotlessTask.setLineEndingsPolicy(project.provider(LineEnding.UNIX::createPolicy));
		taskService = new SpotlessTaskService() {
			@Override
			public BuildServiceParameters.None getParameters() {
				return null;
			}
		};
		spotlessTask.init(GradleIntegrationHarness.providerOf(taskService));
	}

	@Test
	void testLineEndings() throws Exception {
		File testFile = setFile("testFile").toContent("\r\n");
		File outputFile = new File(spotlessTask.getCleanDirectory(), "testFile");

		spotlessTask.setTarget(Set.of(testFile));
		Tasks.execute(spotlessTask);

		assertFile(outputFile).hasContent("\n");
	}

	@Test
	void testStep() throws Exception {
		File testFile = setFile("testFile").toContent("apple");
		File outputFile = new File(spotlessTask.getCleanDirectory(), "testFile");
		spotlessTask.setTarget(Set.of(testFile));

		spotlessTask.setSteps(List.of(ReplaceStep.create("double-p", "pp", "p")));
		Tasks.execute(spotlessTask);

		assertFile(outputFile).hasContent("aple");
	}

	@Test
	void testPreservesSpotlessCacheWhenAdditionalFormatterClasspathIsEmpty() throws Exception {
		File dummyJar = setFile("dummy.jar").toContent("dummy");
		JarState jarState = JarState.preserveOrder(List.of(dummyJar));
		try {
			ClassLoader before = jarState.getClassLoader();
			spotlessTask.buildFormatter().close();
			taskService.close();
			assertThat(jarState.getClassLoader()).isSameAs(before);
		} finally {
			SpotlessCache.clearOnce(null);
		}
	}

	@Test
	void testEvictsOnlyMatchingJarsFromSpotlessCacheOnClose() throws Exception {
		File localJar = setFile("local.jar").toContent("local");
		File unrelatedJar = setFile("unrelated.jar").toContent("unrelated");
		JarState localJarState = JarState.preserveOrder(List.of(localJar));
		JarState unrelatedJarState = JarState.preserveOrder(List.of(unrelatedJar));
		spotlessTask.getAdditionalFormatterClasspath().from(localJar);
		try {
			ClassLoader localBefore = localJarState.getClassLoader();
			ClassLoader unrelatedBefore = unrelatedJarState.getClassLoader();
			spotlessTask.buildFormatter().close();
			taskService.close();
			assertThat(localJarState.getClassLoader()).isNotSameAs(localBefore);
			assertThat(unrelatedJarState.getClassLoader()).isSameAs(unrelatedBefore);
		} finally {
			SpotlessCache.clearOnce(null);
		}
	}
}
