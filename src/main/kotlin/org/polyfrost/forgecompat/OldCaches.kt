package org.polyfrost.forgecompat

import org.apache.logging.log4j.LogManager
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.attribute.FileTime
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteExisting
import kotlin.io.path.exists
import kotlin.io.path.getLastModifiedTime
import kotlin.io.path.isDirectory
import kotlin.io.path.name
import kotlin.io.path.setLastModifiedTime
import kotlin.io.path.visitFileTree

private val LOGGER = LogManager.getLogger("ForgeCompat")
private val VERSION = Regex("""\d+\.\d+\.\d+(-(alpha|beta|rc)[.\d]*)?(\+[.\d]+)?""")

internal fun deleteOldCaches(current: Path) {
    if (!current.parent.exists()) return
    val now = Instant.now()
    // another version may be running from the same game folder, and it reopens its jars when resources reload
    // shortcut: a game left running for over a week can lose its cache, use file locks if that ever happens
    val unusedSince = FileTime.from(now.minus(7, ChronoUnit.DAYS))
    try {
        // the first start of a version often follows an update, when a game with the previous one may still be running
        if (!current.exists()) {
            current.createDirectories()
            return
        }
        current.setLastModifiedTime(FileTime.from(now))
        for (file in current.parent.toFile().listFiles().orEmpty()) {
            val dir = file.toPath()
            if (dir == current || !VERSION.matches(dir.name) || !dir.isDirectory(LinkOption.NOFOLLOW_LINKS)) continue
            if (dir.getLastModifiedTime() < unusedSince) delete(dir)
        }
    } catch (e: IOException) {
        LOGGER.warn("Failed to look for old caches", e)
    }
}

private fun delete(dir: Path) {
    LOGGER.info("Deleting the unused cache of version {}", dir.name)
    try {
        dir.visitFileTree {
            // Windows junctions count as directories, so they would be followed
            onPreVisitDirectory { _, attributes -> if (attributes.isOther) FileVisitResult.SKIP_SUBTREE else FileVisitResult.CONTINUE }
            onVisitFile { file, _ ->
                file.deleteExisting()
                FileVisitResult.CONTINUE
            }
            onPostVisitDirectory { directory, _ ->
                directory.deleteExisting()
                FileVisitResult.CONTINUE
            }
        }
    } catch (e: IOException) {
        LOGGER.warn("Failed to delete the unused cache of version {}", dir.name, e)
    }
}
