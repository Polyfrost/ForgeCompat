package org.polyfrost.forgecompat.mixin;

import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import net.minecraft.network.handler.PacketHandler;
import net.minecraft.network.packet.s2c.play.ChatMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.CustomPayloadS2CPacket;
import net.minecraft.network.packet.s2c.play.LoginS2CPacket;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPlayNetworkHandlerMixin {
    @Shadow
    private Minecraft minecraft;

    @Shadow
    @Final
    private Connection connection;

    @Unique
    private boolean forgecompat$postedConnect;

    @AllowInjector.CancellableInject(reason = "Must run after the packet thread check and stop vanilla showing the message")
    @Inject(method = "handleChatMessage", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/PacketUtils;ensureOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/handler/PacketHandler;Lnet/minecraft/util/thread/BlockableEventLoop;)V", shift = At.Shift.AFTER), cancellable = true)
    @SuppressWarnings("ReferenceEquality") // detects whether a listener replaced the message
    private void forgecompat$chatReceived(ChatMessageS2CPacket packet, CallbackInfo ci) {
        ClientChatReceivedEvent event = new ClientChatReceivedEvent(packet.getType(), packet.getMessage());
        if (MinecraftForge.EVENT_BUS.post(event) || event.message == null) {
            ci.cancel();
        } else if (event.message != packet.getMessage()) {
            Component message = event.message;
            if (event.type == 2) minecraft.gui.setOverlayMessage(message, false);
            else minecraft.gui.getChat().addMessage(message);
            ci.cancel();
        }
    }

    @Inject(method = "onDisconnect", at = @At("HEAD"))
    private void forgecompat$disconnect(Component reason, CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.post(new FMLNetworkEvent.ClientDisconnectionFromServerEvent(connection));
    }

    @Inject(method = "handleLogin", at = @At("HEAD"))
    private void forgecompat$connected(LoginS2CPacket packet, CallbackInfo ci) {
        if (!minecraft.isSameThread() || forgecompat$postedConnect || connection.channel instanceof EmbeddedChannel) return;
        forgecompat$postedConnect = true;
        MinecraftForge.EVENT_BUS.post(new FMLNetworkEvent.ClientConnectedToServerEvent(connection, "VANILLA"));
    }

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void forgecompat$customPayload(CustomPayloadS2CPacket packet, CallbackInfo ci) {
        if (minecraft.isSameThread() && NetworkRegistry.onClientPayload((PacketHandler) this, connection, packet)) ci.cancel();
    }
}
