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

import java.util.List;

import org.gradle.api.Action;
import org.gradle.api.Project;
import org.gradle.api.plugins.BasePlugin;
import org.gradle.api.plugins.JavaBasePlugin;
import org.gradle.api.tasks.TaskContainer;
import org.gradle.api.tasks.TaskProvider;

import com.diffplug.spotless.FormatterStep;
import com.diffplug.spotless.protobuf.BufStep;

public class SpotlessExtensionImpl extends SpotlessExtension {
	final TaskProvider<?> rootCheckTask;
	final TaskProvider<SpotlessApplyAll> rootApplyTask;
	final TaskProvider<?> rootDiagnoseTask;
	final TaskProvider<?> rootInstallPreHook;

	public SpotlessExtensionImpl(Project project) {
		super(project);
		rootCheckTask = project.getTasks().register(EXTENSION + CHECK, task -> {
			task.setGroup(TASK_GROUP);
			task.setDescription(CHECK_DESCRIPTION);
		});
		rootApplyTask = project.getTasks().register(EXTENSION + APPLY, SpotlessApplyAll.class, task -> {
			task.setGroup(TASK_GROUP);
			task.setDescription(APPLY_DESCRIPTION);
			task.getStaged().convention(false);
		});
		rootDiagnoseTask = project.getTasks().register(EXTENSION + DIAGNOSE, task -> task.setGroup(TASK_GROUP));
		rootInstallPreHook = project.getTasks().register(EXTENSION + INSTALL_GIT_PRE_PUSH_HOOK, SpotlessInstallPrePushHookTask.class, task -> {
			task.setGroup(BUILD_SETUP_TASK_GROUP);
			task.setDescription(INSTALL_GIT_PRE_PUSH_HOOK_DESCRIPTION);
			task.getRootDir().set(project.getRootDir());
			task.getIsRootExecution().set(project.equals(project.getRootProject()));
		});

		project.afterEvaluate(unused -> {
			if (enforceCheck) {
				project.getTasks().named(JavaBasePlugin.CHECK_TASK_NAME).configure(task -> task.dependsOn(rootCheckTask));
			}
		});
	}

	@Override
	protected void createFormatTasks(String name, FormatExtension formatExtension) {
		IdeHook.State ideHook = new IdeHook.State(project);
		TaskContainer tasks = project.getTasks();

		// create the SpotlessTask
		String taskName = EXTENSION + SpotlessPlugin.capitalize(name);
		TaskProvider<SpotlessTaskImpl> spotlessTask = tasks.register(taskName, SpotlessTaskImpl.class, task -> {
			task.init(getSpotlessTaskService());
			task.setGroup(TASK_GROUP);
			task.getIdeHookState().set(ideHook);
			// clean removes the SpotlessCache, so we have to run after clean
			task.mustRunAfter(BasePlugin.CLEAN_TASK_NAME);
			if (ideHook.paths != null) {
				// The IDE hook never writes to the declared outputs so Gradle's UP-TO-DATE check would incorrectly
				// skip the task when the user reverts a file or when useStdOut is active.
				task.getOutputs().upToDateWhen(t -> false);
				// also disable the build cache
				task.getOutputs().cacheIf("IDE hook always reruns", t -> false);
			}
		});
		project.afterEvaluate(unused -> spotlessTask.configure(task -> setupTask(formatExtension, task)));

		// create the check and apply control tasks
		TaskProvider<SpotlessApply> applyTask = tasks.register(taskName + APPLY, SpotlessApply.class, task -> {
			task.init(spotlessTask);
			task.setGroup(TASK_GROUP);
			task.setEnabled(ideHook.paths == null);
			task.dependsOn(spotlessTask);
		});
		TaskProvider<SpotlessApplyStaged> applyStagedTask = tasks.register(taskName + APPLY + "Staged", SpotlessApplyStaged.class, task -> {
			task.init(getSpotlessTaskService());
			task.setEnabled(ideHook.paths == null);
			task.mustRunAfter(BasePlugin.CLEAN_TASK_NAME);
		});
		project.afterEvaluate(unused -> applyStagedTask.configure(task -> {
			setupTask(formatExtension, task);
			task.getHasBuf().set(formatExtension.steps.stream().anyMatch(step -> step.getName().equals(BufStep.name())));
		}));
		// if the user runs `spotlessApply --staged` and check, make sure that apply happens first
		spotlessTask.configure(task -> task.mustRunAfter(rootApplyTask.flatMap(SpotlessApplyAll::getStaged)
				.map(staged -> staged ? tasks.withType(SpotlessApplyStaged.class) : List.of())));
		rootApplyTask.configure(task -> {
			if (ideHook.paths != null) {
				task.dependsOn(spotlessTask);
			} else {
				task.dependsOn(task.getStaged().map(staged -> staged ? applyStagedTask : applyTask));
			}
		});

		TaskProvider<SpotlessCheck> checkTask = tasks.register(taskName + CHECK, SpotlessCheck.class, task -> {
			task.setGroup(TASK_GROUP);
			task.init(spotlessTask);
			task.setEnabled(ideHook.paths == null);
			task.dependsOn(spotlessTask);

			// if the user runs both, make sure that apply happens first,
			task.mustRunAfter(applyTask);
		});
		rootCheckTask.configure(task -> task.dependsOn(checkTask));

		// create the diagnose task
		TaskProvider<SpotlessDiagnoseTask> diagnoseTask = tasks.register(taskName + DIAGNOSE, SpotlessDiagnoseTask.class, task -> {
			task.source = spotlessTask;
			task.setGroup(TASK_GROUP);
			task.mustRunAfter(BasePlugin.CLEAN_TASK_NAME);
		});
		rootDiagnoseTask.configure(task -> task.dependsOn(diagnoseTask));
	}

	private static void setupTask(FormatExtension formatExtension, SpotlessTask task) {
		// now that the task is being configured, we execute our actions, but only for the first task of the format
		List<Action<FormatExtension>> lazyActions = List.copyOf(formatExtension.lazyActions);
		formatExtension.lazyActions.clear();
		for (Action<FormatExtension> lazyAction : lazyActions) {
			lazyAction.execute(formatExtension);
		}
		// and now we'll setup the task, without the changes that this makes to the steps
		List<FormatterStep> steps = List.copyOf(formatExtension.steps);
		formatExtension.setupTask(task);
		formatExtension.steps.clear();
		formatExtension.steps.addAll(steps);
	}
}
