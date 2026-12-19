package org.polyfrost.forgecompat.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.living.effect.StatusEffect;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(StatusEffect.class)
public class StatusEffectMixin {
    public boolean shouldRender(MobEffectInstance effect) {
        return true;
    }

    public boolean shouldRenderInvText(MobEffectInstance effect) {
        return true;
    }

    public boolean shouldRenderHUD(MobEffectInstance effect) {
        return true;
    }

    public void renderInventoryEffect(int x, int y, MobEffectInstance effect, Minecraft mc) {
    }

    public void renderHUDEffect(int x, int y, MobEffectInstance effect, Minecraft mc, float alpha) {
    }
}
