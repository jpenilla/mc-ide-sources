// The same as module-transform-generated, plus an Eclipse classpath hook (whenMerged) that attaches the sources in Eclipse.
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.Library

plugins { java; eclipse }

val module = installFakeModule(ModuleFile.NONE, sourcesJar = false)
transformSources(module, "fake-${fakePackage(name)}-1.jar", GenerateSources::class)

dependencies { implementation(module) }

eclipse.classpath.file.whenMerged {
    this as Classpath
    for (sources in requestSources()) {
        val id = sources.id.componentIdentifier as ModuleComponentIdentifier
        entries.filterIsInstance<Library>()
            .filter { it.moduleVersion?.group == id.group && it.moduleVersion?.name == id.module }
            .forEach { it.sourcePath = fileReference(sources.file) }
    }
}
