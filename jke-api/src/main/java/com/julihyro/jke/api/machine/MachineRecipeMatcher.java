package com.julihyro.jke.api.machine;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reusable matcher supporting both shapeless multi-slot ingredient matching and optional slot-pinned ingredients.
 */
public final class MachineRecipeMatcher {
    private MachineRecipeMatcher() {}

    /**
     * Checks whether the provided slot contents satisfy all recipe ingredients.
     *
     * @param slotItemIds item ID per input slot (empty/null for empty slot)
     * @param slotCounts  item count per input slot
     * @param slotNames   logical slot names (e.g. "top", "left", "right")
     */
    public static boolean matches(IMachineRecipe recipe, String[] slotItemIds, int[] slotCounts, String[] slotNames) {
        if (recipe == null || slotItemIds == null || slotCounts == null) return false;

        int len = Math.min(slotItemIds.length, slotCounts.length);
        int[] availableCounts = new int[len];
        System.arraycopy(slotCounts, 0, availableCounts, 0, len);

        List<RecipeIngredient> ingredients = recipe.getRecipeIngredients();

        // First match pinned-slot ingredients
        for (RecipeIngredient ing : ingredients) {
            if (ing.isShapeless()) continue;
            int idx = findNamedSlot(slotNames, ing.slot());
            if (idx < 0 || idx >= len) return false;
            if (!ing.itemId().equals(slotItemIds[idx]) || availableCounts[idx] < ing.count()) {
                return false;
            }
            availableCounts[idx] -= ing.count();
        }

        // Then match shapeless ingredients by summing remaining matching counts
        Map<String, Integer> needed = new HashMap<>();
        for (RecipeIngredient ing : ingredients) {
            if (!ing.isShapeless()) continue;
            needed.merge(ing.itemId(), ing.count(), Integer::sum);
        }

        for (Map.Entry<String, Integer> e : needed.entrySet()) {
            int remainingNeed = e.getValue();
            String id = e.getKey();
            for (int i = 0; i < len && remainingNeed > 0; i++) {
                if (id.equals(slotItemIds[i]) && availableCounts[i] > 0) {
                    int take = Math.min(remainingNeed, availableCounts[i]);
                    availableCounts[i] -= take;
                    remainingNeed -= take;
                }
            }
            if (remainingNeed > 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * Computes how many items to consume from each input slot for a matched recipe.
     */
    public static int[] computeConsumption(IMachineRecipe recipe, String[] slotItemIds, int[] slotCounts, String[] slotNames) {
        int len = Math.min(slotItemIds.length, slotCounts.length);
        int[] consume = new int[len];
        int[] available = new int[len];
        System.arraycopy(slotCounts, 0, available, 0, len);

        for (RecipeIngredient ing : recipe.getRecipeIngredients()) {
            if (ing.isShapeless()) continue;
            int idx = findNamedSlot(slotNames, ing.slot());
            if (idx >= 0 && idx < len) {
                consume[idx] += ing.count();
                available[idx] -= ing.count();
            }
        }

        for (RecipeIngredient ing : recipe.getRecipeIngredients()) {
            if (!ing.isShapeless()) continue;
            int rem = ing.count();
            for (int i = 0; i < len && rem > 0; i++) {
                if (ing.itemId().equals(slotItemIds[i]) && available[i] > 0) {
                    int take = Math.min(rem, available[i]);
                    available[i] -= take;
                    consume[i] += take;
                    rem -= take;
                }
            }
        }
        return consume;
    }

    private static int findNamedSlot(String[] names, String target) {
        if (names == null || target == null) return -1;
        for (int i = 0; i < names.length; i++) {
            if (target.equalsIgnoreCase(names[i])) {
                return i;
            }
        }
        return -1;
    }
}
