package net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.common.eventhandler.Cancelable;
import net.minecraftforge.fml.common.eventhandler.Event;

@Cancelable
public class PlayerInteractEvent extends PlayerEvent {
    public final Action action;
    public final Level world;
    public final BlockPos pos;
    public final Direction face;
    public Event.Result useBlock = Event.Result.DEFAULT;
    public Event.Result useItem = Event.Result.DEFAULT;

    public PlayerInteractEvent(Player player, Action action, BlockPos pos, Direction face, Level world) {
        super(player);
        this.action = action;
        this.pos = pos;
        this.face = face;
        this.world = world;
    }

    public enum Action {
        RIGHT_CLICK_AIR, RIGHT_CLICK_BLOCK, LEFT_CLICK_BLOCK
    }
}
