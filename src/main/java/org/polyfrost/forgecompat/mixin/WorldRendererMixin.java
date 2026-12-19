package org.polyfrost.forgecompat.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraftforge.client.IRenderHandler;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LevelRenderer.class)
public abstract class WorldRendererMixin {
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    private ClientLevel world;

    @WrapMethod(method = "renderSky(FI)V")
    private void forgecompat$inline$skyRenderer(float tickDelta, int anaglyphFilter, Operation<Void> original) {
        IRenderHandler renderer = world.dimension.getSkyRenderer();
        if (renderer != null) renderer.render(tickDelta, world, minecraft);
        else original.call(tickDelta, anaglyphFilter);
    }

    @WrapMethod(method = "renderClouds(FI)V")
    private void forgecompat$inline$cloudRenderer(float tickDelta, int anaglyphFilter, Operation<Void> original) {
        IRenderHandler renderer = world.dimension.getCloudRenderer();
        if (renderer != null) renderer.render(tickDelta, world, minecraft);
        else original.call(tickDelta, anaglyphFilter);
    }
}
