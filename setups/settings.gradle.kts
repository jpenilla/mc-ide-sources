rootProject.name = "mc-ide-sources"

include(
    "module-pom", "module-gmm", "module-gmm-no-sources", "module-transform", "module-transform-bundling", "module-transform-eclipse-hook", "module-transform-bundling-eclipse-hook",
    "module-generated", "module-generated-bundling", "module-generated-eclipse-hook", "module-generated-bundling-eclipse-hook",
    "variants-self", "variants-self-transform", "variants-other", "variants-producer",
    "file-sibling", "file-eclipse-hook", "file-merged", "file-merged-synced", "file-merged-transform",
)
