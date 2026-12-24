package net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent;

public class PlayerEvent extends LivingEvent {
    public final Player entityPlayer;

    public PlayerEvent(Player player) {
        super(player);
        this.entityPlayer = player;
    }

    public static class StartTracking extends PlayerEvent {
        public final Entity target;

        public StartTracking(Player player, Entity target) {
            super(player);
            this.target = target;
        }
    }

    public static class StopTracking extends PlayerEvent {
        public final Entity target;

        public StopTracking(Player player, Entity target) {
            super(player);
            this.target = target;
        }
    }

    public static class Clone extends PlayerEvent {
        public final Player original;
        public final boolean wasDeath;

        public Clone(Player player, Player original, boolean wasDeath) {
            super(player);
            this.original = original;
            this.wasDeath = wasDeath;
        }
    }

    public static class NameFormat extends PlayerEvent {
        public final String username;
        public String displayname;

        public NameFormat(Player player, String username) {
            super(player);
            this.username = username;
            this.displayname = username;
        }
    }
}
