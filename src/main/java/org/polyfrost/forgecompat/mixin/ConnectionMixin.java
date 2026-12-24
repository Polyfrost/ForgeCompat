package org.polyfrost.forgecompat.mixin;

import io.netty.channel.Channel;
import net.minecraft.network.Connection;
import org.jspecify.annotations.Nullable;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Connection.class)
public abstract class ConnectionMixin {
    @Shadow
    private Channel channel;

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public @Nullable Channel channel() {
        return channel;
    }
}
