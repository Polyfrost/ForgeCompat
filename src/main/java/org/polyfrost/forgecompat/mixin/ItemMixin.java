package org.polyfrost.forgecompat.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.world.entity.player.Player;
import net.minecraft.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Item.class)
public class ItemMixin {
    public boolean onItemUseFirst(ItemStack stack, Player player, Level world, BlockPos pos, Direction side, float hitX, float hitY, float hitZ) {
        return false;
    }

    public boolean doesSneakBypassUse(Level world, BlockPos pos, Player player) {
        return false;
    }

    public CreativeModeTab[] getCreativeTabs() {
        return new CreativeModeTab[]{((Item) (Object) this).getCreativeModeTab()};
    }

    public Font getFontRenderer(ItemStack stack) {
        return null;
    }

    public void setDamage(ItemStack stack, int damage) {
        stack.setDamage(damage);
    }

    public int getDamage(ItemStack stack) {
        return stack.getMetadata();
    }

    public boolean hasContainerItem(ItemStack stack) {
        return ((Item) (Object) this).hasRecipeRemainder();
    }

    public ItemStack getContainerItem(ItemStack stack) {
        Item remainder = ((Item) (Object) this).getRecipeRemainder();
        return remainder == null ? null : new ItemStack(remainder);
    }
}
