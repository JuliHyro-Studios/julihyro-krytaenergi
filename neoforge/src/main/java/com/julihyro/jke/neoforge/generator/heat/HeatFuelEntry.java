package com.julihyro.jke.neoforge.generator.heat;

import org.jetbrains.annotations.Nullable;

/**
 * Single burnable entry inside a {@code jke:heat_generator} JSON fuel list.
 */
public record HeatFuelEntry(
        String inputId,
        boolean isTag,
        int fluidMb,
        @Nullable String remainderItemId
) {}
