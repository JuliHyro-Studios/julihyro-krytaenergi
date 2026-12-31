package com.julihyro.jke.core.upgrade;

import com.julihyro.jke.api.upgrade.IUpgradeable;

/**
 * Server-side validated upgrade insert/export operations.
 * Guarantees exact subtraction, supported-card checks, capacity caps, and anti-dupe safety.
 */
public final class UpgradeInventoryHandler {

    public record TransferResult(boolean success, int transferred, String message) {
        public static TransferResult ok(int count) {
            return new TransferResult(true, count, "");
        }

        public static TransferResult fail(String message) {
            return new TransferResult(false, 0, message);
        }
    }

    private UpgradeInventoryHandler() {}

    /**
     * Attempts to insert cards from a manual Insert slot into the target {@link IUpgradeable}.
     * Returns the exact number consumed so the caller subtracts that exact count from the real ItemStack.
     */
    public static TransferResult tryInsert(IUpgradeable target, String cardId, int availableInSlot) {
        if (cardId == null || cardId.isBlank() || availableInSlot <= 0) {
            return TransferResult.fail("No card in Insert slot.");
        }
        if (!target.getSupportedUpgradeIds().contains(cardId)) {
            return TransferResult.fail("Unsupported upgrade card.");
        }
        int current = target.getInstalledUpgrades().getOrDefault(cardId, 0);
        int max = target.getMaxUpgradeCount(cardId);
        int space = max - current;
        if (space <= 0) {
            return TransferResult.fail("Upgrade limit reached (" + max + ").");
        }
        int toInsert = Math.min(availableInSlot, space);
        target.onUpgradeChanged(cardId, current + toInsert);
        return TransferResult.ok(toInsert);
    }

    /**
     * Attempts to export cards into the Export slot after verifying the host allows removal.
     */
    public static TransferResult tryExport(IUpgradeable target, String cardId, int requestedAmount, int exportSlotFreeSpace) {
        if (cardId == null || cardId.isBlank() || requestedAmount <= 0) {
            return TransferResult.fail("Select an installed upgrade card first.");
        }
        if (exportSlotFreeSpace <= 0) {
            return TransferResult.fail("Export slot is full.");
        }
        int current = target.getInstalledUpgrades().getOrDefault(cardId, 0);
        if (current <= 0) {
            return TransferResult.fail("Card is not installed.");
        }
        int amount = Math.min(Math.min(requestedAmount, current), exportSlotFreeSpace);
        if (!target.canExportUpgrade(cardId, amount)) {
            String reason = target.getExportBlockedReason(cardId, amount);
            return TransferResult.fail(reason.isEmpty() ? "Cannot export this card right now." : reason);
        }
        target.onUpgradeChanged(cardId, current - amount);
        return TransferResult.ok(amount);
    }
}
