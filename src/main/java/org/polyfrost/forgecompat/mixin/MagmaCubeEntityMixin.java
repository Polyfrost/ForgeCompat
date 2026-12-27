package org.polyfrost.forgecompat.mixin;

import net.minecraft.entity.living.mob.monster.MagmaCubeEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import org.polyfrost.forgecompat.Hooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MagmaCubeEntity.class)
public class MagmaCubeEntityMixin {
    @Inject(method = "jump", at = @At("TAIL"))
    private void forgecompat$jump(CallbackInfo ci) {
        MagmaCubeEntity entity = (MagmaCubeEntity) (Object) this;
        if (Hooks.isSceneWorld(entity.world)) return;
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(entity));
    }
}
