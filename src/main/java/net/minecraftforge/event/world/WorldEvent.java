package net.minecraftforge.event.world;

import net.minecraft.world.level.Level;
import net.minecraftforge.fml.common.eventhandler.Event;

public class WorldEvent extends Event {
    public final Level world;

    public WorldEvent(Level world) {
        this.world = world;
    }

    public static class Load extends WorldEvent {
        public Load(Level world) {
            super(world);
        }
    }

    public static class Unload extends WorldEvent {
        public Unload(Level world) {
            super(world);
        }
    }

    public static class Save extends WorldEvent {
        public Save(Level world) {
            super(world);
        }
    }
}
