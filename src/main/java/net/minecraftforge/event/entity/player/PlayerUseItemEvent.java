package net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class PlayerUseItemEvent extends PlayerEvent {
    public final ItemStack item;
    public int duration;

    public PlayerUseItemEvent(Player player, ItemStack item, int duration) {
        super(player);
        this.item = item;
        this.duration = duration;
    }

    public static class Finish extends PlayerUseItemEvent {
        public ItemStack result;

        public Finish(Player player, ItemStack item, int duration, ItemStack result) {
            super(player, item, duration);
            this.result = result;
        }
    }
}
