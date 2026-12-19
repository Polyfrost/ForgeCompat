package net.minecraftforge.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.common.eventhandler.Cancelable;
import net.minecraftforge.fml.common.eventhandler.Event;

@Cancelable
public class ServerChatEvent extends Event {
    public final String message, username;
    public final ServerPlayer player;
    public Component component;

    public ServerChatEvent(ServerPlayer player, String message, Component component) {
        this.message = message;
        this.player = player;
        this.username = player.getName();
        this.component = component;
    }
}
