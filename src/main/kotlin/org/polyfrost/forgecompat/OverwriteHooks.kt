package org.polyfrost.forgecompat

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.player.LocalPlayer
import net.minecraft.item.SwordItem
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.lang.invoke.MethodType.methodType

object OverwriteHooks {
    private const val ROOT = "net.ccbluex.liquidbounce."
    private val RENDER_SLOT: MethodHandle
    private val KEEP_ITEM_ENABLED: MethodHandle
    private val KEEP_ITEM_IN_THIRD_PERSON: MethodHandle
    private val RENDER_BLOCKING: MethodHandle
    private val UNCP_BLOCKING: MethodHandle
    private val LOADING_CIRCLE: MethodHandle
    private val HIDE_ADDRESS: MethodHandle
    private val DRAW_FONT_40: MethodHandle
    private val DRAW_FONT_35: MethodHandle

    init {
        val void = Void.TYPE
        val boolean = Boolean::class.javaPrimitiveType
        val int = Int::class.javaPrimitiveType
        val float = Float::class.javaPrimitiveType
        val string = String::class.java
        val bool = methodType(boolean)
        val drawCentered = methodType(void, string, float, float, int, boolean)
        RENDER_SLOT = instance("utils.inventory.SilentHotbar", "renderSlot", methodType(int, boolean))
        KEEP_ITEM_ENABLED = instance("features.module.modules.render.SilentHotbarModule", "handleEvents", bool)
        KEEP_ITEM_IN_THIRD_PERSON = instance("features.module.modules.render.SilentHotbarModule", "getKeepItemInHandInThirdPerson", bool)
        RENDER_BLOCKING = instance("features.module.modules.combat.KillAura", "getRenderBlocking", bool)
        UNCP_BLOCKING = instance("features.module.modules.movement.NoSlow", "isUNCPBlocking", bool)
        LOADING_CIRCLE = instance("utils.render.RenderUtils", "drawLoadingCircle", methodType(void, float, float))
        HIDE_ADDRESS = instance("utils.client.ServerUtils", "hideSensitiveInformation", methodType(string, string))
        DRAW_FONT_40 = onField("ui.font.Fonts", "font40", "ui.font.GameFontRenderer", "drawCenteredString", drawCentered)
        DRAW_FONT_35 = onField("ui.font.Fonts", "font35", "ui.font.GameFontRenderer", "drawCenteredString", drawCentered)
    }

    private fun instance(owner: String, method: String, type: MethodType): MethodHandle = onField(owner, "INSTANCE", owner, method, type)

    private fun onField(owner: String, field: String, fieldType: String, method: String, type: MethodType): MethodHandle {
        val loader = OverwriteHooks::class.java.classLoader
        val target = Class.forName(ROOT + fieldType, false, loader)
        val lookup = MethodHandles.publicLookup()
        val getter = lookup.findStaticGetter(Class.forName(ROOT + owner, false, loader), field, target)
        return MethodHandles.collectArguments(lookup.findVirtual(target, method, type), 0, getter)
    }

    @JvmStatic
    fun heldItem(entity: LivingEntity, original: ItemStack?): ItemStack? {
        if (entity !is LocalPlayer) return original
        try {
            val keep = KEEP_ITEM_ENABLED.invokeExact() as Boolean && KEEP_ITEM_IN_THIRD_PERSON.invokeExact() as Boolean
            return entity.inventory.getItem(RENDER_SLOT.invokeExact(keep) as Int)
        } catch (t: Throwable) {
            throw IllegalStateException(t)
        }
    }

    @JvmStatic
    fun forceBlocking(entity: LivingEntity, stack: ItemStack): Boolean {
        if (entity !is LocalPlayer) return false
        try {
            return (stack.item is SwordItem && RENDER_BLOCKING.invokeExact() as Boolean) || UNCP_BLOCKING.invokeExact() as Boolean
        } catch (t: Throwable) {
            throw IllegalStateException(t)
        }
    }

    @JvmStatic
    fun drawConnecting(screen: Screen) {
        val centerX = screen.width / 2.0f
        val top = screen.height / 4.0f
        val server = Minecraft.getInstance().currentServer
        try {
            LOADING_CIRCLE.invokeExact(centerX, top + 70.0f)
            val address = if (server == null) "Unknown" else HIDE_ADDRESS.invokeExact(server.ip) as String
            DRAW_FONT_40.invokeExact("Connecting to", centerX, top + 110.0f, 0xFFFFFF, true)
            DRAW_FONT_35.invokeExact(address, centerX, top + 120.0f, 0x5281FB, true)
        } catch (t: Throwable) {
            throw IllegalStateException(t)
        }
    }
}
