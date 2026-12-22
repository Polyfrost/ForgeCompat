package org.polyfrost.forgecompat.mixin;

import net.minecraft.world.dimension.Dimension;
import net.minecraftforge.client.IRenderHandler;
import org.jspecify.annotations.Nullable;
import org.polyfrost.forgecompat.ForgeDimension;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Dimension.class)
public class DimensionMixin implements ForgeDimension {
    @Unique
    private @Nullable IRenderHandler forgecompat$skyRenderer;
    @Unique
    private @Nullable IRenderHandler forgecompat$cloudRenderer;
    @Unique
    private @Nullable IRenderHandler forgecompat$weatherRenderer;

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public @Nullable String getSaveFolder() {
        int id = ((Dimension) (Object) this).getId();
        return id == 0 ? null : "DIM" + id;
    }

    @Override
    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public @Nullable IRenderHandler getSkyRenderer() {
        return forgecompat$skyRenderer;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public void setSkyRenderer(@Nullable IRenderHandler renderer) {
        forgecompat$skyRenderer = renderer;
    }

    @Override
    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public @Nullable IRenderHandler getCloudRenderer() {
        return forgecompat$cloudRenderer;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public void setCloudRenderer(@Nullable IRenderHandler renderer) {
        forgecompat$cloudRenderer = renderer;
    }

    @Override
    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public @Nullable IRenderHandler getWeatherRenderer() {
        return forgecompat$weatherRenderer;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public void setWeatherRenderer(@Nullable IRenderHandler renderer) {
        forgecompat$weatherRenderer = renderer;
    }
}
