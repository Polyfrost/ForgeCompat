package net.minecraftforge.common.config

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.File
import java.nio.charset.Charset

class ConfigurationEncodingTest {
    @ParameterizedTest
    @ValueSource(strings = ["UTF-8", "UTF-16LE", "UTF-16BE", "UTF-32BE"])
    fun `a file with a byte order mark can be read again after saving`(encoding: String, @TempDir directory: File) {
        val file = File(directory, "test.cfg")
        file.writeText("\uFEFFgeneral {\n    S:name=Größe\n}\n", Charset.forName(encoding))

        load(file).save()

        assertEquals("Größe", load(file).getCategory("general")["name"].string)
    }

    // the public constructor needs a running game
    private fun load(source: File) = Configuration().apply {
        file = source
        load()
    }
}
