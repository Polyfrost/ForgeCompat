package org.polyfrost.forgecompat

import cc.polyfrost.oneconfig.config.annotations.Button
import cc.polyfrost.oneconfig.config.annotations.Dropdown
import cc.polyfrost.oneconfig.config.annotations.DualOption
import cc.polyfrost.oneconfig.config.annotations.Exclude
import cc.polyfrost.oneconfig.config.annotations.HUD
import cc.polyfrost.oneconfig.config.annotations.Slider
import cc.polyfrost.oneconfig.config.annotations.Switch
import cc.polyfrost.oneconfig.config.core.OneKeyBind
import cc.polyfrost.oneconfig.config.data.ModType
import cc.polyfrost.oneconfig.gui.elements.config.ConfigSwitch
import cc.polyfrost.oneconfig.hud.TextHud
import com.google.gson.ExclusionStrategy
import com.google.gson.FieldAttributes
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import net.minecraft.client.Minecraft
import net.minecraftforge.client.event.RenderGameOverlayEvent
import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent
import net.minecraftforge.fml.common.gameevent.TickEvent
import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.Node
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.hud.v1.OneConfigHudWrapper
import org.polyfrost.oneconfig.api.hud.v1.events.HudEditorToggleEvent
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.function.BooleanSupplier
import java.util.function.Consumer
import java.util.function.Supplier
import cc.polyfrost.oneconfig.config.Config as LegacyConfig

object LegacyOneConfig {
    private var listening = false
    private var deferred: MutableList<Runnable>? = null

    // what OneConfig 0 left out of config files, plus constants, which can't be loaded
    private val NOT_SAVED = object : ExclusionStrategy {
        override fun shouldSkipField(f: FieldAttributes): Boolean = f.hasModifier(Modifier.TRANSIENT) ||
            (f.hasModifier(Modifier.STATIC) && f.hasModifier(Modifier.FINAL)) ||
            f.getAnnotation(Exclude::class.java) != null ||
            f.declaredClass.isAssignableFrom(Runnable::class.java) ||
            LegacyConfig::class.java.isAssignableFrom(f.declaredClass)

        override fun shouldSkipClass(type: Class<*>): Boolean = type.isAnnotationPresent(Exclude::class.java)
    }

    // no modifiers, as Gson leaves out static fields by default
    private val GSON: Gson = GsonBuilder().excludeFieldsWithModifiers().setExclusionStrategies(NOT_SAVED).create()

    @JvmStatic
    fun registerKeyBind(keyBind: OneKeyBind) {
        listen()
        Listener.KEYBINDS[keyBind] = false
    }

    private fun listen() {
        if (!listening) {
            listening = true
            MinecraftForge.EVENT_BUS.register(Listener)
            EventManager.register(HudEditorToggleEvent::class.java, Consumer { event -> Listener.editing = event.open })
        }
    }

    @JvmStatic
    fun whenReady(registration: Runnable) {
        val queue = deferred
        if (queue != null) queue.add(registration) else registration.run()
    }

    @JvmStatic
    fun deferRegistration() {
        deferred = ArrayList()
    }

    @JvmStatic
    fun flushRegistration() {
        val queued = deferred ?: return
        deferred = null
        for (registration in queued) {
            try {
                registration.run()
            } catch (t: Throwable) {
                LogManager.getLogger("ForgeCompat").error("Failed to register legacy OneConfig config", t)
            }
        }
    }

    @JvmStatic
    fun register(legacy: LegacyConfig): Bridge {
        listen()
        val bridge = Bridge(legacy)
        bridge.start()
        return bridge
    }

    object Listener {
        val HUDS: MutableList<TextHud> = CopyOnWriteArrayList()
        val KEYBINDS: MutableMap<OneKeyBind, Boolean> = ConcurrentHashMap()

        @Volatile
        var editing = false

        @SubscribeEvent
        fun onTick(event: TickEvent.ClientTickEvent) {
            if (event.phase != TickEvent.Phase.END) return
            for (hud in HUDS) hud.`forgecompat$tick`(editing)
            val inGame = Minecraft.getInstance().screen == null
            for (entry in KEYBINDS.entries) {
                val active = inGame && entry.key.isActive
                if (active && !entry.value) entry.key.run()
                entry.setValue(active)
            }
        }

        @SubscribeEvent
        fun onRender(event: RenderGameOverlayEvent.Post) {
            if (event.type != RenderGameOverlayEvent.ElementType.ALL) return
            for (hud in HUDS) hud.`forgecompat$render`(editing)
        }
    }

    class Bridge internal constructor(private val legacy: LegacyConfig) : Config(legacy.configFile, legacy.mod.name, category(legacy.mod.modType)) {
        private val huds = ArrayList<HudWrapper>()

        internal fun start() = initialize(false)

        fun dependency(option: String, dependentOption: String) = addDependency(option, dependentOption)

        fun dependency(option: String, name: String, condition: Supplier<Boolean?>) =
            addDependency(option, name, Supplier { if (condition.get() == true) Property.Display.SHOWN else Property.Display.DISABLED })

        fun hideIf(option: String, condition: Supplier<Boolean?>) = hideIf(option, BooleanSupplier { condition.get() == true })

        public override fun hideIf(option: String, dependentOption: String) = super.hideIf(option, dependentOption)

        fun listener(option: String, runnable: Runnable) = addCallback(option, runnable)

        @Suppress("DEPRECATION") // the replacement is experimental and missing from older OneConfig releases
        @OptIn(ExperimentalOneConfigUiApi::class) // only for modConfig, which every OneConfig release with these pages has
        fun open() = OneConfigUI.open(OneConfigPages.modConfig(id))

        public override fun makeTree(): Tree {
            huds.clear()
            val tree = Tree.tree(id)
            val enabled = property("enabled", "Enabled", "", LegacyConfig::class.java.getDeclaredField("enabled"), legacy)
            enabled.addMetadata("hidden", true)
            enabled.addMetadata("masterToggle", true)
            tree.put(enabled)
            collect(tree, legacy, LegacyConfig::class.java, null, null, "")
            for (sub in legacy.mod.defaultPage.subcategories) {
                for (s in sub.options) {
                    if (s !is ConfigSwitch) continue
                    val id = (s.category + "_" + s.subcategory + "_" + s.field.name).replace(' ', '_')
                    option(tree, property(id, s.name, s.description, s.field, s.parent), Visualizer.SwitchVisualizer::class.java, s.category, s.subcategory)
                }
            }
            return tree
        }

        override fun onInitialized(tree: Tree) {
            for (hud in huds) {
                hud.register()
                Listener.HUDS.add(hud.hud)
            }
        }

        private fun collect(tree: Tree, owner: Any, stop: Class<*>, category: String?, subcategory: String?, prefix: String) {
            var cls: Class<*> = owner.javaClass
            while (cls != stop && cls != Any::class.java) {
                for (f in cls.declaredFields) {
                    if (f.isSynthetic || f.isAnnotationPresent(Exclude::class.java)) continue
                    collect(tree, f, if (Modifier.isStatic(f.modifiers)) null else owner, category, subcategory, prefix + f.name)
                }
                cls = cls.superclass
            }
        }

        private fun collect(tree: Tree, f: Field, target: Any?, category: String?, subcategory: String?, id: String) {
            f.getAnnotation(Switch::class.java)?.let { a ->
                option(tree, property(id, a.name, a.description, f, target), Visualizer.SwitchVisualizer::class.java, category ?: a.category, subcategory ?: a.subcategory)
                return
            }
            f.getAnnotation(Dropdown::class.java)?.let { a ->
                val p = property(id, a.name, a.description, f, target)
                p.addMetadata("options", a.options)
                option(tree, p, Visualizer.DropdownVisualizer::class.java, category ?: a.category, subcategory ?: a.subcategory)
                return
            }
            f.getAnnotation(DualOption::class.java)?.let { a ->
                f.isAccessible = true
                val p = Properties.functional(
                    { if (get(f, target) as Boolean) 1 else 0 },
                    { value: Int? -> set(f, target, value == 1) },
                    id,
                    a.name,
                    description(a.description),
                    Int::class.javaObjectType,
                )
                p.addMetadata("options", arrayOf(a.left, a.right))
                option(tree, p, Visualizer.RadioVisualizer::class.java, category ?: a.category, subcategory ?: a.subcategory)
                return
            }
            f.getAnnotation(Slider::class.java)?.let { a ->
                val p = property(id, a.name, a.description, f, target)
                p.addMetadata("min", a.min)
                p.addMetadata("max", a.max)
                p.addMetadata("step", a.step.toFloat())
                option(tree, p, Visualizer.SliderVisualizer::class.java, category ?: a.category, subcategory ?: a.subcategory)
                return
            }
            f.getAnnotation(Button::class.java)?.let { a ->
                val p = Properties.dummy(id, a.name, description(a.description))
                p.addMetadata("text", a.text)
                p.addMetadata("runnable", Runnable { (get(f, target) as Runnable).run() })
                option(tree, p, Visualizer.ButtonVisualizer::class.java, category ?: a.category, subcategory ?: a.subcategory)
                return
            }
            f.getAnnotation(HUD::class.java)?.let { a ->
                val hud = get(f, target)
                if (hud is TextHud) {
                    addHud(tree, hud, id, a)
                    return
                }
            }
            if (isSaved(f) && tree.get(id) == null) {
                val p = SavedField(id, f, target)
                p.addMetadata("hidden", true)
                // mods can keep anything in these, so leave them out of share codes
                p.addMetadata("secure", true)
                tree.put(p)
            }
        }

        private fun addHud(tree: Tree, hud: TextHud, id: String, a: HUD) {
            val cls = TextHud::class.java
            option(tree, property(id + "_enabled", a.name, "", cls.getDeclaredField("enabled"), hud), Visualizer.SwitchVisualizer::class.java, a.category, a.name)
            for (name in arrayOf("x", "y", "scale")) {
                val p = property(id + "_" + name, null, "", cls.getDeclaredField(name), hud)
                p.addMetadata("hidden", true)
                tree.put(p)
            }
            collect(tree, hud, cls, a.category, a.name, id + "_")
            huds.add(HudWrapper(this, hud, id, a.name))
        }
    }

    // A field that isn't an option. OneConfig can't read every type back, so other than simple values
    // this stores a string of the JSON that OneConfig 0 would have written.
    private class SavedField(id: String, private val field: Field, private val owner: Any?) : Property<Any?>(id, null, null, Any::class.java) {
        override fun get(): Any? {
            val value = LegacyOneConfig.get(field, owner)
            if (value is String) return value
            return try {
                // also refuses NaN and infinity, which would make the whole file unreadable
                val json = GSON.toJson(value, field.genericType)
                when {
                    // Gson only sees the declared type, so this is all it gets from most interfaces
                    json == "null" || (json == "{}" && value !is Map<*, *>) -> null

                    field.type.isPrimitive && field.type != Char::class.javaPrimitiveType -> value

                    else -> json
                }
            } catch (e: RuntimeException) {
                notSaved(e)
            } catch (e: StackOverflowError) {
                notSaved(e)
            }
        }

        private fun notSaved(cause: Throwable): Any? {
            LogManager.getLogger("ForgeCompat").debug("Not saving {}", field, cause)
            return null
        }

        override fun set0(value: Any?) {
            // resetting the options would otherwise clear fields that can't be stored
            if (value == null) return
            try {
                val json = if (value is String && field.type != String::class.java) value else GSON.toJson(value)
                // Gson reads enum constants that no longer exist as null
                val loaded = GSON.fromJson<Any?>(json, field.genericType) ?: return
                LegacyOneConfig.set(field, owner, loaded)
            } catch (e: RuntimeException) {
                LogManager.getLogger("ForgeCompat").warn("Failed to load {}", field, e)
            }
        }

        override fun overwrite(with: Node, preserveMissingOptions: Boolean, skipOverwritten: Boolean, root: Tree?) {
            // OneConfig 0 stored objects and maps directly
            val stored = if (with is Tree) Properties.simple(id, null, null, with.unpack()) else with
            super.overwrite(stored, preserveMissingOptions, skipOverwritten, root)
        }
    }

    private class HudWrapper(private val config: Bridge, val hud: TextHud, fieldId: String, override var name: String) : OneConfigHudWrapper {
        override var id = config.id + "/" + fieldId

        override val modId: String get() = config.id

        override var x: Float
            get() = hud.x
            set(value) {
                hud.x = value
            }

        override var y: Float
            get() = hud.y
            set(value) {
                hud.y = value
            }

        override var scale: Float
            get() = hud.scale
            set(value) {
                hud.scale = value
            }

        override var scaledWidth: Float
            get() {
                val width = hud.`forgecompat$width`()
                return if (width > 0f) width else EMPTY_WIDTH * hud.scale
            }
            set(_) {}

        override var scaledHeight: Float
            get() {
                val height = hud.`forgecompat$height`()
                return if (height > 0f) height else EMPTY_HEIGHT * hud.scale
            }
            set(_) {}

        override var hidden: Boolean
            get() = !hud.enabled
            set(value) {
                hud.enabled = !value
            }

        override fun save() = config.save()
    }

    private const val EMPTY_WIDTH = 40f
    private const val EMPTY_HEIGHT = 10f

    private fun category(type: ModType): Config.Category = when (type) {
        ModType.PVP -> Config.Category.COMBAT
        ModType.HUD -> Config.Category.HUD
        ModType.UTIL_QOL -> Config.Category.QOL
        ModType.HYPIXEL, ModType.SKYBLOCK -> Config.Category.HYPIXEL
        ModType.THIRD_PARTY -> Config.Category.OTHER
    }

    private fun isSaved(f: Field) = !NOT_SAVED.shouldSkipField(FieldAttributes(f)) &&
        !NOT_SAVED.shouldSkipClass(f.type) &&
        // addHud stores what the HUD classes themselves declare
        !f.declaringClass.name.startsWith("cc.polyfrost.oneconfig.")

    private fun option(tree: Tree, p: Property<*>, visualizer: Class<out Visualizer>, category: String, subcategory: String) {
        p.addMetadata("visualizer", visualizer)
        p.addMetadata("category", category)
        p.addMetadata("subcategory", subcategory.ifEmpty { "General" })
        tree.put(p)
    }

    private fun description(description: String): String? = description.ifEmpty { null }

    private fun property(id: String, title: String?, description: String, f: Field, owner: Any?): Property<*> {
        f.isAccessible = true
        @Suppress("UNCHECKED_CAST") // the field's type is only known at runtime
        val type = f.type as Class<Any?>
        return Properties.functional({ get(f, owner) }, { value -> set(f, owner, value) }, id, title, description(description), type)
    }

    private fun get(f: Field, owner: Any?): Any? {
        f.isAccessible = true
        return f.get(owner)
    }

    private fun set(f: Field, owner: Any?, value: Any?) {
        val converted = if (value !is Number) {
            value
        } else {
            when (f.type) {
                Int::class.javaPrimitiveType -> value.toInt()
                Float::class.javaPrimitiveType -> value.toFloat()
                Double::class.javaPrimitiveType -> value.toDouble()
                Long::class.javaPrimitiveType -> value.toLong()
                else -> value
            }
        }
        f.set(owner, converted)
    }
}
