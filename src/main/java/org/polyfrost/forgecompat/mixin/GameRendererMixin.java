package org.polyfrost.forgecompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.IRenderHandler;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import org.polyfrost.forgecompat.ForgeDimension;
import org.polyfrost.forgecompat.Hooks;
import org.polyfrost.forgecompat.RavenHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow
    private Minecraft minecraft;
    @Shadow
    private float fogRed;
    @Shadow
    private float fogGreen;
    @Shadow
    private float fogBlue;
    @Shadow
    private float renderDistance;

    @Unique
    private boolean forgecompat$fogOverride;
    @Unique
    private boolean forgecompat$normalFog;

    @Inject(method = "pick(F)V", at = @At("HEAD"), cancellable = true)
    private void forgecompat$ravenPick(float tickDelta, CallbackInfo ci) {
        if (!RavenHooks.tickPick) return;
        RavenHooks.tickPick = false;
        RavenHooks.pick();
        RavenHooks.tickPick = true;
        ci.cancel();
    }

    @Inject(method = "renderSnowAndRain(F)V", at = @At("HEAD"), cancellable = true)
    private void forgecompat$weatherRenderer(float tickDelta, CallbackInfo ci) {
        IRenderHandler renderer = ((ForgeDimension) minecraft.world.dimension).getWeatherRenderer();
        if (renderer == null) return;
        renderer.render(tickDelta, minecraft.world, minecraft);
        ci.cancel();
    }

    @Inject(method = "setupFog", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;getBlockInside(Lnet/minecraft/world/World;Lnet/minecraft/entity/Entity;F)Lnet/minecraft/block/Block;", shift = At.Shift.AFTER))
    private void forgecompat$fogDensity(int startCoords, float tickDelta, CallbackInfo ci) {
        forgecompat$fogOverride = false;
        if (!MinecraftForge.EVENT_BUS.hasListeners(EntityViewRenderEvent.FogDensity.class) || Hooks.isSceneWorld(minecraft.world)) return;
        Entity entity = minecraft.getCamera();
        EntityViewRenderEvent.FogDensity event = new EntityViewRenderEvent.FogDensity((GameRenderer) (Object) this, entity, Camera.getBlockInside(minecraft.world, entity, tickDelta), tickDelta, 0.1F);
        if (!MinecraftForge.EVENT_BUS.post(event) || event.density < 0) return;
        GlStateManager.fogDensity(event.density);
        forgecompat$fogOverride = true;
    }

    @Inject(method = "setupFog", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/dimension/Dimension;isFogThick(II)Z"))
    private void forgecompat$normalFog(int startCoords, float tickDelta, CallbackInfo ci) {
        forgecompat$normalFog = true;
    }

    @Inject(method = "setupFog", at = @At("TAIL"))
    private void forgecompat$renderFog(int startCoords, float tickDelta, CallbackInfo ci) {
        boolean normalFog = forgecompat$normalFog;
        forgecompat$normalFog = false;
        if (!normalFog || forgecompat$fogOverride || !MinecraftForge.EVENT_BUS.hasListeners(EntityViewRenderEvent.RenderFogEvent.class) || Hooks.isSceneWorld(minecraft.world)) return;
        Entity entity = minecraft.getCamera();
        Block block = Camera.getBlockInside(minecraft.world, entity, tickDelta);
        MinecraftForge.EVENT_BUS.post(new EntityViewRenderEvent.RenderFogEvent((GameRenderer) (Object) this, entity, block, tickDelta, startCoords, renderDistance));
    }

    @WrapWithCondition(method = "setupFog", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;fogDensity(F)V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;fogStart(F)V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;fogEnd(F)V")
    })
    private boolean forgecompat$vanillaFog(float value) {
        return !forgecompat$fogOverride;
    }

    @WrapWithCondition(method = "setupFog", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;fogMode(I)V"))
    private boolean forgecompat$vanillaFogMode(int mode) {
        return !forgecompat$fogOverride;
    }

    @WrapWithCondition(method = "setupFog", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glFogi(II)V"))
    private boolean forgecompat$vanillaFogDistance(int name, int param) {
        return !forgecompat$fogOverride;
    }

    @WrapOperation(method = "setupClearColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;clearColor(FFFF)V"))
    private void forgecompat$fogColors(float red, float green, float blue, float alpha, Operation<Void> original, @Local(argsOnly = true) float tickDelta) {
        if (MinecraftForge.EVENT_BUS.hasListeners(EntityViewRenderEvent.FogColors.class) && !Hooks.isSceneWorld(minecraft.world)) {
            Entity entity = minecraft.getCamera();
            Block block = Camera.getBlockInside(minecraft.world, entity, tickDelta);
            EntityViewRenderEvent.FogColors event = new EntityViewRenderEvent.FogColors((GameRenderer) (Object) this, entity, block, tickDelta, red, green, blue);
            MinecraftForge.EVENT_BUS.post(event);
            red = fogRed = event.red;
            green = fogGreen = event.green;
            blue = fogBlue = event.blue;
        }
        original.call(red, green, blue, alpha);
    }

    @WrapOperation(method = "render(FJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/Screen;render(IIF)V"))
    private void forgecompat$drawScreen(Screen screen, int mouseX, int mouseY, float partialTicks, Operation<Void> original) {
        if (!MinecraftForge.EVENT_BUS.hasListeners(GuiScreenEvent.DrawScreenEvent.Pre.class) || !MinecraftForge.EVENT_BUS.post(new GuiScreenEvent.DrawScreenEvent.Pre(screen, mouseX, mouseY, partialTicks))) {
            original.call(screen, mouseX, mouseY, partialTicks);
        }
        if (MinecraftForge.EVENT_BUS.hasListeners(GuiScreenEvent.DrawScreenEvent.Post.class)) MinecraftForge.EVENT_BUS.post(new GuiScreenEvent.DrawScreenEvent.Post(screen, mouseX, mouseY, partialTicks));
    }

    @Inject(method = "render(IFJ)V", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=hand"))
    private void forgecompat$renderWorldLast(int pass, float tickDelta, long nanoTime, CallbackInfo ci) {
        if (!Hooks.isSceneWorld(minecraft.world)) ForgeHooksClient.dispatchRenderLast(minecraft.worldRenderer, tickDelta);
    }

    @WrapWithCondition(method = "render(IFJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;renderItemInHand(FI)V"))
    private boolean forgecompat$renderHand(GameRenderer renderer, float tickDelta, int pass) {
        return Hooks.isSceneWorld(minecraft.world) || !ForgeHooksClient.renderFirstPersonHand(minecraft.worldRenderer, tickDelta, pass);
    }

    @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private float forgecompat$fovModifier(float fov, float tickDelta, boolean useFovSetting) {
        if (minecraft.world == null || !MinecraftForge.EVENT_BUS.hasListeners(EntityViewRenderEvent.FOVModifier.class) || Hooks.isSceneWorld(minecraft.world)) return fov;
        Entity entity = minecraft.getCamera();
        EntityViewRenderEvent.FOVModifier event = new EntityViewRenderEvent.FOVModifier((GameRenderer) (Object) this, entity, Camera.getBlockInside(minecraft.world, entity, tickDelta), tickDelta, fov);
        MinecraftForge.EVENT_BUS.post(event);
        return event.getFOV();
    }

    @Unique
    private float forgecompat$pitch, forgecompat$yaw;
    @Unique
    private boolean forgecompat$orient;

    @WrapOperation(method = "transformCamera", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;rotatef(FFFF)V", ordinal = 8))
    private void forgecompat$pitch(float angle, float x, float y, float z, Operation<Void> original) {
        // Deferring hides these calls from other mods' wrappers, so only do it when a Forge mod listens
        if (!MinecraftForge.EVENT_BUS.hasListeners(EntityViewRenderEvent.CameraSetup.class)) {
            original.call(angle, x, y, z);
            return;
        }
        forgecompat$pitch = angle;
        forgecompat$orient = true;
    }

    @WrapOperation(method = "transformCamera", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;rotatef(FFFF)V", ordinal = 9),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;rotatef(FFFF)V", ordinal = 10)
    })
    private void forgecompat$yaw(float angle, float x, float y, float z, Operation<Void> original) {
        if (!forgecompat$orient) {
            original.call(angle, x, y, z);
            return;
        }
        forgecompat$yaw = angle;
    }

    @Inject(method = "transformCamera", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;translatef(FFF)V", ordinal = 4))
    private void forgecompat$cameraSetup(float tickDelta, CallbackInfo ci) {
        if (!forgecompat$orient) return;
        forgecompat$orient = false;
        float yaw = forgecompat$yaw, pitch = forgecompat$pitch, roll = 0;
        if (minecraft.world != null && MinecraftForge.EVENT_BUS.hasListeners(EntityViewRenderEvent.CameraSetup.class) && !Hooks.isSceneWorld(minecraft.world)) {
            Entity entity = minecraft.getCamera();
            EntityViewRenderEvent.CameraSetup event = new EntityViewRenderEvent.CameraSetup((GameRenderer) (Object) this, entity, Camera.getBlockInside(minecraft.world, entity, tickDelta), tickDelta, yaw, pitch, roll);
            MinecraftForge.EVENT_BUS.post(event);
            yaw = event.yaw;
            pitch = event.pitch;
            roll = event.roll;
        }
        GlStateManager.rotatef(roll, 0, 0, 1);
        GlStateManager.rotatef(pitch, 1, 0, 0);
        GlStateManager.rotatef(yaw, 0, 1, 0);
    }
}
