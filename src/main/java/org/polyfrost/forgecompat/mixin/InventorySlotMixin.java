package org.polyfrost.forgecompat.mixin;

import net.minecraft.inventory.slot.InventorySlot;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(InventorySlot.class)
public class InventorySlotMixin {
    @Shadow
    @Final
    private int id;

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public int getSlotIndex() {
        return id;
    }
}
