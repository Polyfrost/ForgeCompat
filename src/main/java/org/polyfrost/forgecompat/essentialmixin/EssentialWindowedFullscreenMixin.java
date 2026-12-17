package org.polyfrost.forgecompat.essentialmixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "gg.essential.handlers.WindowedFullscreenHandler", remap = false)
public class EssentialWindowedFullscreenMixin {
    @Inject(method = "toggleFullscreen(Z)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void forgecompat$usePylonFullscreen(boolean fullscreen, CallbackInfo ci) {
        ci.cancel();
    }
}
