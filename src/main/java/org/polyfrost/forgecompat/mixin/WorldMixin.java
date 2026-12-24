package org.polyfrost.forgecompat.mixin;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import org.polyfrost.forgecompat.Hooks;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public class WorldMixin {
    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void forgecompat$entityJoin(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        Level world = (Level) (Object) this;
        if (!Hooks.isSceneWorld(world) && MinecraftForge.EVENT_BUS.post(new EntityJoinWorldEvent(entity, world)) && !(entity instanceof Player)) cir.setReturnValue(false);
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public float getSunBrightnessFactor(float tickDelta) {
        Level world = (Level) (Object) this;
        float f = 1.0F - (Mth.cos(world.getTimeOfDay(tickDelta) * (float) Math.PI * 2.0F) * 2.0F + 0.5F);
        f = Mth.clamp(f, 0.0F, 1.0F);
        f = 1.0F - f;
        f = (float) (f * (1.0D - world.getRainLevel(tickDelta) * 5.0F / 16.0D));
        f = (float) (f * (1.0D - world.getThunderLevel(tickDelta) * 5.0F / 16.0D));
        return f;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public boolean isSideSolid(BlockPos pos, Direction side) {
        return isSideSolid(pos, side, false);
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public boolean isSideSolid(BlockPos pos, Direction side, boolean defaultValue) {
        Level world = (Level) (Object) this;
        if (!world.isChunkLoaded(pos, false)) return defaultValue;
        return world.getBlockState(pos).getBlock().isCube();
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public void markAndNotifyBlock(BlockPos pos, LevelChunk chunk, BlockState oldState, BlockState newState, int flags) {
        Level world = (Level) (Object) this;
        if ((flags & 2) != 0 && (!world.isClient || (flags & 4) == 0)) world.notifyBlockChanged(pos);
        if (!world.isClient && (flags & 1) != 0) world.onBlockChanged(pos, oldState.getBlock());
    }
}
