package org.polyfrost.forgecompat.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public class ServerPlayerEntityMixin {
    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void forgecompat$death(DamageSource source, CallbackInfo ci) {
        if (MinecraftForge.EVENT_BUS.post(new LivingDeathEvent((ServerPlayer) (Object) this, source))) ci.cancel();
    }
}
