package com.julihyro.jke.neoforge.client;

import com.julihyro.jke.api.energy.PortType;
import com.julihyro.jke.api.ui.GuiRect;
import com.julihyro.jke.common.ui.AutoSortDecorator;
import com.julihyro.jke.common.ui.MetallurgicInfuserScreenController;
import com.julihyro.jke.common.ui.SecurityOverlayController;
import com.julihyro.jke.common.ui.SideConfigOverlayController;
import com.julihyro.jke.common.ui.UpgradeOverlayController;
import com.julihyro.jke.neoforge.block.MetallurgicInfuserBlockEntity;
import com.julihyro.jke.neoforge.menu.MetallurgicInfuserMenu;
import com.julihyro.jke.neoforge.network.JkeNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Arrays;
import java.util.List;

/**
 * NeoForge screen hosting {@link MetallurgicInfuserScreenController}, {@link UpgradeOverlayController},
 * {@link SideConfigOverlayController}, and {@link SecurityOverlayController}.
 */
public final class MetallurgicInfuserScreen extends AbstractContainerScreen<MetallurgicInfuserMenu> {
    private MetallurgicInfuserScreenController machineController;
    private UpgradeOverlayController upgradeOverlay;
    private SideConfigOverlayController sideConfigOverlay;
    private SecurityOverlayController securityOverlay;

    public MetallurgicInfuserScreen(MetallurgicInfuserMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        int lanes = menu.getBlockEntity().getLaneCount();
        this.imageWidth = MetallurgicInfuserScreenController.panelWidthForLanes(lanes);
        this.imageHeight = MetallurgicInfuserScreenController.PANEL_HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        MetallurgicInfuserBlockEntity be = menu.getBlockEntity();
        int lanes = be.getLaneCount();

        this.upgradeOverlay = new UpgradeOverlayController(
                leftPos,
                topPos,
                () -> be.getProcessor().getInstalledUpgrades(),
                () -> be.getProcessor().getSupportedUpgradeIds(),
                cardId -> be.getProcessor().getMaxUpgradeCount(cardId),
                menu::getStatusMessage,
                cardId -> PacketDistributor.sendToServer(new JkeNetwork.ExportUpgradePayload(cardId)),
                () -> {
                    upgradeOverlay.setOpen(false);
                    menu.setOverlayOpen(false);
                    PacketDistributor.sendToServer(new JkeNetwork.SetOverlayOpenPayload(false));
                }
        );

        List<PortType> supportedTypes = PortType.getRootTypes().stream()
                .filter(be::supportsPortType)
                .toList();

        this.sideConfigOverlay = new SideConfigOverlayController(
                leftPos,
                topPos + 14,
                supportedTypes,
                be::getFacing,
                be::getPortMode,
                (type, face, mode) -> PacketDistributor.sendToServer(
                        new JkeNetwork.SetPortModePayload(be.getBlockPos(), type.ordinal(), face.ordinal(), mode.getId())),
                (type, mode) -> PacketDistributor.sendToServer(
                        new JkeNetwork.SetAllPortModesPayload(be.getBlockPos(), type.ordinal(), mode.getId())),
                be::supportsAutoEject,
                () -> be.allowsAutoEjectWithoutUpgrade() || be.getProcessor().hasAutoEject(),
                be::isClientAutoEjectEnabled,
                enabled -> PacketDistributor.sendToServer(new JkeNetwork.SetAutoEjectPayload(be.getBlockPos(), enabled)),
                () -> sideConfigOverlay.setOpen(false)
        ).setChildPortSupport(
                be::getSupportedChildPortTypes,
                be::getActiveChildPortType,
                (parent, face, reverse) -> PacketDistributor.sendToServer(
                        new JkeNetwork.CycleFaceChannelPayload(be.getBlockPos(), parent.ordinal(), face.ordinal(), reverse))
        );

        this.securityOverlay = new SecurityOverlayController(
                leftPos,
                topPos + 14,
                be::getSecurityMode,
                be::getOwnerName,
                be::getTrustedNames,
                () -> PacketDistributor.sendToServer(new JkeNetwork.CycleSecurityModePayload(be.getBlockPos())),
                name -> PacketDistributor.sendToServer(new JkeNetwork.AddTrustedPlayerPayload(be.getBlockPos(), name)),
                uuid -> PacketDistributor.sendToServer(new JkeNetwork.RemoveTrustedPlayerPayload(be.getBlockPos(), uuid)),
                () -> {
                    securityOverlay.setOpen(false);
                    menu.setOverlayOpen(false);
                    PacketDistributor.sendToServer(new JkeNetwork.SetOverlayOpenPayload(false));
                }
        );

        this.machineController = new MetallurgicInfuserScreenController(
                leftPos,
                topPos,
                lanes,
                () -> new MetallurgicInfuserScreenController.ViewState(
                        be.getMachineSpec().getDisplayName(),
                        lanes,
                        be.getClientStoredFe(),
                        be.getClientCapacityFe(),
                        be.getClientLaneProgressRatios(),
                        be.getClientMaxProgress(),
                        be.getClientSpeedMult(),
                        be.getClientEfficiencyMult(),
                        be.getClientBonusChance(),
                        be.getClientEnergyPerTickFe(),
                        be.getClientMaxInputFe(),
                        be.isClientEnabled(),
                        be.getClientStatusCode(),
                        be.getSecurityMode(),
                        be.getOwnerName(),
                        be.getRedstoneMode()
                ),
                () -> {
                    sideConfigOverlay.setOpen(false);
                    upgradeOverlay.setOpen(true);
                    menu.setOverlayOpen(true);
                    PacketDistributor.sendToServer(new JkeNetwork.SetOverlayOpenPayload(true));
                },
                enabled -> PacketDistributor.sendToServer(new JkeNetwork.ToggleStatePayload(be.getBlockPos(), enabled)),
                () -> {
                    if (upgradeOverlay.isOpen()) {
                        upgradeOverlay.setOpen(false);
                        menu.setOverlayOpen(false);
                        PacketDistributor.sendToServer(new JkeNetwork.SetOverlayOpenPayload(false));
                    }
                    sideConfigOverlay.setOpen(true);
                },
                () -> {
                    sideConfigOverlay.setOpen(false);
                    securityOverlay.setOpen(true);
                    menu.setOverlayOpen(true);
                    PacketDistributor.sendToServer(new JkeNetwork.SetOverlayOpenPayload(true));
                },
                () -> PacketDistributor.sendToServer(new JkeNetwork.CycleRedstoneModePayload(be.getBlockPos()))
        ).attachDecorator(new AutoSortDecorator(
                be::supportsAutoSort,
                be::isClientAutoSortEnabled,
                enabled -> PacketDistributor.sendToServer(new JkeNetwork.SetAutoSortPayload(be.getBlockPos(), enabled))
        ));
    }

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
        } else if (machineController != null) {
            for (GuiRect r : machineController.getExtraGuiBounds()) {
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
            machineController.render(canvas, mouseX, mouseY, partialTick);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {}

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (sideConfigOverlay.isOpen() || securityOverlay.isOpen()) {
            renderBackground(graphics, mouseX, mouseY, partialTick);
            renderBg(graphics, partialTick, mouseX, mouseY);
            return;
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (securityOverlay.isOpen()) return securityOverlay.mouseClicked((int) mouseX, (int) mouseY, button);
        if (sideConfigOverlay.isOpen()) return sideConfigOverlay.mouseClicked((int) mouseX, (int) mouseY, button);
        if (upgradeOverlay.isOpen()) {
            if (upgradeOverlay.mouseClicked((int) mouseX, (int) mouseY, button)) return true;
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (machineController.mouseClicked((int) mouseX, (int) mouseY, button)) return true;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (upgradeOverlay.isOpen() && upgradeOverlay.mouseDragged((int) mouseX, (int) mouseY, button, dragX, dragY)) return true;
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (upgradeOverlay.isOpen() && upgradeOverlay.mouseReleased((int) mouseX, (int) mouseY, button)) return true;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (securityOverlay.isOpen()) {
            if (keyCode == 256) {
                securityOverlay.setOpen(false);
                menu.setOverlayOpen(false);
                PacketDistributor.sendToServer(new JkeNetwork.SetOverlayOpenPayload(false));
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
        if (upgradeOverlay.isOpen() && upgradeOverlay.mouseScrolled((int) mouseX, (int) mouseY, scrollY)) return true;
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
