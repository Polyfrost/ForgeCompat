package org.polyfrost.forgecompat.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.world.entity.player.Player;
import net.minecraft.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Item.class)
public class ItemMixin {
    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public boolean onItemUseFirst(ItemStack stack, Player player, Level world, BlockPos pos, Direction side, float hitX, float hitY, float hitZ) {
        return false;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public boolean doesSneakBypassUse(Level world, BlockPos pos, Player player) {
        return false;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public CreativeModeTab[] getCreativeTabs() {
        return new CreativeModeTab[]{((Item) (Object) this).getCreativeModeTab()};
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public @Nullable Font getFontRenderer(ItemStack stack) {
        return null;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public void setDamage(ItemStack stack, int damage) {
        stack.setDamage(damage);
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public int getDamage(ItemStack stack) {
        return stack.getMetadata();
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public boolean hasContainerItem(ItemStack stack) {
        return ((Item) (Object) this).hasRecipeRemainder();
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public @Nullable ItemStack getContainerItem(ItemStack stack) {
        Item remainder = ((Item) (Object) this).getRecipeRemainder();
        return remainder == null ? null : new ItemStack(remainder);
    }
}
