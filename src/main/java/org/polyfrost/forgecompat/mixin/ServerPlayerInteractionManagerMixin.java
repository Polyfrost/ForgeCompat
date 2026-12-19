package org.polyfrost.forgecompat.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.server.ServerPlayerInteractionManager;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerInteractionManager.class)
public class ServerPlayerInteractionManagerMixin {
    @Shadow
    public Level world;
    @Shadow
    public ServerPlayerEntity player;

    @Inject(method = "startMiningBlock", at = @At("HEAD"), cancellable = true)
    private void forgecompat$leftClickBlock(BlockPos pos, Direction face, CallbackInfo ci) {
        if (MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent(player, PlayerInteractEvent.Action.LEFT_CLICK_BLOCK, pos, face, world))) {
            player.networkHandler.sendPacket(new BlockUpdateS2CPacket(world, pos));
            ci.cancel();
        }
    }

    @Inject(method = "useBlock", at = @At("HEAD"), cancellable = true)
    private void forgecompat$rightClickBlock(Player player, Level world, ItemStack stack, BlockPos pos, Direction face, float dx, float dy, float dz, CallbackInfoReturnable<Boolean> cir) {
        if (MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent(player, PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK, pos, face, world))) {
            ((ServerPlayerEntity) player).networkHandler.sendPacket(new BlockUpdateS2CPacket(world, pos));
            cir.setReturnValue(false);
        }
    }
}
