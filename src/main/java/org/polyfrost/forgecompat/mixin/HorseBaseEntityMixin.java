package org.polyfrost.forgecompat.mixin;

import net.minecraft.entity.living.mob.passive.animal.HorseBaseEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import org.objectweb.asm.Opcodes;
import org.polyfrost.forgecompat.Hooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HorseBaseEntity.class)
public class HorseBaseEntityMixin {
    // a ridden horse jumps here rather than in jump()
    @Inject(method = "moveRelative(FF)V", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/living/mob/passive/animal/HorseBaseEntity;jumpStrength:F", opcode = Opcodes.PUTFIELD, ordinal = 0, shift = At.Shift.AFTER))
    private void forgecompat$jump(float sideways, float forward, CallbackInfo ci) {
        HorseBaseEntity entity = (HorseBaseEntity) (Object) this;
        if (Hooks.isSceneWorld(entity.world)) return;
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(entity));
    }
}
