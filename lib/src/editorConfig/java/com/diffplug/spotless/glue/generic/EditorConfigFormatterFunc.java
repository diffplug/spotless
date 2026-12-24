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
package com.diffplug.spotless.glue.generic;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import org.ec4j.core.EditorConfigLoader;
import org.ec4j.core.PropertyTypeRegistry;
import org.ec4j.core.Resource;
import org.ec4j.core.ResourceProperties;
import org.ec4j.core.model.Ec4jPath;
import org.ec4j.core.model.EditorConfig;
import org.ec4j.core.model.Property;
import org.ec4j.core.model.PropertyType;
import org.ec4j.core.model.PropertyType.IndentStyleValue;
import org.ec4j.core.model.Section;
import org.ec4j.core.model.Version;
import org.ec4j.core.parser.EditorConfigModelHandler;
import org.ec4j.core.parser.ErrorHandler;
import org.ec4j.core.parser.ParseContext;

import com.diffplug.spotless.FileSignature;
import com.diffplug.spotless.FormatterFunc;
import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.generic.IndentStep;
import com.diffplug.spotless.generic.TrimTrailingWhitespaceStep;

public class EditorConfigFormatterFunc implements FormatterFunc.NeedsFile {
	private static final String BYTE_ORDER_MARK = "\uFEFF";

	private final Map<Path, EditorConfig> outermostFirst = new LinkedHashMap<>();
	private final FormatterStep trimTrailingWhitespace = TrimTrailingWhitespaceStep.create();

	public EditorConfigFormatterFunc(Collection<File> outermostFirst) throws IOException {
		for (File file : outermostFirst) {
			this.outermostFirst.put(file.toPath().getParent(), load(file));
		}
	}

	public static boolean isRoot(File editorConfig) throws IOException {
		return load(editorConfig).isRoot();
	}

	private static EditorConfig load(File file) throws IOException {
		String content = Files.readString(file.toPath());
		if (content.startsWith(BYTE_ORDER_MARK)) {
			content = content.substring(BYTE_ORDER_MARK.length());
		}
		EditorConfigModelHandler handler = new EditorConfigModelHandler(PropertyTypeRegistry.default_(), Version.CURRENT) {
			/** Does not add the default {@code tab_width}, because that would replace the value of another section. */
			@Override
			public void endSection(ParseContext context) {
				sectionBuilder.closeSection();
				sectionBuilder = null;
			}
		};
		return new EditorConfigLoader(handler, ErrorHandler.THROW_SYNTAX_ERRORS_IGNORE_OTHERS)
				.load(Resource.Resources.ofString(FileSignature.pathNativeToUnix(file.getPath()), content));
	}

	@Override
	public String applyWithFile(String unix, File file) throws Exception {
		ResourceProperties properties = propertiesOf(file.toPath().toAbsolutePath().normalize());
		String result = unix;
		if (properties.getValue(PropertyType.trim_trailing_whitespace, false, false)) {
			result = trimTrailingWhitespace.format(result, file);
		}
		IndentStyleValue indentStyle = properties.getValue(PropertyType.indent_style, null, false);
		if (indentStyle != null) {
			result = indent(result, indentStyle, tabWidth(properties));
		}
		if (properties.getValue(PropertyType.insert_final_newline, false, false) && !result.isEmpty() && !result.endsWith("\n")) {
			result += "\n";
		}
		return result;
	}

	/** Same as {@link org.ec4j.core.ResourcePropertiesService}, but that also reads files which the step has not signed. */
	private ResourceProperties propertiesOf(Path file) {
		ResourceProperties.Builder properties = ResourceProperties.builder();
		outermostFirst.forEach((dir, editorConfig) -> {
			if (!file.startsWith(dir)) {
				return;
			}
			Ec4jPath path = Ec4jPath.Ec4jPaths.of(dir.relativize(file));
			for (Section section : editorConfig.getSections()) {
				if (section.match(path)) {
					for (Property property : section.getProperties().values()) {
						if (property.isUnset()) {
							properties.removeProperty(property);
						} else if (property.isValid()) {
							properties.property(property);
						}
					}
				}
			}
		});
		return properties.build();
	}

	private static int tabWidth(ResourceProperties properties) {
		Integer tabWidth = properties.getValue(PropertyType.tab_width, null, false);
		if (tabWidth == null) {
			tabWidth = properties.getValue(PropertyType.indent_size, null, false);
		}
		return tabWidth == null ? IndentStep.defaultNumSpacesPerTab() : tabWidth;
	}

	/** Unlike {@link IndentStep}, this keeps the columns which do not fill a tab, as the EditorConfig specification requires. */
	private static String indent(String unix, IndentStyleValue style, int tabWidth) {
		StringBuilder result = new StringBuilder(unix.length());
		int lineStart = 0;
		while (lineStart < unix.length()) {
			int columns = 0;
			int contentStart = lineStart;
			while (contentStart < unix.length() && (unix.charAt(contentStart) == ' ' || unix.charAt(contentStart) == '\t')) {
				columns += unix.charAt(contentStart) == '\t' ? tabWidth - columns % tabWidth : 1;
				++contentStart;
			}
			int tabs = style == IndentStyleValue.tab ? columns / tabWidth : 0;
			result.append("\t".repeat(tabs)).append(" ".repeat(columns - tabs * tabWidth));
			int newline = unix.indexOf('\n', contentStart);
			lineStart = newline == -1 ? unix.length() : newline + 1;
			result.append(unix, contentStart, lineStart);
		}
		return result.toString();
	}
}
