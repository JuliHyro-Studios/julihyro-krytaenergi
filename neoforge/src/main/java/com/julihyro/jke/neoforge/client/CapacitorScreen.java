package com.julihyro.jke.neoforge.client;

import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.PortType;
import com.julihyro.jke.common.ui.CapacitorScreenController;
import com.julihyro.jke.common.ui.SecurityOverlayController;
import com.julihyro.jke.common.ui.SideConfigOverlayController;
import com.julihyro.jke.common.ui.UpgradeOverlayController;
import com.julihyro.jke.core.multiblock.ProgressBarConfig;
import com.julihyro.jke.neoforge.block.CapacitorBlock;
import com.julihyro.jke.neoforge.block.CapacitorBlockEntity;
import com.julihyro.jke.neoforge.menu.CapacitorMenu;
import com.julihyro.jke.neoforge.network.JkeNetwork;
import com.julihyro.jke.neoforge.util.FaceConversion;
import com.julihyro.jke.api.ui.GuiRect;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * NeoForge screen hosting CapacitorScreenController (3 tabs), UpgradeOverlayController,
 * and SideConfigOverlayController (available ONLY when the Capacitor is a single block).
 */
public final class CapacitorScreen extends AbstractContainerScreen<CapacitorMenu> {
    private CapacitorScreenController capacitorController;
    private UpgradeOverlayController upgradeOverlay;
    private SideConfigOverlayController sideConfigOverlay;
    private SecurityOverlayController securityOverlay;

    public CapacitorScreen(CapacitorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = CapacitorScreenController.PANEL_WIDTH;
        this.imageHeight = CapacitorScreenController.PANEL_HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        if (this.topPos < CapacitorScreenController.TAB_HEIGHT + 2) {
            int maxTop = Math.max(0, this.height - this.imageHeight - 2);
            this.topPos = Math.min(CapacitorScreenController.TAB_HEIGHT + 2, maxTop);
        }
        CapacitorBlockEntity be = menu.getBlockEntity();

        this.upgradeOverlay = new UpgradeOverlayController(
                leftPos,
                topPos,
                () -> be.isClientFormed() ? be.getClientClusterUpgrades() : be.getNodeState().getInstalledUpgrades(),
                () -> be.getNodeState().getSupportedUpgradeIds(),
                be::getClientMaxUpgradeCount,
                menu::getStatusMessage,
                cardId -> PacketDistributor.sendToServer(new JkeNetwork.ExportUpgradePayload(cardId)),
                () -> {
                    upgradeOverlay.setOpen(false);
                    menu.setOverlaySlotsVisible(false);
                    PacketDistributor.sendToServer(new JkeNetwork.SetOverlayOpenPayload(false));
                }
        );

        int capLeft = leftPos;
        int capTop = topPos;

        this.sideConfigOverlay = new SideConfigOverlayController(
                leftPos,
                capTop,
                List.of(PortType.ENERGY),
                () -> {
                    BlockState st = be.getBlockState();
                    return st.hasProperty(CapacitorBlock.FACING)
                            ? FaceConversion.toJkeFace(st.getValue(CapacitorBlock.FACING))
                            : JkeFace.NORTH;
                },
                (type, face) -> be.getEffectivePortMode(face),
                (type, face, mode) -> PacketDistributor.sendToServer(
                        new JkeNetwork.SetPortModePayload(be.getBlockPos(), type.ordinal(), face.ordinal(), mode.getId())),
                (type, mode) -> PacketDistributor.sendToServer(
                        new JkeNetwork.SetAllPortModesPayload(be.getBlockPos(), type.ordinal(), mode.getId())),
                type -> false,
                () -> false,
                () -> false,
                val -> {},
                () -> {
                    sideConfigOverlay.setOpen(false);
                    menu.setSideConfigOpen(false);
                }
        );

        this.securityOverlay = new SecurityOverlayController(
                capLeft + (CapacitorScreenController.PANEL_WIDTH - SecurityOverlayController.OVERLAY_WIDTH) / 2,
                capTop,
                be::getSecurityMode,
                be::getOwnerName,
                be::getTrustedNames,
                () -> PacketDistributor.sendToServer(new JkeNetwork.CycleSecurityModePayload(be.getBlockPos())),
                name -> PacketDistributor.sendToServer(new JkeNetwork.AddTrustedPlayerPayload(be.getBlockPos(), name)),
                uuid -> PacketDistributor.sendToServer(new JkeNetwork.RemoveTrustedPlayerPayload(be.getBlockPos(), uuid)),
                () -> {
                    securityOverlay.setOpen(false);
                    menu.setSideConfigOpen(false);
                }
        );

        this.capacitorController = new CapacitorScreenController(
                capLeft,
                capTop,
                () -> {
                    ProgressBarConfig cfg = be.getClientProgressConfig();
                    String dims = be.getClientBoundsWidth() + "x" + be.getClientBoundsDepth() + "x" + be.getClientBoundsHeight();
                    int upgradeCount = be.isClientFormed()
                            ? be.getClientTotalUpgrades()
                            : be.getNodeState().getInstalledUpgrades().values().stream().mapToInt(Integer::intValue).sum();
                    return new CapacitorScreenController.ViewState(
                            be.getTier().getDisplayName(),
                            be.isClientFormed(),
                            dims,
                            be.getClientMemberCount(),
                            upgradeCount,
                            be.getClientMaxUpgradesPerCard(),
                            be.getClientStoredFe(),
                            be.getClientCapacityFe(),
                            be.getClientInputRate(),
                            be.getClientOutputRate(),
                            be.getClientMaxInputRate(),
                            be.getClientMaxOutputRate(),
                            cfg.isEnabled(JkeFace.NORTH),
                            cfg.isEnabled(JkeFace.SOUTH),
                            cfg.isEnabled(JkeFace.EAST),
                            cfg.isEnabled(JkeFace.WEST),
                            be.isClientEnabled(),
                            be.getSecurityMode(),
                            be.getOwnerName(),
                            be.getRedstoneMode()
                    );
                },
                (face, enabled) -> PacketDistributor.sendToServer(
                        new JkeNetwork.ToggleProgressBarPayload(be.getBlockPos(), face.ordinal(), enabled)
                ),
                () -> {
                    sideConfigOverlay.setOpen(false);
                    upgradeOverlay.setOpen(true);
                    menu.setOverlaySlotsVisible(true);
                    PacketDistributor.sendToServer(new JkeNetwork.SetOverlayOpenPayload(true));
                },
                enabled -> PacketDistributor.sendToServer(new JkeNetwork.ToggleStatePayload(be.getBlockPos(), enabled)),
                () -> {
                    if (!be.isClientFormed()) {
                        sideConfigOverlay.setOpen(true);
                        menu.setSideConfigOpen(true);
                    }
                },
                () -> {
                    sideConfigOverlay.setOpen(false);
                    securityOverlay.setOpen(true);
                    menu.setSideConfigOpen(true);
                },
                () -> PacketDistributor.sendToServer(new JkeNetwork.CycleRedstoneModePayload(be.getBlockPos()))
        );
    }

    /** Returns extra screen-space bounds so JEI avoids tabs, armor rail, and open overlays. */
    public List<Rect2i> getJeiExtraAreas() {
        List<Rect2i> out = new java.util.ArrayList<>();
        if (securityOverlay != null && securityOverlay.isOpen()) {
            GuiRect r = securityOverlay.getBounds();
            out.add(new Rect2i(r.x(), r.y(), r.width(), r.height()));
        } else if (sideConfigOverlay != null && sideConfigOverlay.isOpen()) {
            GuiRect r = sideConfigOverlay.getBounds();
            out.add(new Rect2i(r.x(), r.y(), r.width(), r.height()));
        } else if (upgradeOverlay != null && upgradeOverlay.isOpen()) {
            GuiRect r = upgradeOverlay.getBounds();
            out.add(new Rect2i(r.x(), r.y(), r.width(), r.height()));
        } else if (capacitorController != null) {
            for (GuiRect r : capacitorController.getExtraGuiBounds()) {
                out.add(new Rect2i(r.x(), r.y(), r.width(), r.height()));
            }
        }
        return out;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        NeoForgeJkeCanvas canvas = new NeoForgeJkeCanvas(graphics, font);
        if (upgradeOverlay.isOpen()) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0f, 0.0f, 200.0f);
            upgradeOverlay.render(canvas, mouseX, mouseY, partialTick);
            graphics.pose().popPose();
        } else if (securityOverlay.isOpen()) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0f, 0.0f, 300.0f);
            securityOverlay.render(canvas, mouseX, mouseY, partialTick);
            graphics.pose().popPose();
        } else if (sideConfigOverlay.isOpen()) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0f, 0.0f, 300.0f);
            sideConfigOverlay.render(canvas, mouseX, mouseY, partialTick);
            graphics.pose().popPose();
        } else {
            capacitorController.render(canvas, mouseX, mouseY, partialTick);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Rendered by JkeWidgetBuilder inside renderBg; intentionally suppress vanilla grey labels.
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (sideConfigOverlay.isOpen() || securityOverlay.isOpen()) {
            renderBackground(graphics, mouseX, mouseY, partialTick);
            renderBg(graphics, partialTick, mouseX, mouseY);
            return;
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (upgradeOverlay.isOpen()) {
            renderTooltip(graphics, mouseX, mouseY);
        }
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        if (!sideConfigOverlay.isOpen() && !securityOverlay.isOpen() && !upgradeOverlay.isOpen() && capacitorController != null) {
            for (GuiRect r : capacitorController.getExtraGuiBounds()) {
                if (r.contains((int) mouseX, (int) mouseY)) {
                    return false;
                }
            }
        }
        return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, mouseButton);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (securityOverlay.isOpen()) {
            return securityOverlay.mouseClicked((int) mouseX, (int) mouseY, button);
        }
        if (sideConfigOverlay.isOpen()) {
            return sideConfigOverlay.mouseClicked((int) mouseX, (int) mouseY, button);
        }
        if (upgradeOverlay.isOpen()) {
            if (upgradeOverlay.mouseClicked((int) mouseX, (int) mouseY, button)) {
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (capacitorController.mouseClicked((int) mouseX, (int) mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (upgradeOverlay.isOpen() && upgradeOverlay.mouseDragged((int) mouseX, (int) mouseY, button, dragX, dragY)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (upgradeOverlay.isOpen() && upgradeOverlay.mouseReleased((int) mouseX, (int) mouseY, button)) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (securityOverlay.isOpen()) {
            if (keyCode == 256) {
                securityOverlay.setOpen(false);
                menu.setSideConfigOpen(false);
                return true;
            }
            if (securityOverlay.keyPressed(keyCode)) return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (securityOverlay.isOpen() && securityOverlay.charTyped(codePoint)) return true;
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (securityOverlay.isOpen() && securityOverlay.mouseScrolled((int) mouseX, (int) mouseY, scrollY)) return true;
        if (upgradeOverlay.isOpen() && upgradeOverlay.mouseScrolled((int) mouseX, (int) mouseY, scrollY)) {
            return true;
        }
        if (capacitorController.mouseScrolled((int) mouseX, (int) mouseY, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
