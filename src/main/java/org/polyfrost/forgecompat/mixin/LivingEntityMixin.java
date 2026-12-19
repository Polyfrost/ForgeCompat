package org.polyfrost.forgecompat.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import org.polyfrost.forgecompat.Hooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @WrapMethod(method = "tick")
    private void forgecompat$inline$livingUpdate(Operation<Void> original) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!Hooks.isSceneWorld(entity.world) && MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingUpdateEvent(entity))) return;
        original.call();
    }

    @Inject(method = "jump", at = @At("TAIL"))
    private void forgecompat$jump(CallbackInfo ci) {
        if (Hooks.isSceneWorld(((LivingEntity) (Object) this).world)) return;
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent((LivingEntity) (Object) this));
    }

    @WrapMethod(method = "die")
    private void forgecompat$death(DamageSource source, Operation<Void> original) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!Hooks.isSceneWorld(entity.world) && MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(entity, source))) return;
        original.call(source);
    }

    @WrapMethod(method = "applyDamage")
    private void forgecompat$hurt(DamageSource source, float amount, Operation<Void> original) {
        LivingEntity entity = (LivingEntity) (Object) this;
        boolean vanilla = Hooks.isSceneWorld(entity.world) || entity.isInvulnerable(source);
        float damage = vanilla ? amount : ForgeHooks.onLivingHurt(entity, source, amount);
        if (vanilla || damage > 0) original.call(source, damage);
    }

    @WrapMethod(method = "takeDamage")
    private boolean forgecompat$attacked(DamageSource source, float amount, Operation<Boolean> original) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!Hooks.isSceneWorld(entity.world) && MinecraftForge.EVENT_BUS.post(new LivingAttackEvent(entity, source, amount))) return false;
        return original.call(source, amount);
    }
}
