package com.julihyro.jke.neoforge.compat.jei;

import com.julihyro.jke.api.energy.JkeUnits;
import com.julihyro.jke.api.machine.RecipeIngredient;
import com.julihyro.jke.neoforge.JulihyroKrytaEnergiMod;
import com.julihyro.jke.neoforge.recipe.MetallurgicInfuserRecipe;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Optional JEI RecipeCategory for the JKE Metallurgic Infuser.
 * Displays the main input slot, yellow Extra 1 / Extra 2 slots, output slot, energy cost, and time.
 */
public final class MetallurgicInfuserRecipeCategory implements IRecipeCategory<MetallurgicInfuserRecipe> {
    public static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "metallurgic_infuser");
    public static final RecipeType<MetallurgicInfuserRecipe> RECIPE_TYPE =
            RecipeType.create(JulihyroKrytaEnergiMod.MOD_ID, "metallurgic_infuser", MetallurgicInfuserRecipe.class);

    private static final int WIDTH = 148;
    private static final int HEIGHT = 80;

    private final IDrawable icon;

    public MetallurgicInfuserRecipeCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(JkeRegistries.METALLURGIC_INFUSER_ITEM.get()));
    }

    @Override public RecipeType<MetallurgicInfuserRecipe> getRecipeType() { return RECIPE_TYPE; }
    @Override public Component getTitle() { return Component.literal("Metallurgic Infuser"); }
    @Override public int getWidth() { return WIDTH; }
    @Override public int getHeight() { return HEIGHT; }
    @Override public IDrawable getIcon() { return icon; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MetallurgicInfuserRecipe recipe, IFocusGroup focuses) {
        // Slot coordinates matching Metallurgic Infuser layout: Extra 1 / Extra 2 on left, Main lane center
        List<RecipeIngredient> ingredients = recipe.getRecipeIngredients();
        for (int i = 0; i < ingredients.size(); i++) {
            RecipeIngredient ri = ingredients.get(i);
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(ri.itemId()));
            ItemStack stack = new ItemStack(item, Math.max(1, ri.count()));
            int x, y;
            String slot = ri.slot() == null ? "" : ri.slot().toLowerCase();
            if ("extra_1".equals(slot) || ("left".equals(slot))) {
                x = 6; y = 14;
            } else if ("extra_2".equals(slot) || ("right".equals(slot))) {
                x = 6; y = 44;
            } else if ("main".equals(slot) || ("top".equals(slot))) {
                x = 42; y = 6;
            } else {
                x = (i == 0) ? 42 : 6;
                y = (i == 0) ? 6 : (i == 1 ? 14 : 44);
            }
            builder.addSlot(RecipeIngredientRole.INPUT, x, y).addItemStack(stack);
        }

        builder.addSlot(RecipeIngredientRole.OUTPUT, 42, 54)
                .addItemStack(recipe.createResultStack());
    }

    @Override
    public void draw(MetallurgicInfuserRecipe recipe, IRecipeSlotsView slotsView, GuiGraphics graphics,
                     double mouseX, double mouseY) {
        // Yellow Extra 1 & Extra 2 slot backgrounds
        drawSlotBg(graphics, 5, 13, 0xFFFACC15);
        drawSlotBg(graphics, 5, 43, 0xFFEAB308);
        // Main Input (red) & Output (blue) slot backgrounds
        drawSlotBg(graphics, 41, 5, 0xFFDC2626);
        drawSlotBg(graphics, 41, 53, 0xFF2563EB);

        // Animated downward arrow
        int progressY = (int) ((System.currentTimeMillis() / 100L) % 18);
        graphics.fill(48, 28, 52, 46, 0xFF555555);
        graphics.fill(48, 28, 52, Math.min(46, 28 + progressY), 0xFFFACC15);
        graphics.fill(45, 44, 55, 46, 0xFF555555);
        graphics.fill(47, 46, 53, 48, 0xFF555555);
        graphics.fill(49, 48, 51, 50, 0xFF555555);

        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, "E1", 9, 4, 0xFFCA8A04, false);
        graphics.drawString(font, "E2", 9, 34, 0xFFCA8A04, false);

        String energyStr = JkeUnits.formatJke(recipe.getEnergyFe());
        String timeStr = String.format("%.1fs (%dt)", recipe.getProcessTicks() / 20.0, recipe.getProcessTicks());
        graphics.drawString(font, "Tier: " + recipe.getMinTier(), 72, 10, 0xFF404040, false);
        graphics.drawString(font, "Energy:", 72, 26, 0xFF7A5610, false);
        graphics.drawString(font, energyStr, 72, 37, 0xFF404040, false);
        graphics.drawString(font, "Time:", 72, 52, 0xFF7A5610, false);
        graphics.drawString(font, timeStr, 72, 63, 0xFF404040, false);
    }

    private static void drawSlotBg(GuiGraphics g, int x, int y, int borderArgb) {
        g.fill(x, y, x + 18, y + 18, borderArgb);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }
}
