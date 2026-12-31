package com.julihyro.jke.neoforge.menu;

import com.julihyro.jke.common.ui.HeatGeneratorScreenController;
import com.julihyro.jke.common.ui.UpgradeOverlayController;
import com.julihyro.jke.core.upgrade.CoreUpgradeCards;
import com.julihyro.jke.core.upgrade.JkeUpgradeRegistry;
import com.julihyro.jke.neoforge.block.HeatGeneratorBlockEntity;
import com.julihyro.jke.neoforge.generator.heat.HeatGeneratorFuelRegistry;
import com.julihyro.jke.neoforge.item.UpgradeCardItem;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;

/**
 * Container menu for {@link HeatGeneratorBlockEntity} with full Shift-click ({@link #quickMoveStack})
 * routing for fuel, chargeable items, upgrade cards, and player inventory.
 */
public final class HeatGeneratorMenu extends AbstractContainerMenu {
    private static final int SLOT_FUEL_IDX = 0;
    private static final int SLOT_CHARGE_IDX = 1;
    private static final int SLOT_UPG_IN_IDX = 2;
    private static final int SLOT_UPG_OUT_IDX = 3;
    private static final int PLAYER_INV_START = 4;
    private static final int PLAYER_INV_END = 40;

    private final HeatGeneratorBlockEntity blockEntity;
    private final SimpleContainer upgradeSlots = new SimpleContainer(2);
    private boolean overlayOpen = false;
    private String statusMessage = "";

    public HeatGeneratorMenu(int containerId, Inventory playerInv, FriendlyByteBuf extraData) {
        this(containerId, playerInv, getEntity(playerInv, extraData.readBlockPos()));
    }

    public HeatGeneratorMenu(int containerId, Inventory playerInv, HeatGeneratorBlockEntity blockEntity) {
        super(JkeRegistries.HEAT_GENERATOR_MENU.get(), containerId);
        this.blockEntity = blockEntity;

        // 0: Fuel input slot
        addSlot(new Slot(blockEntity.getInventory(), HeatGeneratorBlockEntity.SLOT_FUEL,
                HeatGeneratorScreenController.SLOT_FUEL_X + 1,
                HeatGeneratorScreenController.SLOT_FUEL_Y + 1) {
            @Override public boolean isActive() { return !overlayOpen; }
            @Override public boolean mayPlace(ItemStack stack) {
                return HeatGeneratorFuelRegistry.findMatch(stack) != null;
            }
        });

        // 1: Charge slot
        addSlot(new Slot(blockEntity.getEnergyItemSlots(), 0,
                HeatGeneratorScreenController.SLOT_CHARGE_X + 1,
                HeatGeneratorScreenController.SLOT_CHARGE_Y + 1) {
            @Override public boolean isActive() { return !overlayOpen; }
            @Override public boolean mayPlace(ItemStack stack) {
                var e = stack.getCapability(Capabilities.EnergyStorage.ITEM);
                return e != null && e.canReceive();
            }
        });

        // 2: Upgrade insert
        addSlot(new Slot(upgradeSlots, 0,
                UpgradeOverlayController.INSERT_SLOT_REL_X + 1,
                UpgradeOverlayController.INSERT_SLOT_REL_Y + 1) {
            @Override public boolean isActive() { return overlayOpen; }
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof UpgradeCardItem card
                        && blockEntity.getProcessor().getSupportedUpgradeIds().contains(card.getCardId());
            }
            @Override
            public void setChanged() {
                super.setChanged();
                tryConsumeUpgradeInsert();
            }
        });

        // 3: Upgrade export
        addSlot(new Slot(upgradeSlots, 1,
                UpgradeOverlayController.EXPORT_SLOT_REL_X + 1,
                UpgradeOverlayController.EXPORT_SLOT_REL_Y + 1) {
            @Override public boolean isActive() { return overlayOpen; }
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });

        // 4..39: Player inventory + hotbar
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9,
                        HeatGeneratorScreenController.INV_X + 1 + col * 18,
                        HeatGeneratorScreenController.INV_Y + 1 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col,
                    HeatGeneratorScreenController.INV_X + 1 + col * 18,
                    HeatGeneratorScreenController.HOTBAR_Y + 1));
        }
    }

    private static HeatGeneratorBlockEntity getEntity(Inventory inv, BlockPos pos) {
        if (inv.player.level().getBlockEntity(pos) instanceof HeatGeneratorBlockEntity g) {
            return g;
        }
        throw new IllegalStateException("HeatGeneratorBlockEntity missing at " + pos);
    }

    public HeatGeneratorBlockEntity getBlockEntity() { return blockEntity; }
    public String getStatusMessage() { return statusMessage; }
    public void setOverlayOpen(boolean open) { this.overlayOpen = open; }

    private void tryConsumeUpgradeInsert() {
        if (blockEntity.getLevel() == null || blockEntity.getLevel().isClientSide) return;
        ItemStack stack = upgradeSlots.getItem(0);
        if (stack.isEmpty() || !(stack.getItem() instanceof UpgradeCardItem card)) return;
        String cardId = card.getCardId();
        int max = blockEntity.getProcessor().getMaxUpgradeCount(cardId);
        int cur = blockEntity.getProcessor().getInstalledUpgradeCount(cardId);
        int space = max - cur;
        if (space <= 0) {
            statusMessage = "Max reached (" + max + ")";
            return;
        }
        int take = Math.min(space, stack.getCount());
        blockEntity.getProcessor().installUpgrade(cardId, take);
        stack.shrink(take);
        blockEntity.setChanged();
        blockEntity.syncToClient();
        broadcastChanges();
        String name = JkeUpgradeRegistry.getInstance().get(cardId).map(c -> c.getDisplayName()).orElse(cardId);
        statusMessage = "Installed +" + take + " " + name;
    }

    public void exportUpgradeToSlot(String cardId) {
        if (blockEntity.getLevel() == null || blockEntity.getLevel().isClientSide) return;
        Item cardItem = UpgradeCardItem.resolveItem(cardId);
        if (cardItem == null) return;

        ItemStack curOut = upgradeSlots.getItem(1);
        if (!curOut.isEmpty() && !curOut.is(cardItem)) {
            statusMessage = "Clear export slot first";
            return;
        }
        int freeSpace = curOut.isEmpty() ? 64 : (curOut.getMaxStackSize() - curOut.getCount());
        if (freeSpace <= 0) {
            statusMessage = "Export slot full";
            return;
        }
        int removed = blockEntity.getProcessor().removeUpgrade(cardId, 1);
        if (removed <= 0) return;

        if (curOut.isEmpty()) {
            upgradeSlots.setItem(1, new ItemStack(cardItem, removed));
        } else {
            curOut.grow(removed);
        }
        blockEntity.setChanged();
        blockEntity.syncToClient();
        broadcastChanges();
        statusMessage = "Exported 1 card";
    }


    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < PLAYER_INV_START) {
            if (!moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_END, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (overlayOpen) {
                if (stack.getItem() instanceof UpgradeCardItem card
                        && blockEntity.getProcessor().getSupportedUpgradeIds().contains(card.getCardId())) {
                    if (!moveItemStackTo(stack, SLOT_UPG_IN_IDX, SLOT_UPG_IN_IDX + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    return ItemStack.EMPTY;
                }
            } else {
                var energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
                if (energy != null && energy.canReceive() && moveItemStackTo(stack, SLOT_CHARGE_IDX, SLOT_CHARGE_IDX + 1, false)) {
                    // Moved to charge slot
                } else if (HeatGeneratorFuelRegistry.findMatch(stack) != null
                        && moveItemStackTo(stack, SLOT_FUEL_IDX, SLOT_FUEL_IDX + 1, false)) {
                    // Moved to fuel slot
                } else if (index < PLAYER_INV_START + 27) {
                    if (!moveItemStackTo(stack, PLAYER_INV_START + 27, PLAYER_INV_END, false)) return ItemStack.EMPTY;
                } else {
                    if (!moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_START + 27, false)) return ItemStack.EMPTY;
                }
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
