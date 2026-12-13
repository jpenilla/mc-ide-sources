plugins { `kotlin-dsl` }
repositories { gradlePluginPortal(); mavenCentral() }
dependencies { implementation("org.ow2.asm:asm-commons:9.9.1") } // For RemapJar
