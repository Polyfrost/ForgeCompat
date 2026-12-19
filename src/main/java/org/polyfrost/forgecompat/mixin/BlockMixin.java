package org.polyfrost.forgecompat.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.block.material.Material;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Block.class)
public class BlockMixin {
    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    @SuppressWarnings("ReferenceEquality") // registry objects compare by identity
    public boolean isLadder(BlockGetter world, BlockPos pos, LivingEntity entity) {
        Object block = this;
        return block == Blocks.LADDER || block == Blocks.VINE;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public boolean hasTileEntity(BlockState state) {
        return ((Block) (Object) this).hasBlockEntity();
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    @SuppressWarnings("ReferenceEquality") // registry objects compare by identity
    public boolean isAir(BlockGetter world, BlockPos pos) {
        return ((Block) (Object) this).getMaterial() == Material.AIR;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public int getLightValue(BlockGetter world, BlockPos pos) {
        return ((Block) (Object) this).getLight();
    }
}
