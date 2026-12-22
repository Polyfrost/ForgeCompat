package org.polyfrost.forgecompat

import cc.polyfrost.oneconfig.config.Config
import cc.polyfrost.oneconfig.config.annotations.Button
import cc.polyfrost.oneconfig.config.annotations.Checkbox
import cc.polyfrost.oneconfig.config.annotations.Color
import cc.polyfrost.oneconfig.config.annotations.Info
import cc.polyfrost.oneconfig.config.annotations.Page
import cc.polyfrost.oneconfig.config.annotations.Switch
import cc.polyfrost.oneconfig.config.annotations.Text
import cc.polyfrost.oneconfig.config.core.OneColor
import cc.polyfrost.oneconfig.config.data.InfoType
import cc.polyfrost.oneconfig.config.data.Mod
import cc.polyfrost.oneconfig.config.data.ModType
import cc.polyfrost.oneconfig.config.data.PageLocation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.compose.render.PolyColor
import cc.polyfrost.oneconfig.config.annotations.Number as NumberOption

class LegacyOneConfigTest {
    private val config = TestConfig(true)
    private val tree = LegacyOneConfig.Bridge(config).makeTree()

    @Test
    fun optionsReadAndWriteTheAnnotatedFields() {
        assertEquals("before", tree.getProp("text").get())
        tree.getProp("text").setAs("after")
        assertEquals("after", TestConfig.text)

        tree.getProp("number").setAs(7f)
        assertEquals(7, config.number)

        tree.getProp("checkbox").setAs(true)
        assertTrue(config.checkbox)

        assertEquals(PolyColor(0x80102030.toInt()), tree.getProp("color").get())
        tree.getProp("color").setAs(PolyColor(0x40FF0000, true, 5f))
        assertEquals(2, config.color.dataBit)
        assertEquals(0x40, config.color.alpha)
    }

    @Test
    fun infoIsShownButNotStored() {
        val info = tree.getProp("info")
        assertEquals("Careful", info.title)
        assertEquals("WARNING", info.getMetadata("type"))
        assertNull(info.get())
    }

    @Test
    fun pageOptionsAreAddressedByPageName() {
        tree.getProp("Sub Page", "nested").setAs(true)
        assertTrue(config.page.nested)
    }

    @Test
    fun buttonMethodsRun() {
        tree.getProp("press").getMetadata<Runnable>("runnable")!!.run()
        assertTrue(config.pressed)
    }

    @Test
    fun modToggleIsOnlyOfferedWhenAllowed() {
        assertNotNull(tree.getProp("enabled"))
        assertNull(LegacyOneConfig.Bridge(TestConfig(false)).makeTree().getProp("enabled"))
    }

    private class TestConfig(canToggle: Boolean) : Config(Mod("Test", ModType.UTIL_QOL), "test.json", true, canToggle) {
        @JvmField
        @NumberOption(name = "Number", min = 0f, max = 10f)
        var number = 1

        @JvmField
        @Checkbox(name = "Checkbox")
        var checkbox = false

        @JvmField
        @Color(name = "Color")
        var color = OneColor(0x10, 0x20, 0x30, 0x80)

        @JvmField
        @Info(text = "Careful", type = InfoType.WARNING)
        var info = false

        @JvmField
        @Page(name = "Sub Page", location = PageLocation.BOTTOM)
        var page = TestPage()

        var pressed = false

        init {
            text = "before"
        }

        @Button(name = "Press", text = "Press")
        private fun press() {
            pressed = true
        }

        companion object {
            @JvmField
            @Text(name = "Text")
            var text: String? = null
        }
    }

    private class TestPage {
        @JvmField
        @Switch(name = "Nested")
        var nested = false
    }
}
