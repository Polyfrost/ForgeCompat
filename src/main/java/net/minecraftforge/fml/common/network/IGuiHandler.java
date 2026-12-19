package net.minecraftforge.fml.common.network;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public interface IGuiHandler {
    Object getServerGuiElement(int id, Player player, Level world, int x, int y, int z);

    Object getClientGuiElement(int id, Player player, Level world, int x, int y, int z);
}
