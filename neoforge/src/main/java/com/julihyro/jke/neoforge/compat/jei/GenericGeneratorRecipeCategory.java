package com.julihyro.jke.neoforge.compat.jei;

import com.julihyro.jke.api.generator.IGeneratorDisplayDescriptor;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/**
 * Generic JEI category built automatically from any registered {@link IGeneratorDisplayDescriptor}.
 * Contains zero generator-specific logic.
 */
public final class GenericGeneratorRecipeCategory implements IRecipeCategory<IGeneratorDisplayDescriptor.DisplayEntry> {
    private static final int WIDTH = 156;
    private static final int HEIGHT = 42;

    private final IGeneratorDisplayDescriptor descriptor;
    private final RecipeType<IGeneratorDisplayDescriptor.DisplayEntry> recipeType;
    private final IDrawable icon;

    public GenericGeneratorRecipeCategory(IGuiHelper guiHelper, IGeneratorDisplayDescriptor descriptor) {
        this.descriptor = descriptor;
        ResourceLocation id = ResourceLocation.tryParse(descriptor.getGeneratorId());
        if (id == null) {
            id = ResourceLocation.fromNamespaceAndPath("jke", "generator_generic");
        }
        this.recipeType = RecipeType.create(id.getNamespace(), id.getPath(), IGeneratorDisplayDescriptor.DisplayEntry.class);

        ItemStack iconStack = ItemStack.EMPTY;
        List<String> catalysts = descriptor.getCatalystItemIds();
        if (!catalysts.isEmpty()) {
            ResourceLocation catId = ResourceLocation.tryParse(catalysts.get(0));
            if (catId != null) {
                Item item = BuiltInRegistries.ITEM.get(catId);
                iconStack = new ItemStack(item);
            }
        }
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, iconStack);
    }

    @Override public RecipeType<IGeneratorDisplayDescriptor.DisplayEntry> getRecipeType() { return recipeType; }
    @Override public Component getTitle() { return Component.literal(descriptor.getDisplayName()); }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return WIDTH; }
    @Override public int getHeight() { return HEIGHT; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, IGeneratorDisplayDescriptor.DisplayEntry entry, IFocusGroup focuses) {
        var inputSlot = builder.addSlot(RecipeIngredientRole.INPUT, 10, 12);
        if (entry.isTag()) {
            ResourceLocation tagLoc = ResourceLocation.tryParse(entry.inputId());
            if (tagLoc != null) {
                inputSlot.addIngredients(Ingredient.of(TagKey.create(Registries.ITEM, tagLoc)));
            }
        } else {
            ResourceLocation itemLoc = ResourceLocation.tryParse(entry.inputId());
            if (itemLoc != null) {
                Item item = BuiltInRegistries.ITEM.get(itemLoc);
                inputSlot.addItemStack(new ItemStack(item));
            }
        }

        if (entry.remainderId() != null && !entry.remainderId().isBlank()) {
            ResourceLocation remLoc = ResourceLocation.tryParse(entry.remainderId());
            if (remLoc != null) {
                Item remItem = BuiltInRegistries.ITEM.get(remLoc);
                builder.addSlot(RecipeIngredientRole.OUTPUT, 128, 12)
                        .addItemStack(new ItemStack(remItem));
            }
        }
    }

    @Override
    public void draw(IGeneratorDisplayDescriptor.DisplayEntry entry, IRecipeSlotsView slotsView,
                     GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        graphics.fill(8, 10, 28, 30, 0xFF8B8B8B);
        graphics.drawString(font, "->", 34, 16, 0xFFEA580C, false);
        graphics.drawString(font, entry.primaryLabel(), 50, 10, 0xFF1F242A, false);
        if (entry.secondaryLabel() != null && !entry.secondaryLabel().isBlank()) {
            graphics.drawString(font, entry.secondaryLabel(), 50, 23, 0xFF555B64, false);
        }
    }
}
