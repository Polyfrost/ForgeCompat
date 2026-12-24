package org.polyfrost.forgecompat.mixin.overwrite;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.entity.layer.ItemInHandLayer;
import net.minecraft.client.render.model.entity.HumanoidModel;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.polyfrost.forgecompat.OverwriteHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemInHandLayer.class)
public class ItemInHandLayerMixin {
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDisplayItemInHand()Lnet/minecraft/world/item/ItemStack;"))
    private @Nullable ItemStack forgecompat$silentHotbarItem(@Nullable ItemStack original, LivingEntity entity) {
        return OverwriteHooks.heldItem(entity, original);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/model/entity/HumanoidModel;translateRightArm(F)V"))
    private void forgecompat$blockingArm(HumanoidModel model, float scale, Operation<Void> original, LivingEntity entity, @Local ItemStack stack) {
        if (!(entity instanceof Player player) || (!player.isSwordBlocking() && !OverwriteHooks.forceBlocking(player, stack))) {
            original.call(model, scale);
            return;
        }
        original.call(model, 0.0325F);
        if (entity.isSneaking()) GlStateManager.translatef(-0.58F, 0.3F, -0.2F);
        else GlStateManager.translatef(-0.48F, 0.2F, -0.2F);
        GlStateManager.rotatef(-24390.0F, 137290.0F, -2009900.0F, -2054900.0F);
    }
}
