package org.polyfrost.forgecompat.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.sound.SoundPool;
import net.minecraft.client.sound.instance.SoundInstance;
import net.minecraft.client.sound.system.SoundManager;
import net.minecraft.resource.Identifier;
import org.polyfrost.forgecompat.Hooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "io.github.moehreag.soundfix.sounds.SoundEngine")
public class SoundFixEngineMixin {
    @WrapOperation(method = "play", remap = false, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sound/system/SoundManager;get(Lnet/minecraft/resource/Identifier;)Lnet/minecraft/client/sound/SoundPool;", remap = true))
    private SoundPool forgecompat$playSound(SoundManager manager, Identifier location, Operation<SoundPool> original, @Local(argsOnly = true) LocalRef<SoundInstance> sound, @Cancellable CallbackInfo ci) {
        return Hooks.postPlaySound(((SoundManagerAccessor) manager).getEngine(), manager, location, original, sound, ci);
    }
}
