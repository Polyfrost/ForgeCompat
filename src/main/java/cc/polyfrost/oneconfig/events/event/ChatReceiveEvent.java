package cc.polyfrost.oneconfig.events.event;

import cc.polyfrost.oneconfig.libs.universal.ChatColor;
import net.minecraft.network.chat.Component;

public class ChatReceiveEvent extends CancellableEvent {
    public Component message;

    public ChatReceiveEvent(Component message) {
        this.message = message;
    }

    public String getFullyUnformattedMessage() {
        return ChatColor.Companion.stripControlCodes(message.getString());
    }
}
