package org.polyfrost.forgecompat.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.sound.SoundPool;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceLocation;
import org.jspecify.annotations.Nullable;
import org.polyfrost.forgecompat.Hooks;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "io.github.moehreag.soundfix.sounds.SoundEngine")
public class SoundFixEngineMixin {
    @AllowInjector.CancellableInject(reason = "PlaySoundEvent cancels mid-method after the engine's checks, as Forge's patch does")
    @WrapOperation(method = "play", remap = false, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundManager;get(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/sound/SoundPool;", remap = true))
    private @Nullable SoundPool forgecompat$playSound(SoundManager manager, ResourceLocation location, Operation<SoundPool> original, @Local(argsOnly = true) LocalRef<SoundInstance> sound, @Cancellable CallbackInfo ci) {
        return Hooks.postPlaySound(manager.engine, manager, location, original, sound, ci);
    }
}
