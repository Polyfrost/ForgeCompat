package org.polyfrost.forgecompat

import cc.polyfrost.oneconfig.config.Config
import cc.polyfrost.oneconfig.config.annotations.Button
import cc.polyfrost.oneconfig.config.annotations.Checkbox
import cc.polyfrost.oneconfig.config.annotations.Color
import cc.polyfrost.oneconfig.config.annotations.Exclude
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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Property
import kotlin.io.path.deleteIfExists
import kotlin.io.path.writeText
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

    @Test
    fun loadingSkipsBadValuesAndListeners() {
        val bridge = registered()
        var calls = 0
        bridge.listener("number") { calls++ }

        file.writeText("""{"checkbox": "broken", "number": 5}""")
        bridge.reload()
        assertFalse(config.checkbox)
        assertEquals(5, config.number)
        assertEquals(0, calls)

        bridge.getTree().getProp("number").setAs(6)
        assertEquals(1, calls)
    }

    @Test
    fun creatingAProfileDoesNotCallListeners() {
        val bridge = registered()
        var calls = 0
        bridge.listener("number") { calls++ }
        bridge.getTree().getProp("number").setAs(5)
        bridge.save()
        assertEquals(1, calls)

        ConfigManager.createProfile("other")
        try {
            assertEquals(1, config.number)
            assertEquals(1, calls)
        } finally {
            ConfigManager.openProfile("")
            ConfigManager.deleteProfile("other")
        }
    }

    @Test
    fun excludedOptionsAreShown() {
        assertEquals("Excluded", tree.getProp("excluded").title)
    }

    @Test
    fun changesOnPagesAreNoticed() {
        val bridge = registered()
        assertFalse(bridge.changed)
        bridge.getTree().getProp("Sub Page", "nested").setAs(true)
        assertTrue(bridge.changed)
    }

    @Test
    fun hideIfHidesWhileTheOtherOptionIsOn() {
        val bridge = registered()
        bridge.hideIf("number", "checkbox")
        assertEquals(Property.Display.SHOWN, bridge.getTree().getProp("number").display)
        bridge.getTree().getProp("checkbox").setAs(true)
        assertEquals(Property.Display.HIDDEN, bridge.getTree().getProp("number").display)
    }

    private val file get() = ConfigManager.active().folder.resolve(config.configFile)

    private fun registered(): LegacyOneConfig.Bridge {
        file.deleteIfExists()
        return LegacyOneConfig.Bridge(config).apply { start() }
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
        @Exclude
        @Switch(name = "Excluded")
        var excluded = false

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
