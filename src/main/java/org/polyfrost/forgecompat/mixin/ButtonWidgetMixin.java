package org.polyfrost.forgecompat.mixin;

import net.minecraft.client.gui.components.Button;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Button.class)
public abstract class ButtonWidgetMixin {
    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public int packedFGColour;
}
