package net.minecraftforge.client.event;

import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.common.eventhandler.Cancelable;
import net.minecraftforge.fml.common.eventhandler.Event;

@Cancelable
public class ClientChatReceivedEvent extends Event {
    public Component message;
    public final byte type;

    public ClientChatReceivedEvent(byte type, Component message) {
        this.type = type;
        this.message = message;
    }
}
