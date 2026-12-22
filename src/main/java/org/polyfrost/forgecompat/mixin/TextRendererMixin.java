package org.polyfrost.forgecompat.mixin;

import net.minecraft.client.gui.Font;
import org.jspecify.annotations.Nullable;
import org.polyfrost.forgecompat.RavenHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Font.class)
public abstract class TextRendererMixin {
    @ModifyVariable(method = {"drawLayer(Ljava/lang/String;Z)V", "getWidth(Ljava/lang/String;)I"}, at = @At("HEAD"), argsOnly = true)
    private @Nullable String forgecompat$ravenText(@Nullable String text) {
        return RavenHooks.text(text);
    }
}
