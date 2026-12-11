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
package com.diffplug.spotless;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SpotlessCacheTest {

	@TempDir
	Path tempDir;

	@AfterEach
	void tearDown() {
		SpotlessCache.clearOnce(null);
	}

	@Test
	void clearForJarsEvictsOnlyMatchingClassLoaders() throws IOException {
		File sharedJar = writeFile("shared.jar", "shared");
		File localJar = writeFile("local.jar", "local");
		File unrelatedJar = writeFile("unrelated.jar", "unrelated");

		JarState withLocal = JarState.preserveOrder(List.of(sharedJar, localJar));
		JarState unrelated = JarState.preserveOrder(List.of(sharedJar, unrelatedJar));

		ClassLoader withLocalBefore = withLocal.getClassLoader();
		ClassLoader unrelatedBefore = unrelated.getClassLoader();

		SpotlessCache.clearForJars(List.of(localJar));

		assertThat(withLocal.getClassLoader()).isNotSameAs(withLocalBefore);
		assertThat(unrelated.getClassLoader()).isSameAs(unrelatedBefore);
	}

	@Test
	void clearForJarsMatchesNonNormalizedPaths() throws IOException {
		File localJar = writeFile("local.jar", "local");
		File nonNormalized = new File(new File(tempDir.toFile(), "subdir"), "../local.jar");

		JarState state = JarState.preserveOrder(List.of(localJar));
		ClassLoader before = state.getClassLoader();

		SpotlessCache.clearForJars(List.of(nonNormalized));

		assertThat(state.getClassLoader()).isNotSameAs(before);
	}

	@Test
	void clearForJarsWithEmptyCollectionIsNoOp() throws IOException {
		File jar = writeFile("jar.jar", "jar");
		JarState state = JarState.preserveOrder(List.of(jar));
		ClassLoader before = state.getClassLoader();

		SpotlessCache.clearForJars(List.of());

		assertThat(state.getClassLoader()).isSameAs(before);
	}

	private File writeFile(String name, String content) throws IOException {
		Path path = tempDir.resolve(name);
		Files.writeString(path, content);
		return path.toFile();
	}
}
