package org.polyfrost.forgecompat.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.server.ServerPlayerInteractionManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ServerPlayerInteractionManager.class)
public class ServerPlayerInteractionManagerMixin {
    @Shadow
    public Level world;
    @Shadow
    public ServerPlayer player;

    @WrapMethod(method = "startMiningBlock")
    private void forgecompat$leftClickBlock(BlockPos pos, Direction face, Operation<Void> original) {
        if (MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent(player, PlayerInteractEvent.Action.LEFT_CLICK_BLOCK, pos, face, world))) {
            player.connection.sendPacket(new BlockUpdateS2CPacket(world, pos));
        } else {
            original.call(pos, face);
        }
    }

    @WrapMethod(method = "useBlock")
    private boolean forgecompat$rightClickBlock(Player player, Level world, @Nullable ItemStack stack, BlockPos pos, Direction face, float dx, float dy, float dz, Operation<Boolean> original) {
        if (MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent(player, PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK, pos, face, world))) {
            ((ServerPlayer) player).connection.sendPacket(new BlockUpdateS2CPacket(world, pos));
            return false;
        }
        return original.call(player, world, stack, pos, face, dx, dy, dz);
    }
}
