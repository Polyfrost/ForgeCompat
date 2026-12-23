plugins {
    id("org.polyfrost.mod")
    kotlin("jvm")
}

polyfrost {
    lint {
        // reimplementations of APIs that Forge mods were compiled against, which have to match the original class files
        // exactly (public fields, statics, nested classes, erased signatures)
        javaPackages(
            "cc.polyfrost.oneconfig",
            "com.mojang.realmsclient.gui",
            "gg.essential.api",
            "net.minecraft.client.gui",
            "net.minecraft.launchwrapper",
            "net.minecraftforge",
            "org.apache.logging.log4j.spi",
            "org.objectweb.asm.commons",
        )
    }
    tests {
        // EarlyInit, a language adapter, reads mod JSON with Gson, which fabric-loader-junit only exposes after adapters load
        mixinTest = false
    }
    publishing {
        displayName = "{version}+{mc}"
        modrinth { requires("pylon") }
    }
}

repositories {
    exclusiveContent {
        forRepository { maven("https://repo.essential.gg/repository/maven-public") { name = "Essential" } }
        filter { includeGroup("gg.essential") }
    }
    exclusiveContent {
        forRepository { maven("https://libraries.minecraft.net/") { name = "MojangLibraries" } }
        filter { includeGroup("java3d") }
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
    "essentialApiCompileOnly"(sourceSets.main.get().output.classesDirs)
    essentialLibs("gg.essential:universalcraft-1.8.9-forge:543")
    essentialLibs("gg.essential:elementa-1.8.9-forge:657")
    essentialLibs("gg.essential:vigilance-1.8.9-forge:299")
    testRuntimeOnly("org.polyfrost:polycompose-core:${polyfrost.prop("deps.polycompose")}") { isTransitive = false }
    testRuntimeOnly("net.kyori:adventure-api:4.25.0")
    for (format in listOf("json", "toml", "yaml")) testRuntimeOnly("com.electronwill.night-config:$format:3.9.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

configurations.testImplementation { extendsFrom(configurations.compileOnly.get()) }

// it starts Fabric Loader before every test, which can't load EarlyInit (see tests above), and the tests don't need the game
configurations.testRuntimeClasspath { exclude(group = "net.fabricmc", module = "fabric-loader-junit") }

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

    test {
        // Minecraft's logging config writes to the working directory
        workingDir = temporaryDir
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
