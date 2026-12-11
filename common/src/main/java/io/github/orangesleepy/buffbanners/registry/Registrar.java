package io.github.orangesleepy.buffbanners.registry;

import net.minecraft.resources.ResourceLocation;

/** Registers one object in one registry; each loader provides its own. */
@FunctionalInterface
public interface Registrar<T> {
    void register(ResourceLocation id, T value);
}
