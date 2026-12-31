package com.julihyro.jke.common.ui;

import com.julihyro.jke.api.ui.GuiRect;
import com.julihyro.jke.api.ui.JkeCanvas;
import com.julihyro.jke.api.ui.JkeTheme;
import com.julihyro.jke.api.ui.JkeWidgetBuilder;
import com.julihyro.jke.api.ui.SlotRole;

/**
 * Reusable Mekanism-style flush left-side panel hosting:
 * <ul>
 *   <li>Optional top pair: <b>Charge</b> slot (cyan border) &amp; <b>Discharge</b> slot (green border).</li>
 *   <li>Bottom 5 slots: <b>Helmet, Chestplate, Leggings, Boots, Offhand/Shield</b> mapped to player inventory.</li>
 * </ul>
 *
 * <p>Addons can attach this widget to any Capacitor or Machine GUI and call {@link #getBounds()}
 * to register it inside JEI's {@code getGuiExtraAreas(...)}.
 */
public final class EquipmentRailWidget {
    public static final int WIDTH = 26;
    public static final int SLOT_OFFSET_X = 4;
    public static final int SLOT_STEP_Y = 18;
    public static final int SECTION_GAP = 4;

    private final int x;
    private final int y;
    private final int height;
    private final boolean includeEnergySlots;
    private final JkeWidgetBuilder.Engine engine;

    public EquipmentRailWidget(int panelLeft, int y, boolean includeEnergySlots) {
        this(panelLeft, y, includeEnergySlots, JkeWidgetBuilder.DEFAULT_ENGINE);
    }

    public EquipmentRailWidget(int panelLeft, int y, boolean includeEnergySlots, JkeWidgetBuilder.Engine engine) {
        this.includeEnergySlots = includeEnergySlots;
        this.height = includeEnergySlots
                ? (4 + 2 * SLOT_STEP_Y + SECTION_GAP + 5 * SLOT_STEP_Y + 4) // 138px
                : (4 + 5 * SLOT_STEP_Y + 4);                                // 98px
        this.x = panelLeft - WIDTH + 1;
        this.y = y;
        this.engine = engine == null ? JkeWidgetBuilder.DEFAULT_ENGINE : engine;
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public int getHeight() { return height; }
    public boolean hasEnergySlots() { return includeEnergySlots; }

    /** Screen-space X coordinate for any slot frame inside this rail. */
    public int getSlotX() {
        return x + SLOT_OFFSET_X;
    }

    /** Screen-space Y coordinate for the Charge slot (only valid if {@link #hasEnergySlots()}). */
    public int getChargeSlotY() {
        return y + 4;
    }

    /** Screen-space Y coordinate for the Discharge slot (only valid if {@link #hasEnergySlots()}). */
    public int getDischargeSlotY() {
        return y + 4 + SLOT_STEP_Y;
    }

    /** Screen-space Y coordinate for equipment slot {@code 0..4} (0=Helmet, 1=Chestplate, 2=Leggings, 3=Boots, 4=Offhand). */
    public int getEquipmentSlotY(int index) {
        int base = includeEnergySlots ? (y + 4 + 2 * SLOT_STEP_Y + SECTION_GAP) : (y + 4);
        return base + index * SLOT_STEP_Y;
    }

    public GuiRect getBounds() {
        return new GuiRect(x, y, WIDTH, height);
    }

    public void render(JkeCanvas canvas, int mouseX, int mouseY) {
        canvas.fillRect(x, y, WIDTH, height, JkeTheme.VANILLA_BG);
        canvas.fillRect(x, y, WIDTH, 1, JkeTheme.VANILLA_OUTER_BORDER);
        canvas.fillRect(x, y + height - 1, WIDTH, 1, JkeTheme.VANILLA_OUTER_BORDER);
        canvas.fillRect(x, y, 1, height, JkeTheme.VANILLA_OUTER_BORDER);
        canvas.fillRect(x + 1, y + 1, WIDTH - 1, 1, JkeTheme.VANILLA_HIGHLIGHT);
        canvas.fillRect(x + 1, y + 1, 1, height - 2, JkeTheme.VANILLA_HIGHLIGHT);
        canvas.fillRect(x + 1, y + height - 2, WIDTH - 1, 1, JkeTheme.VANILLA_SHADOW);

        if (includeEnergySlots) {
            engine.drawColoredSlot(canvas, getSlotX(), getChargeSlotY(), SlotRole.ENERGY_CHARGE);
            engine.drawColoredSlot(canvas, getSlotX(), getDischargeSlotY(), SlotRole.ENERGY_DISCHARGE, SlotRole.DISCHARGE_SLOT_ICON);
            // Subtle divider line separating energy slots from armor/offhand slots
            int divY = y + 4 + 2 * SLOT_STEP_Y + 2;
            canvas.fillRect(x + 4, divY, WIDTH - 8, 1, JkeTheme.VANILLA_SHADOW);
        }

        SlotRole[] roles = {
                SlotRole.ARMOR_HELMET,
                SlotRole.ARMOR_CHESTPLATE,
                SlotRole.ARMOR_LEGGINGS,
                SlotRole.ARMOR_BOOTS,
                SlotRole.OFFHAND
        };
        for (int i = 0; i < roles.length; i++) {
            engine.drawColoredSlot(canvas, getSlotX(), getEquipmentSlotY(i), roles[i]);
        }
    }
}
