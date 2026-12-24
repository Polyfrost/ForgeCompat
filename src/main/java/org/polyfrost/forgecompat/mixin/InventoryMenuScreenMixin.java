package org.polyfrost.forgecompat.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.inventory.slot.InventorySlot;
import org.jspecify.annotations.Nullable;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(AbstractContainerScreen.class)
public class InventoryMenuScreenMixin {
    @Shadow
    private InventorySlot hoveredSlot;

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public @Nullable InventorySlot getSlotUnderMouse() {
        return hoveredSlot;
    }
}
