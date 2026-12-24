package org.polyfrost.forgecompat.mixin;

import net.minecraft.world.level.biome.Biome;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Biome.class)
public class BiomeMixin {
    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public int getWaterColorMultiplier() {
        return ((Biome) (Object) this).waterFogColor;
    }
}
