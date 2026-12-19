package org.polyfrost.forgecompat;

import com.google.common.reflect.ClassPath;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.sound.SoundPool;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.entity.Entities;
import net.minecraft.world.entity.Entity;
import net.minecraft.entity.living.effect.StatusEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.item.AxeItem;
import net.minecraft.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.registry.RegistryDelegate;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.objectweb.asm.Type;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.swing.LookAndFeel;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.security.CodeSource;
import java.security.ProtectionDomain;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.function.UnaryOperator;

public final class Hooks {
    static final Set<String> FORGE_METHODS = Set.of(
            "canRiderInteract/0", "getDisplayNameString/0", "shouldSpreadItems/0", "getRegistryName/0",
            "getDigSpeed/2", "getMetadata/1", "getToolClasses/1", "isSideSolid/3"
    );

    @SuppressWarnings("UnusedVariable") // stands in for Field.modifiers when Forge mods reflect on it
    private static int modifiers;
    @SuppressWarnings("UnusedVariable") // stands in for Mouse.buttons when Forge mods reflect on it
    private static final ByteBuffer mouseButtons = ByteBuffer.allocate(16);
    private static Object lookAndFeel;

    public static Class<?> forName(String name) throws ClassNotFoundException {
        return Class.forName(runtimeClassName(name), true, Hooks.class.getClassLoader());
    }

    public static Class<?> forName(String name, boolean initialize, ClassLoader loader) throws ClassNotFoundException {
        return Class.forName(runtimeClassName(name), initialize, loader);
    }

    public static Class<?> loadClassInfo(ClassPath.ClassInfo info) {
        try {
            return info.load();
        } catch (IllegalStateException | NoClassDefFoundError original) {
            try {
                return Class.forName(info.getName(), false, Hooks.class.getClassLoader());
            } catch (ClassNotFoundException | LinkageError e) {
                original.addSuppressed(e);
                throw original;
            }
        }
    }

    public static Object[] toArray(Collection<?> collection, Class<?> arrayType) {
        try {
            return collection.toArray((Object[]) Array.newInstance(arrayType.getComponentType(), collection.size()));
        } catch (ArrayStoreException e) {
            // the elements don't fit the cast either, keep the old behaviour
            return collection.toArray();
        }
    }

    private static String runtimeClassName(String name) {
        if (name == null || !name.startsWith("net.minecraft.")) return name;
        String mapped = ForgeCompat.mappings().mcpToRuntime(name.replace('.', '/'));
        return mapped == null ? name : mapped.replace('/', '.');
    }

    public static String deobfClass(String notch) {
        Mappings m = ForgeCompat.mappings();
        String runtime = m.notchToInt.get(notch);
        return runtime == null ? mapNested(notch, Hooks::deobfClass) : m.intToMcp.getOrDefault(runtime, notch);
    }

    public static String obfClass(String mcp) {
        Mappings m = ForgeCompat.mappings();
        String runtime = m.fromSrg.map(mcp);
        return runtime == null ? mapNested(mcp, Hooks::obfClass) : m.intToNotch.getOrDefault(runtime, mcp);
    }

    private static String mapNested(String name, UnaryOperator<String> mapper) {
        int i = name.lastIndexOf('$');
        return i < 0 ? name : mapper.apply(name.substring(0, i)) + name.substring(i);
    }

    public static Set<String> obfedClasses() {
        return Collections.unmodifiableSet(ForgeCompat.mappings().notchToInt.keySet());
    }

    public static String staticFieldType(String oldOwner, String oldName, String newOwner, String newName) {
        return ForgeCompat.mappings().staticFieldType(oldOwner, oldName, newOwner, newName);
    }

    public static String srgMethod(String owner, String name, String desc) {
        Mappings m = ForgeCompat.mappings();
        String intOwner = m.notchToInt.getOrDefault(owner, owner);
        String runtime = m.toInt.mapMethodName(owner, name, desc);
        String srg = m.srgMethod(intOwner, runtime, m.toInt.mapMethodDesc(desc));
        return srg == null ? name : srg;
    }

    public static String srgField(String owner, String name, String desc) {
        Mappings m = ForgeCompat.mappings();
        String intOwner = m.notchToInt.getOrDefault(owner, owner);
        if (desc == null) desc = m.notchFieldDesc(owner, name);
        if (desc == null) return name;
        String runtime = m.toInt.mapFieldName(owner, name, desc);
        String srg = m.srgField(intOwner, runtime, m.toInt.mapDesc(desc));
        return srg == null ? name : srg;
    }

    public static Field getDeclaredField(Class<?> owner, String name) throws NoSuchFieldException {
        try {
            return owner.getDeclaredField(name);
        } catch (NoSuchFieldException e) {
            String runtime = name.startsWith("field_") ? ForgeCompat.mappings().srgToRuntime(name) : null;
            if (runtime != null) return owner.getDeclaredField(runtime);
            if (owner == Field.class && name.equals("modifiers")) return Hooks.class.getDeclaredField("modifiers");
            if (owner == Mouse.class && name.equals("buttons")) return Hooks.class.getDeclaredField("mouseButtons");
            throw e;
        }
    }

    public static Method getDeclaredMethod(Class<?> owner, String name, Class<?>... params) throws NoSuchMethodException {
        try {
            return owner.getDeclaredMethod(name, params);
        } catch (NoSuchMethodException e) {
            Mappings mappings = ForgeCompat.mappings();
            String srg = mappings.srgMethodName(name);
            if (srg == null) throw e;
            String internal = Type.getInternalName(owner);
            Class<?>[] wanted = params == null ? new Class<?>[0] : params;
            for (Method method : owner.getDeclaredMethods()) {
                if (Arrays.equals(method.getParameterTypes(), wanted)
                        && srg.equals(mappings.srgMethod(internal, method.getName(), Type.getMethodDescriptor(method))))
                    return method;
            }
            throw e;
        }
    }

    public static CodeSource getCodeSource(ProtectionDomain domain) {
        CodeSource source = domain.getCodeSource();
        if (source == null || source.getLocation() == null) return source;
        try {
            Path original = ForgeCompat.ORIGINAL_JARS.get(Path.of(source.getLocation().toURI()).toAbsolutePath().normalize());
            return original == null ? source : new CodeSource(original.toUri().toURL(), source.getCodeSigners());
        } catch (Exception e) {
            return source;
        }
    }

    public static void setLookAndFeel(LookAndFeel laf) throws UnsupportedLookAndFeelException {
        if (Display.isCreated()) UIManager.setLookAndFeel(laf);
        else lookAndFeel = laf;
    }

    public static void setLookAndFeel(String className) throws ReflectiveOperationException, UnsupportedLookAndFeelException {
        if (Display.isCreated()) UIManager.setLookAndFeel(className);
        else lookAndFeel = className;
    }

    public static void applyLookAndFeel() {
        Object laf = lookAndFeel;
        if (laf == null) return;
        lookAndFeel = null;
        try {
            if (laf instanceof LookAndFeel instance) UIManager.setLookAndFeel(instance);
            else UIManager.setLookAndFeel((String) laf);
        } catch (Exception e) {
            ForgeCompat.LOGGER.error("Failed to set look and feel {}", laf, e);
        }
    }

    public static int nextCreativeTabId() {
        CreativeModeTab[] tabs = CreativeModeTab.ALL;
        try {
            CreativeModeTab.class.getField(ForgeCompat.mappings().srgToRuntime("field_78032_a")).set(null, Arrays.copyOf(tabs, tabs.length + 1));
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to grow the creative tab array", e);
        }
        return tabs.length;
    }

    public static boolean canRiderInteract(Object entity) {
        return false;
    }

    public static String getDisplayNameString(Object player) {
        return ((Player) player).getName();
    }

    public static boolean shouldSpreadItems(Object renderer) {
        return true;
    }

    public static String getRegistryName(Object entry) {
        ResourceLocation id = entry instanceof Block block ? Block.REGISTRY.getKey(block) : Item.REGISTRY.getKey((Item) entry);
        return id == null ? null : id.toString();
    }

    public static float getDigSpeed(Object item, ItemStack stack, BlockState state) {
        return ((Item) item).getMiningSpeed(stack, state.getBlock());
    }

    public static int getMetadata(Object item, ItemStack stack) {
        return stack.getMetadata();
    }

    public static Set<String> getToolClasses(Object item, ItemStack stack) {
        if (item instanceof PickaxeItem) return Set.of("pickaxe");
        if (item instanceof AxeItem) return Set.of("axe");
        if (item instanceof ShovelItem) return Set.of("shovel");
        return Collections.emptySet();
    }

    public static String getEntityName(ItemStack stack) {
        return Entities.getKey(stack.getMetadata());
    }

    private static Field buttonHeight;

    public static int buttonHeight(Button button) {
        try {
            if (buttonHeight == null) {
                buttonHeight = Button.class.getDeclaredField(ForgeCompat.mappings().srgToRuntime("field_146121_g"));
                buttonHeight.setAccessible(true);
            }
            return buttonHeight.getInt(button);
        } catch (ReflectiveOperationException e) {
            return 20;
        }
    }

    public static int nextPotionId() {
        StatusEffect[] effects = StatusEffect.BY_ID;
        for (int i = 1; i < effects.length; i++) if (effects[i] == null) return i;
        throw new IllegalStateException("No free potion ids left");
    }

    public static RegistryDelegate<?> delegate(Object entry) {
        ResourceLocation key = entry instanceof Block block ? Block.REGISTRY.getKey(block) : Item.REGISTRY.getKey((Item) entry);
        return new RegistryDelegate<Object>() {
            @Override
            public Object get() { return entry; }
            @Override
            public String name() { return String.valueOf(key); }
            @Override
            public ResourceLocation getResourceName() { return key; }
            @Override
            @SuppressWarnings("unchecked") // Block.class and Item.class stand in for the delegate's Object type
            public Class<Object> type() { return (Class<Object>) (entry instanceof Block ? Block.class : Item.class); }
        };
    }

    public static float eyeHeight(Object entity) {
        return ((Entity) entity).getEyeHeight();
    }

    public static boolean isSideSolid(Object world, BlockPos pos, Direction side, boolean defaultValue) {
        BlockState state = ((BlockGetter) world).getBlockState(pos);
        return state == null ? defaultValue : state.getBlock().isCube();
    }

    private static volatile ClientLevel realWorld;

    @SuppressWarnings("ReferenceEquality") // the scene world is another instance than the real one
    public static boolean isSceneWorld(Level world) {
        return world != null && world.isClient && world != realWorld;
    }

    public static ClientLevel realWorld() {
        return realWorld;
    }

    public static void setRealWorld(ClientLevel world) {
        realWorld = world;
    }

    @SuppressWarnings("ReferenceEquality") // detects whether a listener replaced the sound
    public static SoundPool postPlaySound(SoundEngine engine, SoundManager manager, ResourceLocation location, Operation<SoundPool> original, LocalRef<SoundInstance> sound, CallbackInfo ci) {
        SoundPool pool = original.call(manager, location);
        PlaySoundEvent event = new PlaySoundEvent(engine, sound.get(), pool == null ? null : pool.getCategory());
        MinecraftForge.EVENT_BUS.post(event);
        if (event.result == null) {
            ci.cancel();
            return pool;
        }
        if (event.result == sound.get() && event.result.getLocation().equals(location)) return pool;
        sound.set(event.result);
        return original.call(manager, event.result.getLocation());
    }
}
