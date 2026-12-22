package cc.polyfrost.oneconfig.config.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.polyfrost.compose.render.PolyColor

class OneColorTest {
    @ParameterizedTest
    @CsvSource("#11223344,44112233", "112233,ff112233", "#abc,ffaabbcc", "5,ff555555", "7f,ff7f0000")
    fun parsesHex(hex: String, argb: String) {
        assertEquals(argb, Integer.toHexString(OneColor(hex).rgb))
    }

    @Test
    fun survivesConversionToToday() {
        val fixed = PolyColor(0x7F123456)
        assertEquals(fixed, OneColor.`forgecompat$of`(fixed).`forgecompat$toPolyColor`())
        for (seconds in 1..30) {
            val chroma = OneColor(0, 100, 100, 200, seconds * 1000).`forgecompat$toPolyColor`()
            assertEquals(chroma, OneColor.`forgecompat$of`(chroma).`forgecompat$toPolyColor`())
        }
    }
}
