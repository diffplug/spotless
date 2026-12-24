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
package com.diffplug.spotless.generic;

import java.io.File;
import java.io.Serial;
import java.io.Serializable;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;

import com.diffplug.spotless.FileSignature;
import com.diffplug.spotless.FormatterFunc;
import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.JarState;
import com.diffplug.spotless.Provisioner;
import com.diffplug.spotless.ThrowingEx;

/**
 * Applies {@code indent_style}, {@code indent_size}, {@code tab_width}, {@code trim_trailing_whitespace} and
 * {@code insert_final_newline} from the {@code .editorconfig} files in the project directory and its parents.
 * Files in subdirectories of the project are ignored, because the up-to-date check does not know about them.
 */
public final class EditorConfigStep implements Serializable {
	@Serial
	private static final long serialVersionUID = 1L;
	private static final String NAME = "editorConfig";
	private static final String MAVEN_COORDINATE = "org.ec4j.core:ec4j-core:";
	private static final String FILE_NAME = ".editorconfig";

	private final JarState.Promised jarState;
	private final File projectDir;

	private EditorConfigStep(JarState.Promised jarState, File projectDir) {
		this.jarState = jarState;
		this.projectDir = projectDir;
	}

	public static FormatterStep create(File projectDir, Provisioner provisioner) {
		return create(defaultVersion(), projectDir, provisioner);
	}

	public static FormatterStep create(String version, File projectDir, Provisioner provisioner) {
		Objects.requireNonNull(version, "version");
		Objects.requireNonNull(projectDir, "projectDir");
		Objects.requireNonNull(provisioner, "provisioner");
		return FormatterStep.create(NAME,
				new EditorConfigStep(JarState.promise(() -> JarState.from(MAVEN_COORDINATE + version, provisioner)), projectDir),
				EditorConfigStep::equalityState,
				State::createFormat);
	}

	public static String defaultVersion() {
		return GenericBuildConfig.VERSION_EC4J;
	}

	private State equalityState() throws Exception {
		try {
			return new State(jarState.get(), projectDir.toPath().toAbsolutePath().normalize());
		} catch (InvocationTargetException e) {
			throw ThrowingEx.unwrapCause(e);
		}
	}

	private static final class State implements Serializable {
		@Serial
		private static final long serialVersionUID = 1L;

		private final JarState jarState;
		private final FileSignature editorConfigs;
		/** The path from each file to the project, because globs are relative to the directory of their file. */
		private final List<String> pathsToProject = new ArrayList<>();

		State(JarState jarState, Path projectDir) throws Exception {
			this.jarState = jarState;
			Method isRoot = formatterFunc().getMethod("isRoot", File.class);
			LinkedList<File> outermostFirst = new LinkedList<>();
			for (Path dir = projectDir; dir != null; dir = dir.getParent()) {
				File file = dir.resolve(FILE_NAME).toFile();
				if (file.isFile()) {
					outermostFirst.addFirst(file);
					pathsToProject.add(FileSignature.pathNativeToUnix(dir.relativize(projectDir).toString()));
					if ((boolean) isRoot.invoke(null, file)) {
						break;
					}
				}
			}
			this.editorConfigs = FileSignature.signAsList(outermostFirst);
		}

		private Class<?> formatterFunc() throws ClassNotFoundException {
			return jarState.getClassLoader().loadClass("com.diffplug.spotless.glue.generic.EditorConfigFormatterFunc");
		}

		FormatterFunc createFormat() throws Exception {
			return (FormatterFunc.NeedsFile) formatterFunc().getConstructor(Collection.class).newInstance(editorConfigs.files());
		}
	}
}
