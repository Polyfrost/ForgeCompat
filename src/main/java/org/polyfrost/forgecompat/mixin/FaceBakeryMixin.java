package org.polyfrost.forgecompat.mixin;

import net.minecraft.client.render.model.block.BakedQuad;
import net.minecraft.client.render.model.block.FaceBakery;
import net.minecraftforge.client.ForgeHooksClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FaceBakery.class)
public class FaceBakeryMixin {
    @Inject(method = "bakeQuad", at = @At("RETURN"))
    private void forgecompat$fillNormal(CallbackInfoReturnable<BakedQuad> cir) {
        BakedQuad quad = cir.getReturnValue();
        ForgeHooksClient.fillNormal(quad.getVertices(), quad.getFace());
    }
}
