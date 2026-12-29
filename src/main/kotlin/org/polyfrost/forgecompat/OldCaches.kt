package org.polyfrost.forgecompat

import org.apache.logging.log4j.LogManager
import java.io.IOException
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.attribute.FileTime
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.deleteRecursively
import kotlin.io.path.exists
import kotlin.io.path.getLastModifiedTime
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.setLastModifiedTime

private val LOGGER = LogManager.getLogger("ForgeCompat")
private val VERSION = Regex("""\d+\.\d+\.\d+([-+].+)?""")

internal fun deleteOldCaches(current: Path) {
    val now = Instant.now()
    // another version may be running from the same game folder, and it reopens its jars when resources reload
    // shortcut: a game left running for over a week can lose its cache, use file locks if that ever happens
    val unusedSince = FileTime.from(now.minus(7, ChronoUnit.DAYS))
    try {
        if (current.exists()) current.setLastModifiedTime(FileTime.from(now))
        if (!current.parent.exists()) return
        for (dir in current.parent.listDirectoryEntries()) {
            if (dir == current || !VERSION.matches(dir.name) || !dir.isDirectory(LinkOption.NOFOLLOW_LINKS)) continue
            if (dir.getLastModifiedTime() < unusedSince) delete(dir)
        }
    } catch (e: IOException) {
        LOGGER.warn("Failed to look for old caches", e)
    }
}

@OptIn(ExperimentalPathApi::class) // unchanged since Kotlin 1.8, and the stable File version follows symbolic links
private fun delete(dir: Path) {
    try {
        dir.deleteRecursively()
        LOGGER.info("Deleted the unused cache of version {}", dir.name)
    } catch (e: IOException) {
        LOGGER.warn("Failed to delete the unused cache of version {}", dir.name, e)
    }
}
