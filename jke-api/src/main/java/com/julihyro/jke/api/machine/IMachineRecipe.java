package com.julihyro.jke.api.machine;

import java.util.List;

/**
 * Loader-agnostic contract for a JKE machine recipe (used by core {@code jke:metallurgic_infuser} and addon machines).
 */
public interface IMachineRecipe {
    String getId();
    List<RecipeIngredient> getRecipeIngredients();
    String getResultItemId();
    int getResultCount();
    long getEnergyFe();
    int getProcessTicks();

    /**
     * Minimum {@link IMachineTier#getTierLevel()} required to craft this recipe (defaults to {@code 1}).
     */
    default int getMinTier() {
        return 1;
    }
}
