package net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class EntityInteractEvent extends PlayerEvent {
    public final Entity target;

    public EntityInteractEvent(Player player, Entity target) {
        super(player);
        this.target = target;
    }
}
