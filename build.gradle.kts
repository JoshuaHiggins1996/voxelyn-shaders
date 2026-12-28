
plugins {
    id("java")
    id("net.fabricmc.fabric-loom") version("1.19.7") apply(false)
}

val MINECRAFT_VERSION by extra { "26.4" }
val FABRIC_LOADER_VERSION by extra { "0.20.1" }
val FABRIC_API_VERSION by extra { "0.169.2+26.4" }


// This value can be set to null to disable Parchment.
// TODO: Re-add Parchment
val PARCHMENT_VERSION by extra { null }

// https://semver.org/
// Our own version. The Iris version shader packs see is Iris.UPSTREAM_VERSION.
val MOD_VERSION by extra { "0.1.1" }

allprojects {
    apply(plugin = "java")
    apply(plugin = "maven-publish")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.jar {
    enabled = false
}

subprojects {
    apply(plugin = "maven-publish")

    java.toolchain.languageVersion = JavaLanguageVersion.of(25)


    version = MOD_VERSION
    group = "net.irisshaders"

    tasks.withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.release.set(25)
    }

    // Disables Gradle's custom module metadata from being published to maven. The
    // metadata includes mapped dependencies which are not reasonably consumable by
    // other mod developers.
    tasks.withType<GenerateModuleMetadata>().configureEach {
        enabled = false
    }
}
