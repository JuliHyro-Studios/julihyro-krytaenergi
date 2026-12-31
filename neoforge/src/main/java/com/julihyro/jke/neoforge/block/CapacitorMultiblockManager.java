package com.julihyro.jke.neoforge.block;

import com.julihyro.jke.core.multiblock.JkeMultiblockEngine;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Per-level container owning the {@link JkeMultiblockEngine} instance for NeoForge dimensions.
 */
public final class CapacitorMultiblockManager {
    private static final Map<ResourceKey<Level>, JkeMultiblockEngine> ENGINES = new WeakHashMap<>();

    private CapacitorMultiblockManager() {}

    public static synchronized JkeMultiblockEngine get(Level level) {
        return ENGINES.computeIfAbsent(level.dimension(), k -> new JkeMultiblockEngine());
    }
}
