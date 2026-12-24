package net.minecraftforge.fml.client.registry;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.KeyMapping;

import java.util.Arrays;

public class ClientRegistry {
    public static void registerKeyBinding(KeyMapping key) {
        Options options = Minecraft.getInstance().options;
        options.keyMappings = Arrays.copyOf(options.keyMappings, options.keyMappings.length + 1);
        options.keyMappings[options.keyMappings.length - 1] = key;
    }
}
