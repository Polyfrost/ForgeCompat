import net.ltgt.gradle.errorprone.errorprone

plugins {
    id("net.fabricmc.fabric-loom-remap") version "1.17-SNAPSHOT"
    id("ploceus") version "1.17.4"
    id("me.modmuss50.mod-publish-plugin") version "2.2.0"
    id("net.ltgt.errorprone") version "5.1.1"
    id("com.diffplug.spotless") version "8.11.0"
    checkstyle
}

fun prop(name: String) = property(name) as String

version = "${prop("mod_version")}+${prop("minecraft_version")}"
group = prop("maven_group")
base.archivesName = prop("mod_id")

ploceus {
    setIntermediaryGeneration(2)
}

configurations.configureEach {
    exclude(group = "org.lwjgl.lwjgl")
}

repositories {
    maven("https://maven.cloverclient.com/releases") {
        content { includeGroup("pl.tomgirl") }
    }
    maven("https://repo.polyfrost.org/releases") {
        content { includeGroup("org.polyfrost.oneconfig") }
    }
    maven("https://repo.essential.gg/repository/maven-public") {
        content { includeGroup("gg.essential") }
    }
}

val essentialApi = sourceSets.create("essentialApi")
val essentialLibs: Configuration by configurations.creating { isTransitive = false }

dependencies {
    minecraft("com.mojang:minecraft:${prop("minecraft_version")}")
    mappings(ploceus.layeredMappings {
        mappings("net.ornithemc:feather-gen2:${prop("minecraft_version")}+build.${prop("feather_build")}:v2")
    })
    modImplementation("net.fabricmc:fabric-loader:${prop("loader_version")}")
    modImplementation("pl.tomgirl:pylon:${prop("pylon_version")}")
    implementation("java3d:vecmath:1.5.2")
    for (module in listOf("config", "config-impl", "hud", "ui", "utils", "events", "notifications")) {
        compileOnly("org.polyfrost.oneconfig:$module:${prop("oneconfig_version")}") { isTransitive = false }
    }
    compileOnly("org.jetbrains.kotlin:kotlin-stdlib:2.4.20")
    include("java3d:vecmath:1.5.2")
    "essentialApiCompileOnly"("org.jetbrains.kotlin:kotlin-stdlib:2.4.20")
    "essentialApiCompileOnly"(files(sourceSets.main.get().java.classesDirectory))
    essentialLibs("gg.essential:universalcraft-1.8.9-forge:543")
    essentialLibs("gg.essential:elementa-1.8.9-forge:657")
    essentialLibs("gg.essential:vigilance-1.8.9-forge:299")
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.ow2.asm:asm:9.8")
    errorprone("com.google.errorprone:error_prone_core:2.51.0")
}

tasks.test { useJUnitPlatform() }

val essentialApiJar = tasks.register<Jar>("essentialApiJar") {
    archiveFileName = "essential-api.jar"
    destinationDirectory = layout.buildDirectory.dir("essential")
    from(essentialApi.output) { exclude("net/**") }
}

val stubs = file("src/stub").listFiles()!!.map { dir ->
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
    runConfigs.all {
        preferGradleTask = true
        runDirectory = file("run")
    }
    runConfigs.named("client") {
        programArgs("--uuid", "00000000000000000000000000000000")
        vmArg("-Dfabric.addMods=" + stubs.joinToString(File.pathSeparator) { it.get().archiveFile.get().asFile.path })
    }
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

tasks {
    withType<JavaCompile>().configureEach {
        options.apply {
            release = 25
            encoding = "UTF-8"

            errorprone {
                disableAllChecks = true
                error("UnnecessarilyFullyQualified")
            }
        }
        val sourceSetName = sourceSets.find { it.compileJavaTaskName == name }!!.name
        finalizedBy("spotlessJavaCheck", "checkstyle${sourceSetName.capitalize()}")
    }

    named("runClient") { dependsOn(stubs) }

    processResources {
        val props = mapOf("version" to project.version, "loader_version" to prop("loader_version"))
        inputs.properties(props)
        filesMatching("fabric.mod.json") { expand(props) }
        from(stubs) { into("META-INF/jars") }
        from(essentialApiJar) { into("forgecompat/essential") }
        from(essentialLibs) {
            into("forgecompat/essential")
            rename { it.substringBefore("-1.8.9") + ".jar" }
        }
    }
}

spotless {
    java {
        importOrder("", "javax|java", "\\#")
        removeUnusedImports()
    }
}

publishMods {
    val modrinthToken = providers.gradleProperty("publish.modrinth.token")
        .orElse(providers.gradleProperty("modrinth.token"))

    file = tasks.remapJar.flatMap { it.archiveFile }
    displayName = project.version.toString()
    version = "v${project.version}"
    changelog = rootProject.file("CHANGELOG.md").takeIf { it.exists() }?.readText() ?: "No changelog provided."
    type = if ("beta" in project.version.toString()) BETA else STABLE
    modLoaders.add("ornithe")
    dryRun = !modrinthToken.isPresent

    modrinth {
        projectId = "NKspqYSQ"
        accessToken = modrinthToken
        minecraftVersions.add("1.8.9")
        environment = CLIENT_ONLY
        requires("pylon")
    }
}
