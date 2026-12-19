package net.minecraftforge.fml.common.registry;

import net.minecraft.resources.ResourceLocation;

public interface RegistryDelegate<T> {
    T get();

    String name();

    ResourceLocation getResourceName();

    Class<T> type();
}
