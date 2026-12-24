package org.polyfrost.forgecompat

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.core.BlockPos
import net.minecraft.server.command.AbstractCommand
import net.minecraft.server.command.exception.CommandException
import net.minecraft.server.command.exception.IncorrectUsageException
import net.minecraft.server.command.source.CommandSource
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent
import net.minecraftforge.fml.common.gameevent.TickEvent

class ForgeCompatCommand : AbstractCommand() {
    private var pending: Screen? = null

    override fun getName(): String = "forgecompat"

    override fun getUsage(source: CommandSource): String = "/forgecompat config <modid>"

    override fun canUse(source: CommandSource): Boolean = true

    override fun run(source: CommandSource, args: Array<String>) {
        if (args.size != 2 || args[0] != "config") throw IncorrectUsageException(getUsage(source))
        val modid = args[1]
        try {
            val factory = ForgeCompat.guiFactory(modid)
                ?: throw CommandException("No config screen for $modid. Available: ${ForgeCompat.GUI_FACTORIES.keys}")
            val gui: Class<out Screen> = factory.mainConfigGuiClass() ?: throw CommandException("$modid has no config screen")
            pending = gui.getConstructor(Screen::class.java).newInstance(null)
        } catch (e: ReflectiveOperationException) {
            ForgeCompat.LOGGER.error("Failed to open config screen of {}", modid, e)
            throw CommandException("Failed to open config screen of $modid")
        }
    }

    @SubscribeEvent
    fun onTick(@Suppress("UNUSED_PARAMETER") event: TickEvent.ClientTickEvent) { // the event bus reads the parameter type
        if (pending == null) return
        Minecraft.getInstance().setScreen(pending)
        pending = null
    }

    override fun getSuggestions(source: CommandSource, args: Array<String>, pos: BlockPos?): List<String> =
        if (args.size == 2) suggestMatching(args, ForgeCompat.GUI_FACTORIES.keys) else listOf("config")
}
