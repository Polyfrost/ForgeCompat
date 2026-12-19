package net.minecraftforge.client.event;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraftforge.fml.common.eventhandler.Event;

public class RenderWorldLastEvent extends Event {
    public final LevelRenderer context;
    public final float partialTicks;

    public RenderWorldLastEvent(LevelRenderer context, float partialTicks) {
        this.context = context;
        this.partialTicks = partialTicks;
    }
}
