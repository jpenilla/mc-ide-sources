// The same as module-transform, but the transform also reads the library's dependencies.
// The library has a runtime-only dependency, so Gradle runs the transform once for compiling and once for running.
plugins { java; eclipse }

val patched = Attribute.of("lab.patched", Boolean::class.javaObjectType)

dependencies {
    attributesSchema { attribute(patched) }
    artifactTypes.named("jar") { attributes.attribute(patched, false) }
    registerTransform(PatchJarWithDependencies::class) {
        from.attribute(patched, false).attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, "jar")
        to.attribute(patched, true).attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, "jar")
    }
    implementation(installFakeModule(ModuleFile.NONE, runtimeLibrary = true))
}
configurations.named { it.endsWith("Classpath") }.configureEach { attributes.attribute(patched, true) }
