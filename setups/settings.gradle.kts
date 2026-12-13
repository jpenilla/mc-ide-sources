pluginManagement { includeBuild("build-logic") }

rootProject.name = "mc-ide-sources"

include(
    "module-pom", "module-on-lookup", "module-ivy", "module-gmm", "module-gmm-no-sources",
    "module-transform", "module-transform-eclipse-hook",
    "module-transform-bundling", "module-transform-bundling-eclipse-hook", "module-transform-bundling-shared",
    "module-transform-dependencies",
    "module-generated", "module-generated-eclipse-hook",
    "module-generated-bundling", "module-generated-bundling-eclipse-hook",
    "variants-self", "variants-self-workarounds", "variants-self-transform",
    "variants-other", "variants-other-transform", "variants-other-transform-shared",
    "variants-producer", "variants-producer-transform",
    "file-sibling", "file-sibling-transform",
    "file-eclipse-hook", "file-eclipse-hook-transform",
    "file-merged", "file-merged-synced", "file-merged-transform",
)
