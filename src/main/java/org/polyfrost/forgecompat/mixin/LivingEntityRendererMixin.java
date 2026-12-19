package org.polyfrost.forgecompat.mixin;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import org.polyfrost.forgecompat.Hooks;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin<T extends LivingEntity> {
    @WrapMethod(method = "renderNameTag(Lnet/minecraft/world/entity/LivingEntity;DDD)V")
    private void forgecompat$inline$specialsPre(LivingEntity entity, double x, double y, double z, Operation<Void> original) {
        if (MinecraftForge.EVENT_BUS.hasListeners(RenderLivingEvent.Specials.Pre.class) && !Hooks.isSceneWorld(entity.world)
                && MinecraftForge.EVENT_BUS.post(new RenderLivingEvent.Specials.Pre<>(entity, forgecompat$renderer(), x, y, z)))
            return;
        original.call(entity, x, y, z);
    }

    @Inject(method = "renderNameTag(Lnet/minecraft/world/entity/LivingEntity;DDD)V", at = @At("TAIL"))
    private void forgecompat$specialsPost(LivingEntity entity, double x, double y, double z, CallbackInfo ci) {
        if (!MinecraftForge.EVENT_BUS.hasListeners(RenderLivingEvent.Specials.Post.class) || Hooks.isSceneWorld(entity.world)) return;
        MinecraftForge.EVENT_BUS.post(new RenderLivingEvent.Specials.Post<>(entity, forgecompat$renderer(), x, y, z));
    }

    @Unique
    @SuppressWarnings("unchecked") // the mixin's T is the target's T
    private LivingEntityRenderer<T> forgecompat$renderer() {
        return (LivingEntityRenderer<T>) (Object) this;
    }
}
