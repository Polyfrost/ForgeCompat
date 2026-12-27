package cc.polyfrost.oneconfig.config.core

import com.google.gson.Gson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.polyfrost.compose.render.PolyColor

class OneColorTest {
    @ParameterizedTest
    @CsvSource("#11223344,44112233", "112233,112233", "#abc,aabbcc", "5,555555", "7f,7f0000")
    fun parsesHex(hex: String, argb: String) {
        assertEquals(argb, Integer.toHexString(OneColor(hex).rgb))
    }

    @Test
    fun equalColorsAreEqual() {
        assertEquals(OneColor(1, 2, 3, 4), OneColor(1, 2, 3, 4))
        assertNotEquals(OneColor(0, 100, 100, 255, 1000), OneColor(0, 100, 100, 255, 2000))
    }

    @Test
    fun loadsFromOneConfig0Files() {
        val color = Gson().fromJson("""{"hsba": [0, 100, 100, 255], "dataBit": -1}""", OneColor::class.java)
        assertEquals(0xFFFF0000.toInt(), color.rgb)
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
