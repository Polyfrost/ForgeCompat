package org.polyfrost.forgecompat.mixin.overwrite;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.resource.pack.ResourcePacks;
import org.apache.logging.log4j.LogManager;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ResourcePacks.class)
public class ResourcePacksMixin {
    @AllowInjector.OriginalCall(reason = "Always calls the original; the try/catch around it only logs its exception")
    @WrapMethod(method = "clearOldDownloads")
    private void forgecompat$ignoreErrors(Operation<Void> original) {
        try {
            original.call();
        } catch (Throwable t) {
            LogManager.getLogger("ForgeCompat").error("Failed to clear old server resource packs", t);
        }
    }
}
