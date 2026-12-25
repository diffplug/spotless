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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Provider;
import org.gradle.api.services.BuildService;
import org.gradle.api.services.BuildServiceParameters;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

import com.diffplug.spotless.DirtyState;
import com.diffplug.spotless.Formatter;
import com.diffplug.spotless.Lint;
import com.diffplug.spotless.LintState;
import com.diffplug.spotless.LintSuppression;
import com.diffplug.spotless.extra.GitIndex;
import com.diffplug.spotless.extra.GitIndex.StagedFile;
import com.diffplug.spotless.protobuf.BufStep;

/** Applies one format to the staged content of the files which are staged in git, and to the same files on disk. */
@UntrackedTask(because = "works on the git index")
public abstract class SpotlessApplyStaged extends SpotlessTask {
	/** Git allows only one process at a time to write to the index. */
	public abstract static class IndexLock implements BuildService<BuildServiceParameters.None> {}

	@Internal
	@Override
	abstract DirectoryProperty getProjectDir();

	void init(Provider<SpotlessTaskService> service) {
		usesService(service);
		usesService(getProject().getGradle().getSharedServices()
				.registerIfAbsent("SpotlessGitIndexLock", IndexLock.class, spec -> spec.getMaxParallelUsages().set(1)));
		getTaskService().set(service);
		getProjectDir().set(getProject().getProjectDir());
		onlyIf("files are staged", task -> getTaskService().get().hasStagedFiles(getProjectDir().get().getAsFile()));
	}

	@TaskAction
	public void performAction() throws Exception {
		if (target == null) {
			throw new GradleException("You must specify 'Iterable<File> target'");
		}
		File projectDir = getProjectDir().get().getAsFile();
		GitIndex index = GitIndex.of(projectDir);
		Set<File> targetFiles = getTarget().getFiles();
		List<StagedFile> stagedFiles = index.stagedFiles(projectDir, null).stream()
				.filter(stagedFile -> targetFiles.contains(stagedFile.file()))
				.toList();
		if (!stagedFiles.isEmpty() && getRatchet() != null) {
			Set<String> changedPaths = index.stagedFiles(projectDir, getRootTreeSha().getName()).stream()
					.map(StagedFile::path)
					.collect(Collectors.toSet());
			stagedFiles = stagedFiles.stream().filter(stagedFile -> changedPaths.contains(stagedFile.path())).toList();
		}
		if (stagedFiles.isEmpty()) {
			return;
		}

		Map<StagedFile, byte[]> cleanIndex = new LinkedHashMap<>();
		Map<File, byte[]> cleanDisk = new LinkedHashMap<>();
		TreeMap<String, LinkedHashMap<String, List<Lint>>> lints = new TreeMap<>();
		try (Formatter formatter = buildFormatter()) {
			for (StagedFile stagedFile : stagedFiles) {
				File file = stagedFile.file();
				String relativePath = LintSuppression.relativizeAsUnix(projectDir, file);
				byte[] staged = index.read(stagedFile);
				byte[] disk = Files.readAllBytes(file.toPath());
				boolean isPartlyStaged = !Arrays.equals(staged, disk);
				if (isPartlyStaged && formatter.getSteps().stream().anyMatch(step -> step.getName().equals(BufStep.name()))) {
					throw new GradleException(relativePath + " has changes which are not staged, and `buf` can only format the file on disk.  Stage or stash these changes.");
				}

				LintState stagedState = LintState.of(formatter, file, staged).withRemovedSuppressions(formatter, relativePath, getLintSuppressions());
				if (stagedState.isHasLints()) {
					lints.put(relativePath, stagedState.getLintsByStep(formatter));
				}
				byte[] cleanStaged = clean(stagedState.getDirtyState(), staged, relativePath);
				if (cleanStaged != staged) {
					cleanIndex.put(stagedFile, cleanStaged);
				}
				// lints which are not part of the commit must not stop the commit
				byte[] cleanFile = isPartlyStaged ? clean(LintState.of(formatter, file, disk).getDirtyState(), disk, relativePath) : cleanStaged;
				if (!Arrays.equals(cleanFile, disk)) {
					cleanDisk.put(file, cleanFile);
				}
			}
		}
		if (!cleanIndex.isEmpty()) {
			index.write(cleanIndex);
		}
		for (Map.Entry<File, byte[]> entry : cleanDisk.entrySet()) {
			Files.write(entry.getKey().toPath(), entry.getValue());
		}
		setDidWork(!cleanIndex.isEmpty() || !cleanDisk.isEmpty());
		if (!lints.isEmpty()) {
			throw new GradleException(SpotlessTaskService.lintsErrorMsg(lints, false));
		}
	}

	private byte[] clean(DirtyState state, byte[] content, String relativePath) throws IOException {
		if (state.didNotConverge()) {
			getLogger().warn("Skipping '{}' because it does not converge.  Run {@code spotlessDiagnose} to understand why", relativePath);
			return content;
		} else if (state.isClean()) {
			return content;
		}
		ByteArrayOutputStream clean = new ByteArrayOutputStream();
		state.writeCanonicalTo(clean);
		return clean.toByteArray();
	}
}
