package cc.polyfrost.oneconfig.hud

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PositionTest {
    @Test
    fun anchorIsKeptWhenSavedAndLoaded() {
        val saved = Position(null, 420f, 580f, 60f, 20f)
        saved.setPosition(420f, 580f, 900f, 600f)
        assertEquals(Position.AnchorPosition.BOTTOM_CENTER, saved.anchor)

        val loaded = Position(null, 0f, 0f, 60f, 20f)
        loaded.`forgecompat$load`(saved.`forgecompat$save`())
        assertEquals(Position.AnchorPosition.BOTTOM_CENTER, loaded.anchor)
        assertArrayEquals(saved.`forgecompat$save`(), loaded.`forgecompat$save`())
    }
}
