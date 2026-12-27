package cc.polyfrost.oneconfig.events.event;

import net.minecraft.network.protocol.Packet;

public class SendPacketEvent extends CancellableEvent {
    public final Packet<?> packet;

    public SendPacketEvent(Packet<?> packet) {
        this.packet = packet;
    }
}
