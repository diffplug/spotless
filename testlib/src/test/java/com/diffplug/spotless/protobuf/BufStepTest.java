/*
 * Copyright 2022-2026 DiffPlug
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
package com.diffplug.spotless.protobuf;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;

import org.junit.jupiter.api.Test;

import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.ResourceHarness;
import com.diffplug.spotless.StepHarnessWithFile;
import com.diffplug.spotless.tag.BufTest;

class BufStepTest extends ResourceHarness {
	@Test
	@BufTest
	void test() throws Exception {
		try (StepHarnessWithFile harness = StepHarnessWithFile.forStep(this, BufStep.withVersion(BufStep.defaultVersion()).create())) {
			harness.testResource("protobuf/buf/buf.proto", "protobuf/buf/buf.proto.clean");
		}
	}

	@Test
	@BufTest
	void formatsTheContentItIsHandedRatherThanTheFile() throws Exception {
		try (FormatterStep step = BufStep.withVersion(BufStep.defaultVersion()).create()) {
			File stale = setFile("buf.proto").toContent("");
			assertThat(step.format(getTestResource("protobuf/buf/buf.proto"), stale)).isEqualTo(getTestResource("protobuf/buf/buf.proto.clean"));
		}
	}

	@Test
	void formatsStdinFromTheVersionThatAddedStdinFilepath() {
		assertThat(BufStep.formatsStdin("1.74.0")).isTrue();
		assertThat(BufStep.formatsStdin("1.76.0")).isTrue();
		assertThat(BufStep.formatsStdin("2.0.0")).isTrue();
		assertThat(BufStep.formatsStdin("1.73.2")).isFalse();
		assertThat(BufStep.formatsStdin("1.9.0")).isFalse();
		assertThat(BufStep.formatsStdin("*")).isFalse();
	}
}
