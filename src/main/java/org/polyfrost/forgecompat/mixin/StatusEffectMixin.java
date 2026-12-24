package org.polyfrost.forgecompat.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.living.effect.StatusEffect;
import net.minecraft.world.effect.MobEffectInstance;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(StatusEffect.class)
public class StatusEffectMixin {
    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public boolean shouldRender(MobEffectInstance effect) {
        return true;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public boolean shouldRenderInvText(MobEffectInstance effect) {
        return true;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public boolean shouldRenderHUD(MobEffectInstance effect) {
        return true;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public void renderInventoryEffect(int x, int y, MobEffectInstance effect, Minecraft mc) {
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public void renderHUDEffect(int x, int y, MobEffectInstance effect, Minecraft mc, float alpha) {
    }
}
