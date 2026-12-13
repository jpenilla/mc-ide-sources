import org.jetbrains.gradle.ext.settings
import org.jetbrains.gradle.ext.taskTriggers

// Loads build-logic once, for every setup.
plugins { id("fake-tasks") apply false; id("org.jetbrains.gradle.plugin.idea-ext") version "1.4.1" }

// For file-merged-idea-ext.
idea.project.settings.taskTriggers { afterSync(":file-merged-idea-ext:fakeMergedJar") }
