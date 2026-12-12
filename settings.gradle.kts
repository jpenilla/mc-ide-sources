rootProject.name = "mc-ide-sources"

listOf(
    "module-pom", "module-gmm", "module-gmm-no-sources", "module-transform",
    "variants-self", "variants-other", "variants-producer",
    "file-sibling", "file-whenmerged", "file-merged", "file-merged-synced",
).forEach {
    include(it)
    project(":$it").projectDir = file("setups/$it")
}
