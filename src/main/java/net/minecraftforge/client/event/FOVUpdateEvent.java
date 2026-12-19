package net.minecraftforge.client.event;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.common.eventhandler.Event;

public class FOVUpdateEvent extends Event {
    public final Player entity;
    public final float fov;
    public float newfov;

    public FOVUpdateEvent(Player entity, float fov) {
        this.entity = entity;
        this.fov = fov;
        this.newfov = fov;
    }
}
