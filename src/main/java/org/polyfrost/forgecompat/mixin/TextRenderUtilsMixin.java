package org.polyfrost.forgecompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.components.ComponentRenderUtils;
import org.jspecify.annotations.Nullable;
import org.polyfrost.forgecompat.RavenHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ComponentRenderUtils.class)
public class TextRenderUtilsMixin {
    @ModifyExpressionValue(method = "wrapText", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getContent()Ljava/lang/String;"))
    private static @Nullable String forgecompat$ravenText(String text) {
        return RavenHooks.text(text);
    }
}
