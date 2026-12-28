plugins {
    id("java")
    id("idea")
    id("net.fabricmc.fabric-loom") version ("1.19.7")
}

evaluationDependsOn(":common")

val MINECRAFT_VERSION: String by rootProject.extra
val PARCHMENT_VERSION: String? by rootProject.extra
val FABRIC_LOADER_VERSION: String by rootProject.extra
val MOD_VERSION: String by rootProject.extra

repositories {
    mavenLocal()
    maven("https://maven.caffeinemc.net/releases")
    exclusiveContent {
        forRepository {
            maven {
                name = "Modrinth"
                url = uri("https://api.modrinth.com/maven")
            }
        }
        filter {
            includeGroup("maven.modrinth")
        }
    }
    maven {
        name = "caffeinemcRepositoryReleases"
        url = uri("https://maven.caffeinemc.net/releases")
    }
}

base {
    archivesName.set("voxelyn-shaders")
}

dependencies {
    minecraft("com.mojang:minecraft:${MINECRAFT_VERSION}")

    implementation("net.fabricmc:fabric-loader:$FABRIC_LOADER_VERSION")

    fun implementAndInclude(name: String) {
        implementation(name)
        include(name)
    }

    // The Voxelyn API, from a checkout of the loader next door (./gradlew :api:jar there first).
    compileOnly(files("${providers.gradleProperty("voxelynDir").getOrElse("$rootDir/../inecraft-modapi")}/api/build/libs/api-0.1.0.jar"))

    implementAndInclude("org.antlr:antlr4-runtime:4.13.1")
    implementAndInclude("io.github.douira:glsl-transformer:3.0.0-pre3")
    implementAndInclude("org.anarres:jcpp:1.4.14")

    implementation(project(":common"))
    implementation(project(path = ":common", configuration = "vendoredJar"))
    implementation(project(path = ":common", configuration = "apiJar"))
    compileOnly(project(path = ":common", configuration = "headersJar"))

    compileOnly(files(rootDir.resolve("DHApi.jar")))
}
loom {
    if (project(":common").file("src/main/resources/iris.accesswidener").exists()) {
        accessWidenerPath.set(project(":common").file("src/main/resources/iris.accesswidener"))
    }

    @Suppress("UnstableApiUsage")
    mixin {
        defaultRefmapName.set("iris-fabric.refmap.json")
        useLegacyMixinAp = false
    }

    runs {
        named("client") {
            client()
            configName = "Fabric Client"
            ideConfigGenerated(true)
            runDir("run")
            vmArgs("-XX:+UseZGC",
                "-XX:+UseStringDeduplication",
                    "-XX:+UseCompactObjectHeaders")
            // vmArgs("-Dmixin.debug.export=true")
            // vmArg("-XX:+AllowEnhancedClassRedefinition")
        }

        create("clientRD") {
            runDir("run")
            vmArgs("-XX:+UseZGC",
                "-XX:+UseStringDeduplication",
                "-XX:+UseCompactObjectHeaders")
            client()
            environmentVariable("LD_PRELOAD", "/usr/lib/librenderdoc.so")
            environmentVariable("SDL_VIDEODRIVER", "x11")
        }
    }
}

tasks {
    processResources {
        from(project.project(":common").sourceSets.main.get().resources)
        inputs.property("version", project.version)

        filesMatching(listOf("fabric.mod.json", "voxelyn.mod.json")) {
            expand(mapOf("version" to project.version))
        }
    }

    jar {
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE

        from(zipTree(project.project(":common").tasks.jar.get().archiveFile))

        from(rootDir) { include("LICENSE", "LICENSE-DEPENDENCIES", "NOTICE.md") }

        manifest.attributes["Main-Class"] = "net.irisshaders.iris.LaunchWarn"
    }

    jar.get().destinationDirectory = rootDir.resolve("build").resolve("libs")
}
