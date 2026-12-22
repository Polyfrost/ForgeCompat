package org.polyfrost.forgecompat.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiElement;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.gui.spectator.SpectatorGui;
import net.minecraft.client.gui.Font;
import net.minecraft.client.render.Window;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.entity.living.effect.StatusEffect;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Objective;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import net.minecraftforge.common.MinecraftForge;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;

@Mixin(Gui.class)
public class GameGuiMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Unique
    private boolean forgecompat$helmetShown;

    @Unique
    private boolean forgecompat$portalShown;

    @WrapMethod(method = "render")
    private void forgecompat$inline$overlayPre(float tickDelta, Operation<Void> original) {
        GuiIngameForge.left_height = 39;
        GuiIngameForge.right_height = 39;
        if (forgecompat$pre(ElementType.ALL, true, null, tickDelta)) original.call(tickDelta);
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;getArmor(I)Lnet/minecraft/world/item/ItemStack;"))
    private void forgecompat$helmetPre(float tickDelta, CallbackInfo ci, @Local Window window) {
        forgecompat$helmetShown = forgecompat$pre(ElementType.HELMET, GuiIngameForge.renderHelmet, window, tickDelta);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderPumpkinOverlay(Lnet/minecraft/client/render/Window;)V"))
    private void forgecompat$helmet(Gui gui, Window window, Operation<Void> original) {
        if (forgecompat$helmetShown) original.call(gui, window);
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;hasStatusEffect(Lnet/minecraft/entity/living/effect/StatusEffect;)Z"))
    private void forgecompat$helmetPost(float tickDelta, CallbackInfo ci, @Local Window window) {
        if (forgecompat$helmetShown) forgecompat$post(ElementType.HELMET, window, tickDelta);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;hasStatusEffect(Lnet/minecraft/entity/living/effect/StatusEffect;)Z"))
    private boolean forgecompat$portalPre(LocalPlayer player, StatusEffect effect, Operation<Boolean> original, float tickDelta, @Local Window window) {
        forgecompat$portalShown = GuiIngameForge.renderPortal && !original.call(player, effect) && forgecompat$pre(ElementType.PORTAL, true, window, tickDelta);
        return !forgecompat$portalShown;
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;hidesGui()Z", ordinal = 0))
    private void forgecompat$portalPost(float tickDelta, CallbackInfo ci, @Local Window window) {
        if (forgecompat$portalShown) forgecompat$post(ElementType.PORTAL, window, tickDelta);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;hasCrosshair()Z"))
    private boolean forgecompat$crosshairs(Gui gui, Operation<Boolean> original, float tickDelta, @Local Window window) {
        if (!forgecompat$pre(ElementType.CROSSHAIRS, GuiIngameForge.renderCrosshairs, window, tickDelta)) return false;
        boolean shown = original.call(gui);
        forgecompat$post(ElementType.CROSSHAIRS, window, tickDelta);
        return shown;
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderBossBars()V"))
    private void forgecompat$bossHealth(Gui gui, Operation<Void> original, float tickDelta, @Local Window window) {
        if (!forgecompat$pre(ElementType.BOSSHEALTH, GuiIngameForge.renderBossHealth, window, tickDelta)) return;
        original.call(gui);
        forgecompat$post(ElementType.BOSSHEALTH, window, tickDelta);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderStatusBars(Lnet/minecraft/client/render/Window;)V"))
    private void forgecompat$statusBars(Gui gui, Window window, Operation<Void> original, float tickDelta) {
        int shown = 0;
        if (forgecompat$pre(ElementType.HEALTH, GuiIngameForge.renderHealth, window, tickDelta)) shown |= 1;
        if (forgecompat$pre(ElementType.ARMOR, GuiIngameForge.renderArmor, window, tickDelta)) shown |= 2;
        if (forgecompat$pre(ElementType.FOOD, GuiIngameForge.renderFood, window, tickDelta)) shown |= 4;
        if (forgecompat$pre(ElementType.HEALTHMOUNT, GuiIngameForge.renderHealthMount, window, tickDelta)) shown |= 8;
        if (forgecompat$pre(ElementType.AIR, GuiIngameForge.renderAir, window, tickDelta)) shown |= 16;
        if (shown == 0) return;
        original.call(gui, window);
        GuiIngameForge.left_height += 10;
        GuiIngameForge.right_height += 10;
        if ((shown & 1) != 0) forgecompat$post(ElementType.HEALTH, window, tickDelta);
        if ((shown & 2) != 0) forgecompat$post(ElementType.ARMOR, window, tickDelta);
        if ((shown & 4) != 0) forgecompat$post(ElementType.FOOD, window, tickDelta);
        if ((shown & 8) != 0) forgecompat$post(ElementType.HEALTHMOUNT, window, tickDelta);
        if ((shown & 16) != 0) forgecompat$post(ElementType.AIR, window, tickDelta);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderJumpBar(Lnet/minecraft/client/render/Window;I)V"))
    private void forgecompat$jumpBar(Gui gui, Window window, int x, Operation<Void> original, float tickDelta) {
        if (!forgecompat$pre(ElementType.JUMPBAR, GuiIngameForge.renderJumpBar, window, tickDelta)) return;
        original.call(gui, window, x);
        forgecompat$post(ElementType.JUMPBAR, window, tickDelta);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderXpBar(Lnet/minecraft/client/render/Window;I)V"))
    private void forgecompat$experience(Gui gui, Window window, int x, Operation<Void> original, float tickDelta) {
        if (!forgecompat$pre(ElementType.EXPERIENCE, GuiIngameForge.renderExperiance, window, tickDelta)) return;
        original.call(gui, window, x);
        forgecompat$post(ElementType.EXPERIENCE, window, tickDelta);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderScoreboardObjective(Lnet/minecraft/world/scores/Objective;Lnet/minecraft/client/render/Window;)V"))
    private void forgecompat$objective(Gui gui, Objective objective, Window window, Operation<Void> original) {
        if (GuiIngameForge.renderObjective) original.call(gui, objective, window);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/DebugScreenOverlay;render(Lnet/minecraft/client/render/Window;)V"))
    private void forgecompat$debug(DebugScreenOverlay overlay, Window window, Operation<Void> original, float tickDelta) {
        if (!forgecompat$pre(ElementType.DEBUG, true, window, tickDelta)) return;
        original.call(overlay, window);
        forgecompat$post(ElementType.DEBUG, window, tickDelta);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;render(ILnet/minecraft/world/scores/Scoreboard;Lnet/minecraft/world/scores/Objective;)V"))
    private void forgecompat$playerList(PlayerTabOverlay overlay, int width, Scoreboard scoreboard, @Nullable Objective objective, Operation<Void> original, float tickDelta, @Local Window window) {
        if (!forgecompat$pre(ElementType.PLAYER_LIST, true, window, tickDelta)) return;
        original.call(overlay, width, scoreboard, objective);
        forgecompat$post(ElementType.PLAYER_LIST, window, tickDelta);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;render(I)V"))
    private void forgecompat$chat(ChatComponent chat, int ticks, Operation<Void> original, float tickDelta, @Local Window window) {
        if (!MinecraftForge.EVENT_BUS.hasListeners(RenderGameOverlayEvent.Chat.class)) {
            original.call(chat, ticks);
        } else {
            int y = window.getHeight() - 48;
            RenderGameOverlayEvent.Chat event = new RenderGameOverlayEvent.Chat(tickDelta, window, 0, y);
            if (MinecraftForge.EVENT_BUS.post(event)) return;
            GlStateManager.translatef(event.posX, event.posY - y, 0);
            original.call(chat, ticks);
            GlStateManager.translatef(-event.posX, y - event.posY, 0);
        }
        forgecompat$post(ElementType.CHAT, window, tickDelta);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void forgecompat$overlayPost(float tickDelta, CallbackInfo ci) {
        // render's Window local is out of scope at return, so build one only if someone listens
        Window window = null;
        if (MinecraftForge.EVENT_BUS.hasListeners(RenderGameOverlayEvent.Text.class)) {
            window = new Window(minecraft);
            forgecompat$text(tickDelta, window);
        }
        forgecompat$post(ElementType.ALL, window, tickDelta);
    }

    @Unique
    private void forgecompat$text(float tickDelta, Window window) {
        ArrayList<String> left = new ArrayList<>();
        ArrayList<String> right = new ArrayList<>();
        RenderGameOverlayEvent.Text event = new RenderGameOverlayEvent.Text(tickDelta, window, left, right);
        if (MinecraftForge.EVENT_BUS.post(event)) return;
        Font font = minecraft.font;
        boolean debug = minecraft.options.debugEnabled;
        int top = 2;
        for (String line : left) {
            if (line != null && !line.isEmpty()) {
                if (debug) GuiElement.fill(1, top - 1, 2 + font.width(line) + 1, top + font.lineHeight - 1, 0x90505050);
                font.drawWithShadow(line, 2, top, 0xE0E0E0);
            }
            top += font.lineHeight;
        }
        top = 2;
        for (String line : right) {
            if (line != null && !line.isEmpty()) {
                int width = font.width(line);
                int x = window.getWidth() - 2 - width;
                if (debug) GuiElement.fill(x - 1, top - 1, x + width + 1, top + font.lineHeight - 1, 0x90505050);
                font.drawWithShadow(line, x, top, 0xE0E0E0);
            }
            top += font.lineHeight;
        }
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderHotbar(Lnet/minecraft/client/render/Window;F)V"))
    private void forgecompat$hotbar(Gui gui, Window window, float tickDelta, Operation<Void> original) {
        if (!forgecompat$pre(ElementType.HOTBAR, GuiIngameForge.renderHotbar, window, tickDelta)) return;
        original.call(gui, window, tickDelta);
        forgecompat$post(ElementType.HOTBAR, window, tickDelta);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/spectator/SpectatorGui;renderHotbar(Lnet/minecraft/client/render/Window;F)V"))
    private void forgecompat$spectatorHotbar(SpectatorGui gui, Window window, float tickDelta, Operation<Void> original) {
        if (!forgecompat$pre(ElementType.HOTBAR, GuiIngameForge.renderHotbar, window, tickDelta)) return;
        original.call(gui, window, tickDelta);
        forgecompat$post(ElementType.HOTBAR, window, tickDelta);
    }

    /** @param window null to create one only if a listener needs it */
    @Unique
    private static boolean forgecompat$pre(ElementType type, boolean enabled, @Nullable Window window, float tickDelta) {
        if (!enabled) return false;
        if (!MinecraftForge.EVENT_BUS.hasListeners(RenderGameOverlayEvent.Pre.class)) return true;
        return !MinecraftForge.EVENT_BUS.post(new RenderGameOverlayEvent.Pre(tickDelta, window != null ? window : new Window(Minecraft.getInstance()), type));
    }

    /** @param window null to create one only if a listener needs it */
    @Unique
    private static void forgecompat$post(ElementType type, @Nullable Window window, float tickDelta) {
        if (MinecraftForge.EVENT_BUS.hasListeners(RenderGameOverlayEvent.Post.class)) MinecraftForge.EVENT_BUS.post(new RenderGameOverlayEvent.Post(tickDelta, window != null ? window : new Window(Minecraft.getInstance()), type));
    }
}
