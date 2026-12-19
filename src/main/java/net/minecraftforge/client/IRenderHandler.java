package net.minecraftforge.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

public abstract class IRenderHandler {
    public abstract void render(float partialTicks, ClientLevel world, Minecraft mc);
}
