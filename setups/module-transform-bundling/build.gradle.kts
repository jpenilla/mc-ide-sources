// The same as module-transform, but bundling triggers the sources transform, because IntelliJ already asks for that.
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
    transformSources(module, "fake-${fakePackage(name)}-1-sources.jar", PatchJar::class, bundlingTrigger())
    implementation(module)
}
configurations.named { it.endsWith("Classpath") }.configureEach { attributes.attribute(patched, true) }
