package org.polyfrost.forgecompat.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Timer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resource.pack.ResourcePack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.jspecify.annotations.Nullable;
import org.polyfrost.forgecompat.ForgeCompat;
import org.polyfrost.forgecompat.Hooks;
import org.polyfrost.forgecompat.LabyModHooks;
import org.polyfrost.forgecompat.ModResourcePack;
import org.polyfrost.forgecompat.RavenHooks;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.file.Path;
import java.util.List;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Shadow
    private Timer timer;

    @Shadow
    @Final
    private List<ResourcePack> requiredResourcePacks;

    @Inject(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;reloadResources()V", ordinal = 0))
    private void forgecompat$modResources(CallbackInfo ci) {
        for (Path jar : ForgeCompat.RESOURCE_JARS) requiredResourcePacks.add(new ModResourcePack(jar.toFile()));
    }

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void forgecompat$guiOpen(@Nullable Screen screen, CallbackInfo ci, @Local(argsOnly = true) LocalRef<@Nullable Screen> screenRef) {
        GuiOpenEvent event = new GuiOpenEvent(screen);
        boolean canceled = MinecraftForge.EVENT_BUS.post(event);
        LabyModHooks.afterGuiOpenEvent();
        if (canceled) ci.cancel();
        else screenRef.set(event.gui);
    }

    @Inject(method = "setWorld(Lnet/minecraft/client/multiplayer/ClientLevel;Ljava/lang/String;)V", at = @At("HEAD"))
    @SuppressWarnings("ReferenceEquality") // worlds compare by identity
    private void forgecompat$worldUnload(@Nullable ClientLevel world, String message, CallbackInfo ci) {
        ClientLevel previous = Hooks.realWorld();
        if (previous != null && previous != world) MinecraftForge.EVENT_BUS.post(new WorldEvent.Unload(previous));
    }

    @Inject(method = "setWorld(Lnet/minecraft/client/multiplayer/ClientLevel;Ljava/lang/String;)V", at = @At("TAIL"))
    @SuppressWarnings("ReferenceEquality") // worlds compare by identity
    private void forgecompat$worldLoad(@Nullable ClientLevel world, String message, CallbackInfo ci) {
        ClientLevel previous = Hooks.realWorld();
        Hooks.setRealWorld(world);
        if (world != null && world != previous) MinecraftForge.EVENT_BUS.post(new WorldEvent.Load(world));
    }

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void forgecompat$tickStart(CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.ClientTickEvent(TickEvent.Phase.START));
    }

    @Inject(method = "tick()V", at = @At("TAIL"))
    private void forgecompat$tickEnd(CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.ClientTickEvent(TickEvent.Phase.END));
    }

    @Inject(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;render(FJ)V"))
    private void forgecompat$renderTickStart(CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.RenderTickEvent(TickEvent.Phase.START, timer.partialTick));
    }

    @Inject(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;render(FJ)V", shift = At.Shift.AFTER))
    private void forgecompat$renderTickEnd(CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.RenderTickEvent(TickEvent.Phase.END, timer.partialTick));
    }

    @Unique
    private boolean forgecompat$mouseInput;

    @Unique
    private boolean forgecompat$keyInput;

    @AllowInjector.OriginalCall(reason = "Skips the mouse events a Forge MouseEvent cancelled, as Forge's own loop does")
    @WrapOperation(method = "tick()V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Mouse;next()Z", remap = false))
    private boolean forgecompat$mouseEvent(Operation<Boolean> original) {
        if (forgecompat$mouseInput) MinecraftForge.EVENT_BUS.post(new InputEvent.MouseInputEvent());
        forgecompat$mouseInput = false;
        while (original.call()) {
            if (!MinecraftForge.EVENT_BUS.post(new MouseEvent())) {
                forgecompat$mouseInput = true;
                break;
            }
        }
        return forgecompat$mouseInput;
    }

    @WrapOperation(method = "tick()V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Keyboard;next()Z", remap = false))
    private boolean forgecompat$keyEvent(Operation<Boolean> original) {
        if (forgecompat$keyInput) MinecraftForge.EVENT_BUS.post(new InputEvent.KeyInputEvent());
        forgecompat$keyInput = original.call();
        return forgecompat$keyInput;
    }

    @WrapWithCondition(method = "tick()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;pick(F)V"))
    private boolean forgecompat$ravenPick(GameRenderer renderer, float tickDelta) {
        if (!RavenHooks.active()) return true;
        RavenHooks.pick();
        return false;
    }

    @WrapOperation(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useBlock(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/phys/Vec3;)Z"))
    private boolean forgecompat$rightClickBlock(MultiPlayerGameMode manager, LocalPlayer player, ClientLevel world, @Nullable ItemStack stack, BlockPos pos, Direction face, Vec3 hit, Operation<Boolean> original) {
        return !MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent(player, PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK, pos, face, world)) && original.call(manager, player, world, stack, pos, face, hit);
    }

    @WrapWithCondition(method = "gameCrashed", at = @At(value = "INVOKE", target = "Ljava/lang/System;exit(I)V"), require = 0)
    private boolean forgecompat$crashExit(int code) {
        FMLCommonHandler.instance().handleExit(code);
        return false;
    }
}
