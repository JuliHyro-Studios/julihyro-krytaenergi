package com.julihyro.jke.common.ui;

import com.julihyro.jke.api.security.SecurityMode;
import com.julihyro.jke.api.ui.GuiRect;
import com.julihyro.jke.api.ui.JkeCanvas;
import com.julihyro.jke.api.ui.JkeTheme;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Shared Security &amp; Trusted Players overlay panel.
 * Opened via the flush padlock tab on Capacitors and Machines.
 */
public final class SecurityOverlayController {
    public static final int OVERLAY_WIDTH = 228;
    public static final int OVERLAY_HEIGHT = 176;

    private final int leftPos;
    private final int topPos;
    private final Supplier<SecurityMode> modeSupplier;
    private final Supplier<String> ownerNameSupplier;
    private final Supplier<Map<UUID, String>> trustedSupplier;
    private final Runnable onCycleMode;
    private final Consumer<String> onAddTrusted;
    private final Consumer<UUID> onRemoveTrusted;
    private final Runnable onClose;

    private boolean open = false;
    private boolean inputFocused = true;
    private String nameInput = "";
    private int scrollOffset = 0;

    public SecurityOverlayController(
            int leftPos,
            int topPos,
            Supplier<SecurityMode> modeSupplier,
            Supplier<String> ownerNameSupplier,
            Supplier<Map<UUID, String>> trustedSupplier,
            Runnable onCycleMode,
            Consumer<String> onAddTrusted,
            Consumer<UUID> onRemoveTrusted,
            Runnable onClose
    ) {
        this.leftPos = leftPos;
        this.topPos = topPos;
        this.modeSupplier = modeSupplier;
        this.ownerNameSupplier = ownerNameSupplier;
        this.trustedSupplier = trustedSupplier;
        this.onCycleMode = onCycleMode;
        this.onAddTrusted = onAddTrusted;
        this.onRemoveTrusted = onRemoveTrusted;
        this.onClose = onClose;
    }

    public boolean isOpen() { return open; }
    public void setOpen(boolean open) {
        this.open = open;
        if (open) {
            this.inputFocused = true;
            this.scrollOffset = 0;
        }
    }

    public GuiRect getBounds() {
        return new GuiRect(leftPos, topPos, OVERLAY_WIDTH, OVERLAY_HEIGHT);
    }

    public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
        if (!open) return;

        canvas.drawPanel(leftPos, topPos, OVERLAY_WIDTH, OVERLAY_HEIGHT);
        canvas.drawText("Security & Trusted", leftPos + 8, topPos + 7, JkeTheme.TEXT_PRIMARY, false);

        // Close button [X]
        int closeX = leftPos + OVERLAY_WIDTH - 20;
        int closeY = topPos + 5;
        boolean closeHover = inside(mouseX, mouseY, closeX, closeY, 15, 13);
        canvas.drawButton(closeX, closeY, 15, 13, false, closeHover);
        canvas.drawCenteredText("X", closeX + 7, closeY + 3, JkeTheme.TEXT_PRIMARY, false);

        // Owner & Mode button
        SecurityMode mode = modeSupplier.get();
        String owner = ownerNameSupplier.get();
        if (owner == null || owner.isEmpty()) owner = "Unknown";
        canvas.drawText("Owner: " + owner, leftPos + 10, topPos + 24, JkeTheme.TEXT_SECONDARY, false);

        int modeX = leftPos + 10;
        int modeY = topPos + 37;
        int modeW = OVERLAY_WIDTH - 20;
        boolean modeHover = inside(mouseX, mouseY, modeX, modeY, modeW, 18);
        canvas.drawButton(modeX, modeY, modeW, 18, false, modeHover);
        canvas.drawIcon(mode == SecurityMode.PRIVATE ? SideTabRail.ICON_SECURITY_PRIVATE
                : mode == SecurityMode.TRUSTED ? SideTabRail.ICON_SECURITY_TRUSTED
                : SideTabRail.ICON_SECURITY_PUBLIC, modeX + 4, modeY + 2, 14, 14);
        canvas.drawText("Mode: " + mode.getDisplayName() + " (click)", modeX + 24, modeY + 5, JkeTheme.TEXT_PRIMARY, false);

        // Trusted player input box + Add button
        canvas.drawText("Add Trusted Player:", leftPos + 10, topPos + 62, JkeTheme.TEXT_SECONDARY, false);
        int inputX = leftPos + 10;
        int inputY = topPos + 73;
        int inputW = OVERLAY_WIDTH - 68;
        canvas.drawRecessedBevel(inputX, inputY, inputW, 16, inputFocused ? 0xFF1E293B : 0xFF334155);
        String shown = nameInput + (inputFocused ? "_" : "");
        canvas.drawText(shown, inputX + 4, inputY + 4, 0xFFF8FAFC, false);

        int addX = inputX + inputW + 4;
        int addW = 44;
        boolean addHover = inside(mouseX, mouseY, addX, inputY, addW, 16);
        canvas.drawButton(addX, inputY, addW, 16, false, addHover);
        canvas.drawCenteredText("Add", addX + addW / 2, inputY + 4, JkeTheme.TEXT_PRIMARY, false);

        // Trusted list box
        int listX = leftPos + 10;
        int listY = topPos + 96;
        int listW = OVERLAY_WIDTH - 20;
        int listH = OVERLAY_HEIGHT - 106;
        canvas.drawRecessedBevel(listX, listY, listW, listH, 0xFFBCBCBC);

        List<Map.Entry<UUID, String>> entries = List.copyOf(trustedSupplier.get().entrySet());
        if (entries.isEmpty()) {
            canvas.drawCenteredText("No trusted players", listX + listW / 2, listY + 28, JkeTheme.TEXT_SECONDARY, false);
        } else {
            int maxRows = Math.max(1, (listH - 4) / 16);
            int maxScroll = Math.max(0, entries.size() - maxRows);
            if (scrollOffset > maxScroll) scrollOffset = maxScroll;
            for (int i = 0; i < maxRows && i + scrollOffset < entries.size(); i++) {
                var e = entries.get(i + scrollOffset);
                int ry = listY + 3 + i * 16;
                String label = (e.getValue() == null || e.getValue().isEmpty())
                        ? e.getKey().toString().substring(0, 8)
                        : e.getValue();
                canvas.drawText(label, listX + 5, ry + 3, JkeTheme.TEXT_PRIMARY, false);

                int remX = listX + listW - 18;
                boolean remHover = inside(mouseX, mouseY, remX, ry + 1, 14, 13);
                canvas.drawButton(remX, ry + 1, 14, 13, false, remHover);
                canvas.drawCenteredText("x", remX + 7, ry + 3, 0xFFEF4444, false);
            }
        }
    }

    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        if (!open || button != 0) return false;

        int closeX = leftPos + OVERLAY_WIDTH - 20;
        int closeY = topPos + 5;
        if (inside(mouseX, mouseY, closeX, closeY, 15, 13)) {
            onClose.run();
            return true;
        }

        int modeX = leftPos + 10;
        int modeY = topPos + 37;
        int modeW = OVERLAY_WIDTH - 20;
        if (inside(mouseX, mouseY, modeX, modeY, modeW, 18)) {
            onCycleMode.run();
            return true;
        }

        int inputX = leftPos + 10;
        int inputY = topPos + 73;
        int inputW = OVERLAY_WIDTH - 68;
        if (inside(mouseX, mouseY, inputX, inputY, inputW, 16)) {
            inputFocused = true;
            return true;
        }
        inputFocused = false;

        int addX = inputX + inputW + 4;
        int addW = 44;
        if (inside(mouseX, mouseY, addX, inputY, addW, 16)) {
            submitName();
            return true;
        }

        int listX = leftPos + 10;
        int listY = topPos + 96;
        int listW = OVERLAY_WIDTH - 20;
        int listH = OVERLAY_HEIGHT - 106;
        List<Map.Entry<UUID, String>> entries = List.copyOf(trustedSupplier.get().entrySet());
        int maxRows = Math.max(1, (listH - 4) / 16);
        for (int i = 0; i < maxRows && i + scrollOffset < entries.size(); i++) {
            int ry = listY + 3 + i * 16;
            int remX = listX + listW - 18;
            if (inside(mouseX, mouseY, remX, ry + 1, 14, 13)) {
                onRemoveTrusted.accept(entries.get(i + scrollOffset).getKey());
                return true;
            }
        }
        return inside(mouseX, mouseY, leftPos, topPos, OVERLAY_WIDTH, OVERLAY_HEIGHT);
    }

    public boolean keyPressed(int keyCode) {
        if (!open || !inputFocused) return false;
        if (keyCode == 259 && !nameInput.isEmpty()) { // Backspace
            nameInput = nameInput.substring(0, nameInput.length() - 1);
            return true;
        }
        if (keyCode == 257 || keyCode == 335) { // Enter
            submitName();
            return true;
        }
        return false;
    }

    public boolean charTyped(char ch) {
        if (!open || !inputFocused) return false;
        if (nameInput.length() < 16 && (Character.isLetterOrDigit(ch) || ch == '_')) {
            nameInput += ch;
            return true;
        }
        return false;
    }

    public boolean mouseScrolled(int mouseX, int mouseY, double delta) {
        if (!open) return false;
        if (delta < 0) scrollOffset++;
        else if (delta > 0 && scrollOffset > 0) scrollOffset--;
        return true;
    }

    private void submitName() {
        String trimmed = nameInput.trim();
        if (!trimmed.isEmpty()) {
            onAddTrusted.accept(trimmed);
            nameInput = "";
        }
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
