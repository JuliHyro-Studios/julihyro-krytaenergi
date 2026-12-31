package com.julihyro.jke.neoforge.compat.jei;

import com.julihyro.jke.api.generator.GeneratorDataRegistry;
import com.julihyro.jke.api.generator.IGeneratorDisplayDescriptor;
import com.julihyro.jke.api.upgrade.IUpgradeCard;
import com.julihyro.jke.common.ui.MetallurgicInfuserScreenController;
import com.julihyro.jke.core.upgrade.CoreUpgradeCards;
import com.julihyro.jke.core.upgrade.JkeUpgradeRegistry;
import com.julihyro.jke.neoforge.JulihyroKrytaEnergiMod;
import com.julihyro.jke.neoforge.client.CapacitorScreen;
import com.julihyro.jke.neoforge.client.HeatGeneratorScreen;
import com.julihyro.jke.neoforge.client.MetallurgicInfuserScreen;
import com.julihyro.jke.neoforge.recipe.MetallurgicInfuserRecipe;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

/**
 * Optional JEI plugin for Julihyro KrytaEnergi.
 * Automatically discovered when JEI is installed; completely ignored when absent.
 * Generator categories are generated generically from {@link GeneratorDataRegistry#getDisplayDescriptors()}.
 */
@JeiPlugin
public final class JkeJeiPlugin implements IModPlugin {
    public static final ResourceLocation PLUGIN_UID =
            ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "jei_plugin");

    private final List<GenericGeneratorRecipeCategory> generatorCategories = new ArrayList<>();

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new MetallurgicInfuserRecipeCategory(registration.getJeiHelpers().getGuiHelper()));

        generatorCategories.clear();
        for (IGeneratorDisplayDescriptor descriptor : List.copyOf(GeneratorDataRegistry.getDisplayDescriptors())) {
            GenericGeneratorRecipeCategory category = new GenericGeneratorRecipeCategory(
                    registration.getJeiHelpers().getGuiHelper(), descriptor);
            generatorCategories.add(category);
            registration.addRecipeCategories(category);
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (Minecraft.getInstance().level != null) {
            RecipeManager manager = Minecraft.getInstance().level.getRecipeManager();
            List<MetallurgicInfuserRecipe> recipes = manager.getAllRecipesFor(JkeRegistries.METALLURGIC_INFUSER_RECIPE_TYPE.get())
                    .stream()
                    .map(RecipeHolder::value)
                    .toList();
            registration.addRecipes(MetallurgicInfuserRecipeCategory.RECIPE_TYPE, recipes);
        }

        // Automatically register recipes for every generator display descriptor
        List<IGeneratorDisplayDescriptor> descriptors = List.copyOf(GeneratorDataRegistry.getDisplayDescriptors());
        for (int i = 0; i < generatorCategories.size() && i < descriptors.size(); i++) {
            GenericGeneratorRecipeCategory category = generatorCategories.get(i);
            IGeneratorDisplayDescriptor descriptor = descriptors.get(i);
            registration.addRecipes(category.getRecipeType(), descriptor.getEntries());
        }

        // Wrench usage
        registration.addIngredientInfo(
                new ItemStack(JkeRegistries.WRENCH.get()),
                VanillaTypes.ITEM_STACK,
                Component.literal("Shift + Right-Click a face to cycle its port mode."),
                Component.literal("Scroll to switch the active port channel.")
        );

        // Capacitors
        List<ItemStack> capacitors = List.of(
                new ItemStack(JkeRegistries.IRON_CAPACITOR_ITEM.get()),
                new ItemStack(JkeRegistries.GOLD_CAPACITOR_ITEM.get()),
                new ItemStack(JkeRegistries.DIAMOND_CAPACITOR_ITEM.get()),
                new ItemStack(JkeRegistries.EMERALD_CAPACITOR_ITEM.get()),
                new ItemStack(JkeRegistries.NETHERITE_CAPACITOR_ITEM.get()),
                new ItemStack(JkeRegistries.NETHER_STAR_CAPACITOR_ITEM.get())
        );
        registration.addIngredientInfo(
                capacitors,
                VanillaTypes.ITEM_STACK,
                Component.literal("Adjacent same-tier capacitors merge into a shared energy bank with a unified upgrade pool.")
        );

        // Metallurgic Infusers
        List<ItemStack> machines = List.of(
                new ItemStack(JkeRegistries.METALLURGIC_INFUSER_ITEM.get()),
                new ItemStack(JkeRegistries.ADVANCED_METALLURGIC_INFUSER_ITEM.get()),
                new ItemStack(JkeRegistries.ELITE_METALLURGIC_INFUSER_ITEM.get()),
                new ItemStack(JkeRegistries.ULTIMATE_METALLURGIC_INFUSER_ITEM.get())
        );
        registration.addIngredientInfo(
                machines,
                VanillaTypes.ITEM_STACK,
                Component.literal("Processes infused components and circuits used across JKE equipment. Higher tiers operate additional parallel lanes.")
        );

        // Heat Generators
        List<ItemStack> heatGenerators = List.of(
                new ItemStack(JkeRegistries.HEAT_GENERATOR_ITEM.get()),
                new ItemStack(JkeRegistries.ADVANCED_HEAT_GENERATOR_ITEM.get()),
                new ItemStack(JkeRegistries.ELITE_HEAT_GENERATOR_ITEM.get()),
                new ItemStack(JkeRegistries.ULTIMATE_HEAT_GENERATOR_ITEM.get())
        );
        registration.addIngredientInfo(
                heatGenerators,
                VanillaTypes.ITEM_STACK,
                Component.literal("Converts solid fuels into internal hot fluid (mB) and consumes it per tick to produce FE. ITEM ports accept INPUT only; ENERGY ports are OUTPUT only.")
        );

        // Upgrade cards
        registration.addIngredientInfo(
                new ItemStack(JkeRegistries.CAPACITY_UPGRADE_CARD.get()),
                VanillaTypes.ITEM_STACK,
                Component.literal("Increases capacitor storage capacity (+25% per card). Default max: " + maxCap(CoreUpgradeCards.CAPACITY_ID) + ".")
        );
        registration.addIngredientInfo(
                new ItemStack(JkeRegistries.IO_UPGRADE_CARD.get()),
                VanillaTypes.ITEM_STACK,
                Component.literal("Increases energy transfer rate (+50% per card). Default max: " + maxCap(CoreUpgradeCards.IO_ID) + ".")
        );
        registration.addIngredientInfo(
                new ItemStack(JkeRegistries.ENERGY_UPGRADE_CARD.get()),
                VanillaTypes.ITEM_STACK,
                Component.literal("Increases machine/generator internal buffer (+25% per card). Default max: " + maxCap(CoreUpgradeCards.ENERGY_ID) + ".")
        );
        registration.addIngredientInfo(
                new ItemStack(JkeRegistries.SPEED_UPGRADE_CARD.get()),
                VanillaTypes.ITEM_STACK,
                Component.literal("Increases machine processing speed or generator output rate (+25% per card). Default max: " + maxCap(CoreUpgradeCards.SPEED_ID) + ".")
        );
        registration.addIngredientInfo(
                new ItemStack(JkeRegistries.EFFICIENCY_UPGRADE_CARD.get()),
                VanillaTypes.ITEM_STACK,
                Component.literal("Reduces machine energy consumption or improves generator fuel efficiency. Default max: " + maxCap(CoreUpgradeCards.EFFICIENCY_ID) + ".")
        );
        registration.addIngredientInfo(
                new ItemStack(JkeRegistries.BONUS_OUTPUT_UPGRADE_CARD.get()),
                VanillaTypes.ITEM_STACK,
                Component.literal("Adds a chance for +1 bonus output (+10% per card, max 60%). Default max: " + maxCap(CoreUpgradeCards.BONUS_OUTPUT_ID) + ".")
        );
        registration.addIngredientInfo(
                new ItemStack(JkeRegistries.AUTO_EJECT_UPGRADE_CARD.get()),
                VanillaTypes.ITEM_STACK,
                Component.literal("Enables automatic item output to configured ITEM OUTPUT faces. Max: " + maxCap(CoreUpgradeCards.AUTO_EJECT_ID) + ".")
        );
        registration.addIngredientInfo(
                new ItemStack(JkeRegistries.TANK_UPGRADE_CARD.get()),
                VanillaTypes.ITEM_STACK,
                Component.literal("Increases generator internal fluid tank capacity (+50% per card). Default max: " + maxCap(CoreUpgradeCards.TANK_ID) + ".")
        );
    }

    private static int maxCap(String cardId) {
        return JkeUpgradeRegistry.getInstance().get(cardId)
                .map(IUpgradeCard::getDefaultMaxCount)
                .orElse(32);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(JkeRegistries.METALLURGIC_INFUSER_ITEM.get()), MetallurgicInfuserRecipeCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(JkeRegistries.ADVANCED_METALLURGIC_INFUSER_ITEM.get()), MetallurgicInfuserRecipeCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(JkeRegistries.ELITE_METALLURGIC_INFUSER_ITEM.get()), MetallurgicInfuserRecipeCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(JkeRegistries.ULTIMATE_METALLURGIC_INFUSER_ITEM.get()), MetallurgicInfuserRecipeCategory.RECIPE_TYPE);

        List<IGeneratorDisplayDescriptor> descriptors = List.copyOf(GeneratorDataRegistry.getDisplayDescriptors());
        for (int i = 0; i < generatorCategories.size() && i < descriptors.size(); i++) {
            GenericGeneratorRecipeCategory category = generatorCategories.get(i);
            IGeneratorDisplayDescriptor descriptor = descriptors.get(i);
            for (String itemId : descriptor.getCatalystItemIds()) {
                ResourceLocation loc = ResourceLocation.tryParse(itemId);
                if (loc != null) {
                    Item item = BuiltInRegistries.ITEM.get(loc);
                    registration.addRecipeCatalyst(new ItemStack(item), category.getRecipeType());
                }
            }
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(
                MetallurgicInfuserScreen.class,
                MetallurgicInfuserScreenController.LANES_START_X,
                MetallurgicInfuserScreenController.ARROW_Y,
                MetallurgicInfuserScreenController.LANE_STEP_X,
                MetallurgicInfuserScreenController.ARROW_H,
                MetallurgicInfuserRecipeCategory.RECIPE_TYPE
        );
        registration.addGuiContainerHandler(CapacitorScreen.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(CapacitorScreen screen) {
                return screen.getJeiExtraAreas();
            }
        });
        registration.addGuiContainerHandler(MetallurgicInfuserScreen.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(MetallurgicInfuserScreen screen) {
                return screen.getJeiExtraAreas();
            }
        });
        registration.addGuiContainerHandler(HeatGeneratorScreen.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(HeatGeneratorScreen screen) {
                return screen.getJeiExtraAreas();
            }
        });
    }
}
