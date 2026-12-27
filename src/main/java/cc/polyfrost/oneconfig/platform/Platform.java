package cc.polyfrost.oneconfig.platform;

import net.minecraft.client.Minecraft;

public interface Platform {
    static GLPlatform getGLPlatform() {
        return GLPlatform.INSTANCE;
    }

    static ServerPlatform getServerPlatform() {
        return () -> Minecraft.getInstance().level != null && !Minecraft.getInstance().hasSingleplayerServer();
    }
}
