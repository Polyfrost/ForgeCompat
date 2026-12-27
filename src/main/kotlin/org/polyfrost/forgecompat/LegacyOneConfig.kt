package org.polyfrost.forgecompat

import cc.polyfrost.oneconfig.config.annotations.Button
import cc.polyfrost.oneconfig.config.annotations.Checkbox
import cc.polyfrost.oneconfig.config.annotations.Color
import cc.polyfrost.oneconfig.config.annotations.Dropdown
import cc.polyfrost.oneconfig.config.annotations.DualOption
import cc.polyfrost.oneconfig.config.annotations.Exclude
import cc.polyfrost.oneconfig.config.annotations.HUD
import cc.polyfrost.oneconfig.config.annotations.Header
import cc.polyfrost.oneconfig.config.annotations.Info
import cc.polyfrost.oneconfig.config.annotations.KeyBind
import cc.polyfrost.oneconfig.config.annotations.Page
import cc.polyfrost.oneconfig.config.annotations.Slider
import cc.polyfrost.oneconfig.config.annotations.Switch
import cc.polyfrost.oneconfig.config.annotations.Text
import cc.polyfrost.oneconfig.config.core.OneColor
import cc.polyfrost.oneconfig.config.core.OneKeyBind
import cc.polyfrost.oneconfig.config.data.InfoType
import cc.polyfrost.oneconfig.config.data.ModType
import cc.polyfrost.oneconfig.gui.elements.config.ConfigSwitch
import cc.polyfrost.oneconfig.hud.BasicHud
import cc.polyfrost.oneconfig.hud.Hud
import cc.polyfrost.oneconfig.libs.universal.UKeyboard
import cc.polyfrost.oneconfig.libs.universal.UMatrixStack
import com.google.gson.ExclusionStrategy
import com.google.gson.FieldAttributes
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.mojang.blaze3d.platform.GlStateManager
import net.minecraft.client.Minecraft
import net.minecraftforge.client.event.RenderGameOverlayEvent
import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent
import net.minecraftforge.fml.common.gameevent.TickEvent
import org.apache.logging.log4j.LogManager
import org.lwjgl.input.Keyboard
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Node
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.hud.v1.OneConfigHudWrapper
import org.polyfrost.oneconfig.api.hud.v1.events.HudEditorToggleEvent
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.function.BooleanSupplier
import java.util.function.Consumer
import java.util.function.Predicate
import java.util.function.Supplier
import cc.polyfrost.oneconfig.config.Config as LegacyConfig
import cc.polyfrost.oneconfig.config.annotations.Number as NumberOption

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
    fun isEditing(): Boolean = Listener.editing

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
        Listener.BRIDGES.add(bridge)
        return bridge
    }

    // mods can use parts of OneConfig 0 that don't exist here, which shouldn't crash the game
    private inline fun runLegacy(owner: Any, action: () -> Unit): Boolean = try {
        action()
        true
    } catch (e: LinkageError) {
        LogManager.getLogger("ForgeCompat").error("{} uses unsupported OneConfig 0 API", owner.javaClass.name, e)
        false
    }

    object Listener {
        val HUDS: MutableList<Hud> = CopyOnWriteArrayList()
        internal val BRIDGES: MutableList<Bridge> = CopyOnWriteArrayList()
        private val MATRICES = UMatrixStack()
        private val BROKEN_HUDS: MutableSet<Hud> = HashSet()
        val KEYBINDS: MutableMap<OneKeyBind, Boolean> = ConcurrentHashMap()

        @Volatile
        var editing = false

        @SubscribeEvent
        fun onTick(event: TickEvent.ClientTickEvent) {
            if (event.phase != TickEvent.Phase.END) return
            val inGame = Minecraft.getInstance().screen == null
            // mods override save() to apply changes, which OneConfig 0 called when its screen closed
            if (inGame) {
                for (bridge in BRIDGES) {
                    if (!bridge.changed) continue
                    bridge.changed = false
                    if (!runLegacy(bridge.legacy) { bridge.legacy.save() }) bridge.save()
                }
            }
            for (entry in KEYBINDS.entries) {
                val active = inGame && entry.key.isActive
                if (active && !entry.value) runLegacy(entry.key) { entry.key.run() }
                entry.setValue(active)
            }
        }

        @SubscribeEvent
        fun onRender(event: RenderGameOverlayEvent.Post) {
            if (event.type != RenderGameOverlayEvent.ElementType.ALL) return
            for (hud in HUDS) {
                if ((!editing && !hud.isEnabled) || hud in BROKEN_HUDS) continue
                GlStateManager.enableAlphaTest()
                GlStateManager.enableBlend()
                if (!runLegacy(hud) { hud.drawAll(MATRICES, editing) }) BROKEN_HUDS.add(hud)
            }
        }
    }

    class Bridge internal constructor(internal val legacy: LegacyConfig) : Config(legacy.configFile, legacy.mod.name, category(legacy.mod.modType)) {
        private val huds = ArrayList<HudWrapper>()
        internal var changed = false
        private var loading = false

        internal fun start() = initialize(false)

        fun dependency(option: String, dependentOption: String) {
            if (has(option) && has(dependentOption)) addDependency(option, dependentOption)
        }

        fun dependency(option: String, name: String, condition: Supplier<Boolean?>) {
            if (has(option)) addDependency(option, name, Supplier { if (condition.get() == true) Property.Display.SHOWN else Property.Display.DISABLED })
        }

        fun hideIf(option: String, condition: Supplier<Boolean?>) {
            if (has(option)) hideIf(option, BooleanSupplier { condition.get() == true })
        }

        public override fun hideIf(option: String, dependentOption: String) {
            // unlike OneConfig, OneConfig 0 hides the option while the other one is on
            if (has(option) && has(dependentOption)) hideIf(option, BooleanSupplier { find(dependentOption)?.get() == true })
        }

        fun listener(option: String, runnable: Runnable) {
            // OneConfig 0 didn't call listeners for values it loaded
            if (has(option)) addCallback(option, Runnable { if (!loading && !ConfigManager.isRebindingProfiles()) runnable.run() })
        }

        // OneConfig 0 ignored options it didn't know
        private fun has(option: String) = find(option) != null

        private fun find(option: String): Property<*>? = getTree().getProp(*option.split('.').toTypedArray())

        override fun save() {
            changed = false
            super.save()
        }

        fun reload() {
            val stored = ConfigManager.active().load(id)
            if (stored != null) {
                loading = true
                // makes it skip values that don't fit instead of throwing, which OneConfig reports itself on startup
                Tree.beginFailureCollection()
                try {
                    getTree().overwrite(stored, true)
                } finally {
                    Tree.endFailureCollection()
                    loading = false
                }
            }
            changed = false
        }

        @Suppress("DEPRECATION") // the replacement is experimental and missing from older OneConfig releases
        @OptIn(ExperimentalOneConfigUiApi::class) // only for modConfig, which every OneConfig release with these pages has
        fun open() = OneConfigUI.open(OneConfigPages.modConfig(id))

        public override fun makeTree(): Tree {
            huds.clear()
            val tree = Tree.tree(id)
            val enabled = property("enabled", "Enabled", "", LegacyConfig::class.java.getDeclaredField("enabled"), legacy)
            enabled.addMetadata("hidden", true)
            enabled.addMetadata("masterToggle", true)
            if (legacy.canToggle) tree.put(enabled)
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
            watch(tree)
            for (hud in huds) {
                // switching profiles initializes the config again
                if (hud.hud in Listener.HUDS) continue
                hud.register()
                Listener.HUDS.add(hud.hud)
            }
            // mods override load() to apply the values, and Config calls it itself the first time
            if (this in Listener.BRIDGES) legacy.load()
        }

        private fun watch(tree: Tree) {
            tree.onAll { _, node ->
                if (node is Tree) watch(node)
                if (node is Property<*>) {
                    node.addCallback(
                        Predicate {
                            changed = true
                            false
                        },
                    )
                }
            }
        }

        private fun collect(tree: Tree, owner: Any, stop: Class<*>, category: String?, subcategory: String?, prefix: String) {
            var cls: Class<*> = owner.javaClass
            while (cls != stop && cls != Any::class.java) {
                for (f in cls.declaredFields) {
                    if (f.isSynthetic) continue
                    collect(tree, f, if (Modifier.isStatic(f.modifiers)) null else owner, category, subcategory, prefix + f.name)
                }
                collectButtons(tree, owner, cls, category, subcategory, prefix)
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
                p.addMetadata("runnable", Runnable { runLegacy(legacy) { (get(f, target) as Runnable).run() } })
                option(tree, p, Visualizer.ButtonVisualizer::class.java, category ?: a.category, subcategory ?: a.subcategory)
                return
            }
            f.getAnnotation(HUD::class.java)?.let { a ->
                val hud = get(f, target)
                if (hud is Hud) {
                    addHud(tree, hud, id, a)
                    return
                }
            }
            f.getAnnotation(Checkbox::class.java)?.let { a ->
                option(tree, property(id, a.name, a.description, f, target), Visualizer.CheckboxVisualizer::class.java, category ?: a.category, subcategory ?: a.subcategory)
                return
            }
            f.getAnnotation(Color::class.java)?.let { a ->
                option(tree, color(id, a.name, a.description, a.allowAlpha, f, target), Visualizer.ColorVisualizer::class.java, category ?: a.category, subcategory ?: a.subcategory)
                return
            }
            f.getAnnotation(Text::class.java)?.let { a ->
                val p = property(id, a.name, a.description, f, target)
                p.addMetadata("placeholder", a.placeholder)
                p.addMetadata("secure", a.secure)
                p.addMetadata("multiline", a.multiline)
                option(tree, p, Visualizer.TextVisualizer::class.java, category ?: a.category, subcategory ?: a.subcategory)
                return
            }
            f.getAnnotation(NumberOption::class.java)?.let { a ->
                val p = property(id, a.name, a.description, f, target)
                p.addMetadata("min", a.min)
                p.addMetadata("max", a.max)
                p.addMetadata("step", a.step.toFloat())
                option(tree, p, Visualizer.NumberVisualizer::class.java, category ?: a.category, subcategory ?: a.subcategory)
                return
            }
            f.getAnnotation(KeyBind::class.java)?.let { a ->
                val bind = get(f, target)
                if (bind is OneKeyBind) {
                    option(tree, keyBind(id, a.name, a.description, bind), Visualizer.KeybindVisualizer::class.java, category ?: a.category, subcategory ?: a.subcategory)
                    return
                }
            }
            f.getAnnotation(Info::class.java)?.let { a ->
                option(tree, info(id, a.text, a.type), Visualizer.InfoVisualizer::class.java, category ?: a.category, subcategory ?: a.subcategory)
                return
            }
            f.getAnnotation(Header::class.java)?.let { a ->
                option(tree, info(id, a.text, InfoType.INFO), Visualizer.InfoVisualizer::class.java, category ?: a.category, subcategory ?: a.subcategory)
                return
            }
            f.getAnnotation(Page::class.java)?.let { a ->
                val page = get(f, target)
                if (page != null) {
                    // options on a page are addressed as "page name.field"
                    val submenu = Tree(a.name, a.name, description(a.description), null)
                    submenu.addMetadata("submenu", true)
                    submenu.addMetadata("category", a.category)
                    submenu.addMetadata("subcategory", a.subcategory.ifEmpty { "General" })
                    collect(submenu, page, Any::class.java, null, null, "")
                    tree.put(submenu)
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

        private fun collectButtons(tree: Tree, owner: Any, cls: Class<*>, category: String?, subcategory: String?, prefix: String) {
            val methods = try {
                cls.declaredMethods
            } catch (e: LinkageError) {
                LogManager.getLogger("ForgeCompat").warn("Skipping button methods of {}, which uses unsupported OneConfig 0 API", cls.name, e)
                return
            }
            for (method in methods) {
                val a = method.getAnnotation(Button::class.java) ?: continue
                method.isAccessible = true
                val p = Properties.dummy(prefix + method.name, a.name, description(a.description))
                p.addMetadata("text", a.text)
                p.addMetadata(
                    "runnable",
                    Runnable {
                        try {
                            method.invoke(owner)
                        } catch (e: ReflectiveOperationException) {
                            LogManager.getLogger("ForgeCompat").error("OneConfig button {} failed", method, e)
                        }
                    },
                )
                option(tree, p, Visualizer.ButtonVisualizer::class.java, category ?: a.category, subcategory ?: a.subcategory)
            }
        }

        private fun addHud(tree: Tree, hud: Hud, id: String, a: HUD) {
            hud.setConfig(legacy)
            val category = a.category
            val name = a.name
            option(tree, property(id + "_enabled", name, "", Hud::class.java.getDeclaredField("enabled"), hud), Visualizer.SwitchVisualizer::class.java, category, name)
            val scale = property(id + "_scale", null, "", Hud::class.java.getDeclaredField("scale"), hud)
            val position = Properties.functional(
                { hud.position.`forgecompat$save`() },
                { p -> hud.position.`forgecompat$load`(p) },
                id + "_position",
                null,
                null,
                FloatArray::class.java,
            )
            // only read, from configs saved when positions were relative to the top left corner
            val x = readOnly(id + "_x") { hud.position.setPosition(it, hud.position.y, Float.MAX_VALUE, Float.MAX_VALUE) }
            val y = readOnly(id + "_y") { hud.position.setPosition(hud.position.x, it, Float.MAX_VALUE, Float.MAX_VALUE) }
            for (p in listOf(scale, x, y, position)) {
                p.addMetadata("hidden", true)
                tree.put(p)
            }
            collect(tree, hud, Any::class.java, category, name, id + "_")
            if (hud is BasicHud) {
                val cls = BasicHud::class.java
                option(tree, property(id + "_background", "Background", "", cls.getDeclaredField("background"), hud), Visualizer.CheckboxVisualizer::class.java, category, name)
                option(tree, property(id + "_rounded", "Rounded Corners", "", cls.getDeclaredField("rounded"), hud), Visualizer.CheckboxVisualizer::class.java, category, name)
                option(tree, property(id + "_border", "Border", "", cls.getDeclaredField("border"), hud), Visualizer.CheckboxVisualizer::class.java, category, name)
                option(tree, color(id + "_bgColor", "Background Color", "", true, cls.getDeclaredField("bgColor"), hud), Visualizer.ColorVisualizer::class.java, category, name)
                option(tree, color(id + "_borderColor", "Border Color", "", true, cls.getDeclaredField("borderColor"), hud), Visualizer.ColorVisualizer::class.java, category, name)
                for ((field, title) in arrayOf("cornerRadius" to "Corner Radius", "borderSize" to "Border Thickness", "paddingX" to "X Padding", "paddingY" to "Y Padding")) {
                    val p = property(id + "_" + field, title, "", cls.getDeclaredField(field), hud)
                    p.addMetadata("min", 0f)
                    p.addMetadata("max", 10f)
                    option(tree, p, Visualizer.SliderVisualizer::class.java, category, name)
                }
            }
            // HUDs on different pages can have the same field name
            var wrapperId = this.id + "/" + id
            while (huds.any { it.id == wrapperId }) wrapperId += "_"
            huds.add(HudWrapper(this, hud, wrapperId, name))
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

    private class HudWrapper(private val config: Bridge, val hud: Hud, override var id: String, override var name: String) : OneConfigHudWrapper {
        override val modId: String get() = config.id

        override var x: Float
            get() = hud.position.x
            set(value) {
                hud.position.setPosition(value, y)
            }

        override var y: Float
            get() = hud.position.y
            set(value) {
                hud.position.setPosition(x, value)
            }

        override var scale: Float
            get() = hud.scale
            set(value) {
                hud.setScale(value, true)
            }

        override var scaledWidth: Float
            get() {
                val width = hud.position.width
                return if (width > 0f) width else EMPTY_WIDTH * scale
            }
            set(_) {}

        override var scaledHeight: Float
            get() {
                val height = hud.position.height
                return if (height > 0f) height else EMPTY_HEIGHT * scale
            }
            set(_) {}

        override var hidden: Boolean
            get() = !(get(ENABLED, hud) as Boolean)
            set(value) {
                set(ENABLED, hud, !value)
            }

        // the config stores the position
        override val ownsPlacement: Boolean get() = true

        override fun save() = config.save()

        private companion object {
            private val ENABLED: Field = Hud::class.java.getDeclaredField("enabled")
        }
    }

    private const val EMPTY_WIDTH = 40f
    private const val EMPTY_HEIGHT = 10f

    // OneConfig 0 stores mouse buttons as the button minus 100
    private const val MOUSE_OFFSET = 100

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

    private fun readOnly(id: String, set: (Float) -> Unit): Property<*> {
        @Suppress("UNCHECKED_CAST") // Kotlin has no class literal for a nullable Float
        val type = Float::class.javaObjectType as Class<Float?>
        return Properties.functional({ null }, { value -> if (value != null) set(value) }, id, null, null, type)
    }

    private fun info(id: String, text: String, type: InfoType): Property<*> {
        val p = Properties.dummy(id, text)
        p.addMetadata("type", type.name)
        return p
    }

    private fun color(id: String, title: String, description: String, alpha: Boolean, f: Field, owner: Any?): Property<*> {
        val p = Properties.functional<PolyColor?>(
            { (get(f, owner) as? OneColor)?.`forgecompat$toPolyColor`() },
            { color -> set(f, owner, color?.let(OneColor::`forgecompat$of`)) },
            id,
            title,
            description(description),
            PolyColor::class.java,
        )
        if (!alpha) p.addMetadata("noAlpha", true)
        return p
    }

    private fun keyBind(id: String, title: String, description: String, bind: OneKeyBind): Property<*> {
        // OneConfig edits the returned object, so it has to stay the same while the keys do
        var shown = toKeybind(bind)
        return Properties.functional<OneConfigKeybind?>(
            {
                if (toKeyCodes(shown) != bind.keyBinds) shown = toKeybind(bind)
                shown
            },
            { keybind ->
                bind.clearKeys()
                if (keybind != null) for (key in toKeyCodes(keybind)) bind.addKey(key)
                shown = keybind ?: toKeybind(bind)
            },
            id,
            title,
            description(description),
            OneConfigKeybind::class.java,
        )
    }

    private fun toKeybind(bind: OneKeyBind): OneConfigKeybind {
        val keys = Platform.compatibility().keys()
        return OneConfigKeybind(
            bind.keyBinds.filter { it > 0 }.map { keys.keyFromNative(it) }.toIntArray(),
            bind.keyBinds.filter { it < 0 }.map { keys.mouseFromNative(it + MOUSE_OFFSET) }.toIntArray(),
            KeyModifiers.NONE,
            0L,
        ) { true }
    }

    private fun toKeyCodes(keybind: OneConfigKeybind): List<Int> {
        val keys = Platform.compatibility().keys()
        val codes = ArrayList<Int>()
        if (KeyModifiers.has(keybind.mods, KeyModifiers.CTRL)) codes.add(UKeyboard.KEY_LCONTROL)
        if (KeyModifiers.has(keybind.mods, KeyModifiers.SHIFT)) codes.add(UKeyboard.KEY_LSHIFT)
        if (KeyModifiers.has(keybind.mods, KeyModifiers.ALT)) codes.add(UKeyboard.KEY_LMENU)
        if (KeyModifiers.has(keybind.mods, KeyModifiers.META)) codes.add(Keyboard.KEY_LMETA)
        keybind.keyCodes?.forEach { codes.add(keys.keyToNative(it)) }
        keybind.mouseBtns?.forEach { codes.add(keys.mouseToNative(it) - MOUSE_OFFSET) }
        return codes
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
