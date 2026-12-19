package org.polyfrost.forgecompat.mixin;

import net.minecraft.client.entity.living.player.ClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerRenderer;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.MinecraftForge;
import org.polyfrost.forgecompat.Hooks;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public class PlayerRendererMixin {
    @WrapMethod(method = "render(Lnet/minecraft/client/entity/living/player/ClientPlayerEntity;DDDFF)V")
    private void forgecompat$inline$renderPre(ClientPlayerEntity player, double x, double y, double z, float yaw, float tickDelta, Operation<Void> original) {
        if (MinecraftForge.EVENT_BUS.hasListeners(RenderPlayerEvent.Pre.class) && !Hooks.isSceneWorld(player.world)
                && MinecraftForge.EVENT_BUS.post(new RenderPlayerEvent.Pre(player, (PlayerRenderer) (Object) this, tickDelta, x, y, z)))
            return;
        original.call(player, x, y, z, yaw, tickDelta);
    }

    @Inject(method = "render(Lnet/minecraft/client/entity/living/player/ClientPlayerEntity;DDDFF)V", at = @At("TAIL"))
    private void forgecompat$renderPost(ClientPlayerEntity player, double x, double y, double z, float yaw, float tickDelta, CallbackInfo ci) {
        if (!MinecraftForge.EVENT_BUS.hasListeners(RenderPlayerEvent.Post.class) || Hooks.isSceneWorld(player.world)) return;
        MinecraftForge.EVENT_BUS.post(new RenderPlayerEvent.Post(player, (PlayerRenderer) (Object) this, tickDelta, x, y, z));
    }
}
