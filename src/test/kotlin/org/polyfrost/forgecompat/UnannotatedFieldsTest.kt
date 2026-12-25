package org.polyfrost.forgecompat

import cc.polyfrost.oneconfig.config.Config
import cc.polyfrost.oneconfig.config.annotations.Exclude
import cc.polyfrost.oneconfig.config.annotations.HUD
import cc.polyfrost.oneconfig.config.data.Mod
import cc.polyfrost.oneconfig.config.data.ModType
import cc.polyfrost.oneconfig.hud.TextHud
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer

class UnannotatedFieldsTest {
    @Test
    fun savesTheFieldsOneConfig0Saved() {
        val tree = tree(TestConfig())
        for (saved in listOf("flag", "count", "last", "ratio", "initial", "name", "mode", "words", "servers", "entries", "shared", "inherited")) {
            assertNotNull(tree.getProp(saved), saved)
        }
        for (skipped in listOf("CONSTANT", "temporary", "excluded", "excludedType", "action", "anything", "nested")) {
            assertNull(tree.get(skipped), skipped)
        }
    }

    @Test
    fun savesTheFieldsOfHuds() {
        val config = HudConfig()
        val tree = tree(config)

        tree.getProp("hud_started").setAs(12)
        assertEquals(12, config.hud.started)
        assertNull(tree.get("hud_temporary"))
    }

    @Test
    fun valuesSurviveARestart() {
        val before = TestConfig()
        before.flag = true
        before.count = 3
        before.last = Long.MAX_VALUE
        before.ratio = 0.1f
        before.initial = '7'
        before.name = "true"
        before.mode = Mode.FAST
        before.words = linkedSetOf("b", "a")
        before.servers = mapOf("mc.example.net" to 1, "class" to 2)
        before.entries = listOf(Entry("x", 5))
        before.inherited = 9
        TestConfig.shared = 4
        val file = NightConfigSerializer.JSON.serialize(tree(before))

        val after = TestConfig()
        load(after, file)

        assertTrue(after.flag)
        assertEquals(3, after.count)
        assertEquals(Long.MAX_VALUE, after.last)
        assertEquals(0.1f, after.ratio)
        assertEquals('7', after.initial)
        assertEquals("true", after.name)
        assertEquals(Mode.FAST, after.mode)
        assertEquals(listOf("b", "a"), after.words.toList())
        assertEquals(before.servers, after.servers)
        assertEquals(before.entries, after.entries)
        assertEquals(9, after.inherited)
        assertEquals(4, TestConfig.shared)
    }

    @Test
    fun readsFilesWrittenByOneConfig0() {
        val config = TestConfig()
        load(
            config,
            """
            {
              "flag": true,
              "count": 3,
              "last": 1700000000000,
              "ratio": 2.5,
              "initial": "c",
              "name": "two words",
              "mode": "FAST",
              "words": ["b", "a"],
              "servers": {"mc.example.net": 1},
              "entries": [{"id": "x", "amount": 5}],
              "shared": 4,
              "inherited": 9,
              "enabled": false,
              "canToggle": true
            }
            """.trimIndent(),
        )

        assertTrue(config.flag)
        assertEquals(3, config.count)
        assertEquals(1700000000000L, config.last)
        assertEquals(2.5f, config.ratio)
        assertEquals('c', config.initial)
        assertEquals("two words", config.name)
        assertEquals(Mode.FAST, config.mode)
        assertEquals(listOf("b", "a"), config.words.toList())
        assertEquals(mapOf("mc.example.net" to 1), config.servers)
        assertEquals(listOf(Entry("x", 5)), config.entries)
        assertEquals(4, TestConfig.shared)
        assertEquals(9, config.inherited)
    }

    @Test
    fun valuesThatCannotBeStoredDoNotAffectTheRest() {
        val before = TestConfig()
        before.flag = true
        before.ratio = Float.NaN
        before.thread = Thread()
        val file = NightConfigSerializer.JSON.serialize(tree(before))

        val after = TestConfig()
        load(after, file)

        assertTrue(after.flag)
        assertEquals(1f, after.ratio)
        assertNotNull(after.order)
    }

    @Test
    fun fieldsAreNeverCleared() {
        val config = TestConfig()
        load(config, """{"mode": "REMOVED"}""")
        assertEquals(Mode.SLOW, config.mode)

        tree(config).getProp("order").setAsReferential(null)
        assertNotNull(config.order)
    }

    private fun tree(config: Config) = LegacyOneConfig.Bridge(config).makeTree()

    private fun load(config: Config, file: String) {
        Tree.beginFailureCollection()
        tree(config).overwrite(NightConfigSerializer.JSON.deserialize(file), true)
        assertEquals(emptyList<String>(), Tree.endFailureCollection())
    }

    private enum class Mode { SLOW, FAST }

    private data class Entry(val id: String, val amount: Int)

    @Exclude
    private class ExcludedType

    private open class BaseConfig : Config(Mod("Test", ModType.UTIL_QOL), "test.json") {
        var inherited = 0
    }

    private class TestConfig : BaseConfig() {
        @JvmField
        var flag = false
        var count = 0
        var last = 0L
        var ratio = 1f
        var initial = 'a'
        var name = ""
        var mode = Mode.SLOW
        var words = LinkedHashSet<String>()
        var servers: Map<String, Int> = HashMap()
        var entries: List<Entry> = ArrayList()
        var order: Comparator<String>? = Comparator { a, b -> a.compareTo(b) }
        var thread: Thread? = null

        @Transient
        var temporary = 0

        @Exclude
        var excluded = 0
        var excludedType = ExcludedType()
        var action = Runnable { }
        var anything: Any = ""
        var nested: Config? = null

        init {
            shared = 0
        }

        companion object {
            const val CONSTANT = 1

            @JvmField
            var shared = 0
        }
    }

    private class HudConfig : BaseConfig() {
        @HUD(name = "HUD")
        val hud = TestHud()
    }

    private class TestHud : TextHud(true) {
        var started = 0L

        @Transient
        var temporary = 0

        override fun getLines(lines: MutableList<String>, example: Boolean) = Unit
    }
}
