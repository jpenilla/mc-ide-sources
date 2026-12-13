// The same as module-transform, but the sources transform is set up so that IntelliJ's own request triggers it.
// Attached sources should also end with a TRANSFORMED comment.
plugins { java; eclipse }

val patched = Attribute.of("lab.patched", Boolean::class.javaObjectType)

dependencies {
    attributesSchema { attribute(patched) }
    artifactTypes.named("jar") { attributes.attribute(patched, false) }
    registerTransform(PatchJar::class) {
        from.attribute(patched, false).attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, "jar")
        to.attribute(patched, true).attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, "jar")
    }
    val module = installFakeModule(ModuleFile.NONE)
    transformSources(module, "fake-${fakePackage(name)}-1-sources.jar", PatchJar::class)
    implementation(module)
}
configurations.named { it.endsWith("Classpath") }.configureEach { attributes.attribute(patched, true) }
