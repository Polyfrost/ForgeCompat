package org.polyfrost.forgecompat.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import org.polyfrost.forgecompat.RavenHooks;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.UUID;

@Mixin(Entity.class)
public class EntityMixin {
    @ModifyVariable(method = "move(DDD)V", at = @At("STORE"), ordinal = 0)
    private boolean forgecompat$ravenSafeWalk(boolean sneakingOnEdge) {
        return RavenHooks.active() ? RavenHooks.safeWalk((Entity) (Object) this) : sneakingOnEdge;
    }

    @Unique
    private NbtCompound forgecompat$entityData;

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public NbtCompound getEntityData() {
        if (forgecompat$entityData == null) forgecompat$entityData = new NbtCompound();
        return forgecompat$entityData;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public NbtCompound serializeNBT() {
        NbtCompound nbt = new NbtCompound();
        ((Entity) (Object) this).writeNbt(nbt);
        return nbt;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public boolean shouldRiderSit() {
        return true;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public UUID getPersistentID() {
        return ((Entity) (Object) this).getUuid();
    }
}
