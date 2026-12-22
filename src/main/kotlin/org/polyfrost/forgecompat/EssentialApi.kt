package org.polyfrost.forgecompat

import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.core.BlockPos
import net.minecraft.server.command.AbstractCommand
import net.minecraft.server.command.source.CommandSource
import net.minecraft.text.LiteralText
import net.minecraftforge.client.ClientCommandHandler
import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent
import net.minecraftforge.fml.common.gameevent.TickEvent
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import java.util.function.Consumer

object EssentialApi {
    @Volatile
    private var opening = false

    @Volatile
    private var pending: Screen? = null

    init {
        MinecraftForge.EVENT_BUS.register(this)
    }

    @JvmStatic
    fun open(screen: Any?) {
        pending = screen as Screen?
        opening = true
    }

    @JvmStatic
    fun screen(): Any? = Minecraft.getInstance().screen

    @JvmStatic
    @Suppress("DEPRECATION") // the replacement is experimental and missing from older OneConfig releases
    fun notify(title: String, message: String, seconds: Float, onClick: Runnable?) {
        if (FabricLoader.getInstance().isModLoaded("oneconfig")) {
            val builder = Notifications.builder(title, message).duration(seconds * 1000)
            if (onClick != null) builder.onClick(onClick)
            builder.send()
        } else {
            Minecraft.getInstance().gui.chat.addMessage(LiteralText("$title: $message"))
        }
    }

    @JvmStatic
    fun registerCommand(name: String, handler: Consumer<Array<String>>) {
        ClientCommandHandler.instance.register(
            object : AbstractCommand() {
                override fun getName(): String = name

                override fun getUsage(source: CommandSource): String = "/$name"

                override fun canUse(source: CommandSource): Boolean = true

                override fun run(source: CommandSource, args: Array<String>) = handler.accept(args)

                override fun getSuggestions(source: CommandSource, args: Array<String>, pos: BlockPos?): List<String>? = null
            },
        )
    }

    @SubscribeEvent
    fun onTick(@Suppress("UNUSED_PARAMETER") event: TickEvent.ClientTickEvent) { // the event bus reads the parameter type
        if (!opening) return
        opening = false
        Minecraft.getInstance().setScreen(pending)
    }
}
