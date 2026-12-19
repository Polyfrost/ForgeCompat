package net.minecraftforge.fml.common.registry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.registry.IdRegistry;

import java.util.Iterator;
import java.util.Set;

public class FMLControlledNamespacedRegistry<I> extends IdRegistry<ResourceLocation, I> {
    private final IdRegistry<ResourceLocation, I> delegate;

    public FMLControlledNamespacedRegistry(IdRegistry<ResourceLocation, I> delegate) {
        this.delegate = delegate;
    }

    @SuppressWarnings("unchecked") // Forge API takes Object; callers pass registry entries
    public ResourceLocation getNameForObject(Object thing) {
        return delegate.getKey((I) thing);
    }

    public I getObject(ResourceLocation name) {
        return delegate.get(name);
    }

    public I getObjectById(int id) {
        return delegate.get(id);
    }

    public int getId(ResourceLocation name) {
        I thing = delegate.get(name);
        return thing == null ? -1 : delegate.getId(thing);
    }

    public I getRaw(int id) {
        return delegate.get(id);
    }

    public Iterable<I> typeSafeIterable() {
        return delegate;
    }

    @Override
    public I get(ResourceLocation key) {
        return delegate.get(key);
    }

    @Override
    public ResourceLocation getKey(I value) {
        return delegate.getKey(value);
    }

    @Override
    public boolean containsKey(ResourceLocation key) {
        return delegate.containsKey(key);
    }

    @Override
    public int getId(I value) {
        return delegate.getId(value);
    }

    @Override
    public I get(int id) {
        return delegate.get(id);
    }

    @Override
    public Iterator<I> iterator() {
        return delegate.iterator();
    }

    @Override
    public Set<ResourceLocation> keySet() {
        return delegate.keySet();
    }
}
