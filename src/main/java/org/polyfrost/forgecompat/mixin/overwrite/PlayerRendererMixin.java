package org.polyfrost.forgecompat.mixin.overwrite;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.render.entity.PlayerRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.item.UseAction;
import org.jspecify.annotations.Nullable;
import org.polyfrost.forgecompat.OverwriteHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerRenderer.class)
public class PlayerRendererMixin {
    @ModifyExpressionValue(method = "setModelStatus", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;getSelectedItem()Lnet/minecraft/world/item/ItemStack;"))
    private @Nullable ItemStack forgecompat$silentHotbarItem(@Nullable ItemStack original, AbstractClientPlayer entity) {
        return OverwriteHooks.heldItem(entity, original);
    }

    @ModifyExpressionValue(method = "setModelStatus", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;getItemUseTimer()I"))
    private int forgecompat$forceBlockingPose(int original, AbstractClientPlayer entity, @Local ItemStack stack) {
        return original <= 0 && OverwriteHooks.forceBlocking(entity, stack) ? 1 : original;
    }

    @ModifyExpressionValue(method = "setModelStatus", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getUseAction()Lnet/minecraft/item/UseAction;"))
    private UseAction forgecompat$forceBlockingAction(UseAction original, AbstractClientPlayer entity, @Local ItemStack stack) {
        return OverwriteHooks.forceBlocking(entity, stack) ? UseAction.BLOCK : original;
    }
}
