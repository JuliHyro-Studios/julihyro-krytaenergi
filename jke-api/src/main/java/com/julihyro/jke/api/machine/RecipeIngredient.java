package com.julihyro.jke.api.machine;

/**
 * Ingredient entry for a loader-agnostic JKE machine recipe.
 * When {@code slot} is empty/null, the ingredient matches any available input slot (shapeless).
 */
public record RecipeIngredient(String itemId, int count, String slot) {
    public RecipeIngredient(String itemId, int count) {
        this(itemId, count, null);
    }

    public boolean isShapeless() {
        return slot == null || slot.isBlank();
    }
}
