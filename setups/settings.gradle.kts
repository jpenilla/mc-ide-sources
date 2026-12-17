pluginManagement { includeBuild("build-logic") }

rootProject.name = "mc-ide-sources"

include(
    "module-pom", "module-on-lookup", "module-ivy", "module-gmm", "module-gmm-no-sources", "module-extra-jar",
    "module-filled", "module-filled-transform", "module-by-task",
    "module-transform", "module-transform-eclipse-hook",
    "module-transform-bundling", "module-transform-bundling-eclipse-hook", "module-transform-bundling-shared",
    "module-transform-bundling-ivy",
    "module-transform-dependencies", "module-remap", "module-remap-workarounds",
    "module-generated", "module-generated-eclipse-hook",
    "module-generated-bundling", "module-generated-bundling-eclipse-hook",
    "variants-self", "variants-self-synced", "variants-self-workarounds", "variants-self-transform",
    "variants-other", "variants-other-transform", "variants-other-transform-shared",
    "variants-other-workarounds",
    "variants-producer", "variants-producer-transform", "variants-producer-workarounds",
    "file-sibling", "file-sibling-transform",
    "file-eclipse-hook", "file-eclipse-hook-transform",
    "file-merged", "file-merged-synced", "file-merged-transform", "file-merged-from-transform",
    "file-merged-idea-task", "file-merged-idea-ext", "file-merged-idea-ext-before",
    "sourceset", "sourceset-synced",
)
