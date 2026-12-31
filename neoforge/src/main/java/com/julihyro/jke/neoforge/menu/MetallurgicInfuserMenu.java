package com.julihyro.jke.neoforge.menu;

import com.julihyro.jke.api.energy.IEnergyItemSlots;
import com.julihyro.jke.common.ui.MetallurgicInfuserScreenController;
import com.julihyro.jke.common.ui.UpgradeOverlayController;
import com.julihyro.jke.core.upgrade.CoreUpgradeCards;
import com.julihyro.jke.core.upgrade.UpgradeInventoryHandler;
import com.julihyro.jke.neoforge.block.MetallurgicInfuserBlockEntity;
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
 * Container menu for the tiered Metallurgic Infuser:
 * - Shared yellow Extra 1 &amp; Extra 2 slots
 * - 1..4 parallel main Input / Output lanes
 * - Portable energy discharge slot
 * - Shared Upgrade Overlay insert / export slots + centered player inventory
 */
public final class MetallurgicInfuserMenu extends AbstractContainerMenu {
    public static final int SLOT_UPGRADE_INSERT = 0;
    public static final int SLOT_UPGRADE_EXPORT = 1;

    private final MetallurgicInfuserBlockEntity blockEntity;
    private final SimpleContainer upgradeSlots = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            processUpgradeInsertSlot();
        }
    };

    private boolean overlayOpen = false;
    private String statusMessage = "";

    public MetallurgicInfuserMenu(int containerId, Inventory playerInv, FriendlyByteBuf extraData) {
        this(containerId, playerInv, getEntity(playerInv, extraData.readBlockPos()));
    }

    public MetallurgicInfuserMenu(int containerId, Inventory playerInv, MetallurgicInfuserBlockEntity blockEntity) {
        super(JkeRegistries.METALLURGIC_INFUSER_MENU.get(), containerId);
        this.blockEntity = blockEntity;

        int lanes = blockEntity.getLaneCount();
        int panelW = MetallurgicInfuserScreenController.panelWidthForLanes(lanes);
        int invX = MetallurgicInfuserScreenController.invXForPanelWidth(panelW);

        // Shared Extra 1 & Extra 2 slots beside energy bar
        addSlot(new Slot(blockEntity.getInventory(), MetallurgicInfuserBlockEntity.SLOT_EXTRA_1,
                MetallurgicInfuserScreenController.SLOT_EXTRA_1_X + 1,
                MetallurgicInfuserScreenController.SLOT_EXTRA_1_Y + 1) {
            @Override public boolean isActive() { return !overlayOpen; }
        });
        addSlot(new Slot(blockEntity.getInventory(), MetallurgicInfuserBlockEntity.SLOT_EXTRA_2,
                MetallurgicInfuserScreenController.SLOT_EXTRA_2_X + 1,
                MetallurgicInfuserScreenController.SLOT_EXTRA_2_Y + 1) {
            @Override public boolean isActive() { return !overlayOpen; }
        });

        // Parallel Main lanes (Input -> Output)
        for (int i = 0; i < lanes; i++) {
            int lx = MetallurgicInfuserScreenController.laneX(i);
            addSlot(new Slot(blockEntity.getInventory(), MetallurgicInfuserBlockEntity.mainInputSlot(i),
                    lx + 1, MetallurgicInfuserScreenController.SLOT_MAIN_IN_Y + 1) {
                @Override public boolean isActive() { return !overlayOpen; }
            });
            addSlot(new Slot(blockEntity.getInventory(), MetallurgicInfuserBlockEntity.mainOutputSlot(i),
                    lx + 1, MetallurgicInfuserScreenController.SLOT_MAIN_OUT_Y + 1) {
                @Override public boolean isActive() { return !overlayOpen; }
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }

        // Portable energy discharge slot below the vertical energy bar
        addSlot(new Slot(blockEntity.getEnergyItemSlots(), IEnergyItemSlots.ENERGY_SLOT_DISCHARGE,
                MetallurgicInfuserScreenController.SLOT_ENERGY_X + 1,
                MetallurgicInfuserScreenController.SLOT_ENERGY_Y + 1) {
            @Override public boolean isActive() { return !overlayOpen; }
        });

        // Upgrade Overlay Insert / Export slots
        addSlot(new Slot(upgradeSlots, SLOT_UPGRADE_INSERT,
                UpgradeOverlayController.INSERT_SLOT_REL_X + 1,
                UpgradeOverlayController.INSERT_SLOT_REL_Y + 1) {
            @Override public boolean isActive() { return overlayOpen; }
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof UpgradeCardItem; }
        });
        addSlot(new Slot(upgradeSlots, SLOT_UPGRADE_EXPORT,
                UpgradeOverlayController.EXPORT_SLOT_REL_X + 1,
                UpgradeOverlayController.EXPORT_SLOT_REL_Y + 1) {
            @Override public boolean isActive() { return overlayOpen; }
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });

        // Main view Player Inventory (active when upgrade overlay is closed)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9,
                        invX + 1 + col * 18,
                        MetallurgicInfuserScreenController.INV_Y + 1 + row * 18) {
                    @Override public boolean isActive() { return !overlayOpen; }
                });
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col,
                    invX + 1 + col * 18,
                    MetallurgicInfuserScreenController.HOTBAR_Y + 1) {
                @Override public boolean isActive() { return !overlayOpen; }
            });
        }

        // Upgrade Overlay Player Inventory (aligned to UpgradeOverlayController grid at 32, 140 / 196)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 33 + col * 18, 141 + row * 18) {
                    @Override public boolean isActive() { return overlayOpen; }
                });
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 33 + col * 18, 197) {
                @Override public boolean isActive() { return overlayOpen; }
            });
        }
    }

    private static MetallurgicInfuserBlockEntity getEntity(Inventory inv, BlockPos pos) {
        if (inv.player.level().getBlockEntity(pos) instanceof MetallurgicInfuserBlockEntity m) {
            return m;
        }
        throw new IllegalStateException("MetallurgicInfuserBlockEntity missing at " + pos);
    }

    public MetallurgicInfuserBlockEntity getBlockEntity() { return blockEntity; }
    public void setOverlayOpen(boolean open) { this.overlayOpen = open; }
    public String getStatusMessage() { return statusMessage; }

    private void processUpgradeInsertSlot() {
        if (blockEntity.getLevel() == null || blockEntity.getLevel().isClientSide) return;
        ItemStack stack = upgradeSlots.getItem(SLOT_UPGRADE_INSERT);
        if (stack.isEmpty() || !(stack.getItem() instanceof UpgradeCardItem cardItem)) return;

        var result = UpgradeInventoryHandler.tryInsert(blockEntity.getProcessor(), cardItem.getCardId(), stack.getCount());
        if (result.success() && result.transferred() > 0) {
            stack.shrink(result.transferred());
            blockEntity.setChanged();
            blockEntity.syncToClient();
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

        ItemStack existing = upgradeSlots.getItem(SLOT_UPGRADE_EXPORT);
        if (!existing.isEmpty() && !existing.is(cardItem)) {
            statusMessage = "Export slot full.";
            return;
        }
        int freeSpace = existing.isEmpty() ? 64 : (existing.getMaxStackSize() - existing.getCount());
        var result = UpgradeInventoryHandler.tryExport(blockEntity.getProcessor(), cardId, 1, freeSpace);
        if (!result.success()) {
            statusMessage = result.message();
            return;
        }
        if (existing.isEmpty()) {
            upgradeSlots.setItem(SLOT_UPGRADE_EXPORT, new ItemStack(cardItem, result.transferred()));
        } else {
            existing.grow(result.transferred());
        }
        blockEntity.setChanged();
        blockEntity.syncToClient();
        broadcastChanges();
        statusMessage = "";
    }


    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        int lanes = blockEntity.getLaneCount();
        int energyIdx = 2 + lanes * 2;
        int upgInIdx = energyIdx + 1;
        int upgOutIdx = energyIdx + 2;
        int mainInvStart = energyIdx + 3;
        int mainInvEnd = mainInvStart + 36;
        int ovInvStart = mainInvEnd;
        int ovInvEnd = ovInvStart + 36;

        if (overlayOpen) {
            if (index == upgInIdx || index == upgOutIdx) {
                if (!moveItemStackTo(stack, ovInvStart, ovInvEnd, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= ovInvStart && index < ovInvEnd) {
                if (stack.getItem() instanceof UpgradeCardItem) {
                    if (!moveItemStackTo(stack, upgInIdx, upgInIdx + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
            else slot.setChanged();
            return copy;
        }

        int invStart = mainInvStart;
        int invEnd = mainInvEnd;

        if (index < invStart) {
            if (!moveItemStackTo(stack, invStart, invEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else if (index >= invStart && index < invEnd) {
            {
                var energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
                boolean moved = false;
                if (energy != null && energy.canExtract()
                        && moveItemStackTo(stack, energyIdx, energyIdx + 1, false)) {
                    moved = true;
                }
                if (!moved) {
                    // Try main input lanes first (even indices starting at 2)
                    for (int i = 0; i < lanes; i++) {
                        int inSlot = 2 + i * 2;
                        if (moveItemStackTo(stack, inSlot, inSlot + 1, false)) {
                            moved = true;
                            break;
                        }
                    }
                }
                if (!moved) {
                    // Try extra slots (0, 1)
                    if (moveItemStackTo(stack, 0, 2, false)) {
                        moved = true;
                    }
                }
                if (!moved) {
                    if (index < invStart + 27) {
                        if (!moveItemStackTo(stack, invStart + 27, invEnd, false)) return ItemStack.EMPTY;
                    } else {
                        if (!moveItemStackTo(stack, invStart, invStart + 27, false)) return ItemStack.EMPTY;
                    }
                }
            }
        } else {
            return ItemStack.EMPTY;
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
