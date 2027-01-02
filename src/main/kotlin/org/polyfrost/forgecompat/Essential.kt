package org.polyfrost.forgecompat

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import net.fabricmc.loader.impl.launch.FabricLauncherBase
import org.spongepowered.asm.mixin.Mixins
import java.io.IOException
import java.io.InputStream
import java.math.BigInteger
import java.net.URI
import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.FileTime
import java.security.MessageDigest
import java.util.Properties
import java.util.function.Supplier
import java.util.zip.ZipFile

internal object Essential {
    const val TWEAKER = "gg.essential.loader.stage0.EssentialSetupTweaker"
    private const val MOD_JSON = "essential.mod.json"
    private const val STAGE2_UPDATES = "https://downloads.essential.gg/v1/mods/essential/loader-stage2/updates/stable/forge_1-8-9/"

    /** Returns false when no Essential is installed and it can't be downloaded. */
    fun load(jars: List<Path>, outDir: Path): Boolean {
        val dir = outDir.resolve("essential")
        Files.createDirectories(dir)
        val modJar = try {
            update(jars, dir)
        } catch (e: Exception) {
            ForgeCompat.LOGGER.error("Failed to get Essential from its loader", e)
            jars.find { tried(it, ::isEssential) == true } ?: return false
        }
        val mtime = Files.getLastModifiedTime(modJar)
        ZipFile(modJar.toFile()).use { mod ->
            val desc = mod.getInputStream(mod.getEntry(MOD_JSON)).use(::parseObject)
            for (element in desc.getAsJsonArray("jars")) {
                val file = element.asJsonObject.get("file").asString
                val out = dir.resolve(file.substring(file.lastIndexOf('/') + 1))
                if (!isCached(out, mtime)) {
                    val bytes = mod.getInputStream(mod.getEntry(file)).use { it.readAllBytes() }
                    ForgeCompat.remapJar(ForgeCompat.readJar(bytes), modJar, out, mtime)
                }
                FabricLauncherBase.getLauncher().addToClassPath(out)
            }

            val out = dir.resolve("essential.jar")
            if (isCached(out, mtime)) ForgeCompat.scanMods(mod, modJar) else ForgeCompat.remapJar(ForgeCompat.readJar(mod), modJar, out, mtime)
            FabricLauncherBase.getLauncher().addToClassPath(out)
        }

        ForgeCompat.addMixinConfig("mixins.essential.json")
        ForgeCompat.addMixinConfig("forgecompat.essential.mixins.json")
        Mixins.registerErrorHandlerClass("gg.essential.mixins.MixinErrorHandler")
        try {
            Class.forName("gg.essential.api.tweaker.EssentialTweaker").getField("initialized").setBoolean(null, true)
        } catch (e: ReflectiveOperationException) {
            throw IllegalStateException("Failed to initialize Essential", e)
        }
        return true
    }

    fun loadApi(outDir: Path) {
        val dir = outDir.resolve("essential-api")
        Files.createDirectories(dir)
        for (name in arrayOf("universalcraft", "elementa", "vigilance", "essential-api")) {
            val out = dir.resolve("$name.jar")
            if (!Files.exists(out)) {
                val bytes = Essential::class.java.getResourceAsStream("/forgecompat/essential/$name.jar").use { it.readAllBytes() }
                ForgeCompat.remapJar(ForgeCompat.readJar(bytes), out, out, FileTime.fromMillis(0))
            }
            FabricLauncherBase.getLauncher().addToClassPath(out)
        }
    }

    // other mods that use Essential's loader have their own essential.mod.json
    private fun isEssential(jar: Path): Boolean = ZipFile(jar.toFile()).use { zip ->
        val entry = zip.getEntry(MOD_JSON) ?: return false
        zip.getInputStream(entry).use(::parseObject).get("id")?.asString == "essential"
    }

    private fun isContainer(jar: Path): Boolean = ZipFile(jar.toFile()).use { zip ->
        val entry = zip.getEntry("essential-loader.properties") ?: return false
        val properties = Properties()
        zip.getInputStream(entry).use(properties::load)
        properties.getProperty("modSlug") == "essential" && properties.getProperty("pinnedFile") != null
    }

    private fun isCached(out: Path, mtime: FileTime): Boolean = Files.exists(out) && Files.getLastModifiedTime(out).toMillis() == mtime.toMillis()

    @Suppress("DEPRECATION") // the game may run Gson 2.2.4, which lacks the static JsonParser methods
    private fun parseObject(input: InputStream): JsonObject = JsonParser().parse(input.reader()).asJsonObject

    private fun update(jars: List<Path>, dir: Path): Path {
        val stage2 = dir.resolve("stage2.jar")
        val pinned = jars.find { tried(it, ::isContainer) == true }
        for (jar in jars) {
            val essential = tried(jar) {
                embeddedStage2(it)?.let { bytes ->
                    Files.write(stage2, bytes)
                    runUpdater(stage2, pinned)
                }
            }
            if (essential != null) return essential
        }
        downloadStage2(stage2)
        return runUpdater(stage2, pinned)
    }

    private fun <T> tried(jar: Path, action: (Path) -> T): T? = try {
        action(jar)
    } catch (e: Exception) {
        ForgeCompat.LOGGER.warn("Failed to read Essential from {}", jar.fileName, e)
        null
    }

    private fun runUpdater(stage2: Path, pinned: Path?): Path {
        try {
            val urls = listOfNotNull(stage2, pinned).map { it.toUri().toURL() }
            URLClassLoader(urls.toTypedArray(), Essential::class.java.classLoader).use { loader ->
                val updater = loader.loadClass("gg.essential.loader.stage2.EssentialModUpdater").getConstructor().newInstance() as Supplier<*>

                @Suppress("DEPRECATION") // the game may run Gson 2.2.4, which lacks the static JsonParser methods
                val mods = JsonParser().parse(updater.get() as String).asJsonArray
                for (element in mods) {
                    val mod = element.asJsonObject
                    if (mod.get("id").asString != "essential") continue
                    val jar = Path.of(mod.get("file").asString)
                    if (isEssential(jar)) return jar
                }
            }
        } catch (e: ReflectiveOperationException) {
            throw IOException("Failed to run Essential loader", e)
        } catch (e: LinkageError) {
            throw IOException("Failed to run Essential loader", e)
        }
        throw IOException("Essential loader did not provide Essential")
    }

    private fun embeddedStage2(jar: Path): ByteArray? = ZipFile(jar.toFile()).use { zip ->
        val stage1 = zip.getInputStream(zip.getEntry("gg/essential/loader/stage0/stage1.jar")).use { it.readAllBytes() }
        ForgeCompat.readJar(stage1)["gg/essential/loader/stage1/stage2.jar"]
    }

    private fun downloadStage2(stage2: Path) {
        val download = stage2.resolveSibling("stage2-download.jar")
        val cached = if (Files.exists(download)) Files.readAllBytes(download) else null
        val bytes = try {
            val meta = open(STAGE2_UPDATES).use(::parseObject)
            val checksum = meta.get("checksum").asString
            if (cached != null && md5(cached) == checksum) {
                cached
            } else {
                val fresh = open(meta.get("url").asString).use { it.readAllBytes() }
                if (md5(fresh) != checksum) throw IOException("Essential loader checksum mismatch")
                Files.write(download, fresh)
                fresh
            }
        } catch (e: Exception) {
            cached ?: throw e
        }
        Files.write(stage2, ForgeCompat.readJar(bytes)["gg/essential/loader/stage2/real-stage2.jar"] ?: bytes)
    }

    private fun open(url: String): InputStream {
        val connection = URI.create(url).toURL().openConnection()
        connection.connectTimeout = 30_000
        connection.readTimeout = 30_000
        return connection.getInputStream()
    }

    private fun md5(bytes: ByteArray): String = String.format("%032x", BigInteger(1, MessageDigest.getInstance("MD5").digest(bytes)))
}
