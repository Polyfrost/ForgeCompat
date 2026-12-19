package org.polyfrost.forgecompat.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ItemStack.class)
public class ItemStackMixin {
    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public NbtCompound serializeNBT() {
        return ((ItemStack) (Object) this).writeNbt(new NbtCompound());
    }

    @Inject(method = "getTooltip", at = @At("RETURN"))
    private void forgecompat$tooltip(Player player, boolean advanced, CallbackInfoReturnable<List<String>> cir) {
        MinecraftForge.EVENT_BUS.post(new ItemTooltipEvent(player, (ItemStack) (Object) this, cir.getReturnValue(), advanced));
    }
}
