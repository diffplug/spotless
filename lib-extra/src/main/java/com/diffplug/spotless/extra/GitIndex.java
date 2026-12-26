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
package com.diffplug.spotless.extra;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import javax.annotation.Nullable;

import com.diffplug.spotless.FileSignature;
import com.diffplug.spotless.ProcessRunner;

/** Reads and writes the files which are staged in the index of a git repository. */
public final class GitIndex {
	/** A regular file whose staged content is part of the next commit. */
	public record StagedFile(File file, String path, String mode, String objectId) {}

	private final File workTree;

	private GitIndex(File workTree) {
		this.workTree = workTree;
	}

	/** Returns the index of the repository which contains the given directory. */
	public static GitIndex of(File directory) {
		for (File parent = directory; parent != null; parent = parent.getParentFile()) {
			if (new File(parent, ".git").exists()) {
				return new GitIndex(parent);
			}
		}
		throw new IllegalArgumentException("Cannot find git repository in any parent directory of " + directory);
	}

	public File getWorkTree() {
		return workTree;
	}

	/** Returns the files in the given directory whose staged content is different from the given tree, or from {@code HEAD}. */
	public List<StagedFile> stagedFiles(File directory, @Nullable String tree) throws IOException, InterruptedException {
		List<String> args = new ArrayList<>(List.of("--literal-pathspecs", "diff", "--cached", "--raw", "-z", "--no-abbrev", "--no-renames", "--diff-filter=AMT"));
		if (tree != null) {
			args.add(tree);
		}
		args.addAll(List.of("--", pathspec(directory)));
		String[] tokens = lines(args);
		// git add does not update files with --assume-unchanged or --skip-worktree
		Set<String> frozenPaths = Arrays.stream(lines(List.of("--literal-pathspecs", "ls-files", "-v", "-z", "--", pathspec(directory))))
				.filter(line -> !line.startsWith("H "))
				.map(line -> line.substring(line.indexOf(' ') + 1))
				.collect(Collectors.toSet());

		List<StagedFile> stagedFiles = new ArrayList<>();
		for (int i = 0; i + 1 < tokens.length; i += 2) {
			// :<old mode> <new mode> <old object> <new object> <status>
			String[] meta = tokens[i].split(" ");
			String path = tokens[i + 1];
			boolean isRegularFile = meta[1].startsWith("100");
			if (isRegularFile && !frozenPaths.contains(path)) {
				stagedFiles.add(new StagedFile(new File(workTree, path), path, meta[1], meta[3]));
			}
		}
		return stagedFiles;
	}

	/** Returns the files in the given directory which have changes on disk that are not staged. */
	public Set<File> filesWithUnstagedChanges(File directory) throws IOException, InterruptedException {
		String[] paths = lines(List.of("--literal-pathspecs", "diff", "--name-only", "--no-ext-diff", "-z", "--", pathspec(directory)));
		return Arrays.stream(paths).map(path -> new File(workTree, path)).collect(Collectors.toSet());
	}

	/** Stages the given files as they are on disk, like {@code git add}. */
	public void add(Collection<StagedFile> stagedFiles) throws IOException, InterruptedException {
		String paths = stagedFiles.stream().map(stagedFile -> stagedFile.path() + "\0").collect(Collectors.joining());
		git(paths.getBytes(StandardCharsets.UTF_8), List.of("update-index", "-z", "--stdin"));
	}

	/** Returns the staged content, with the same line endings and filters as a checkout. */
	public byte[] read(StagedFile stagedFile) throws IOException, InterruptedException {
		return git(null, List.of("cat-file", "--filters", "--path=" + stagedFile.path(), stagedFile.objectId()));
	}

	/** Replaces the staged content of the given files, the files on disk do not change. */
	public void write(Map<StagedFile, byte[]> contents) throws IOException, InterruptedException {
		ByteArrayOutputStream indexInfo = new ByteArrayOutputStream();
		for (Map.Entry<StagedFile, byte[]> entry : contents.entrySet()) {
			StagedFile stagedFile = entry.getKey();
			String filters = keepsCrlf(stagedFile, entry.getValue()) ? "--no-filters" : "--path=" + stagedFile.path();
			byte[] objectId = git(entry.getValue(), List.of("hash-object", "-w", "--stdin", filters));
			String line = stagedFile.mode() + " " + new String(objectId, StandardCharsets.UTF_8).trim() + "\t" + stagedFile.path() + "\0";
			indexInfo.write(line.getBytes(StandardCharsets.UTF_8));
		}
		git(indexInfo.toByteArray(), List.of("update-index", "-z", "--index-info"));
	}

	/** Like {@code git add}, which does not convert the line endings of a file that is already staged with CRLF. */
	private boolean keepsCrlf(StagedFile stagedFile, byte[] newContent) throws IOException, InterruptedException {
		if (!containsCrlf(newContent)) {
			return false;
		}
		byte[] blob = git(null, List.of("cat-file", "blob", stagedFile.objectId()));
		return containsCrlf(blob) && Arrays.equals(blob, read(stagedFile));
	}

	private static boolean containsCrlf(byte[] content) {
		return new String(content, StandardCharsets.ISO_8859_1).contains("\r\n");
	}

	private String pathspec(File directory) {
		String path = FileSignature.pathNativeToUnix(workTree.toPath().relativize(directory.toPath()).toString());
		return path.isEmpty() ? "." : path;
	}

	private String[] lines(List<String> args) throws IOException, InterruptedException {
		return new String(git(null, args), StandardCharsets.UTF_8).split("\0");
	}

	private byte[] git(@Nullable byte[] stdin, List<String> args) throws IOException, InterruptedException {
		List<String> command = new ArrayList<>();
		command.add("git");
		command.addAll(args);
		try (ProcessRunner runner = new ProcessRunner()) {
			// without a map, a Gradle daemon gives git empty values for the GIT_* variables of a previous build
			ProcessRunner.Result result = runner.exec(workTree, Map.of(), stdin, command);
			if (result.exitNotZero()) {
				throw new IOException(result.toString());
			}
			return result.stdOut();
		}
	}
}
