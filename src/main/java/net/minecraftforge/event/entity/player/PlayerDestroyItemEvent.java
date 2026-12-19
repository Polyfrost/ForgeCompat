package net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class PlayerDestroyItemEvent extends PlayerEvent {
    public final ItemStack original;

    public PlayerDestroyItemEvent(Player player, ItemStack original) {
        super(player);
        this.original = original;
    }
}
