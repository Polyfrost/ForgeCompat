package org.polyfrost.forgecompat.mixin;

import net.minecraft.client.gui.components.Button;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Button.class)
public abstract class ButtonWidgetMixin {
    public int packedFGColour;
}
