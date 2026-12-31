package com.julihyro.jke.api.ui;

/**
 * Semantic slot role used to draw a shared base slot texture ({@code jke:textures/gui/slot_base.png})
 * with a crisp colored border tint and optional silhouette icon.
 *
 * <p>Addons may override border colors or drawing logic via {@link JkeWidgetBuilder.Engine#drawColoredSlot}.
 */
public enum SlotRole {
    NORMAL(0, 0x00000000, null),
    INPUT(1, 0xFFDC2626, null),
    OUTPUT(2, 0xFF2563EB, null),
    ENERGY_DISCHARGE(3, 0xFF16A34A, "jke:textures/gui/icons/slot_energy.png"),
    ENERGY_CHARGE(4, 0xFF0891B2, "jke:textures/gui/icons/slot_charge.png"),
    ARMOR_HELMET(5, 0xFF64748B, "jke:textures/gui/icons/slot_helmet.png"),
    ARMOR_CHESTPLATE(6, 0xFF64748B, "jke:textures/gui/icons/slot_chestplate.png"),
    ARMOR_LEGGINGS(7, 0xFF64748B, "jke:textures/gui/icons/slot_leggings.png"),
    ARMOR_BOOTS(8, 0xFF64748B, "jke:textures/gui/icons/slot_boots.png"),
    OFFHAND(9, 0xFF64748B, "jke:textures/gui/icons/slot_shield.png"),
    UPGRADE_INSERT(10, 0xFFD97706, "jke:textures/gui/icons/upgrade.png"),
    UPGRADE_EXPORT(11, 0xFFB45309, null),
    EXTRA_1(12, 0xFFFACC15, null),
    EXTRA_2(13, 0xFFEAB308, null);

    public static final String BASE_SLOT_TEXTURE = "jke:textures/gui/slot_base.png";
    public static final String DISCHARGE_SLOT_ICON = "jke:textures/gui/icons/slot_discharge.png";

    private final int id;
    private final int borderColorArgb;
    private final String iconTexture;

    SlotRole(int id, int borderColorArgb, String iconTexture) {
        this.id = id;
        this.borderColorArgb = borderColorArgb;
        this.iconTexture = iconTexture;
    }

    public int getId() {
        return id;
    }

    public int getBorderColorArgb() {
        return borderColorArgb;
    }

    public String getIconTexture() {
        return iconTexture;
    }

    public boolean hasColoredBorder() {
        return ((borderColorArgb >>> 24) & 0xFF) > 0;
    }
}
