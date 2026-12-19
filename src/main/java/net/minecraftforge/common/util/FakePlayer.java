package net.minecraftforge.common.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerPlayerInteractionManager;
import net.minecraft.server.entity.living.player.ServerPlayerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;

public class FakePlayer extends ServerPlayerEntity {
    public FakePlayer(ServerLevel world, GameProfile name) {
        super(MinecraftServer.getInstance(), world, name, new ServerPlayerInteractionManager(world));
    }

    @Override
    public void sendMessage(Component message) {
    }

    @Override
    public void tick() {
    }
}
