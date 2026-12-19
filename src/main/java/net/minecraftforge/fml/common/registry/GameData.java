package net.minecraftforge.fml.common.registry;

import net.minecraft.world.level.block.Block;
import net.minecraft.entity.living.effect.StatusEffect;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.registry.IdRegistry;

public class GameData {
    private static FMLControlledNamespacedRegistry<Block> blocks;
    private static FMLControlledNamespacedRegistry<Item> items;
    private static FMLControlledNamespacedRegistry<StatusEffect> potions;

    public static FMLControlledNamespacedRegistry<Block> getBlockRegistry() {
        if (blocks == null) blocks = new FMLControlledNamespacedRegistry<>(Block.REGISTRY);
        return blocks;
    }

    public static FMLControlledNamespacedRegistry<Item> getItemRegistry() {
        if (items == null) items = new FMLControlledNamespacedRegistry<>(Item.REGISTRY);
        return items;
    }

    public static FMLControlledNamespacedRegistry<StatusEffect> getPotionRegistry() {
        if (potions == null) {
            IdRegistry<ResourceLocation, StatusEffect> registry = new IdRegistry<>();
            for (ResourceLocation key : StatusEffect.getKeys()) {
                StatusEffect effect = StatusEffect.get(key.toString());
                if (effect != null) registry.register(effect.id, key, effect);
            }
            potions = new FMLControlledNamespacedRegistry<>(registry);
        }
        return potions;
    }
}
