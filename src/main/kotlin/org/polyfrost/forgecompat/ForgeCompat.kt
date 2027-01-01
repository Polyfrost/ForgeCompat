package org.polyfrost.forgecompat

import cc.polyfrost.oneconfig.events.EventManager
import cc.polyfrost.oneconfig.events.event.InitializationEvent
import com.google.common.collect.ImmutableMap
import com.google.common.eventbus.EventBus
import net.fabricmc.loader.api.FabricLoader
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint
import net.fabricmc.loader.impl.FabricLoaderImpl
import net.fabricmc.loader.impl.launch.FabricLauncherBase
import net.minecraft.client.Minecraft
import net.minecraft.launchwrapper.IClassTransformer
import net.minecraft.launchwrapper.ITweaker
import net.minecraft.launchwrapper.Launch
import net.minecraftforge.client.ClientCommandHandler
import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.fml.client.IModGuiFactory
import net.minecraftforge.fml.common.LoadController
import net.minecraftforge.fml.common.Loader
import net.minecraftforge.fml.common.LoaderState
import net.minecraftforge.fml.common.Mod
import net.minecraftforge.fml.common.ModContainer
import net.minecraftforge.fml.common.SidedProxy
import net.minecraftforge.fml.common.discovery.ASMDataTable
import net.minecraftforge.fml.common.event.FMLConstructionEvent
import net.minecraftforge.fml.common.event.FMLInitializationEvent
import net.minecraftforge.fml.common.event.FMLInterModComms
import net.minecraftforge.fml.common.event.FMLLoadCompleteEvent
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent
import net.minecraftforge.fml.relauncher.IFMLCallHook
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.objectweb.asm.AnnotationVisitor
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.FieldVisitor
import org.objectweb.asm.Label
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.TypePath
import org.objectweb.asm.commons.ClassRemapper
import org.objectweb.asm.commons.Remapper
import org.objectweb.asm.tree.AnnotationNode
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.InsnList
import org.objectweb.asm.tree.InsnNode
import org.objectweb.asm.tree.MethodInsnNode
import org.objectweb.asm.tree.MethodNode
import org.objectweb.asm.tree.VarInsnNode
import org.spongepowered.asm.mixin.FabricUtil
import org.spongepowered.asm.mixin.MixinEnvironment
import org.spongepowered.asm.mixin.Mixins
import org.spongepowered.asm.mixin.extensibility.IMixinConfig
import org.spongepowered.asm.mixin.transformer.IMixinTransformer
import org.spongepowered.asm.mixin.transformer.throwables.IllegalClassLoadError
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.io.UncheckedIOException
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.lang.reflect.Proxy
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.FileTime
import java.util.TreeSet
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.regex.Matcher
import java.util.regex.Pattern
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Finds Forge mods in the mods folder, remaps them to intermediary, puts them on the game class
 * path and collects their tweakers, coremod transformers and @Mod classes.
 */
object ForgeCompat : PreLaunchEntrypoint {
    val LOGGER: Logger = LogManager.getLogger("ForgeCompat")

    @JvmField
    val MODS: MutableMap<String, ModContainer> = ConcurrentHashMap()

    @JvmField
    val INSTANCES: MutableMap<String, Any> = ConcurrentHashMap()

    @JvmField
    val ASM_DATA = ASMDataTable()
    private val LOADED_MODS = LinkedHashMap<String, Any>()
    val GUI_FACTORIES: MutableMap<String, String> = ConcurrentHashMap()
    private val GUI_FACTORY_INSTANCES = ConcurrentHashMap<String, IModGuiFactory>()

    // remapped Forge mod jars, loaded as resource packs like FML does
    @JvmField
    val RESOURCE_JARS: MutableList<Path> = CopyOnWriteArrayList()
    val ORIGINAL_JARS: MutableMap<Path, Path> = ConcurrentHashMap()
    private val TRANSFORMERS = CopyOnWriteArrayList<IClassTransformer>()
    private val SRG_TRANSFORMERS: MutableSet<IClassTransformer> = ConcurrentHashMap.newKeySet()
    private val SKIPPED_TRANSFORMERS = setOf("keystrokesmod.tw.ct", "keystrokesmod.tweaker.ASMTransformerClass")

    // only bootstraps Mixin and adds its manifest MixinConfigs, which Fabric Mixin already handles
    private const val MIXIN_TWEAKER = "org.spongepowered.asm.launch.MixinTweaker"
    private val SKIPPED_TWEAKERS = setOf(MIXIN_TWEAKER, "com.seosean.showspawntime.tweaker.FMLLoadingPlugin", EarlyInit.ONECONFIG_V0_TWEAKER)
    private val PLUGIN_JARS = HashMap<String, Path>()
    private val CONTAINER_CLASSES = LinkedHashSet<String>()
    private val FORGE_CLASSES: MutableSet<String> = ConcurrentHashMap.newKeySet()

    // class name -> modid
    private val MOD_CLASSES = LinkedHashMap<String, String>()
    private const val HOOKS = "org/polyfrost/forgecompat/Hooks"
    private val DESC_CLASS = Pattern.compile("L([\\w/$]+);")
    private val SRG_NAME = Pattern.compile("\\b(?:func|field)_\\d+_[a-zA-Z]+_?\\b")
    private val REFMAP_VALUE = Pattern.compile("(:\\s*\")([^\"]*)\"")
    private val REFMAP_KEY = Pattern.compile("\"([^\"]*)\"\\s*:\\s*\"")
    private const val FORGE_DRAW_SCREEN = "Lnet/minecraftforge/client/ForgeHooksClient;drawScreen(Lnet/minecraft/client/gui/GuiScreen;IIF)V"
    private const val FORGE_FONT_COLOR = "Lnet/minecraft/client/gui/FontRenderer;setColor(FFFF)V"
    private const val FORGE_ITEM_STACK = "<init>(Lnet/minecraft/item/Item;IILnet/minecraft/nbt/NBTTagCompound;)V"
    private val MOD_DESC = Type.getDescriptor(Mod::class.java)
    private const val MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;"
    private const val SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;"
    private const val OVERWRITE = "Lorg/spongepowered/asm/mixin/Overwrite;"
    private const val OVERWRITE_MIXINS = "net/ccbluex/liquidbounce/injection/forge/mixins/"

    // Fabric mods can't inject into an overwritten method, so these are stripped and redone as injectors in mixin.overwrite
    private val REPLACED_OVERWRITES = mapOf(
        OVERWRITE_MIXINS + "gui/MixinGuiConnecting.class" to setOf("func_73863_a"),
        OVERWRITE_MIXINS + "render/MixinRenderPlayer.class" to setOf("func_177137_d"),
        OVERWRITE_MIXINS + "render/MixinLayerHeldItem.class" to setOf("func_177141_a"),
        OVERWRITE_MIXINS + "client/MixinResourcePackRepository.class" to setOf("func_183028_i"),
    )
    private const val EVENT_BUS = "net/minecraftforge/fml/common/eventhandler/EventBus"
    private const val LISTENER_LIST = "net/minecraftforge/fml/common/eventhandler/ListenerList"
    private const val LOGGER_RETURN = ")Lorg/apache/logging/log4j/Logger;"
    private const val MINECRAFT = "ave"
    private const val START_GAME = "am"
    private val MIXIN_CONFIGS: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val ILLEGAL_CLASS_LOADS: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val DECLARED = ConcurrentHashMap<Class<*>, Array<Method>>()
    private val DROPPED_MIXIN_CALLS = setOf(
        "org/spongepowered/asm/launch/MixinBootstrap.init", "org/spongepowered/asm/launch/platform/MixinPlatformManager.addContainer",
        "org/spongepowered/asm/mixin/MixinEnvironment.setObfuscationContext", "org/spongepowered/asm/mixin/MixinEnvironment.setSide",
    )
    private var active = false
    private var modsInitialized = false

    @Volatile
    private var loaderState = LoaderState.NOINIT

    private val outDir = FabricLoader.getInstance().gameDir.resolve(".forgecompat")
        .resolve(FabricLoader.getInstance().getModContainer("forgecompat").get().metadata.version.friendlyString)

    override fun onPreLaunch() {
        val gameDir = FabricLoader.getInstance().gameDir
        val tweakers = ArrayList<String>()
        val manifestMixinConfigs = ArrayList<String>()
        val plugins = ArrayList<String>()
        deleteOldCaches(outDir)
        try {
            loadForgeMods(tweakers, plugins, manifestMixinConfigs)
        } catch (e: IOException) {
            throw UncheckedIOException("Failed to load Forge mods", e)
        }

        val start = System.nanoTime()
        try {
            if (active) hookModClasses()
            for (name in tweakers) loadTweaker(name, gameDir)
            for (name in plugins) loadPlugin(name, gameDir)
            for (config in manifestMixinConfigs) {
                if (ForgeCompat::class.java.classLoader.getResource(config) != null) {
                    addMixinConfig(config)
                } else {
                    LOGGER.warn("Skipping missing Forge mixin config {}", config)
                }
            }
        } catch (e: ReflectiveOperationException) {
            throw IllegalStateException("Failed to load Forge coremod", e)
        }
        LOGGER.info("Set up Forge tweakers and coremods in {} ms", millisSince(start))
    }

    private fun millisSince(start: Long) = (System.nanoTime() - start) / 1_000_000

    private fun loadForgeMods(tweakers: MutableList<String>, plugins: MutableList<String>, manifestMixinConfigs: MutableList<String>) {
        val essentialJars = ArrayList<Path>()
        var essentialApi = false
        Files.newDirectoryStream(FabricLoaderImpl.INSTANCE.modsDirectory.toPath(), "*.jar").use { jars ->
            for (jar in jars) {
                // skip hidden files (e.g. AppleDouble)
                if (jar.fileName.toString().startsWith(".")) continue
                ZipFile(jar.toFile()).use zip@{ zip ->
                    val manifest = EarlyInit.manifest(zip)
                    if (!EarlyInit.isForgeMod(zip, manifest)) return@zip
                    if (!EarlyInit.supported(zip, manifest)) {
                        if (EarlyInit.fabricOwned(zip)) return@zip
                        if (EarlyInit.blacklisted(zip, manifest)) {
                            LOGGER.warn("Skipping blacklisted Forge mod {}", jar.fileName)
                        } else {
                            LOGGER.warn("Skipping Forge mod {}: it needs OneConfig installed", jar.fileName)
                        }
                        return@zip
                    }
                    if (!active) {
                        active = true
                        Files.createDirectories(outDir)
                    }
                    val start = System.nanoTime()
                    var tweaker = manifest.getValue("TweakClass")
                    if (tweaker == Essential.TWEAKER) {
                        essentialJars.add(jar)
                        if (zip.getEntry("essential.mod.json") != null) return@zip
                        tweaker = null
                    } else if (zip.getEntry(Essential.TWEAKER.replace('.', '/') + ".class") != null) {
                        essentialApi = true
                    }
                    val cached = loadForgeJar(zip, jar, jar.fileName.toString())
                    if (tweaker != null && tweaker !in SKIPPED_TWEAKERS) tweakers.add(tweaker)
                    val plugin = manifest.getValue("FMLCorePlugin")
                    if (plugin != null) {
                        plugins.add(plugin)
                        PLUGIN_JARS[plugin] = jar
                    }
                    manifestMixinConfigs.addAll(EarlyInit.mixinConfigs(manifest))
                    LOGGER.info("Loaded Forge mod {} in {} ms{}", jar.fileName, millisSince(start), if (cached) " (cached)" else "")
                }
            }
        }
        val start = System.nanoTime()
        if (!essentialJars.isEmpty()) {
            Essential.load(essentialJars, outDir)
            LOGGER.info("Loaded Essential in {} ms", millisSince(start))
        } else if (essentialApi) {
            Essential.loadApi(outDir)
            LOGGER.info("Loaded Essential API shim in {} ms", millisSince(start))
        }
    }

    private fun loadTweaker(name: String, gameDir: Path) {
        try {
            val tweaker = newInstance(name) as ITweaker
            tweaker.acceptOptions(ArrayList(), gameDir.toFile(), null, null)
            tweaker.injectIntoClassLoader(Launch.classLoader)
        } catch (e: Exception) {
            LOGGER.error("Skipping Forge tweaker {}: it failed to load", name, unwrap(e))
        } catch (e: LinkageError) {
            LOGGER.error("Skipping Forge tweaker {}: it failed to load", name, unwrap(e))
        }
    }

    private fun loadPlugin(name: String, gameDir: Path) {
        try {
            val plugin = newInstance(name)
            if (plugin !is IFMLLoadingPlugin) {
                LOGGER.warn("Skipping FMLCorePlugin {}: not an IFMLLoadingPlugin", name)
                return
            }
            plugin.injectData(pluginData(gameDir, plugin))
            val transformers: Array<String>? = plugin.asmTransformerClass
            val index = plugin.javaClass.getAnnotation(IFMLLoadingPlugin.SortingIndex::class.java)
            val srg = index != null && index.value > 1000
            if (transformers != null) for (transformer in transformers) addTransformer(transformer, srg)
            val setup: String? = plugin.setupClass
            if (setup != null) {
                val hook = newInstance(setup) as IFMLCallHook
                val data = pluginData(gameDir, plugin)
                data["classLoader"] = Launch.classLoader
                hook.injectData(data)
                hook.call()
            }
            val container: String? = plugin.modContainerClass
            if (container != null) CONTAINER_CLASSES.add(container)
        } catch (e: Exception) {
            LOGGER.error("Skipping Forge coremod {} from {}: it failed to load", name, PLUGIN_JARS[name]?.fileName, unwrap(e))
        } catch (e: LinkageError) {
            LOGGER.error("Skipping Forge coremod {} from {}: it failed to load", name, PLUGIN_JARS[name]?.fileName, unwrap(e))
        }
    }

    private fun unwrap(t: Throwable): Throwable = if (t is InvocationTargetException) t.cause ?: t else t

    private fun pluginData(gameDir: Path, plugin: IFMLLoadingPlugin): MutableMap<String, Any?> {
        val data = HashMap<String, Any?>()
        data["mcLocation"] = gameDir.toFile()
        data["coremodList"] = ArrayList<Any>()
        data["runtimeDeobfuscationEnabled"] = true
        data["coremodLocation"] = PLUGIN_JARS[plugin.javaClass.name]?.toFile()
        return data
    }

    @JvmStatic
    fun addTransformer(name: String) = addTransformer(name, false)

    private fun addTransformer(name: String, srg: Boolean) {
        if (name in SKIPPED_TRANSFORMERS) return
        try {
            val transformer = newInstance(name) as IClassTransformer
            TRANSFORMERS.add(transformer)
            if (srg) SRG_TRANSFORMERS.add(transformer)
        } catch (e: ReflectiveOperationException) {
            throw IllegalStateException("Failed to load Forge transformer $name", e)
        }
    }

    @JvmStatic
    fun addMixinConfig(name: String) {
        if (!MIXIN_CONFIGS.add(name)) return
        Mixins.addConfiguration(name)
        try {
            for (config in Mixins.getConfigs()) {
                if (config.name != name) continue
                val mixinConfig = config.config
                mixinConfig.decorate(FabricUtil.KEY_COMPATIBILITY, FabricUtil.COMPATIBILITY_0_17_1)
                val priority = mixinConfig.javaClass.getDeclaredField("mixinPriority")
                priority.isAccessible = true
                if (priority.getInt(mixinConfig) == IMixinConfig.DEFAULT_PRIORITY) priority.setInt(mixinConfig, IMixinConfig.DEFAULT_PRIORITY - 1)
            }
            val transformer = MixinEnvironment.getCurrentEnvironment().activeTransformer
            val processorField = transformer.javaClass.getDeclaredField("processor")
            processorField.isAccessible = true
            val processor = processorField.get(transformer)
            val transformedCount = processor.javaClass.getDeclaredField("transformedCount")
            transformedCount.isAccessible = true
            transformedCount.setInt(processor, 0)
        } catch (e: ReflectiveOperationException) {
            throw IllegalStateException("Failed to select Forge mixin config $name", e)
        }
    }

    private fun hookModClasses() {
        val delegateField = FabricLauncherBase.getLauncher().javaClass.getDeclaredField("classLoader")
        delegateField.isAccessible = true
        val delegate = delegateField.get(FabricLauncherBase.getLauncher())
        val field = delegate.javaClass.getDeclaredField("mixinTransformer")
        field.isAccessible = true
        val mixin = field.get(delegate)
        val fontRenderer = mappings().mcpToRuntime("net/minecraft/client/gui/FontRenderer")?.replace('/', '.')
        val gameRenderer = mappings().mcpToRuntime("net/minecraft/client/renderer/EntityRenderer")?.replace('/', '.')
        val proxy = Proxy.newProxyInstance(IMixinTransformer::class.java.classLoader, arrayOf(IMixinTransformer::class.java)) { _, method, nullableArgs ->
            val args = nullableArgs ?: emptyArray()
            val transform = method.name == "transformClassBytes"
            if (transform && args[0] as String in ILLEGAL_CLASS_LOADS) return@newProxyInstance null
            var rescaleHooked = emptySet<String>()
            if (transform) {
                val name = args[0] as String
                val original = args[2] as ByteArray?
                var transformed = transformClass(name, args[1] as String, original, fontRenderer)
                if (name == gameRenderer && original != null && transformed != null && transformed !== original) {
                    rescaleHooked = RescalePerspective.hookedMethods(original, transformed)
                    if (rescaleHooked.isNotEmpty()) transformed = RescalePerspective.unhook(transformed, rescaleHooked)
                }
                args[2] = transformed
            }
            try {
                val result = method.invoke(mixin, *args)
                if (result is ByteArray && rescaleHooked.isNotEmpty()) RescalePerspective.rehook(result, rescaleHooked) else result
            } catch (e: InvocationTargetException) {
                val cause = e.cause ?: throw e
                if (!transform || cause !is IllegalClassLoadError) throw cause
                ILLEGAL_CLASS_LOADS.add(args[0] as String)
                null
            }
        }
        field.set(delegate, proxy)
    }

    private fun transformClass(name: String, transformedName: String, bytes: ByteArray?, fontRenderer: String?): ByteArray? {
        if (bytes == null) return null
        if (name in FORGE_CLASSES) return transformModClass(transformedName, bytes)
        var out: ByteArray = bytes
        val internal = name.replace('.', '/')
        if (mappings().intToNotch.containsKey(internal) || internal.startsWith("net/minecraftforge/")) {
            val transformed = transform(internal, bytes)
            if (transformed != null) {
                TransformerPlugin.refreshFrames(internal, transformed)
                out = transformed
            }
        }
        return if (name == fontRenderer) ForgePatches.applyFontRenderer(out) else out
    }

    // ponytail: mod classes are passed as-is, without remapping their Minecraft references to notch names; remap if a coremod needs them
    private val TRANSFORMING = ThreadLocal.withInitial { false }

    private fun transformModClass(name: String, bytes: ByteArray): ByteArray? {
        if (TRANSFORMING.get()) return bytes
        var out: ByteArray? = bytes
        TRANSFORMING.set(true)
        try {
            for (transformer in TRANSFORMERS) {
                try {
                    out = transformer.transform(name, name, out)
                } catch (t: Throwable) {
                    LOGGER.error("Forge transformer {} failed on {}", transformer.javaClass.name, name, t)
                }
            }
        } finally {
            TRANSFORMING.set(false)
        }
        return out
    }

    @JvmStatic
    fun active(): Boolean = active

    @JvmStatic
    @Throws(ReflectiveOperationException::class)
    fun guiFactory(modid: String): IModGuiFactory? {
        val existing = GUI_FACTORY_INSTANCES[modid]
        if (existing != null) return existing
        val factory = GUI_FACTORIES[modid] ?: return null
        val instance = Class.forName(factory, true, ForgeCompat::class.java.classLoader).asSubclass(IModGuiFactory::class.java).getDeclaredConstructor().newInstance()
        instance.initialize(Minecraft.getInstance())
        GUI_FACTORY_INSTANCES[modid] = instance
        return instance
    }

    internal fun mappings(): Mappings = Mappings.get()

    private fun transform(intName: String, original: ByteArray): ByteArray? {
        val mappings = mappings()
        val notch = mappings.intToNotch[intName] ?: intName
        if (TRANSFORMERS.isEmpty() && notch != MINECRAFT) return null
        val mcp = mappings.intToMcp[intName] ?: intName
        var bytes = remap(original, mappings.toNotch, false, true)
        if (notch == MINECRAFT) bytes = addInitHook(bytes)
        var srg = false
        var changed = false
        for (transformer in TRANSFORMERS) {
            if ((transformer in SRG_TRANSFORMERS) != srg) {
                srg = !srg
                bytes = if (srg) {
                    remap(remap(bytes, mappings.toInt, false, false), mappings.toSrg(), false, false)
                } else {
                    remap(remap(bytes, mappings.fromSrg(), false, false), mappings.toNotch, false, false)
                }
            }
            try {
                val out = transformer.transform(notch.replace('/', '.'), mcp.replace('/', '.'), bytes)
                if (!out.contentEquals(bytes)) changed = true
                bytes = out
            } catch (t: Throwable) {
                LOGGER.error("Forge transformer {} failed on {}", transformer.javaClass.name, mcp, t)
            }
        }
        if (!changed && notch != MINECRAFT) return null
        return remap(bytes, if (srg) mappings.fromSrg() else mappings.toInt, false, false)
    }

    private fun addInitHook(bytes: ByteArray): ByteArray {
        val node = ClassNode()
        ClassReader(bytes).accept(node, 0)
        val handler = "net/minecraftforge/fml/client/FMLClientHandler"
        for (method in node.methods) {
            if (method.name != START_GAME || method.desc != "()V") continue
            for (insn in method.instructions.toArray()) {
                if (insn.opcode != Opcodes.RETURN) continue
                val hook = InsnList()
                hook.add(MethodInsnNode(Opcodes.INVOKESTATIC, handler, "instance", "()L$handler;", false))
                hook.add(MethodInsnNode(Opcodes.INVOKEVIRTUAL, handler, "onInitializationComplete", "()V", false))
                method.instructions.insertBefore(insn, hook)
            }
        }
        val writer = ClassWriter(0)
        node.accept(writer)
        return writer.toByteArray()
    }

    @JvmStatic
    fun initMods() {
        if (modsInitialized) return
        modsInitialized = true
        loaderState = LoaderState.CONSTRUCTING
        val command = ForgeCompatCommand()
        ClientCommandHandler.instance.register(command)
        MinecraftForge.EVENT_BUS.register(command)
        val mods = LinkedHashMap<String, Any>()
        for (name in CONTAINER_CLASSES) {
            try {
                mods[name] = loadContainer(name) ?: continue
            } catch (t: Throwable) {
                LOGGER.error("Failed to load Forge mod container {}", name, t)
            }
        }
        // mods can check for each other here, so every container has to be registered first
        mods.entries.removeIf { (name, mod) ->
            try {
                fire(mod, FMLConstructionEvent())
                false
            } catch (t: Throwable) {
                LOGGER.error("Failed to construct Forge mod container {}", name, t)
                true
            }
        }
        for ((name, modid) in MOD_CLASSES) {
            if (name in CONTAINER_CLASSES) continue
            try {
                injectProxies(Class.forName(name, false, ForgeCompat::class.java.classLoader))
                val mod = newInstance(name)
                INSTANCES[modid] = mod
                mods[name] = mod
            } catch (t: Throwable) {
                LOGGER.error("Failed to construct Forge mod {}", name, t)
            }
        }
        loaderState = LoaderState.PREINITIALIZATION
        mods.entries.removeIf { (name, mod) ->
            try {
                val modid = MOD_CLASSES[name]
                injectInstances(mod, modid)
                fire(mod, FMLPreInitializationEvent(modid))
                false
            } catch (t: Throwable) {
                LOGGER.error("Failed to pre-initialize Forge mod {}", name, t)
                true
            }
        }
        loaderState = LoaderState.INITIALIZATION
        for ((name, mod) in mods) {
            val start = System.nanoTime()
            LegacyOneConfig.deferRegistration()
            try {
                fire(mod, FMLInitializationEvent())
            } catch (t: Throwable) {
                LOGGER.error("Failed to initialize Forge mod {}", name, t)
            }
            LegacyOneConfig.flushRegistration()
            LOGGER.info("Initialized Forge mod {} in {} ms", name, millisSince(start))
        }
        LOADED_MODS.putAll(mods)
        loaderState = LoaderState.POSTINITIALIZATION
        fireAll(FMLInterModComms.IMCEvent())
        fireAll(FMLPostInitializationEvent())
        loaderState = LoaderState.AVAILABLE
        fireAll(FMLLoadCompleteEvent())
        EventManager.INSTANCE.post(InitializationEvent())
        RavenHooks.modsInitialized()
    }

    // coremods can provide a container instead of a @Mod class, which gets its events from the Guava bus it registers to
    private fun loadContainer(name: String): EventBus? {
        val container = newInstance(name) as ModContainer
        val bus = EventBus { error, context -> LOGGER.error("Forge mod container {} failed on {}", name, context.event.javaClass.simpleName, error) }
        if (!container.registerBus(bus, LoadController())) return null
        MODS[container.modId] = container
        MOD_CLASSES[name] = container.modId
        return bus
    }

    fun modsInitialized(): Boolean = modsInitialized

    @JvmStatic
    fun loaderState(): LoaderState = loaderState

    @JvmStatic
    fun fireServerEvent(event: Any, state: LoaderState) {
        fireAll(event)
        loaderState = state
    }

    private fun fireAll(event: Any) {
        for ((name, mod) in LOADED_MODS) {
            try {
                fire(mod, event)
            } catch (t: Throwable) {
                LOGGER.error("Forge mod {} failed on {}", name, event.javaClass.simpleName, t)
            }
        }
    }

    private fun injectProxies(type: Class<*>) {
        for (field in type.declaredFields) {
            val proxy = field.getAnnotation(SidedProxy::class.java)
            if (proxy == null || !Modifier.isStatic(field.modifiers)) continue
            field.isAccessible = true
            field.set(null, newInstance(proxy.clientSide.ifEmpty { field.type.name }))
        }
    }

    private fun injectInstances(mod: Any, modid: String?) {
        for (field in mod.javaClass.declaredFields) {
            val annotation = field.getAnnotation(Mod.Instance::class.java) ?: continue
            val instance = INSTANCES[annotation.value.ifEmpty { modid }] ?: continue
            field.isAccessible = true
            field.set(if (Modifier.isStatic(field.modifiers)) null else mod, instance)
        }
    }

    private fun fire(mod: Any, event: Any) {
        if (mod is EventBus) {
            mod.post(event)
            return
        }
        for (method in DECLARED.computeIfAbsent(mod.javaClass) { it.declaredMethods }) {
            val params = method.parameterTypes
            if (method.isAnnotationPresent(Mod.EventHandler::class.java) && params.size == 1 && params[0] == event.javaClass) {
                method.isAccessible = true
                method.invoke(mod, event)
            }
        }
    }

    private fun newInstance(name: String): Any {
        val type = Class.forName(name, true, ForgeCompat::class.java.classLoader)
        for (holder in arrayOf("INSTANCE", "MODULE$")) {
            try {
                val instance = type.getDeclaredField(holder)
                if (Modifier.isStatic(instance.modifiers) && instance.type == type) {
                    instance.isAccessible = true
                    val value = instance.get(null)
                    if (value != null) return value
                }
            } catch (_: NoSuchFieldException) {
                // no singleton field, so construct it below
            }
        }
        val constructor = type.getDeclaredConstructor()
        constructor.isAccessible = true
        return constructor.newInstance()
    }

    private fun loadForgeJar(zip: ZipFile, jar: Path, cacheName: String): Boolean {
        val remapped = outDir.resolve(cacheName)
        val mtime = Files.getLastModifiedTime(jar)
        val cached = Files.exists(remapped) && Files.getLastModifiedTime(remapped).toMillis() == mtime.toMillis()
        if (cached) scanMods(zip, jar) else remapJar(readJar(zip), jar, remapped, mtime)
        FabricLauncherBase.getLauncher().addToClassPath(remapped)
        RESOURCE_JARS.add(remapped)
        ORIGINAL_JARS[remapped.toAbsolutePath().normalize()] = jar
        return cached
    }

    @JvmStatic
    fun addJar(jar: Path) {
        val source = jar.toAbsolutePath().normalize()
        if (ORIGINAL_JARS.values.any { it.toAbsolutePath().normalize() == source }) return
        try {
            ZipFile(jar.toFile()).use { zip ->
                if (EarlyInit.isForgeMod(zip, EarlyInit.manifest(zip))) {
                    loadForgeJar(zip, jar, Integer.toHexString(source.parent.hashCode()) + "-" + jar.fileName)
                    LOGGER.info("Loaded Forge mod {} added at runtime", jar.fileName)
                    return
                }
            }
        } catch (_: ZipException) {
            // not a jar
        } catch (_: FileNotFoundException) {
            // already gone
        } catch (e: IOException) {
            LOGGER.error("Failed to load Forge mod {} added at runtime", jar.fileName, e)
            return
        }
        FabricLauncherBase.getLauncher().addToClassPath(jar)
    }

    internal fun scanMods(zip: ZipFile, source: Path) {
        for (entry in zip.entries()) {
            if (!entry.name.endsWith(".class")) continue
            addForgeClass(entry.name)
            zip.getInputStream(entry).use { scanMod(ClassReader(it), source) }
        }
    }

    private fun addForgeClass(path: String) {
        FORGE_CLASSES.add(path.removeSuffix(".class").replace('/', '.'))
    }

    private fun scanMod(reader: ClassReader, source: Path) {
        val className = reader.className.replace('/', '.')
        val visitor = object : ClassVisitor(Opcodes.ASM9) {
            override fun visitAnnotation(desc: String, visible: Boolean): AnnotationVisitor {
                if (desc == MOD_DESC) return ModVisitor(className, source)
                val info = HashMap<String, Any>()
                ASM_DATA.addASMData(Type.getType(desc).className, className, className, info)
                return object : AnnotationVisitor(Opcodes.ASM9) {
                    override fun visit(key: String, value: Any) {
                        info[key] = value
                    }
                }
            }
        }
        reader.accept(visitor, ClassReader.SKIP_CODE)
    }

    private class ModVisitor(private val className: String, private val source: Path) : AnnotationVisitor(Opcodes.ASM9) {
        private var modid: String? = null
        private var name = ""
        private var version = ""
        private var guiFactory = ""
        private val properties = ImmutableMap.builder<String, String>()

        override fun visit(key: String, value: Any) {
            when (key) {
                "modid" -> modid = value as String
                "name" -> name = value as String
                "version" -> version = value as String
                "guiFactory" -> guiFactory = value as String
            }
        }

        override fun visitArray(key: String): AnnotationVisitor? {
            if (key != "customProperties") return null
            return object : AnnotationVisitor(Opcodes.ASM9) {
                override fun visitAnnotation(unused: String?, propertyDesc: String): AnnotationVisitor = PropertyVisitor(properties)
            }
        }

        override fun visitEnd() {
            val modid = modid ?: return
            if (!guiFactory.isEmpty()) GUI_FACTORIES[modid] = guiFactory
            MOD_CLASSES[className] = modid
            MODS[modid] = Loader.Container(modid, name.ifEmpty { modid }, version, source.toFile(), properties.build())
        }
    }

    private class PropertyVisitor(private val properties: ImmutableMap.Builder<String, String>) : AnnotationVisitor(Opcodes.ASM9) {
        private val property = HashMap<String, String>()

        override fun visit(key: String, value: Any) {
            property[key] = value as String
        }

        override fun visitEnd() {
            properties.put(property["k"] ?: return, property["v"] ?: return)
        }
    }

    internal fun readJar(zip: ZipFile): MutableMap<String, ByteArray> {
        val entries = LinkedHashMap<String, ByteArray>()
        for (entry in zip.entries()) {
            if (!entry.isDirectory) entries[entry.name] = zip.getInputStream(entry).use { it.readAllBytes() }
        }
        return entries
    }

    internal fun readJar(jar: ByteArray): MutableMap<String, ByteArray> {
        val entries = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(jar)).use { input ->
            while (true) {
                val entry = input.nextEntry ?: break
                if (!entry.isDirectory) entries[entry.name] = input.readAllBytes()
            }
        }
        return entries
    }

    private fun isDropped(name: String): Boolean =
        (name.startsWith("META-INF/") && (name.endsWith(".SF") || name.endsWith(".RSA") || name.endsWith(".DSA"))) ||
            name.startsWith("org/spongepowered/") || name.startsWith("org/objectweb/asm/") ||
            name.startsWith("META-INF/services/org.spongepowered.") || name == "META-INF/services/javax.annotation.processing.Processor"

    internal fun remapJar(entries: MutableMap<String, ByteArray>, source: Path, out: Path, mtime: FileTime) {
        val mappings = mappings()
        entries.keys.removeIf(::isDropped)
        BundledHypixelApi.relocate(entries, source.fileName.toString())
        mappings.modClasses.clear()
        mappings.mixinTargets.clear()
        mappings.capturedFields.clear()
        mappings.uniqueMethods.clear()
        mappings.shadowMembers.clear()
        mappings.refmapKeys.clear()
        for ((name, bytes) in entries) {
            if (!isRefmap(name)) continue
            val matcher = REFMAP_KEY.matcher(String(bytes))
            while (matcher.find()) mappings.refmapKeys.add(matcher.group(1))
        }
        for (entry in entries.entries) {
            val name = entry.key
            if (!name.endsWith(".class")) continue
            addForgeClass(name)
            val replaced = REPLACED_OVERWRITES[name]
            val bytes = patchEventRegister(if (replaced == null) entry.value else stripMethods(entry.value, replaced))
            entry.setValue(bytes)
            val reader = ClassReader(bytes)
            mappings.modClasses[reader.className] = Mappings.ClassInfo(reader)
            scanMod(reader, source)
            scanMixin(reader, mappings)
        }
        val tmp = out.resolveSibling("${out.fileName}.tmp")
        ZipOutputStream(Files.newOutputStream(tmp)).use { zos ->
            val dirs = TreeSet<String>()
            for (name in entries.keys) {
                var i = name.indexOf('/')
                while (i > 0) {
                    dirs.add(name.substring(0, i + 1))
                    i = name.indexOf('/', i + 1)
                }
            }
            for (dir in dirs) {
                if (dir in entries) continue
                zos.putNextEntry(ZipEntry(dir))
                zos.closeEntry()
            }
            for ((name, bytes) in entries) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(
                    when {
                        name.endsWith(".class") -> remap(bytes, mappings.toInt, true, false)
                        isRefmap(name) -> remapRefmap(bytes, mappings)
                        else -> bytes
                    },
                )
                zos.closeEntry()
            }
        }
        Files.move(tmp, out, StandardCopyOption.REPLACE_EXISTING)
        Files.setLastModifiedTime(out, mtime)
    }

    private fun isRefmap(name: String): Boolean = name.endsWith(".json") && name.substringAfterLast('/').contains("refmap")

    private fun stripMethods(bytes: ByteArray, names: Set<String>): ByteArray {
        val node = ClassNode()
        ClassReader(bytes).accept(node, 0)
        node.methods.removeIf { it.name in names }
        val writer = ClassWriter(0)
        node.accept(writer)
        return writer.toByteArray()
    }

    private fun patchEventRegister(bytes: ByteArray): ByteArray {
        if (!String(bytes, Charsets.ISO_8859_1).contains(LISTENER_LIST)) return bytes
        val node = ClassNode()
        ClassReader(bytes).accept(node, 0)
        node.methods.removeIf { method -> method.instructions.any { it is MethodInsnNode && it.owner == LISTENER_LIST } }
        for (method in node.methods) {
            if ((method.access and Opcodes.ACC_STATIC) == 0 || method.desc != "(L$EVENT_BUS;Ljava/lang/Object;)V") continue
            method.instructions.clear()
            method.tryCatchBlocks.clear()
            method.localVariables = null
            method.instructions.add(VarInsnNode(Opcodes.ALOAD, 0))
            method.instructions.add(VarInsnNode(Opcodes.ALOAD, 1))
            method.instructions.add(MethodInsnNode(Opcodes.INVOKEVIRTUAL, EVENT_BUS, "register", "(Ljava/lang/Object;)V", false))
            method.instructions.add(InsnNode(Opcodes.RETURN))
            method.maxStack = 2
            method.maxLocals = 2
        }
        val writer = ClassWriter(0)
        node.accept(writer)
        return writer.toByteArray()
    }

    private fun scanMixin(reader: ClassReader, mappings: Mappings) {
        val node = ClassNode()
        reader.accept(node, ClassReader.SKIP_CODE)
        for (annotation in node.invisibleAnnotations ?: return) {
            if (annotation.desc != MIXIN) continue
            for (value in annotation.values ?: continue) {
                if (value !is List<*> || value.isEmpty()) continue
                val target = value[0]
                mappings.mixinTargets[node.name] = if (target is Type) target.internalName else (target as String).replace('.', '/')
            }
        }
        val mixin = node.name in mappings.mixinTargets
        if (mixin) {
            for (method in node.methods) {
                if (isShadow(method.visibleAnnotations) || isShadow(method.invisibleAnnotations)) mappings.shadowMembers.add("${node.name}/${method.name}")
                if (!method.name.startsWith("<") && !isMixinMember(method.visibleAnnotations) && !isMixinMember(method.invisibleAnnotations)) {
                    mappings.uniqueMethods.add("${node.name}/${method.name}")
                }
            }
        }
        for (field in node.fields) {
            val annotations = field.visibleAnnotations ?: continue
            if (mixin && isShadow(annotations)) mappings.shadowMembers.add("${node.name}/${field.name}")
            if (annotations.any { it.desc == SHADOW && it.values != null && it.values.toString().contains("val$") }) {
                mappings.capturedFields.add("${node.name}/${field.name}")
            }
        }
    }

    private fun isShadow(annotations: List<AnnotationNode>?): Boolean = annotations != null && annotations.any { it.desc == SHADOW || it.desc == OVERWRITE }

    private fun isMixinMember(annotations: List<AnnotationNode>?): Boolean =
        annotations != null && annotations.any { it.desc.startsWith("Lorg/spongepowered/") && it.desc != "Lorg/spongepowered/asm/mixin/Unique;" }

    private fun remapRefmap(bytes: ByteArray, mappings: Mappings): ByteArray {
        val matcher = REFMAP_VALUE.matcher(String(bytes))
        val out = StringBuilder()
        while (matcher.find()) matcher.appendReplacement(out, Matcher.quoteReplacement(matcher.group(1) + mappings.mapReference(matcher.group(2)) + "\""))
        matcher.appendTail(out)
        return out.toString().toByteArray()
    }

    private fun remap(bytes: ByteArray, remapper: Remapper, hooks: Boolean, legacy: Boolean): ByteArray {
        val writer = ClassWriter(0)
        val next = if (hooks) {
            HookVisitor(writer)
        } else if (legacy) {
            LegacyVisitor(writer)
        } else {
            writer
        }
        ClassReader(bytes).accept(ClassRemapper(DuplicateMethodDropper(next), remapper), 0)
        return writer.toByteArray()
    }

    private class DuplicateMethodDropper(next: ClassVisitor) : ClassVisitor(Opcodes.ASM9, next) {
        private val seen = HashSet<String>()

        override fun visitMethod(access: Int, name: String, desc: String, signature: String?, exceptions: Array<String>?): MethodVisitor? =
            if (seen.add(name + desc)) super.visitMethod(access, name, desc, signature, exceptions) else null
    }

    private class LegacyVisitor(next: ClassVisitor) : ClassVisitor(Opcodes.ASM9, next) {
        override fun visitTypeAnnotation(typeRef: Int, typePath: TypePath?, desc: String, visible: Boolean): AnnotationVisitor? = null

        override fun visitMethod(access: Int, name: String, desc: String, signature: String?, exceptions: Array<String>?): MethodVisitor =
            LegacyMethodVisitor(super.visitMethod(access, name, desc, signature, exceptions))
    }

    private class LegacyMethodVisitor(next: MethodVisitor?) : MethodVisitor(Opcodes.ASM9, next) {
        override fun visitParameter(name: String?, access: Int) {}

        override fun visitTypeAnnotation(typeRef: Int, typePath: TypePath?, desc: String, visible: Boolean): AnnotationVisitor? = null

        override fun visitInsnAnnotation(typeRef: Int, typePath: TypePath?, desc: String, visible: Boolean): AnnotationVisitor? = null

        override fun visitTryCatchAnnotation(typeRef: Int, typePath: TypePath?, desc: String, visible: Boolean): AnnotationVisitor? = null

        override fun visitLocalVariableAnnotation(
            typeRef: Int,
            typePath: TypePath?,
            start: Array<Label>,
            end: Array<Label>,
            index: IntArray,
            desc: String,
            visible: Boolean,
        ): AnnotationVisitor? = null
    }

    private fun forgeTargets(next: AnnotationVisitor?): AnnotationVisitor? = if (next == null) null else ForgeTargets(next)

    private class ForgeTargets(next: AnnotationVisitor) : AnnotationVisitor(Opcodes.ASM9, next) {
        override fun visit(name: String?, value: Any) = super.visit(name, if (value is String) mapTarget(value) else value)

        override fun visitAnnotation(name: String?, desc: String): AnnotationVisitor? = forgeTargets(super.visitAnnotation(name, desc))

        override fun visitArray(name: String?): AnnotationVisitor? = forgeTargets(super.visitArray(name))

        private fun mapTarget(target: String): String {
            val mappings = ForgeCompat.mappings()
            return when {
                // the vanilla call stays in place so Fabric mixins can target it, see GameRendererMixin
                target == FORGE_DRAW_SCREEN -> "L${mappings.mcpToRuntime("net/minecraft/client/gui/GuiScreen")};${mappings.srgToRuntime("func_73863_a")}(IIF)V"

                target == FORGE_FONT_COLOR -> "L${mappings.mcpToRuntime("net/minecraft/client/renderer/GlStateManager")};${mappings.srgToRuntime("func_179131_c")}(FFFF)V"

                target == FORGE_ITEM_STACK -> "<init>(L${mappings.mcpToRuntime("net/minecraft/item/Item")};II)V"

                target !in mappings.refmapKeys && SRG_NAME.matcher(target).lookingAt() -> mappings.mapReference(target)

                target.contains("net/minecraftforge/") || (target.contains("net/minecraft/") && target !in mappings.refmapKeys) -> mapMcpNames(target, mappings)

                else -> target
            }
        }

        // targets on Forge-added members are left out of refmaps, so their MCP class names are mapped here
        private fun mapMcpNames(target: String, mappings: Mappings): String {
            val classes = DESC_CLASS.matcher(target).replaceAll { Matcher.quoteReplacement("L${mappings.mcpToRuntime(it.group(1)) ?: it.group(1)};") }
            return SRG_NAME.matcher(classes).replaceAll { Matcher.quoteReplacement(mappings.srgToRuntime(it.group()) ?: it.group()) }
        }
    }

    private class HookVisitor(next: ClassVisitor) : ClassVisitor(Opcodes.ASM9, next) {
        val mappings: Mappings = ForgeCompat.mappings()
        val handshake = mappings.mcpToRuntime("net/minecraft/network/handshake/client/C00Handshake")
        val handshakeDesc = "(ILjava/lang/String;IL${mappings.mcpToRuntime("net/minecraft/network/EnumConnectionState")};"
        val simpleResourceManager = mappings.mcpToRuntime("net/minecraft/client/resources/SimpleReloadableResourceManager")
        val reloadableResourceManager = mappings.mcpToRuntime("net/minecraft/client/resources/IReloadableResourceManager")
        val spawnEgg = mappings.mcpToRuntime("net/minecraft/item/ItemMonsterPlacer")
        val creativeTab = mappings.mcpToRuntime("net/minecraft/creativetab/CreativeTabs")

        private var className: String? = null
        var mixinTarget: String? = null

        override fun visit(version: Int, access: Int, name: String, signature: String?, superName: String?, interfaces: Array<String>?) {
            className = name
            super.visit(version, access, name, signature, superName, interfaces)
        }

        override fun visitAnnotation(desc: String, visible: Boolean): AnnotationVisitor? {
            val next = super.visitAnnotation(desc, visible)
            return if (desc == MIXIN) MixinAnnotationVisitor(this, next) else next
        }

        fun outerInstance(owner: String?, name: String, desc: String): String {
            val target = mixinTarget
            if (target == null || owner != className || (!name.startsWith("this$") && "$owner/$name" !in mappings.capturedFields)) return name
            return mappings.fieldByDesc(target, desc) ?: name
        }

        override fun visitField(access: Int, name: String, desc: String, signature: String?, value: Any?): FieldVisitor? {
            val target = mixinTarget
            val mapped = outerInstance(className, name, desc)
            val dropFinal = target != null && value == null && (access and Opcodes.ACC_STATIC) != 0 && mappings.fieldDesc(target, mapped) == null
            return super.visitField(if (dropFinal) access and Opcodes.ACC_FINAL.inv() else access, mapped, desc, signature, value)
        }

        fun unique(owner: String?, name: String, desc: String): String {
            val target = mixinTarget
            if (target == null || owner != className || "$owner/$name" !in mappings.uniqueMethods || !mappings.hasMethod(target, name, desc)) return name
            return "$name\$forgecompat"
        }

        override fun visitMethod(access: Int, name: String, desc: String, signature: String?, exceptions: Array<String>?): MethodVisitor =
            HookedMethod(this, access, unique(className, name, desc), desc, signature, exceptions)

        fun accept(method: MethodNode) {
            val next = super.visitMethod(method.access, method.name, method.desc, method.signature, method.exceptions.toTypedArray())
            method.accept(HookMethodVisitor(this, next))
        }
    }

    private class MixinAnnotationVisitor(private val hooks: HookVisitor, next: AnnotationVisitor?) : AnnotationVisitor(Opcodes.ASM9, next) {
        override fun visitArray(key: String?): AnnotationVisitor = object : AnnotationVisitor(Opcodes.ASM9, super.visitArray(key)) {
            override fun visit(key: String?, value: Any) {
                if (hooks.mixinTarget == null) {
                    hooks.mixinTarget = if (value is Type) value.internalName else mappings().mcpToRuntime((value as String).replace('.', '/'))
                }
                super.visit(key, value)
            }
        }
    }

    private class HookedMethod(private val hooks: HookVisitor, access: Int, name: String, desc: String, signature: String?, exceptions: Array<String>?) :
        MethodNode(Opcodes.ASM9, access, name, desc, signature, exceptions) {
        override fun visitEnd() {
            if (hooks.mixinTarget != null && (access and Opcodes.ACC_PRIVATE) == 0 && (isOverwrite(visibleAnnotations) || isOverwrite(invisibleAnnotations))) {
                access = (access and Opcodes.ACC_PROTECTED.inv()) or Opcodes.ACC_PUBLIC
            }
            LegacyBytecode.apply(this)
            hooks.accept(this)
        }

        private fun isOverwrite(annotations: List<AnnotationNode>?): Boolean = annotations != null && annotations.any { it.desc == OVERWRITE }
    }

    private class HookMethodVisitor(private val hooks: HookVisitor, next: MethodVisitor?) : MethodVisitor(Opcodes.ASM9, next) {
        private val mappings = hooks.mappings
        private var extraStack = 0

        override fun visitAnnotation(desc: String, visible: Boolean): AnnotationVisitor? {
            val next = super.visitAnnotation(desc, visible)
            return if (desc.startsWith("Lorg/spongepowered/") || desc.startsWith("Lcom/llamalad7/")) forgeTargets(next) else next
        }

        override fun visitMaxs(maxStack: Int, maxLocals: Int) = super.visitMaxs(maxStack + extraStack, maxLocals)

        private fun pushDefault(type: Type) {
            when (type.sort) {
                Type.VOID -> {}
                Type.LONG -> super.visitInsn(Opcodes.LCONST_0)
                Type.FLOAT -> super.visitInsn(Opcodes.FCONST_0)
                Type.DOUBLE -> super.visitInsn(Opcodes.DCONST_0)
                Type.OBJECT, Type.ARRAY -> super.visitInsn(Opcodes.ACONST_NULL)
                else -> super.visitInsn(Opcodes.ICONST_0)
            }
        }

        override fun visitFieldInsn(opcode: Int, owner: String, name: String, desc: String) {
            if (opcode == Opcodes.GETFIELD && name == "eyeHeight" && desc == "F" && mappings.intToNotch.containsKey(owner)) {
                callHook("eyeHeight", "(Ljava/lang/Object;)F")
            } else if (opcode == Opcodes.GETFIELD && name == "delegate" && desc == "Lnet/minecraftforge/fml/common/registry/RegistryDelegate;") {
                callHook("delegate", "(Ljava/lang/Object;)$desc")
            } else {
                super.visitFieldInsn(opcode, owner, hooks.outerInstance(owner, name, desc), desc)
            }
        }

        override fun visitTypeInsn(opcode: Int, type: String) =
            super.visitTypeInsn(opcode, if (opcode == Opcodes.CHECKCAST && type == hooks.simpleResourceManager) hooks.reloadableResourceManager else type)

        private fun callHook(name: String, desc: String) = super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, name, desc, false)

        override fun visitMethodInsn(opcode: Int, owner: String, originalName: String, desc: String, itf: Boolean) {
            val name = hooks.unique(owner, originalName, desc)
            if (!hookJavaCall(opcode, owner, name, desc) && !hookMinecraftCall(opcode, owner, name, desc, itf) && !hookLibraryCall(opcode, owner, name, desc, itf)) {
                super.visitMethodInsn(opcode, owner, name, desc, itf)
            }
        }

        private fun hookJavaCall(opcode: Int, owner: String, name: String, desc: String): Boolean {
            when {
                opcode == Opcodes.INVOKESTATIC && owner == "java/lang/Class" && name == "forName" -> callHook(name, desc)

                opcode == Opcodes.INVOKEVIRTUAL && owner == "java/lang/Class" && name == "getDeclaredField" ->
                    callHook(name, "(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/reflect/Field;")

                opcode == Opcodes.INVOKEVIRTUAL && owner == "java/lang/Class" && name == "getDeclaredMethod" ->
                    callHook(name, "(Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;")

                opcode == Opcodes.INVOKEVIRTUAL && owner == "java/security/ProtectionDomain" && name == "getCodeSource" ->
                    callHook(name, "(Ljava/security/ProtectionDomain;)Ljava/security/CodeSource;")

                opcode == Opcodes.INVOKESTATIC && owner == "javax/swing/UIManager" && name == "setLookAndFeel" -> callHook(name, desc)

                else -> return false
            }
            return true
        }

        private fun hookMinecraftCall(opcode: Int, owner: String, name: String, desc: String, itf: Boolean): Boolean {
            when {
                opcode == Opcodes.INVOKEVIRTUAL && owner == hooks.simpleResourceManager ->
                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, hooks.reloadableResourceManager, name, desc, true)

                opcode == Opcodes.INVOKESPECIAL && owner == hooks.handshake && desc == hooks.handshakeDesc + "Z)V" -> {
                    super.visitInsn(Opcodes.POP)
                    super.visitMethodInsn(opcode, owner, name, hooks.handshakeDesc + ")V", itf)
                }

                (opcode == Opcodes.INVOKEVIRTUAL || opcode == Opcodes.INVOKEINTERFACE) && mappings.intToNotch.containsKey(owner) &&
                    "$name/${Type.getArgumentCount(desc)}" in Hooks.FORGE_METHODS && !desc.startsWith("(I)") ->
                    callHook(name, "(Ljava/lang/Object;" + desc.substring(1))

                opcode == Opcodes.INVOKESPECIAL && owner == hooks.creativeTab && name == "<init>" && desc == "(Ljava/lang/String;)V" -> {
                    callHook("nextCreativeTabId", "()I")
                    super.visitInsn(Opcodes.SWAP)
                    super.visitMethodInsn(opcode, owner, name, "(ILjava/lang/String;)V", itf)
                    extraStack = 1
                }

                opcode == Opcodes.INVOKESTATIC && owner == hooks.spawnEgg && name == "getEntityName" -> callHook(name, desc)

                else -> return false
            }
            return true
        }

        private fun hookLibraryCall(opcode: Int, owner: String, name: String, desc: String, itf: Boolean): Boolean {
            when {
                opcode == Opcodes.INVOKEVIRTUAL && owner == "com/google/common/reflect/ClassPath\$ClassInfo" && name == "load" ->
                    callHook("loadClassInfo", "(Lcom/google/common/reflect/ClassPath\$ClassInfo;)Ljava/lang/Class;")

                owner == "org/spongepowered/asm/mixin/Mixins" && name == "addConfiguration" && desc == "(Ljava/lang/String;)V" ->
                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "org/polyfrost/forgecompat/ForgeCompat", "addMixinConfig", desc, false)

                "$owner.$name" in DROPPED_MIXIN_CALLS -> {
                    for (arg in Type.getArgumentTypes(desc).reversedArray()) super.visitInsn(if (arg.size == 2) Opcodes.POP2 else Opcodes.POP)
                    if (opcode != Opcodes.INVOKESTATIC) super.visitInsn(Opcodes.POP)
                    pushDefault(Type.getReturnType(desc))
                }

                owner == "org/apache/logging/log4j/spi/LoggerContext" && name == "getLogger" && desc.endsWith(LOGGER_RETURN) ->
                    super.visitMethodInsn(opcode, owner, name, desc.replace(LOGGER_RETURN, ")Lorg/apache/logging/log4j/spi/ExtendedLogger;"), itf)

                else -> return false
            }
            return true
        }
    }
}
