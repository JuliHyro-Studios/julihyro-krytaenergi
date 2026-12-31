package com.julihyro.jke.neoforge.client;

import com.julihyro.jke.api.ui.JkeCanvas;
import com.julihyro.jke.api.ui.SlotRole;
import com.julihyro.jke.core.upgrade.CoreUpgradeCards;
import com.julihyro.jke.neoforge.item.UpgradeCardItem;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Thin NeoForge 1.21.1 adapter mapping {@link JkeCanvas} directly to Minecraft's {@link GuiGraphics}.
 * Uses native 1.21.1 sprites for fixed 18x18 slots and 9-slice buttons, real item textures for upgrade card icons,
 * crisp 1px beveled code rendering for tabs, and JKE's slot-matched recessed energy bar.
 */
public final class NeoForgeJkeCanvas implements JkeCanvas {
    private static final ResourceLocation SLOT_BASE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("jke", "textures/gui/slot_base.png");
    private static final Map<String, ResourceLocation> ICON_CACHE = new HashMap<>();
    private static final ResourceLocation BUTTON_SPRITE =
            ResourceLocation.withDefaultNamespace("widget/button");
    private static final ResourceLocation BUTTON_HIGHLIGHTED_SPRITE =
            ResourceLocation.withDefaultNamespace("widget/button_highlighted");

    private static final Map<String, Item> CARD_ITEM_CACHE = new HashMap<>();

    private final GuiGraphics graphics;
    private final Font font;

    public NeoForgeJkeCanvas(GuiGraphics graphics, Font font) {
        this.graphics = graphics;
        this.font = font;
    }

    @Override
    public void fillRect(int x, int y, int width, int height, int argbColor) {
        graphics.fill(x, y, x + width, y + height, argbColor);
    }

    @Override
    public void fillGradientVertical(int x, int y, int width, int height, int topColorArgb, int bottomColorArgb) {
        graphics.fillGradient(x, y, x + width, y + height, topColorArgb, bottomColorArgb);
    }

    @Override
    public void fillGradientHorizontal(int x, int y, int width, int height, int leftColorArgb, int rightColorArgb) {
        int steps = Math.max(1, Math.min(width, 32));
        for (int i = 0; i < steps; i++) {
            float t = steps == 1 ? 0.0f : (float) i / (steps - 1);
            int color = lerpArgb(leftColorArgb, rightColorArgb, t);
            int x0 = x + (i * width) / steps;
            int x1 = x + ((i + 1) * width) / steps;
            graphics.fill(x0, y, x1, y + height, color);
        }
    }

    @Override
    public void drawBorder(int x, int y, int width, int height, int thickness, int argbColor) {
        graphics.fill(x, y, x + width, y + thickness, argbColor);
        graphics.fill(x, y + height - thickness, x + width, y + height, argbColor);
        graphics.fill(x, y, x + thickness, y + height, argbColor);
        graphics.fill(x + width - thickness, y, x + width, y + height, argbColor);
    }

    @Override
    public void drawText(String text, int x, int y, int argbColor, boolean shadow) {
        graphics.drawString(font, text, x, y, argbColor, shadow);
    }

    @Override
    public int getTextWidth(String text) {
        return font.width(text);
    }

    @Override
    public int getFontHeight() {
        return font.lineHeight;
    }

    @Override
    public void drawTooltip(List<String> lines, int mouseX, int mouseY) {
        List<Component> components = lines.stream().map(Component::literal).map(c -> (Component) c).toList();
        graphics.renderComponentTooltip(font, components, mouseX, mouseY);
    }

    @Override
    public void pushScissor(int x, int y, int width, int height) {
        graphics.enableScissor(x, y, x + width, y + height);
    }

    @Override
    public void popScissor() {
        graphics.disableScissor();
    }

    @Override
    public void drawSlotFrame(int x, int y) {
        graphics.blit(SLOT_BASE_TEXTURE, x, y, 0, 0, 18, 18, 18, 18);
    }

    @Override
    public void drawIcon(String texturePath, int x, int y, int width, int height) {
        if (texturePath == null || texturePath.isEmpty()) return;
        ResourceLocation rl = ICON_CACHE.computeIfAbsent(texturePath, ResourceLocation::parse);
        graphics.blit(rl, x, y, 0, 0, width, height, width, height);
    }

    @Override
    public void drawColoredSlot(int x, int y, SlotRole role, String iconTextureOverride) {
        drawSlotFrame(x, y);
        if (role != null && role.hasColoredBorder()) {
            drawBorder(x, y, 18, 18, 1, role.getBorderColorArgb());
        }
        if (iconTextureOverride != null && !iconTextureOverride.isEmpty()) {
            drawIcon(iconTextureOverride, x + 1, y + 1, 16, 16);
        }
    }

    @Override
    public void drawButton(int x, int y, int width, int height, boolean active, boolean hovered) {
        if (active) {
            JkeCanvas.super.drawButton(x, y, width, height, true, hovered);
        } else {
            ResourceLocation sprite = hovered ? BUTTON_HIGHLIGHTED_SPRITE : BUTTON_SPRITE;
            graphics.blitSprite(sprite, x, y, width, height);
        }
    }

    @Override
    public void drawCardIcon(String cardId, int x, int y, int size, int fallbackColorArgb, boolean dimmed) {
        Item item = UpgradeCardItem.resolveItem(cardId);
        if (item == null) {
            JkeCanvas.super.drawCardIcon(cardId, x, y, size, fallbackColorArgb, dimmed);
            return;
        }
        float scale = size / 16.0f;
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0f);
        graphics.pose().scale(scale, scale, 1.0f);
        graphics.renderItem(new ItemStack(item), 0, 0);
        graphics.pose().popPose();

        if (dimmed) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0f, 0.0f, 160.0f);
            graphics.fill(x, y, x + size, y + size, 0x90A4A4A4);
            graphics.pose().popPose();
        }
    }


    private static int lerpArgb(int c0, int c1, float t) {
        int a0 = (c0 >>> 24) & 0xFF, r0 = (c0 >>> 16) & 0xFF, g0 = (c0 >>> 8) & 0xFF, b0 = c0 & 0xFF;
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int a = Math.round(a0 + (a1 - a0) * t);
        int r = Math.round(r0 + (r1 - r0) * t);
        int g = Math.round(g0 + (g1 - g0) * t);
        int b = Math.round(b0 + (b1 - b0) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
