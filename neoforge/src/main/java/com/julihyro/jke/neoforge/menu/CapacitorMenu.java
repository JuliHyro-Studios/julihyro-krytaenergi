package com.julihyro.jke.neoforge.menu;

import com.julihyro.jke.api.energy.IEnergyItemSlots;
import com.julihyro.jke.common.ui.CapacitorScreenController;
import com.julihyro.jke.common.ui.EquipmentRailWidget;
import com.julihyro.jke.common.ui.UpgradeOverlayController;
import com.julihyro.jke.core.upgrade.CoreUpgradeCards;
import com.julihyro.jke.core.upgrade.UpgradeInventoryHandler;
import com.julihyro.jke.neoforge.block.CapacitorBlockEntity;
import com.julihyro.jke.neoforge.item.UpgradeCardItem;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;

/**
 * Container menu for Capacitors and the shared Upgrade Overlay (Insert slot, Export slot, Player inventory).
 */
public final class CapacitorMenu extends AbstractContainerMenu {
    public static final int SLOT_INSERT = 0;
    public static final int SLOT_EXPORT = 1;

    private static final int IDX_CHARGE = 0;
    private static final int IDX_DISCHARGE = 1;
    private static final int IDX_UPG_INSERT = 7;
    private static final int IDX_UPG_EXPORT = 8;
    private static final int MAIN_INV_START = 9;
    private static final int MAIN_INV_END = 45;
    private static final int OVERLAY_INV_START = 45;
    private static final int OVERLAY_INV_END = 81;

    private final CapacitorBlockEntity blockEntity;
    private final SimpleContainer upgradeSlots = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            processInsertSlot();
        }
    };

    private boolean overlaySlotsVisible = false;
    private boolean sideConfigOpen = false;
    private String statusMessage = "";

    public CapacitorMenu(int containerId, Inventory playerInv, FriendlyByteBuf extraData) {
        this(containerId, playerInv, getEntity(playerInv, extraData.readBlockPos()));
    }

    public CapacitorMenu(int containerId, Inventory playerInv, CapacitorBlockEntity blockEntity) {
        super(JkeRegistries.CAPACITOR_MENU.get(), containerId);
        this.blockEntity = blockEntity;

        // 0..1: Left Equipment & Charge/Discharge Rail slots (active on main Capacitor view only)
        final int railSlotX = -EquipmentRailWidget.WIDTH + 1 + EquipmentRailWidget.SLOT_OFFSET_X + 1;
        final int railY = CapacitorScreenController.EQUIP_RAIL_REL_Y;
        addSlot(new Slot(blockEntity.getSharedEnergyItemSlots(), IEnergyItemSlots.ENERGY_SLOT_CHARGE,
                railSlotX, railY + 4 + 1) {
            @Override public boolean isActive() { return !overlaySlotsVisible && !sideConfigOpen; }
        });
        addSlot(new Slot(blockEntity.getSharedEnergyItemSlots(), IEnergyItemSlots.ENERGY_SLOT_DISCHARGE,
                railSlotX, railY + 4 + EquipmentRailWidget.SLOT_STEP_Y + 1) {
            @Override public boolean isActive() { return !overlaySlotsVisible && !sideConfigOpen; }
        });
        // 2..6: Player armor (39=Head, 38=Chest, 37=Legs, 36=Feet) + Offhand (40)
        int[] equipIndices = {39, 38, 37, 36, 40};
        EquipmentSlot[] equipSlots = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND
        };
        for (int i = 0; i < 5; i++) {
            final EquipmentSlot eq = equipSlots[i];
            int sy = railY + 4 + 2 * EquipmentRailWidget.SLOT_STEP_Y + EquipmentRailWidget.SECTION_GAP
                    + i * EquipmentRailWidget.SLOT_STEP_Y + 1;
            addSlot(new Slot(playerInv, equipIndices[i], railSlotX, sy) {
                @Override public boolean isActive() { return !overlaySlotsVisible && !sideConfigOpen; }
                @Override public int getMaxStackSize() { return eq == EquipmentSlot.OFFHAND ? 64 : 1; }
                @Override public boolean mayPlace(ItemStack stack) {
                    return eq == EquipmentSlot.OFFHAND || playerInv.player.getEquipmentSlotForItem(stack) == eq;
                }
            });
        }

        // 7: Manual Insert slot
        addSlot(new Slot(upgradeSlots, SLOT_INSERT,
                UpgradeOverlayController.INSERT_SLOT_REL_X + 1,
                UpgradeOverlayController.INSERT_SLOT_REL_Y + 1) {
            @Override
            public boolean isActive() {
                return overlaySlotsVisible;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof UpgradeCardItem;
            }
        });

        // 8: Manual Export slot (output only)
        addSlot(new Slot(upgradeSlots, SLOT_EXPORT,
                UpgradeOverlayController.EXPORT_SLOT_REL_X + 1,
                UpgradeOverlayController.EXPORT_SLOT_REL_Y + 1) {
            @Override
            public boolean isActive() {
                return overlaySlotsVisible;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        // 9..44: Main Capacitor view player inventory (active when no overlay is open)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9,
                        CapacitorScreenController.INV_X + 1 + col * 18,
                        CapacitorScreenController.INV_Y + 1 + row * 18) {
                    @Override public boolean isActive() { return !overlaySlotsVisible && !sideConfigOpen; }
                });
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col,
                    CapacitorScreenController.INV_X + 1 + col * 18,
                    CapacitorScreenController.HOTBAR_Y + 1) {
                @Override public boolean isActive() { return !overlaySlotsVisible && !sideConfigOpen; }
            });
        }

        // 45..80: Upgrade Overlay player inventory (3x9 + hotbar 9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 33 + col * 18, 141 + row * 18) {
                    @Override
                    public boolean isActive() {
                        return overlaySlotsVisible;
                    }
                });
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 33 + col * 18, 197) {
                @Override
                public boolean isActive() {
                    return overlaySlotsVisible;
                }
            });
        }
    }

    private static CapacitorBlockEntity getEntity(Inventory inv, BlockPos pos) {
        if (inv.player.level().getBlockEntity(pos) instanceof CapacitorBlockEntity cap) {
            return cap;
        }
        throw new IllegalStateException("CapacitorBlockEntity missing at " + pos);
    }

    public CapacitorBlockEntity getBlockEntity() {
        return blockEntity;
    }

    public void setOverlaySlotsVisible(boolean visible) {
        this.overlaySlotsVisible = visible;
    }

    public void setSideConfigOpen(boolean open) {
        this.sideConfigOpen = open;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = statusMessage;
    }

    private void processInsertSlot() {
        if (blockEntity.getLevel() == null || blockEntity.getLevel().isClientSide) return;
        ItemStack stack = upgradeSlots.getItem(SLOT_INSERT);
        if (stack.isEmpty() || !(stack.getItem() instanceof UpgradeCardItem cardItem)) return;

        var result = UpgradeInventoryHandler.tryInsert(blockEntity.getSharedUpgradeTarget(), cardItem.getCardId(), stack.getCount());
        if (result.success() && result.transferred() > 0) {
            stack.shrink(result.transferred());
            blockEntity.setChanged();
            blockEntity.syncClusterToClients();
            broadcastChanges();
            statusMessage = "Inserted " + result.transferred() + "x";
        } else {
            statusMessage = result.message();
        }
    }

    public void exportUpgradeToSlot(String cardId) {
        if (blockEntity.getLevel() == null || blockEntity.getLevel().isClientSide) return;
        Item cardItem = UpgradeCardItem.resolveItem(cardId);
        if (cardItem == null) return;

        ItemStack existing = upgradeSlots.getItem(SLOT_EXPORT);
        if (!existing.isEmpty() && !existing.is(cardItem)) {
            statusMessage = "Export slot full.";
            return;
        }
        int freeSpace = existing.isEmpty() ? 64 : (existing.getMaxStackSize() - existing.getCount());
        var result = UpgradeInventoryHandler.tryExport(blockEntity.getSharedUpgradeTarget(), cardId, 1, freeSpace);
        if (!result.success()) {
            statusMessage = result.message();
            return;
        }
        if (existing.isEmpty()) {
            upgradeSlots.setItem(SLOT_EXPORT, new ItemStack(cardItem, result.transferred()));
        } else {
            existing.grow(result.transferred());
        }
        blockEntity.setChanged();
        blockEntity.syncClusterToClients();
        broadcastChanges();
        statusMessage = "";
    }


    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (sideConfigOpen || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (overlaySlotsVisible) {
            if (index == IDX_UPG_INSERT || index == IDX_UPG_EXPORT) {
                if (!moveItemStackTo(stack, OVERLAY_INV_START, OVERLAY_INV_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= OVERLAY_INV_START && index < OVERLAY_INV_END) {
                if (stack.getItem() instanceof UpgradeCardItem) {
                    if (!moveItemStackTo(stack, IDX_UPG_INSERT, IDX_UPG_INSERT + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
            }
        } else {
            if (index < MAIN_INV_START) {
                if (!moveItemStackTo(stack, MAIN_INV_START, MAIN_INV_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= MAIN_INV_START && index < MAIN_INV_END) {
                var energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
                boolean moved = false;
                if (energy != null) {
                    if (energy.canReceive() && moveItemStackTo(stack, IDX_CHARGE, IDX_CHARGE + 1, false)) {
                        moved = true;
                    } else if (energy.canExtract() && moveItemStackTo(stack, IDX_DISCHARGE, IDX_DISCHARGE + 1, false)) {
                        moved = true;
                    }
                }
                if (!moved) {
                    if (index < MAIN_INV_START + 27) {
                        if (!moveItemStackTo(stack, MAIN_INV_START + 27, MAIN_INV_END, false)) return ItemStack.EMPTY;
                    } else {
                        if (!moveItemStackTo(stack, MAIN_INV_START, MAIN_INV_START + 27, false)) return ItemStack.EMPTY;
                    }
                }
            } else {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        clearContainer(player, upgradeSlots);
    }

    @Override
    public boolean stillValid(Player player) {
        BlockPos pos = blockEntity.getBlockPos();
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
