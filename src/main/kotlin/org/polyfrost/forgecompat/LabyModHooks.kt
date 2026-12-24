package org.polyfrost.forgecompat

import net.minecraft.client.gui.screens.TitleScreen
import net.minecraftforge.client.event.GuiOpenEvent
import java.lang.reflect.AccessibleObject

object LabyModHooks {
    private var done = false

    @JvmStatic
    fun afterGuiOpenEvent() {
        if (done || !ForgeCompat.modsInitialized()) return
        try {
            val labyMod = Class.forName("net.labymod.main.LabyMod", false, LabyModHooks::class.java.classLoader)
            val instance = labyMod.getMethod("getInstance").invoke(null) ?: return
            val listener = labyMod.getMethod("getGuiOpenListener").invoke(instance) ?: return
            done = true
            val type = listener.javaClass
            val replaced = type.getDeclaredField("replacedThings")
            val mainMenu = type.getDeclaredField("mainMenu")
            val lastScreen = type.getDeclaredField("lastScreen")
            AccessibleObject.setAccessible(arrayOf(replaced, mainMenu, lastScreen), true)
            if (replaced.getBoolean(listener)) return
            val menu = mainMenu.get(listener)
            val last = lastScreen.get(listener)
            try {
                type.getMethod("onGuiOpen", GuiOpenEvent::class.java).invoke(listener, GuiOpenEvent(TitleScreen()))
            } finally {
                mainMenu.set(listener, menu)
                lastScreen.set(listener, last)
            }
        } catch (_: ClassNotFoundException) {
            done = true
        } catch (e: ReflectiveOperationException) {
            fail(e)
        } catch (e: LinkageError) {
            fail(e)
        }
    }

    private fun fail(cause: Throwable) {
        done = true
        ForgeCompat.LOGGER.warn("Failed to set up LabyMod cosmetics", cause)
    }
}
