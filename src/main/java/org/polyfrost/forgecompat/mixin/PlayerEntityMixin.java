package org.polyfrost.forgecompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.text.LiteralText;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import org.jspecify.annotations.Nullable;
import org.polyfrost.forgecompat.ForgeCompat;
import org.polyfrost.forgecompat.Hooks;
import org.polyfrost.forgecompat.RavenHooks;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Objects;

@Mixin(Player.class)
public class PlayerEntityMixin {
    @Unique
    private static final float DEFAULT_EYE_HEIGHT = 1.62F;

    @Unique
    private final Collection<Component> forgecompat$prefixes = new ArrayList<>();

    @Unique
    private final Collection<Component> forgecompat$suffixes = new ArrayList<>();

    @Unique
    private @Nullable String forgecompat$username;

    @Unique
    private @Nullable String forgecompat$displayName;

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    @SuppressWarnings("this-escape") // Forge initializes it this way so subclasses can override the default
    public float eyeHeight = getDefaultEyeHeight();

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public String getDisplayNameString() {
        Player player = (Player) (Object) this;
        String name = player.getName();
        if (Hooks.isSceneWorld(player.world)) return name;
        if (!Objects.equals(name, forgecompat$username)) refreshDisplayName();
        return forgecompat$displayName;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public void refreshDisplayName() {
        Player player = (Player) (Object) this;
        if (Hooks.isSceneWorld(player.world)) return;
        String name = player.getName();
        forgecompat$displayName = ForgeEventFactory.getPlayerDisplayName(player, name);
        forgecompat$username = name;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public void addPrefix(Component prefix) {
        forgecompat$prefixes.add(prefix);
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public void addSuffix(Component suffix) {
        forgecompat$suffixes.add(suffix);
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public Collection<Component> getPrefixes() {
        return forgecompat$prefixes;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public Collection<Component> getSuffixes() {
        return forgecompat$suffixes;
    }

    @ModifyExpressionValue(method = "getDisplayName", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getName()Ljava/lang/String;", ordinal = 0))
    private String forgecompat$formatName(String name) {
        return getDisplayNameString();
    }

    @ModifyExpressionValue(method = "getDisplayName", at = @At(value = "NEW", target = "(Ljava/lang/String;)Lnet/minecraft/text/LiteralText;"))
    private LiteralText forgecompat$addPrefixesAndSuffixes(LiteralText name) {
        if (forgecompat$prefixes.isEmpty() && forgecompat$suffixes.isEmpty()) return name;
        LiteralText text = new LiteralText("");
        for (Component prefix : forgecompat$prefixes) text.append(prefix);
        text.append(name);
        for (Component suffix : forgecompat$suffixes) text.append(suffix);
        return text;
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public float getDefaultEyeHeight() {
        return DEFAULT_EYE_HEIGHT;
    }

    @ModifyExpressionValue(method = "getEyeHeight", at = @At(value = "CONSTANT", args = "floatValue=1.62F"))
    private float forgecompat$eyeHeight(float height) {
        return eyeHeight;
    }

    @Inject(method = "attack(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void forgecompat$attack(Entity target, CallbackInfo ci) {
        if (!ForgeHooks.onPlayerAttackTarget((Player) (Object) this, target)) ci.cancel();
    }

    @ModifyExpressionValue(method = "attack(Lnet/minecraft/world/entity/Entity;)V", at = @At(value = "CONSTANT", args = "doubleValue=0.6D"))
    private double forgecompat$ravenKeepSprint(double slowdown) {
        return RavenHooks.active() ? 1.0D : slowdown;
    }

    @Inject(method = "attack(Lnet/minecraft/world/entity/Entity;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setSprinting(Z)V"))
    private void forgecompat$ravenKnockback(Entity target, CallbackInfo ci) {
        if (RavenHooks.active()) RavenHooks.knockback(target);
    }

    @Shadow
    protected void spawnItem(ItemEntity item) {
    }

    @Unique
    private boolean forgecompat$tossing;

    @WrapOperation(method = {"dropItem(Z)Lnet/minecraft/world/entity/item/ItemEntity;", "dropItem(Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/entity/item/ItemEntity;"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;dropItem(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private @Nullable ItemEntity forgecompat$toss(Player player, @Nullable ItemStack stack, boolean dropAround, boolean traceItem, Operation<ItemEntity> original) {
        if (Hooks.isSceneWorld(player.world)) return original.call(player, stack, dropAround, traceItem);
        forgecompat$tossing = true;
        ItemEntity item;
        try {
            item = original.call(player, stack, dropAround, traceItem);
        } finally {
            forgecompat$tossing = false;
        }
        if (item == null) return null;
        ItemTossEvent event = new ItemTossEvent(item, player);
        if (MinecraftForge.EVENT_BUS.post(event)) return null;
        spawnItem(event.entityItem);
        return event.entityItem;
    }

    @WrapWithCondition(method = "dropItem(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;spawnItem(Lnet/minecraft/world/entity/item/ItemEntity;)V"))
    private boolean forgecompat$deferTossSpawn(Player player, ItemEntity item) {
        return !forgecompat$tossing;
    }

    @Inject(method = "takeDamage", at = @At("HEAD"), cancellable = true)
    private void forgecompat$attacked(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        Player player = (Player) (Object) this;
        if (!Hooks.isSceneWorld(player.world) && MinecraftForge.EVENT_BUS.post(new LivingAttackEvent(player, source, amount))) cir.setReturnValue(false);
    }

    @Inject(method = "applyDamage", at = @At("HEAD"), cancellable = true)
    private void forgecompat$hurt(DamageSource source, float amount, CallbackInfo ci, @Local(argsOnly = true) LocalFloatRef amountRef) {
        Player entity = (Player) (Object) this;
        if (Hooks.isSceneWorld(entity.world) || entity.isInvulnerable(source)) return;
        amountRef.set(ForgeHooks.onLivingHurt(entity, source, amount));
        if (amountRef.get() <= 0) ci.cancel();
    }

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void forgecompat$death(DamageSource source, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (!Hooks.isSceneWorld(player.world) && MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(player, source))) ci.cancel();
    }

    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void forgecompat$clone(Player original, boolean keepEverything, CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone((Player) (Object) this, original, !keepEverything));
    }

    @Inject(method = "setSpawnPoint", at = @At("HEAD"), cancellable = true)
    private void forgecompat$setSpawn(@Nullable BlockPos pos, boolean forced, CallbackInfo ci) {
        if (MinecraftForge.EVENT_BUS.post(new PlayerSetSpawnEvent((Player) (Object) this, pos, forced))) ci.cancel();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void forgecompat$tickStart(CallbackInfo ci) {
        if (Hooks.isSceneWorld(((Player) (Object) this).world)) return;
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, (Player) (Object) this));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void forgecompat$tickEnd(CallbackInfo ci) {
        if (Hooks.isSceneWorld(((Player) (Object) this).world)) return;
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, (Player) (Object) this));
    }

    @AllowInjector.MixinMemberPrefix(reason = "Forge API member: Forge mods call it by this name")
    public void openGui(Object mod, int id, Level world, int x, int y, int z) {
        Player player = (Player) (Object) this;
        if (!world.isClient) return;
        Object modInstance = mod instanceof String modId ? ForgeCompat.INSTANCES.get(modId) : mod;
        IGuiHandler handler = modInstance == null ? null : NetworkRegistry.guiHandler(modInstance);
        Object gui = handler == null ? null : handler.getClientGuiElement(id, player, world, x, y, z);
        if (gui instanceof Screen screen) Minecraft.getInstance().setScreen(screen);
    }
}
