package org.polyfrost.forgecompat.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Block.class)
public class BlockMixin {
    public boolean isLadder(WorldView world, BlockPos pos, LivingEntity entity) {
        Object block = this;
        return block == Blocks.LADDER || block == Blocks.VINE;
    }

    public boolean hasTileEntity(BlockState state) {
        return ((Block) (Object) this).hasBlockEntity();
    }

    public boolean isAir(WorldView world, BlockPos pos) {
        return ((Block) (Object) this).getMaterial() == Material.AIR;
    }

    public int getLightValue(WorldView world, BlockPos pos) {
        return ((Block) (Object) this).getLight();
    }
}
