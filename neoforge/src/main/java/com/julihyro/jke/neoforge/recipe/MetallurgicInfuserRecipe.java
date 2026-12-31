package com.julihyro.jke.neoforge.recipe;

import com.julihyro.jke.api.machine.IMachineRecipe;
import com.julihyro.jke.api.machine.MachineRecipeMatcher;
import com.julihyro.jke.api.machine.RecipeIngredient;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Custom {@code jke:metallurgic_infuser} recipe supporting 1 main input slot plus
 * 2 shared extra slots ({@code "main"}, {@code "extra_1"}, {@code "extra_2"}) and
 * optional {@code min_tier} gating.
 */
public final class MetallurgicInfuserRecipe implements Recipe<RecipeInput>, IMachineRecipe {
    public static final String SLOT_MAIN = "main";
    public static final String SLOT_EXTRA_1 = "extra_1";
    public static final String SLOT_EXTRA_2 = "extra_2";
    public static final String[] SLOT_NAMES = new String[] { SLOT_MAIN, SLOT_EXTRA_1, SLOT_EXTRA_2 };

    private final List<RecipeIngredient> ingredients;
    private final String resultItemId;
    private final int resultCount;
    private final long energyFe;
    private final int processTicks;
    private final int minTier;

    public MetallurgicInfuserRecipe(List<RecipeIngredient> ingredients,
                                    String resultItemId,
                                    int resultCount,
                                    long energyFe,
                                    int processTicks) {
        this(ingredients, resultItemId, resultCount, energyFe, processTicks, 1);
    }

    public MetallurgicInfuserRecipe(List<RecipeIngredient> ingredients,
                                    String resultItemId,
                                    int resultCount,
                                    long energyFe,
                                    int processTicks,
                                    int minTier) {
        this.ingredients = List.copyOf(ingredients);
        this.resultItemId = resultItemId;
        this.resultCount = Math.max(1, resultCount);
        this.energyFe = Math.max(1L, energyFe);
        this.processTicks = Math.max(1, processTicks);
        this.minTier = Math.max(1, minTier);
    }

    @Override public String getId() { return resultItemId; }
    @Override public List<RecipeIngredient> getRecipeIngredients() { return ingredients; }
    @Override public String getResultItemId() { return resultItemId; }
    @Override public int getResultCount() { return resultCount; }
    @Override public long getEnergyFe() { return energyFe; }
    @Override public int getProcessTicks() { return processTicks; }
    @Override public int getMinTier() { return minTier; }

    public ItemStack createResultStack() {
        ResourceLocation loc = ResourceLocation.tryParse(resultItemId);
        if (loc == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.get(loc);
        return new ItemStack(item, resultCount);
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        String[] ids = new String[3];
        int[] counts = new int[3];
        for (int i = 0; i < 3; i++) {
            ItemStack st = i < input.size() ? input.getItem(i) : ItemStack.EMPTY;
            ids[i] = st.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(st.getItem()).toString();
            counts[i] = st.isEmpty() ? 0 : st.getCount();
        }
        return MachineRecipeMatcher.matches(this, ids, counts, SLOT_NAMES);
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return createResultStack();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return createResultStack();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return JkeRegistries.METALLURGIC_INFUSER_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return JkeRegistries.METALLURGIC_INFUSER_RECIPE_TYPE.get();
    }
}
