package org.polyfrost.forgecompat

import com.google.common.reflect.ClassPath
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.sugar.ref.LocalRef
import net.minecraft.client.gui.components.Button
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.resources.sounds.SoundInstance
import net.minecraft.client.sound.SoundPool
import net.minecraft.client.sounds.SoundEngine
import net.minecraft.client.sounds.SoundManager
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.entity.Entities
import net.minecraft.entity.living.effect.StatusEffect
import net.minecraft.item.AxeItem
import net.minecraft.item.CreativeModeTab
import net.minecraft.item.PickaxeItem
import net.minecraft.item.ShovelItem
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.client.event.sound.PlaySoundEvent
import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.fml.common.registry.RegistryDelegate
import org.lwjgl.input.Mouse
import org.lwjgl.opengl.Display
import org.objectweb.asm.Type
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.nio.ByteBuffer
import java.nio.file.Path
import java.security.CodeSource
import java.security.ProtectionDomain
import java.util.Collections
import javax.swing.LookAndFeel
import javax.swing.UIManager
import java.lang.reflect.Array as ReflectArray

object Hooks {
    val FORGE_METHODS: Set<String> = setOf(
        "canRiderInteract/0", "getDisplayNameString/0", "shouldSpreadItems/0", "getRegistryName/0",
        "getDigSpeed/2", "getMetadata/1", "getToolClasses/1", "isSideSolid/3",
    )

    @Suppress("unused", "VarCouldBeVal") // stands in for Field.modifiers when Forge mods reflect on it, and they write to it
    private var modifiers = 0

    @Suppress("unused") // stands in for Mouse.buttons when Forge mods reflect on it
    private val mouseButtons: ByteBuffer = ByteBuffer.allocate(16)
    private var lookAndFeel: Any? = null
    private var buttonHeight: Field? = null

    @Volatile
    private var realWorld: ClientLevel? = null

    @JvmStatic
    fun forName(name: String?): Class<*> = Class.forName(runtimeClassName(name), true, Hooks::class.java.classLoader)

    @JvmStatic
    fun forName(name: String?, initialize: Boolean, loader: ClassLoader?): Class<*> = Class.forName(runtimeClassName(name), initialize, loader)

    @JvmStatic
    fun loadClassInfo(info: ClassPath.ClassInfo): Class<*> = try {
        info.load()
    } catch (original: IllegalStateException) {
        loadFromKnot(info, original)
    } catch (original: NoClassDefFoundError) {
        loadFromKnot(info, original)
    }

    private fun loadFromKnot(info: ClassPath.ClassInfo, original: Throwable): Class<*> {
        try {
            return Class.forName(info.name, false, Hooks::class.java.classLoader)
        } catch (e: ClassNotFoundException) {
            original.addSuppressed(e)
        } catch (e: LinkageError) {
            original.addSuppressed(e)
        }
        throw original
    }

    @JvmStatic
    @Suppress("PLATFORM_CLASS_MAPPED_TO_KOTLIN", "UNCHECKED_CAST") // Kotlin's Collection hides toArray, and arrayType is always an array of objects
    fun toArray(collection: Collection<*>, arrayType: Class<*>): Array<Any?> {
        val source = collection as java.util.Collection<Any?>
        return try {
            source.toArray(ReflectArray.newInstance(arrayType.componentType, collection.size) as Array<Any?>)
        } catch (_: ArrayStoreException) {
            // the elements don't fit the cast either, keep the old behaviour
            source.toArray()
        }
    }

    private fun runtimeClassName(name: String?): String? {
        if (name == null || !name.startsWith("net.minecraft.")) return name
        return ForgeCompat.mappings().mcpToRuntime(name.replace('.', '/'))?.replace('/', '.') ?: name
    }

    @JvmStatic
    fun deobfClass(notch: String): String {
        val m = ForgeCompat.mappings()
        val runtime = m.notchToInt[notch] ?: return mapNested(notch, ::deobfClass)
        return m.intToMcp[runtime] ?: notch
    }

    @JvmStatic
    fun obfClass(mcp: String): String {
        val m = ForgeCompat.mappings()
        val runtime = m.mcpToRuntime(mcp) ?: return mapNested(mcp, ::obfClass)
        return m.intToNotch[runtime] ?: mcp
    }

    private inline fun mapNested(name: String, mapper: (String) -> String): String {
        val i = name.lastIndexOf('$')
        return if (i < 0) name else mapper(name.substring(0, i)) + name.substring(i)
    }

    @JvmStatic
    fun obfedClasses(): Set<String> = Collections.unmodifiableSet(ForgeCompat.mappings().notchToInt.keys)

    @JvmStatic
    fun staticFieldType(oldOwner: String, oldName: String, newOwner: String, newName: String): String? =
        ForgeCompat.mappings().staticFieldType(oldOwner, oldName, newOwner, newName)

    @JvmStatic
    fun srgMethod(owner: String, name: String, desc: String): String {
        val m = ForgeCompat.mappings()
        val runtime = m.toInt.mapMethodName(owner, name, desc)
        return m.srgMethod(m.notchToInt[owner] ?: owner, runtime, m.toInt.mapMethodDesc(desc)) ?: name
    }

    @JvmStatic
    fun srgField(owner: String, name: String, desc: String?): String {
        val m = ForgeCompat.mappings()
        val fieldDesc = desc ?: m.notchFieldDesc(owner, name) ?: return name
        val runtime = m.toInt.mapFieldName(owner, name, fieldDesc)
        return m.srgField(m.notchToInt[owner] ?: owner, runtime, m.toInt.mapDesc(fieldDesc)) ?: name
    }

    @JvmStatic
    fun getDeclaredField(owner: Class<*>, name: String): Field {
        try {
            return owner.getDeclaredField(name)
        } catch (e: NoSuchFieldException) {
            val runtime = if (name.startsWith("field_")) ForgeCompat.mappings().srgToRuntime(name) else null
            if (runtime != null) return owner.getDeclaredField(runtime)
            if (owner == Field::class.java && name == "modifiers") return Hooks::class.java.getDeclaredField("modifiers")
            if (owner == Mouse::class.java && name == "buttons") return Hooks::class.java.getDeclaredField("mouseButtons")
            throw e
        }
    }

    // params is null when the caller passed null for the varargs
    @JvmStatic
    fun getDeclaredMethod(owner: Class<*>, name: String, params: Array<Class<*>>?): Method {
        val wanted = params ?: emptyArray()
        try {
            return owner.getDeclaredMethod(name, *wanted)
        } catch (e: NoSuchMethodException) {
            val mappings = ForgeCompat.mappings()
            val srg = mappings.srgMethodName(name) ?: throw e
            val internal = Type.getInternalName(owner)
            for (method in owner.declaredMethods) {
                if (method.parameterTypes.contentEquals(wanted) && srg == mappings.srgMethod(internal, method.name, Type.getMethodDescriptor(method))) return method
            }
            throw e
        }
    }

    @JvmStatic
    fun getCodeSource(domain: ProtectionDomain): CodeSource? {
        val source = domain.codeSource ?: return null
        val location = source.location ?: return source
        return try {
            val original = ForgeCompat.ORIGINAL_JARS[Path.of(location.toURI()).toAbsolutePath().normalize()]
            if (original == null) source else CodeSource(original.toUri().toURL(), source.codeSigners)
        } catch (_: Exception) {
            source
        }
    }

    @JvmStatic
    fun setLookAndFeel(laf: LookAndFeel?) {
        if (Display.isCreated()) UIManager.setLookAndFeel(laf) else lookAndFeel = laf
    }

    @JvmStatic
    fun setLookAndFeel(className: String?) {
        if (Display.isCreated()) UIManager.setLookAndFeel(className) else lookAndFeel = className
    }

    @JvmStatic
    fun applyLookAndFeel() {
        val laf = lookAndFeel ?: return
        lookAndFeel = null
        try {
            if (laf is LookAndFeel) UIManager.setLookAndFeel(laf) else UIManager.setLookAndFeel(laf as String)
        } catch (e: Exception) {
            ForgeCompat.LOGGER.error("Failed to set look and feel {}", laf, e)
        }
    }

    @JvmStatic
    fun nextCreativeTabId(): Int {
        val tabs = CreativeModeTab.ALL
        try {
            CreativeModeTab::class.java.getField(ForgeCompat.mappings().srgToRuntime("field_78032_a")).set(null, tabs.copyOf(tabs.size + 1))
        } catch (e: ReflectiveOperationException) {
            throw IllegalStateException("Failed to grow the creative tab array", e)
        }
        return tabs.size
    }

    // stands in for a Forge method, so the signature is fixed
    @Suppress("UNUSED_PARAMETER", "FunctionOnlyReturningConstant")
    @JvmStatic
    fun canRiderInteract(entity: Any?): Boolean = false

    @JvmStatic
    fun getDisplayNameString(player: Any): String = (player as Player).name

    // stands in for a Forge method, so the signature is fixed
    @Suppress("UNUSED_PARAMETER", "FunctionOnlyReturningConstant")
    @JvmStatic
    fun shouldSpreadItems(renderer: Any?): Boolean = true

    @JvmStatic
    fun getRegistryName(entry: Any): String? = registryKey(entry)?.toString()

    private fun registryKey(entry: Any): ResourceLocation? = if (entry is Block) Block.REGISTRY.getKey(entry) else Item.REGISTRY.getKey(entry as Item)

    @JvmStatic
    fun getDigSpeed(item: Any, stack: ItemStack, state: BlockState): Float = (item as Item).getMiningSpeed(stack, state.block)

    // stands in for a Forge method, so the signature is fixed
    @Suppress("UNUSED_PARAMETER")
    @JvmStatic
    fun getMetadata(item: Any?, stack: ItemStack): Int = stack.metadata

    // stands in for a Forge method, so the signature is fixed
    @Suppress("UNUSED_PARAMETER")
    @JvmStatic
    fun getToolClasses(item: Any?, stack: ItemStack?): Set<String> = when (item) {
        is PickaxeItem -> setOf("pickaxe")
        is AxeItem -> setOf("axe")
        is ShovelItem -> setOf("shovel")
        else -> emptySet()
    }

    @JvmStatic
    fun getEntityName(stack: ItemStack): String? = Entities.getKey(stack.metadata)

    @JvmStatic
    fun buttonHeight(button: Button): Int = try {
        val field = buttonHeight ?: Button::class.java.getDeclaredField(ForgeCompat.mappings().srgToRuntime("field_146121_g")).also {
            it.isAccessible = true
            buttonHeight = it
        }
        field.getInt(button)
    } catch (_: ReflectiveOperationException) {
        20
    }

    @JvmStatic
    fun nextPotionId(): Int {
        val effects = StatusEffect.BY_ID
        for (i in 1 until effects.size) if (effects[i] == null) return i
        error("No free potion ids left")
    }

    @JvmStatic
    fun delegate(entry: Any): RegistryDelegate<*> {
        val key = registryKey(entry)
        return object : RegistryDelegate<Any> {
            override fun get(): Any = entry

            override fun name(): String = key.toString()

            override fun getResourceName(): ResourceLocation? = key

            @Suppress("UNCHECKED_CAST") // Block and Item stand in for the delegate's Any type
            override fun type(): Class<Any> = (if (entry is Block) Block::class.java else Item::class.java) as Class<Any>
        }
    }

    @JvmStatic
    fun eyeHeight(entity: Any): Float = (entity as Entity).eyeHeight

    // stands in for a Forge method, so the signature is fixed
    @Suppress("UNUSED_PARAMETER")
    @JvmStatic
    fun isSideSolid(world: Any, pos: BlockPos, side: Direction?, defaultValue: Boolean): Boolean {
        val state: BlockState = (world as BlockGetter).getBlockState(pos) ?: return defaultValue
        return state.block.isCube
    }

    @JvmStatic
    fun isSceneWorld(world: Level?): Boolean = world != null && world.isClient && world !== realWorld

    @JvmStatic
    fun realWorld(): ClientLevel? = realWorld

    @JvmStatic
    fun setRealWorld(world: ClientLevel?) {
        realWorld = world
    }

    @JvmStatic
    fun postPlaySound(
        engine: SoundEngine,
        manager: SoundManager,
        location: ResourceLocation,
        original: Operation<SoundPool?>,
        sound: LocalRef<SoundInstance>,
        ci: CallbackInfo,
    ): SoundPool? {
        val pool = original.call(manager, location)
        val event = PlaySoundEvent(engine, sound.get(), pool?.category)
        MinecraftForge.EVENT_BUS.post(event)
        val result: SoundInstance? = event.result
        if (result == null) {
            ci.cancel()
            return pool
        }
        if (result === sound.get() && result.location == location) return pool
        sound.set(result)
        return original.call(manager, result.location)
    }
}
