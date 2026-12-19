package org.polyfrost.forgecompat.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.inventory.slot.InventorySlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(AbstractContainerScreen.class)
public class InventoryMenuScreenMixin {
    @Shadow
    private InventorySlot hoveredSlot;

    public InventorySlot getSlotUnderMouse() {
        return hoveredSlot;
    }
}
