package net.minecraftforge.event.world;

import net.minecraft.world.level.chunk.LevelChunk;

public class ChunkEvent extends WorldEvent {
    private final LevelChunk chunk;

    public ChunkEvent(LevelChunk chunk) {
        super(chunk.getWorld());
        this.chunk = chunk;
    }

    public LevelChunk getChunk() {
        return chunk;
    }

    public static class Load extends ChunkEvent {
        public Load(LevelChunk chunk) {
            super(chunk);
        }
    }

    public static class Unload extends ChunkEvent {
        public Unload(LevelChunk chunk) {
            super(chunk);
        }
    }
}
