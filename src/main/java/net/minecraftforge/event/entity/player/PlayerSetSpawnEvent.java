package net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraftforge.fml.common.eventhandler.Cancelable;

@Cancelable
public class PlayerSetSpawnEvent extends PlayerEvent {
    public final BlockPos newSpawn;
    public final boolean forced;

    public PlayerSetSpawnEvent(Player player, BlockPos newSpawn, boolean forced) {
        super(player);
        this.newSpawn = newSpawn;
        this.forced = forced;
    }
}
