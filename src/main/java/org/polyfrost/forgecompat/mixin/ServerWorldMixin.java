package org.polyfrost.forgecompat.mixin;

import net.minecraft.server.level.ServerLevel;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;

import java.io.File;

@Mixin(ServerLevel.class)
public class ServerWorldMixin {
    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public File getChunkSaveLocation() {
        ServerLevel world = (ServerLevel) (Object) this;
        String folder = world.dimension.getId() == 0 ? null : "DIM" + world.dimension.getId();
        File dir = world.getStorage().getDirectory();
        return folder == null ? dir : new File(dir, folder);
    }
}
