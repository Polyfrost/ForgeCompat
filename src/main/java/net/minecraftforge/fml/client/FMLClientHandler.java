package net.minecraftforge.fml.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screen.menu.GameMenuScreen;
import net.minecraft.client.gui.screen.menu.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.menu.world.SelectWorldScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resource.pack.ResourcePack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.Connection;
import net.minecraft.network.handler.PacketHandler;
import net.minecraft.server.network.handler.ServerHandshakePacketHandler;
import net.minecraft.server.network.handler.ServerLoginPacketHandler;
import net.minecraft.server.network.handler.ServerPlayPacketHandler;
import net.minecraft.server.network.handler.ServerQueryPacketHandler;
import net.minecraft.util.thread.BlockableEventLoop;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.FMLLog;
import net.minecraftforge.fml.common.ModContainer;
import org.polyfrost.forgecompat.ForgeCompat;
import org.polyfrost.forgecompat.Hooks;
import org.polyfrost.forgecompat.ModResourcePack;

import java.io.File;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class FMLClientHandler {
    private static final FMLClientHandler INSTANCE = new FMLClientHandler();
    private boolean loading = true;
    private final Map<String, ResourcePack> resourcePacks = new ConcurrentHashMap<>();

    public static FMLClientHandler instance() {
        return INSTANCE;
    }

    public Minecraft getClient() {
        return Minecraft.getInstance();
    }

    public void haltGame(String message, Throwable cause) {
        throw new RuntimeException(message, cause);
    }

    public void onInitializationComplete() {
        getClient().gui = new GuiIngameForge(getClient());
        Hooks.applyLookAndFeel();
        ForgeCompat.initMods();
        loading = false;
        getClient().options.load();
    }

    public boolean hasOptifine() {
        return false;
    }

    public Connection getClientToServerNetworkManager() {
        return getClient().getConnection() == null ? null : getClient().getConnection().getConnection();
    }

    public void showGuiScreen(Object screen) {
        getClient().setScreen((Screen) screen);
    }

    public void connectToServer(Screen guiMultiplayer, ServerData serverEntry) {
        getClient().setScreen(new ConnectScreen(guiMultiplayer, getClient(), serverEntry));
    }

    public LocalPlayer getClientPlayerEntity() {
        return getClient().player;
    }

    public ClientLevel getWorldClient() {
        return getClient().level;
    }

    public BlockableEventLoop getWorldThread(PacketHandler net) {
        if (net instanceof ServerPlayPacketHandler || net instanceof ServerLoginPacketHandler || net instanceof ServerQueryPacketHandler || net instanceof ServerHandshakePacketHandler) {
            return FMLCommonHandler.instance().getMinecraftServerInstance();
        }
        return getClient();
    }

    public String getCurrentLanguage() {
        return getClient().getLanguageManager().getLanguage().getCode();
    }

    public boolean isLoading() {
        return loading;
    }

    public void setupServerList() {
    }

    @SuppressWarnings("NonApiType") // Forge API signature that Forge mods link against
    public void addSpecialModEntries(ArrayList<ModContainer> mods) {
    }

    public ResourcePack getResourcePackFor(String modId) {
        return resourcePacks.computeIfAbsent(modId, id -> {
            ModContainer mod = ForgeCompat.MODS.get(id);
            File source = mod == null ? null : mod.getSource();
            return source != null && source.isFile() ? new ModResourcePack(source) : null;
        });
    }

    public void tryLoadExistingWorld(SelectWorldScreen selectWorldGui, String dirName, String saveName) {
        getClient().startGame(dirName, saveName, null);
    }

    public IModGuiFactory getGuiFactoryFor(ModContainer selectedMod) {
        try {
            return ForgeCompat.guiFactory(selectedMod.getModId());
        } catch (ReflectiveOperationException e) {
            FMLLog.getLogger().error("Failed to create gui factory of {}", selectedMod.getModId(), e);
            return null;
        }
    }

    public void showInGameModOptions(GameMenuScreen guiIngameMenu) {
        showGuiScreen(new GuiModList(guiIngameMenu));
    }

    public boolean isGUIOpen(Class<?> type) {
        return getClient().screen != null && getClient().screen.getClass() == type;
    }
}
