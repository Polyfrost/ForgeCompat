package org.polyfrost.forgecompat

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.nio.file.attribute.FileTime
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.io.path.createDirectories
import kotlin.io.path.createDirectory
import kotlin.io.path.createSymbolicLinkPointingTo
import kotlin.io.path.exists
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.setLastModifiedTime
import kotlin.io.path.writeText

class OldCachesTest(@param:TempDir private val gameDir: Path) {
    @Test
    fun `only unused caches of other versions are deleted`() {
        val root = gameDir.resolve(".forgecompat").createDirectory()
        for (name in listOf("1.1.11", "1.1.12+1.8.9", "1.1.13-beta.1", "1.1.13", "1.1.11-backup")) cache(root, name).age(30)
        cache(root, "1.1.10").age(1)
        root.resolve("1.0.0").writeText("a file")
        root.resolve("1.0.0").age(30)

        deleteOldCaches(root.resolve("1.1.13"))

        assertEquals(setOf("1.1.13", "1.1.10", "1.1.11-backup", "1.0.0"), root.listDirectoryEntries().map { it.name }.toSet())
    }

    @Test
    fun `starting a version keeps its cache from being deleted by another one`() {
        val root = gameDir.resolve(".forgecompat").createDirectory()
        cache(root, "1.1.12").age(30)

        deleteOldCaches(root.resolve("1.1.12"))
        deleteOldCaches(cache(root, "1.1.13"))

        assertTrue(root.resolve("1.1.12/essential/essential.jar").exists())
    }

    @Test
    fun `symbolic links are not followed`() {
        val outside = cache(gameDir, "outside")
        val root = gameDir.resolve(".forgecompat").createDirectory()
        cache(root, "1.1.11").resolve("link").createSymbolicLinkPointingTo(outside)
        root.resolve("1.1.11").age(30)
        root.resolve("1.1.10").createSymbolicLinkPointingTo(outside)
        outside.age(30)

        deleteOldCaches(cache(root, "1.1.13"))

        assertEquals(setOf("1.1.10", "1.1.13"), root.listDirectoryEntries().map { it.name }.toSet())
        assertTrue(outside.resolve("essential/essential.jar").exists())
    }

    @Test
    fun `a cache that can't be deleted doesn't stop the others`() {
        val root = gameDir.resolve(".forgecompat").createDirectory()
        val locked = listOf("1.1.10", "1.1.12").map { cache(root, it).resolve("essential") }
        cache(root, "1.1.11")
        root.listDirectoryEntries().forEach { it.age(30) }
        locked.forEach { it.toFile().setWritable(false) }

        try {
            deleteOldCaches(cache(root, "1.1.13"))
        } finally {
            locked.forEach { it.toFile().setWritable(true) }
        }

        assertEquals(setOf("1.1.10", "1.1.12", "1.1.13"), root.listDirectoryEntries().map { it.name }.toSet())
    }

    @Test
    fun `old caches are deleted on the second start of a version`() {
        val old = cache(gameDir, "1.1.12")
        old.age(30)

        deleteOldCaches(gameDir.resolve("1.1.13"))
        assertTrue(old.exists())

        deleteOldCaches(gameDir.resolve("1.1.13"))
        assertFalse(old.exists())
    }

    @Test
    fun `no cache folder is made without one`() {
        deleteOldCaches(gameDir.resolve(".forgecompat/1.1.13"))

        assertFalse(gameDir.resolve(".forgecompat").exists())
    }

    private fun cache(root: Path, version: String): Path {
        val dir = root.resolve(version)
        dir.resolve("essential").createDirectories().resolve("essential.jar").writeText("jar")
        dir.resolve("mod.jar").writeText("jar")
        return dir
    }

    private fun Path.age(days: Long) {
        setLastModifiedTime(FileTime.from(Instant.now().minus(days, ChronoUnit.DAYS)))
    }
}
