plugins {
    id("org.polyfrost.mod")
}

polyfrost {
    tests {
        // EarlyInit, a language adapter, reads mod JSON with Gson, which fabric-loader-junit only exposes after adapters load
        mixinTest = false
    }
    publishing {
        displayName = "{version}+{mc}"
        versionNumber = "v{version}+{mc}"
        modrinth { requires("pylon") }
    }
}

repositories {
    maven("https://repo.essential.gg/repository/maven-public") {
        content { includeGroup("gg.essential") }
    }
}

val essentialApi = sourceSets.create("essentialApi")
val essentialLibs = configurations.create("essentialLibs") { isTransitive = false }

dependencies {
    implementation("java3d:vecmath:1.5.2")
    include("java3d:vecmath:1.5.2")
    for (module in listOf("config", "config-impl", "hud", "ui", "utils", "events", "notifications")) {
        compileOnly("org.polyfrost.oneconfig:$module:${polyfrost.prop("deps.oneconfig")}") { isTransitive = false }
    }
    compileOnly("org.jetbrains.kotlin:kotlin-stdlib:2.4.20")
    "essentialApiCompileOnly"("org.jetbrains.kotlin:kotlin-stdlib:2.4.20")
    "essentialApiCompileOnly"(files(sourceSets.main.get().java.classesDirectory))
    essentialLibs("gg.essential:universalcraft-1.8.9-forge:543")
    essentialLibs("gg.essential:elementa-1.8.9-forge:657")
    essentialLibs("gg.essential:vigilance-1.8.9-forge:299")
}

val essentialApiJar = tasks.register<Jar>("essentialApiJar") {
    archiveFileName = "essential-api.jar"
    destinationDirectory = layout.buildDirectory.dir("essential")
    from(essentialApi.output) { exclude("net/**") }
}

val stubs = layout.settingsDirectory.dir("src/stub").asFile.listFiles().orEmpty().map { dir ->
    tasks.register<Zip>("${dir.name}Stub") {
        archiveFileName = "${dir.name}-stub.jar"
        destinationDirectory = layout.buildDirectory.dir("stub")
        from(dir)
    }
}

loom {
    mods {
        register("forgecompat") { sourceSet(sourceSets.main.get()) }
    }
    runConfigs.named("client") {
        programArguments.addAll("--uuid", "00000000000000000000000000000000")
        jvmArguments.add("-Dfabric.addMods=" + stubs.joinToString(File.pathSeparator) { it.get().archiveFile.get().asFile.path })
    }
}

tasks {
    named("runClient") { dependsOn(stubs) }

    named("validateMixins") {
        // shortcut: polyfrost-gradle a0f2db9 reads fabric.mod.json as a mixin config, since EarlyInit names it; re-enable once fixed
        enabled = false
    }

    processResources {
        from(stubs) { into("META-INF/jars") }
        from(essentialApiJar) { into("forgecompat/essential") }
        from(essentialLibs) {
            into("forgecompat/essential")
            rename { it.substringBefore("-1.8.9") + ".jar" }
        }
    }
}
