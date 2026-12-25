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
package com.diffplug.spotless.generic;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.diffplug.spotless.FormatterFunc;
import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.LineEnding;
import com.diffplug.spotless.OnMatch;
import com.diffplug.spotless.SerializableFileFilter;
import com.diffplug.spotless.SerializedFunction;
import com.diffplug.spotless.ThrowingEx;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;

/** Prefixes a license header before the package statement. */
public final class LicenseHeaderStep {
	public static final String DEFAULT_JAVA_HEADER_DELIMITER = "(package|import|public|class|module) ";
	public static final String DEFAULT_YEAR_STR_FORMAT = "%s";
	public static final String DEFAULT_AUTHOR_SEPARATOR = ", ";
	private static final Logger LOGGER = LoggerFactory.getLogger(LicenseHeaderStep.class);

	public enum YearMode {
		PRESERVE, UPDATE_TO_TODAY, SET_FROM_GIT
	}

	public static LicenseHeaderStep headerDelimiter(String header, String delimiter) {
		return headerDelimiter(() -> header, delimiter);
	}

	public static LicenseHeaderStep headerDelimiter(ThrowingEx.Supplier<String> headerLazy, String delimiter) {
		return new LicenseHeaderStep(null, null, headerLazy, delimiter, DEFAULT_YEAR_DELIMITER, () -> YearMode.PRESERVE, null, null, DEFAULT_AUTHOR_SEPARATOR, null);
	}

	final String name;
	final @Nullable String contentPattern;
	final ThrowingEx.Supplier<String> headerLazy;
	final String delimiter;
	final String yearSeparator;
	final String yearStrFmt;
	final Supplier<YearMode> yearMode;
	final @Nullable String skipLinesMatching;
	final String authorSeparator;
	final @Nullable String fallbackAuthor;

	private LicenseHeaderStep(@Nullable String name, @Nullable String contentPattern, ThrowingEx.Supplier<String> headerLazy, String delimiter, String yearSeparator, Supplier<YearMode> yearMode, @Nullable String skipLinesMatching, @Nullable String yearStrFmt, String authorSeparator, @Nullable String fallbackAuthor) {
		this.name = sanitizeName(name);
		this.contentPattern = sanitizePattern(contentPattern);
		this.headerLazy = Objects.requireNonNull(headerLazy);
		this.delimiter = Objects.requireNonNull(delimiter);
		this.yearSeparator = Objects.requireNonNull(yearSeparator);
		this.yearMode = Objects.requireNonNull(yearMode);
		this.yearStrFmt = yearStrFmt;
		this.skipLinesMatching = sanitizePattern(skipLinesMatching);
		this.authorSeparator = Objects.requireNonNull(authorSeparator);
		this.fallbackAuthor = fallbackAuthor;
	}

	public String getName() {
		return name;
	}

	public LicenseHeaderStep withName(String name) {
		return new LicenseHeaderStep(name, contentPattern, headerLazy, delimiter, yearSeparator, yearMode, skipLinesMatching, yearStrFmt, authorSeparator, fallbackAuthor);
	}

	public LicenseHeaderStep withContentPattern(String contentPattern) {
		return new LicenseHeaderStep(name, contentPattern, headerLazy, delimiter, yearSeparator, yearMode, skipLinesMatching, yearStrFmt, authorSeparator, fallbackAuthor);
	}

	public LicenseHeaderStep withHeaderString(String header) {
		return withHeaderLazy(() -> header);
	}

	public LicenseHeaderStep withHeaderLazy(ThrowingEx.Supplier<String> headerLazy) {
		return new LicenseHeaderStep(name, contentPattern, headerLazy, delimiter, yearSeparator, yearMode, skipLinesMatching, yearStrFmt, authorSeparator, fallbackAuthor);
	}

	public LicenseHeaderStep withDelimiter(String delimiter) {
		return new LicenseHeaderStep(name, contentPattern, headerLazy, delimiter, yearSeparator, yearMode, skipLinesMatching, yearStrFmt, authorSeparator, fallbackAuthor);
	}

	public LicenseHeaderStep withYearSeparator(String yearSeparator) {
		return new LicenseHeaderStep(name, contentPattern, headerLazy, delimiter, yearSeparator, yearMode, skipLinesMatching, yearStrFmt, authorSeparator, fallbackAuthor);
	}

	public LicenseHeaderStep withYearMode(YearMode yearMode) {
		return withYearModeLazy(() -> yearMode);
	}

	public LicenseHeaderStep withYearModeLazy(Supplier<YearMode> yearMode) {
		return new LicenseHeaderStep(name, contentPattern, headerLazy, delimiter, yearSeparator, yearMode, skipLinesMatching, yearStrFmt, authorSeparator, fallbackAuthor);
	}

	public LicenseHeaderStep withYearStingFormat(String yearStrFmt) {
		return new LicenseHeaderStep(name, contentPattern, headerLazy, delimiter, yearSeparator, yearMode, skipLinesMatching, yearStrFmt, authorSeparator, fallbackAuthor);
	}

	public LicenseHeaderStep withSkipLinesMatching(@Nullable String skipLinesMatching) {
		return new LicenseHeaderStep(name, contentPattern, headerLazy, delimiter, yearSeparator, yearMode, skipLinesMatching, yearStrFmt, authorSeparator, fallbackAuthor);
	}

	/**
	 * Sets the separator used between the authors substituted for the {@code $AUTHORS} token.
	 * Defaults to {@code ", "}.
	 */
	public LicenseHeaderStep withAuthorSeparator(String authorSeparator) {
		return new LicenseHeaderStep(name, contentPattern, headerLazy, delimiter, yearSeparator, yearMode, skipLinesMatching, yearStrFmt, authorSeparator, fallbackAuthor);
	}

	/**
	 * Sets the author used when a file has no git history and git has no {@code user.name} configured.
	 */
	public LicenseHeaderStep withFallbackAuthor(@Nullable String fallbackAuthor) {
		return new LicenseHeaderStep(name, contentPattern, headerLazy, delimiter, yearSeparator, yearMode, skipLinesMatching, yearStrFmt, authorSeparator, fallbackAuthor);
	}

	private static class SetLicenseHeaderYearsFromGitHistory implements SerializedFunction<Runtime, FormatterFunc> {
		private static final long serialVersionUID = 1L;

		@Override
		public FormatterFunc apply(Runtime input) throws Exception {
			return FormatterFunc.needsFile(input::setLicenseHeaderYearsFromGitHistory);
		}
	}

	public FormatterStep build() {
		FormatterStep formatterStep;
		if (yearMode.get() == YearMode.SET_FROM_GIT) {
			formatterStep = FormatterStep.createLazy(name, () -> {
				boolean updateYear = false; // doesn't matter
				return new Runtime(headerLazy.get(), delimiter, yearSeparator, updateYear, skipLinesMatching, yearStrFmt, authorSeparator, fallbackAuthor);
			}, new SetLicenseHeaderYearsFromGitHistory());
		} else {
			formatterStep = FormatterStep.createLazy(name, () -> {
				// by default, we should update the year if the user is using ratchetFrom
				boolean updateYear;
				switch (yearMode.get()) {
				case PRESERVE:
					updateYear = false;
					break;
				case UPDATE_TO_TODAY:
					updateYear = true;
					break;
				case SET_FROM_GIT:
				default:
					throw new IllegalStateException(yearMode.toString());
				}
				return new Runtime(headerLazy.get(), delimiter, yearSeparator, updateYear, skipLinesMatching, yearStrFmt, authorSeparator, fallbackAuthor);
			}, step -> FormatterFunc.needsFile(step::format));
		}
		if (contentPattern == null) {
			return formatterStep;
		}
		return formatterStep.filterByContent(OnMatch.INCLUDE, contentPattern);
	}

	private String sanitizeName(@Nullable String name) {
		if (name == null) {
			return DEFAULT_NAME_PREFIX;
		}

		name = name.trim();

		if (Objects.equals(DEFAULT_NAME_PREFIX, name) || name.startsWith(DEFAULT_NAME_PREFIX)) {
			return name;
		}

		return DEFAULT_NAME_PREFIX + "-" + name;
	}

	@Nullable private String sanitizePattern(@Nullable String pattern) {
		if (pattern == null) {
			return pattern;
		}

		pattern = pattern.trim();

		if (pattern.isEmpty()) {
			return null;
		}

		return pattern;
	}

	private static final String DEFAULT_NAME_PREFIX = LicenseHeaderStep.class.getName();
	private static final String DEFAULT_YEAR_DELIMITER = "-";
	private static final String AUTHORS_TOKEN = "$AUTHORS";
	private static final List<String> YEAR_TOKENS = Arrays.asList("$YEAR", "$today.year");

	private static final SerializableFileFilter UNSUPPORTED_JVM_FILES_FILTER = SerializableFileFilter.skipFilesNamed(
			"package-info.java", "package-info.groovy", "module-info.java");

	public static String defaultYearDelimiter() {
		return DEFAULT_YEAR_DELIMITER;
	}

	public static SerializableFileFilter unsupportedJvmFilesFilter() {
		return UNSUPPORTED_JVM_FILES_FILTER;
	}

	public static final String SPOTLESS_SET_LICENSE_HEADER_YEARS_FROM_GIT_HISTORY = "spotlessSetLicenseHeaderYearsFromGitHistory";

	public static String FLAG_SET_LICENSE_HEADER_YEARS_FROM_GIT_HISTORY() {
		return SPOTLESS_SET_LICENSE_HEADER_YEARS_FROM_GIT_HISTORY;
	}

	private static final class Runtime implements Serializable {
		private static final long serialVersionUID = 1475199492829130966L;

		private static final Pattern FILENAME_PATTERN = Pattern.compile("\\$FILE");
		private static final Pattern AUTHORS_PATTERN = Pattern.compile("\\$AUTHORS");

		private final Pattern delimiterPattern;
		private final @Nullable Pattern skipLinesMatching;
		private final String yearStrFormat;
		private final String yearSeparator;
		private final String authorSeparator;
		private final @Nullable String fallbackAuthor;
		private final @Nullable String yearToday;
		private final boolean updateYearWithLatest;
		private final boolean hasFileToken;
		private final boolean hasAuthorToken;
		/** The license header with {@code $AUTHORS} still in place, so it can be resolved per file. */
		private final String licenseHeader;
		/** Cache of the git authors of each file, keyed by absolute path. Never serialized. */
		private transient ConcurrentHashMap<String, String> authorsCache;

		/** The license that we'd like enforced. */
		private Runtime(String licenseHeader, String delimiter, String yearSeparator, boolean updateYearWithLatest, @Nullable String skipLinesMatching, @Nullable String yearStrFormat, String authorSeparator, @Nullable String fallbackAuthor) {
			if (delimiter.contains("\n")) {
				throw new IllegalArgumentException("The delimiter must not contain any newlines.");
			}
			// sanitize the input license
			licenseHeader = LineEnding.toUnix(licenseHeader);
			if (!licenseHeader.isEmpty() && !licenseHeader.endsWith("\n")) {
				licenseHeader = licenseHeader + "\n";
			}
			this.delimiterPattern = Pattern.compile('^' + delimiter, Pattern.UNIX_LINES | Pattern.MULTILINE);
			this.skipLinesMatching = skipLinesMatching == null ? null : Pattern.compile(skipLinesMatching);
			this.yearStrFormat = yearStrFormat == null ? DEFAULT_YEAR_STR_FORMAT : yearStrFormat;
			this.yearSeparator = yearSeparator;
			this.authorSeparator = authorSeparator;
			this.fallbackAuthor = fallbackAuthor;
			this.licenseHeader = licenseHeader;
			this.hasFileToken = FILENAME_PATTERN.matcher(licenseHeader).find();
			this.hasAuthorToken = AUTHORS_PATTERN.matcher(licenseHeader).find();
			this.yearToday = getYearToken(licenseHeader).isPresent() ? String.valueOf(YearMonth.now().getYear()) : null;
			this.updateYearWithLatest = yearToday != null && updateYearWithLatest;
			this.authorsCache = new ConcurrentHashMap<>();
		}

		private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
			in.defaultReadObject();
			this.authorsCache = new ConcurrentHashMap<>();
		}

		/**
		 * Get the first place holder token being used in the
		 * license header for specifying the year
		 *
		 * @param licenseHeader String representation of the license header
		 * @return Matching value from YEAR_TOKENS or null if none exist
		 */
		private static Optional<String> getYearToken(String licenseHeader) {
			return YEAR_TOKENS.stream().filter(licenseHeader::contains).findFirst();
		}

		/** Formats the given string. */
		private String format(String raw, File file) {
			if (skipLinesMatching == null) {
				return addOrUpdateLicenseHeader(raw, file);
			} else {
				String[] lines = raw.split("\n");
				StringBuilder skippedLinesBuilder = new StringBuilder();
				StringBuilder remainingLinesBuilder = new StringBuilder();
				boolean lastMatched = true;
				for (String line : lines) {
					if (lastMatched) {
						Matcher matcher = skipLinesMatching.matcher(line);
						if (matcher.find()) {
							skippedLinesBuilder.append(line).append('\n');
						} else {
							remainingLinesBuilder.append(line).append('\n');
							lastMatched = false;
						}
					} else {
						remainingLinesBuilder.append(line).append('\n');
					}
				}
				return skippedLinesBuilder + addOrUpdateLicenseHeader(remainingLinesBuilder.toString(), file);
			}
		}

		private String addOrUpdateLicenseHeader(String raw, File file) {
			String resolvedLicenseHeader = resolveLicenseHeader(file);
			raw = replaceYear(raw, headerParts(resolvedLicenseHeader));
			return replaceFileName(raw, file);
		}

		/** The license header with {@code $AUTHORS} substituted for the authors of the given file. */
		private String resolveLicenseHeader(File file) {
			if (!hasAuthorToken) {
				return licenseHeader;
			}
			return licenseHeader.replace(AUTHORS_TOKEN, authorsFor(file));
		}

		/** The authors that touched the file, oldest first, as reported by git. */
		private String authorsFor(File file) {
			return authorsCache.computeIfAbsent(file.getAbsolutePath(), path -> {
				Set<String> authors = new LinkedHashSet<>(runGit(file, "log", "--follow", "--reverse", "--format=%aN", "--", file.getAbsolutePath()));
				if (authors.isEmpty()) {
					authors.addAll(runGit(file, "config", "--get", "user.name"));
				}
				if (authors.isEmpty() && fallbackAuthor != null) {
					authors.add(fallbackAuthor);
				}
				return String.join(authorSeparator, authors);
			});
		}

		/** Runs a git command in the directory of the given file, returning its stdout lines. */
		private static List<String> runGit(File file, String... args) {
			List<String> fullCmd = new ArrayList<>(args.length + 1);
			fullCmd.add("git");
			fullCmd.addAll(Arrays.asList(args));
			ProcessBuilder builder = new ProcessBuilder().directory(file.getParentFile()).command(fullCmd);
			try {
				Process process = builder.start();
				String output;
				try (InputStream stdout = process.getInputStream()) {
					output = new String(stdout.readAllBytes(), StandardCharsets.UTF_8);
				}
				// drain stderr too, so a chatty git can never block on a full pipe
				try (InputStream stderr = process.getErrorStream()) {
					stderr.readAllBytes();
				}
				if (process.waitFor() != 0) {
					return List.of();
				}
				return output.lines().map(String::trim).filter(line -> !line.isEmpty()).toList();
			} catch (IOException e) {
				LOGGER.warn("Unable to run git command '{}'", fullCmd, e);
				return List.of();
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return List.of();
			}
		}

		private String formatYearStr(final String year) {
			if (DEFAULT_YEAR_STR_FORMAT.equals(yearStrFormat)) {
				return year;
			} else {
				return yearStrFormat.formatted(year);
			}
		}

		/** The parts of a resolved license header needed by the year substitution logic. */
		private static final class HeaderParts {
			private final String yearSepOrFull;
			private final @Nullable String beforeYear;
			private final @Nullable String afterYear;
			private final boolean licenseHeaderWithRange;

			private HeaderParts(String yearSepOrFull, @Nullable String beforeYear, @Nullable String afterYear, boolean licenseHeaderWithRange) {
				this.yearSepOrFull = yearSepOrFull;
				this.beforeYear = beforeYear;
				this.afterYear = afterYear;
				this.licenseHeaderWithRange = licenseHeaderWithRange;
			}
		}

		private HeaderParts headerParts(String resolvedLicenseHeader) {
			Optional<String> yearToken = getYearToken(resolvedLicenseHeader);
			if (yearToken.isEmpty()) {
				return new HeaderParts(resolvedLicenseHeader, null, null, false);
			}
			String token = yearToken.get();
			int yearTokenIndex = resolvedLicenseHeader.indexOf(token);
			String beforeYear = resolvedLicenseHeader.substring(0, yearTokenIndex);
			String afterYear = resolvedLicenseHeader.substring(yearTokenIndex + token.length());
			boolean hasHeaderWithRange = false;
			int yearPlusSep = 4 + yearSeparator.length();
			if (beforeYear.endsWith(yearSeparator) && yearTokenIndex > yearPlusSep) {
				// year from in range
				String yearFrom = resolvedLicenseHeader.substring(yearTokenIndex - yearPlusSep, yearTokenIndex).substring(0, 4);
				hasHeaderWithRange = YYYY.matcher(yearFrom).matches();
			}
			return new HeaderParts(yearSeparator, beforeYear, afterYear, hasHeaderWithRange);
		}

		private String replaceYear(String raw, HeaderParts parts) {
			Matcher contentMatcher = delimiterPattern.matcher(raw);
			if (!contentMatcher.find()) {
				throw new IllegalArgumentException("Unable to find delimiter regex " + delimiterPattern);
			} else {
				String content = raw.substring(contentMatcher.start());
				if (yearToday == null) {
					// the no year case is easy
					if (contentMatcher.start() == parts.yearSepOrFull.length() && raw.startsWith(parts.yearSepOrFull)) {
						// if no change is required, return the raw string without
						// creating any other new strings for maximum performance
						return raw;
					} else {
						// otherwise we'll have to add the header
						return parts.yearSepOrFull + content;
					}
				} else {
					// the yes year case is a bit harder
					int beforeYearIdx = raw.indexOf(parts.beforeYear);
					int afterYearIdx = raw.indexOf(parts.afterYear, beforeYearIdx + parts.beforeYear.length() + 1);

					if (beforeYearIdx >= 0 && afterYearIdx >= 0 && afterYearIdx + parts.afterYear.length() <= contentMatcher.start()) {
						// and also ends with exactly the right header, so it's easy to parse the existing year
						String existingYear = raw.substring(beforeYearIdx + parts.beforeYear.length(), afterYearIdx);
						String newYear = formatYearStr(calculateYearExact(existingYear, parts));
						if (existingYear.equals(newYear)) {
							// fastpath where we don't need to make any changes at all
							boolean noPadding = beforeYearIdx == 0 && afterYearIdx + parts.afterYear.length() == contentMatcher.start(); // allows fastpath return raw
							if (noPadding) {
								return raw;
							}
						}
						return parts.beforeYear + newYear + parts.afterYear + content;
					} else {
						String newYear = formatYearStr(calculateYearBySearching(raw.substring(0, contentMatcher.start()), parts));
						// at worst, we just say that it was made today
						return parts.beforeYear + newYear + parts.afterYear + content;
					}
				}
			}
		}

		private static final Pattern YYYY = Pattern.compile("\\d{4}");

		/** Calculates the year to inject. */
		private String calculateYearExact(String parsedYear, HeaderParts parts) {
			if (parsedYear.equals(yearToday)) {
				return parsedYear;
			} else if (YYYY.matcher(parsedYear).matches()) {
				if (updateYearWithLatest) {
					if (parts.licenseHeaderWithRange) {
						return yearToday;
					} else {
						return parsedYear + parts.yearSepOrFull + yearToday;
					}
				} else {
					// it's already good as a single year
					return parsedYear;
				}
			} else {
				return calculateYearBySearching(parsedYear, parts);
			}
		}

		/** Searches the given string for YYYY, and uses that to determine the year range. */
		private String calculateYearBySearching(String content, HeaderParts parts) {
			Matcher yearMatcher = YYYY.matcher(content);
			if (yearMatcher.find()) {
				String firstYear = yearMatcher.group();

				String secondYear = null;
				if (updateYearWithLatest) {
					secondYear = firstYear.equals(yearToday) ? null : yearToday;
				} else if (yearMatcher.end() + 1 < content.length()) {
					String contentWithSecondYear = content.substring(yearMatcher.end() + 1);
					int endOfLine = contentWithSecondYear.indexOf('\n');
					if (endOfLine != -1) {
						contentWithSecondYear = contentWithSecondYear.substring(0, endOfLine);
					}
					Matcher secondYearMatcher = YYYY.matcher(contentWithSecondYear);
					if (secondYearMatcher.find()) {
						secondYear = secondYearMatcher.group();
					}
				}

				if (secondYear == null) {
					return firstYear;
				} else {
					if (parts.licenseHeaderWithRange) {
						return secondYear;
					} else {
						return firstYear + parts.yearSepOrFull + secondYear;
					}
				}
			} else {
				LOGGER.warn("Can't parse copyright year '{}', defaulting to {}", content, yearToday);
				// couldn't recognize the year format
				return yearToday;
			}
		}

		// Default git log options to find the commit year.
		// --follow             - Continue listing the history of a file beyond renames.
		// --find-renames=40%   - Detect renames with a similarity threshold of 40%.
		// --format=%cd         - Output the committer date using the format specified by --date.
		// --date=format:%Y     - Format the date as a 4-digit year only.
		private static final List<String> GIT_LOG_DEFAULT_OPTIONS = Arrays.asList("--follow", "--find-renames=40%", "--format=%cd", "--date=format:%Y");

		/** Sets copyright years on the given file by finding the oldest and most recent commits throughout git history. */
		private String setLicenseHeaderYearsFromGitHistory(String raw, File file) throws IOException {
			if (yearToday == null) {
				return raw;
			}
			HeaderParts parts = headerParts(resolveLicenseHeader(file));
			Matcher contentMatcher = delimiterPattern.matcher(raw);
			if (!contentMatcher.find()) {
				throw new IllegalArgumentException("Unable to find delimiter regex " + delimiterPattern);
			}

			String oldYear;
			try {
				List<String> cmd = new ArrayList<>(Arrays.asList("git", "log", "--diff-filter=A"));
				cmd.addAll(GIT_LOG_DEFAULT_OPTIONS);
				oldYear = parseYear(cmd, file);
			} catch (IllegalArgumentException e) {
				// Ideally, git log would always find the commit where it was added.
				// For some reason, that is sometimes not possible - in that case,
				// we'll settle for just the most recent, even if it was just a modification.
				List<String> cmd = new ArrayList<>(Arrays.asList("git", "log", "--reverse"));
				cmd.addAll(GIT_LOG_DEFAULT_OPTIONS);
				oldYear = parseYear(cmd, file);
			}

			List<String> newYearCmd = new ArrayList<>(Arrays.asList("git", "log", "--max-count=1"));
			newYearCmd.addAll(GIT_LOG_DEFAULT_OPTIONS);
			String newYear = parseYear(newYearCmd, file);
			String yearRange;
			if (oldYear.equals(newYear)) {
				yearRange = oldYear;
			} else {
				yearRange = oldYear + parts.yearSepOrFull + newYear;
			}
			return parts.beforeYear + formatYearStr(yearRange) + parts.afterYear + raw.substring(contentMatcher.start());
		}

		private String replaceFileName(String raw, File file) {
			if (!hasFileToken) {
				return raw;
			}
			Matcher contentMatcher = delimiterPattern.matcher(raw);
			if (!contentMatcher.find()) {
				throw new IllegalArgumentException("Unable to find delimiter regex " + delimiterPattern);
			}
			String header = raw.substring(0, contentMatcher.start());
			String content = raw.substring(contentMatcher.start());
			return FILENAME_PATTERN.matcher(header).replaceAll(file.getName()) + content;
		}

		private static String parseYear(List<String> cmd, File file) throws IOException {
			List<String> fullCmd = new ArrayList<>(cmd.size() + 2);
			fullCmd.addAll(cmd);
			fullCmd.add("--");
			fullCmd.add(file.getAbsolutePath());
			ProcessBuilder builder = new ProcessBuilder().directory(file.getParentFile()).command(fullCmd);
			Process process = builder.start();
			String output = drain(process.getInputStream());
			String error = drain(process.getErrorStream());
			if (!error.isEmpty()) {
				throw new IllegalArgumentException("Error for command '" + fullCmd + "':\n" + error);
			}
			Matcher matcher = FIND_YEAR.matcher(output.trim());
			if (matcher.find()) {
				return matcher.group(1);
			} else {
				throw new IllegalArgumentException("Unable to parse date from command '" + fullCmd + "':\n" + output);
			}
		}

		private static final Pattern FIND_YEAR = Pattern.compile("^(\\d{4})?");

		@SuppressFBWarnings("DM_DEFAULT_ENCODING")
		private static String drain(InputStream stream) throws IOException {
			ByteArrayOutputStream output = new ByteArrayOutputStream();
			byte[] buf = new byte[1024];
			int numRead;
			while ((numRead = stream.read(buf)) != -1) {
				output.write(buf, 0, numRead);
			}
			return new String(output.toByteArray());
		}
	}
}
