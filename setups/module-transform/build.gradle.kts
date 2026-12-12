// Module whose jars are changed by an artifact transform.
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
    implementation(installFakeModule(ModuleFile.NONE))
}
configurations.named { it.endsWith("Classpath") }.configureEach { attributes.attribute(patched, true) }
