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

import org.junit.jupiter.api.Test;

import com.diffplug.spotless.ResourceHarness;
import com.diffplug.spotless.StepHarnessWithFile;
import com.diffplug.spotless.tag.BufTest;

@BufTest
class BufStepTest extends ResourceHarness {
	@Test
	void test() throws Exception {
		try (StepHarnessWithFile harness = StepHarnessWithFile.forStep(this, BufStep.withVersion(BufStep.defaultVersion()).create())) {
			harness.testResource("protobuf/buf/buf.proto", "protobuf/buf/buf.proto.clean");
		}
	}

	@Test
	void formatsFileLargerThanPipeBuffer() throws Exception {
		// Exceed the usual 64 KiB pipe buffer without adding a large fixture.
		String input = " ".repeat(256 * 1024) + getTestResource("protobuf/buf/buf.proto");
		try (StepHarnessWithFile harness = StepHarnessWithFile.forStep(this, BufStep.withVersion(BufStep.defaultVersion()).create())) {
			harness.test("large.proto", input, getTestResource("protobuf/buf/buf.proto.clean"));
		}
	}
}
