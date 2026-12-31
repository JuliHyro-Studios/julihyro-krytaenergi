package com.julihyro.jke.neoforge.network;

import com.julihyro.jke.api.energy.IPortConfigurable;
import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.PortMode;
import com.julihyro.jke.api.energy.PortType;
import com.julihyro.jke.api.machine.IAutoSortable;
import com.julihyro.jke.api.machine.IRedstoneControllable;
import com.julihyro.jke.api.machine.IStateToggleable;
import com.julihyro.jke.api.security.ISecurable;
import com.julihyro.jke.neoforge.JulihyroKrytaEnergiMod;
import com.julihyro.jke.neoforge.block.CapacitorBlockEntity;
import com.julihyro.jke.neoforge.block.HeatGeneratorBlockEntity;
import com.julihyro.jke.neoforge.block.MetallurgicInfuserBlockEntity;
import com.julihyro.jke.neoforge.item.JkeWrenchItem;
import com.julihyro.jke.neoforge.menu.CapacitorMenu;
import com.julihyro.jke.neoforge.menu.HeatGeneratorMenu;
import com.julihyro.jke.neoforge.menu.MetallurgicInfuserMenu;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Server-validated network payloads for JKE GUI and Wrench actions.
 */
public final class JkeNetwork {
    private JkeNetwork() {}

    public record ToggleProgressBarPayload(BlockPos pos, int faceOrdinal, boolean enabled) implements CustomPacketPayload {
        public static final Type<ToggleProgressBarPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "toggle_progress_bar"));
        public static final StreamCodec<FriendlyByteBuf, ToggleProgressBarPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos());
                    buf.writeVarInt(p.faceOrdinal());
                    buf.writeBoolean(p.enabled());
                },
                buf -> new ToggleProgressBarPayload(buf.readBlockPos(), buf.readVarInt(), buf.readBoolean())
        );

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ExportUpgradePayload(String cardId) implements CustomPacketPayload {
        public static final Type<ExportUpgradePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "export_upgrade"));
        public static final StreamCodec<FriendlyByteBuf, ExportUpgradePayload> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeUtf(p.cardId(), 128),
                buf -> new ExportUpgradePayload(buf.readUtf(128))
        );

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SetOverlayOpenPayload(boolean open) implements CustomPacketPayload {
        public static final Type<SetOverlayOpenPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "set_overlay_open"));
        public static final StreamCodec<FriendlyByteBuf, SetOverlayOpenPayload> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeBoolean(p.open()),
                buf -> new SetOverlayOpenPayload(buf.readBoolean())
        );

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record CycleWrenchModePayload() implements CustomPacketPayload {
        public static final Type<CycleWrenchModePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "cycle_wrench_mode"));
        public static final StreamCodec<FriendlyByteBuf, CycleWrenchModePayload> CODEC = StreamCodec.of(
                (buf, p) -> {},
                buf -> new CycleWrenchModePayload()
        );

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ToggleStatePayload(BlockPos pos, boolean enabled) implements CustomPacketPayload {
        public static final Type<ToggleStatePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "toggle_state"));
        public static final StreamCodec<FriendlyByteBuf, ToggleStatePayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos());
                    buf.writeBoolean(p.enabled());
                },
                buf -> new ToggleStatePayload(buf.readBlockPos(), buf.readBoolean())
        );

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record CycleFaceChannelPayload(BlockPos pos, int parentOrdinal, int faceOrdinal, boolean reverse) implements CustomPacketPayload {
        public static final Type<CycleFaceChannelPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "cycle_face_channel"));
        public static final StreamCodec<FriendlyByteBuf, CycleFaceChannelPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos());
                    buf.writeVarInt(p.parentOrdinal());
                    buf.writeVarInt(p.faceOrdinal());
                    buf.writeBoolean(p.reverse());
                },
                buf -> new CycleFaceChannelPayload(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean())
        );

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SetPortModePayload(BlockPos pos, int portTypeOrdinal, int faceOrdinal, int modeId) implements CustomPacketPayload {
        public static final Type<SetPortModePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "set_port_mode"));
        public static final StreamCodec<FriendlyByteBuf, SetPortModePayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos());
                    buf.writeVarInt(p.portTypeOrdinal());
                    buf.writeVarInt(p.faceOrdinal());
                    buf.writeVarInt(p.modeId());
                },
                buf -> new SetPortModePayload(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt())
        );

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SetAllPortModesPayload(BlockPos pos, int portTypeOrdinal, int modeId) implements CustomPacketPayload {
        public static final Type<SetAllPortModesPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "set_all_port_modes"));
        public static final StreamCodec<FriendlyByteBuf, SetAllPortModesPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos());
                    buf.writeVarInt(p.portTypeOrdinal());
                    buf.writeVarInt(p.modeId());
                },
                buf -> new SetAllPortModesPayload(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt())
        );

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SetAutoSortPayload(BlockPos pos, boolean enabled) implements CustomPacketPayload {
        public static final Type<SetAutoSortPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "set_auto_sort"));
        public static final StreamCodec<FriendlyByteBuf, SetAutoSortPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos());
                    buf.writeBoolean(p.enabled());
                },
                buf -> new SetAutoSortPayload(buf.readBlockPos(), buf.readBoolean())
        );

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SetAutoEjectPayload(BlockPos pos, boolean enabled) implements CustomPacketPayload {
        public static final Type<SetAutoEjectPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "set_auto_eject"));
        public static final StreamCodec<FriendlyByteBuf, SetAutoEjectPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeBlockPos(p.pos());
                    buf.writeBoolean(p.enabled());
                },
                buf -> new SetAutoEjectPayload(buf.readBlockPos(), buf.readBoolean())
        );

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record CycleSecurityModePayload(BlockPos pos) implements CustomPacketPayload {
        public static final Type<CycleSecurityModePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "cycle_security_mode"));
        public static final StreamCodec<FriendlyByteBuf, CycleSecurityModePayload> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeBlockPos(p.pos()),
                buf -> new CycleSecurityModePayload(buf.readBlockPos())
        );

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private static boolean canAccessBlock(ServerPlayer player, BlockPos pos) {
        if (player.level().getBlockEntity(pos) instanceof ISecurable sec) {
            return sec.canAccess(player.getUUID(), player.hasPermissions(2));
        }
        return true;
    }

    public record CycleRedstoneModePayload(BlockPos pos) implements CustomPacketPayload {
        public static final Type<CycleRedstoneModePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "cycle_redstone_mode"));
        public static final StreamCodec<FriendlyByteBuf, CycleRedstoneModePayload> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeBlockPos(p.pos()),
                buf -> new CycleRedstoneModePayload(buf.readBlockPos())
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record AddTrustedPlayerPayload(BlockPos pos, String playerName) implements CustomPacketPayload {
        public static final Type<AddTrustedPlayerPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "add_trusted_player"));
        public static final StreamCodec<FriendlyByteBuf, AddTrustedPlayerPayload> CODEC = StreamCodec.of(
                (buf, p) -> { buf.writeBlockPos(p.pos()); buf.writeUtf(p.playerName(), 32); },
                buf -> new AddTrustedPlayerPayload(buf.readBlockPos(), buf.readUtf(32))
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record RemoveTrustedPlayerPayload(BlockPos pos, UUID targetUuid) implements CustomPacketPayload {
        public static final Type<RemoveTrustedPlayerPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "remove_trusted_player"));
        public static final StreamCodec<FriendlyByteBuf, RemoveTrustedPlayerPayload> CODEC = StreamCodec.of(
                (buf, p) -> { buf.writeBlockPos(p.pos()); buf.writeUUID(p.targetUuid()); },
                buf -> new RemoveTrustedPlayerPayload(buf.readBlockPos(), buf.readUUID())
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ToggleProgressBarPayload.TYPE, ToggleProgressBarPayload.CODEC, JkeNetwork::handleToggleBar);
        registrar.playToServer(ExportUpgradePayload.TYPE, ExportUpgradePayload.CODEC, JkeNetwork::handleExportUpgrade);
        registrar.playToServer(SetOverlayOpenPayload.TYPE, SetOverlayOpenPayload.CODEC, JkeNetwork::handleSetOverlayOpen);
        registrar.playToServer(CycleWrenchModePayload.TYPE, CycleWrenchModePayload.CODEC, JkeNetwork::handleCycleWrenchMode);
        registrar.playToServer(ToggleStatePayload.TYPE, ToggleStatePayload.CODEC, JkeNetwork::handleToggleState);
        registrar.playToServer(SetPortModePayload.TYPE, SetPortModePayload.CODEC, JkeNetwork::handleSetPortMode);
        registrar.playToServer(CycleFaceChannelPayload.TYPE, CycleFaceChannelPayload.CODEC, JkeNetwork::handleCycleFaceChannel);
        registrar.playToServer(SetAllPortModesPayload.TYPE, SetAllPortModesPayload.CODEC, JkeNetwork::handleSetAllPortModes);
        registrar.playToServer(SetAutoEjectPayload.TYPE, SetAutoEjectPayload.CODEC, JkeNetwork::handleSetAutoEject);
        registrar.playToServer(SetAutoSortPayload.TYPE, SetAutoSortPayload.CODEC, JkeNetwork::handleSetAutoSort);
        registrar.playToServer(CycleSecurityModePayload.TYPE, CycleSecurityModePayload.CODEC, JkeNetwork::handleCycleSecurityMode);
        registrar.playToServer(CycleRedstoneModePayload.TYPE, CycleRedstoneModePayload.CODEC, JkeNetwork::handleCycleRedstoneMode);
        registrar.playToServer(AddTrustedPlayerPayload.TYPE, AddTrustedPlayerPayload.CODEC, JkeNetwork::handleAddTrusted);
        registrar.playToServer(RemoveTrustedPlayerPayload.TYPE, RemoveTrustedPlayerPayload.CODEC, JkeNetwork::handleRemoveTrusted);
    }

    private static void handleToggleBar(ToggleProgressBarPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(payload.pos().getX() + 0.5, payload.pos().getY() + 0.5, payload.pos().getZ() + 0.5) > 64.0) return;
            if (!canAccessBlock(player, payload.pos())) return;
            if (payload.faceOrdinal() < 0 || payload.faceOrdinal() >= JkeFace.values().length) return;
            JkeFace face = JkeFace.values()[payload.faceOrdinal()];
            if (!face.isHorizontal()) return;
            if (player.level().getBlockEntity(payload.pos()) instanceof CapacitorBlockEntity cap) {
                cap.setProgressBarFace(face, payload.enabled());
            }
        });
    }

    private static void handleExportUpgrade(ExportUpgradePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.containerMenu instanceof CapacitorMenu capMenu) {
                if (!canAccessBlock(player, capMenu.getBlockEntity().getBlockPos())) return;
                capMenu.exportUpgradeToSlot(payload.cardId());
            } else if (player.containerMenu instanceof MetallurgicInfuserMenu machineMenu) {
                if (!canAccessBlock(player, machineMenu.getBlockEntity().getBlockPos())) return;
                machineMenu.exportUpgradeToSlot(payload.cardId());
            } else if (player.containerMenu instanceof HeatGeneratorMenu genMenu) {
                if (!canAccessBlock(player, genMenu.getBlockEntity().getBlockPos())) return;
                genMenu.exportUpgradeToSlot(payload.cardId());
            }
        });
    }

    private static void handleSetOverlayOpen(SetOverlayOpenPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.containerMenu instanceof CapacitorMenu capMenu) {
                capMenu.setOverlaySlotsVisible(payload.open());
            } else if (player.containerMenu instanceof MetallurgicInfuserMenu machineMenu) {
                machineMenu.setOverlayOpen(payload.open());
            } else if (player.containerMenu instanceof HeatGeneratorMenu genMenu) {
                genMenu.setOverlayOpen(payload.open());
            }
        });
    }

    private static void handleCycleFaceChannel(CycleFaceChannelPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(payload.pos().getX() + 0.5, payload.pos().getY() + 0.5, payload.pos().getZ() + 0.5) > 64.0) return;
            PortType[] types = PortType.values();
            JkeFace[] faces = JkeFace.values();
            if (payload.parentOrdinal() < 0 || payload.parentOrdinal() >= types.length) return;
            if (payload.faceOrdinal() < 0 || payload.faceOrdinal() >= faces.length) return;
            if (!canAccessBlock(player, payload.pos())) return;
            if (player.level().getBlockEntity(payload.pos()) instanceof IPortConfigurable cfg) {
                PortType parent = types[payload.parentOrdinal()];
                if (cfg.supportsPortType(parent)) {
                    cfg.cycleFaceChannel(parent, faces[payload.faceOrdinal()], payload.reverse());
                }
            }
        });
    }

    private static void handleSetPortMode(SetPortModePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(payload.pos().getX() + 0.5, payload.pos().getY() + 0.5, payload.pos().getZ() + 0.5) > 64.0) return;
            PortType[] types = PortType.values();
            JkeFace[] faces = JkeFace.values();
            if (payload.portTypeOrdinal() < 0 || payload.portTypeOrdinal() >= types.length) return;
            if (payload.faceOrdinal() < 0 || payload.faceOrdinal() >= faces.length) return;
            if (!canAccessBlock(player, payload.pos())) return;
            if (player.level().getBlockEntity(payload.pos()) instanceof IPortConfigurable cfg) {
                PortType type = types[payload.portTypeOrdinal()];
                if (cfg.supportsPortType(type)) {
                    cfg.setPortMode(type, faces[payload.faceOrdinal()], PortMode.byId(payload.modeId()));
                }
            }
        });
    }

    private static void handleSetAllPortModes(SetAllPortModesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(payload.pos().getX() + 0.5, payload.pos().getY() + 0.5, payload.pos().getZ() + 0.5) > 64.0) return;
            PortType[] types = PortType.values();
            if (payload.portTypeOrdinal() < 0 || payload.portTypeOrdinal() >= types.length) return;
            if (!canAccessBlock(player, payload.pos())) return;
            if (player.level().getBlockEntity(payload.pos()) instanceof IPortConfigurable cfg) {
                PortType type = types[payload.portTypeOrdinal()];
                if (cfg.supportsPortType(type)) {
                    cfg.setAllPortModes(type, PortMode.byId(payload.modeId()));
                }
            }
        });
    }

    private static void handleSetAutoSort(SetAutoSortPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(payload.pos().getX() + 0.5, payload.pos().getY() + 0.5, payload.pos().getZ() + 0.5) > 64.0) return;
            if (!canAccessBlock(player, payload.pos())) return;
            if (player.level().getBlockEntity(payload.pos()) instanceof IAutoSortable sortable && sortable.supportsAutoSort()) {
                sortable.setAutoSortEnabled(payload.enabled());
            }
        });
    }

    private static void handleSetAutoEject(SetAutoEjectPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(payload.pos().getX() + 0.5, payload.pos().getY() + 0.5, payload.pos().getZ() + 0.5) > 64.0) return;
            if (!canAccessBlock(player, payload.pos())) return;
            if (player.level().getBlockEntity(payload.pos()) instanceof IPortConfigurable cfg) {
                cfg.setAutoEjectEnabled(payload.enabled());
            }
        });
    }

    private static void handleToggleState(ToggleStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(payload.pos().getX() + 0.5, payload.pos().getY() + 0.5, payload.pos().getZ() + 0.5) > 64.0) return;
            if (!canAccessBlock(player, payload.pos())) return;
            if (player.level().getBlockEntity(payload.pos()) instanceof IStateToggleable toggleable) {
                toggleable.setEnabled(payload.enabled());
            }
        });
    }

    private static void handleCycleSecurityMode(CycleSecurityModePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(payload.pos().getX() + 0.5, payload.pos().getY() + 0.5, payload.pos().getZ() + 0.5) > 64.0) return;
            if (player.level().getBlockEntity(payload.pos()) instanceof ISecurable sec) {
                if (!sec.canModifySecurity(player.getUUID(), player.hasPermissions(2))) {
                    player.displayClientMessage(Component.literal("Only the owner (" + sec.getOwnerName() + ") can change security."), true);
                    return;
                }
                var next = sec.getSecurityMode().next();
                sec.setSecurityMode(next);
                player.displayClientMessage(Component.literal("Security: " + next.getDisplayName()), true);
            }
        });
    }

    private static void handleCycleRedstoneMode(CycleRedstoneModePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(payload.pos().getX() + 0.5, payload.pos().getY() + 0.5, payload.pos().getZ() + 0.5) > 64.0) return;
            if (!canAccessBlock(player, payload.pos())) return;
            if (player.level().getBlockEntity(payload.pos()) instanceof IRedstoneControllable rc) {
                var next = rc.getRedstoneMode().next();
                rc.setRedstoneMode(next);
                player.displayClientMessage(Component.literal("Redstone: " + next.getDisplayName()), true);
            }
        });
    }

    private static void handleAddTrusted(AddTrustedPlayerPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(payload.pos().getX() + 0.5, payload.pos().getY() + 0.5, payload.pos().getZ() + 0.5) > 64.0) return;
            if (!(player.level().getBlockEntity(payload.pos()) instanceof ISecurable sec)) return;
            if (!sec.canModifySecurity(player.getUUID(), player.hasPermissions(2))) return;
            String name = payload.playerName().trim();
            if (name.isEmpty()) return;
            var server = player.getServer();
            if (server == null) return;
            ServerPlayer online = server.getPlayerList().getPlayerByName(name);
            UUID uuid = online != null ? online.getUUID() : null;
            String resolvedName = online != null ? online.getGameProfile().getName() : name;
            if (uuid == null) {
                var cached = server.getProfileCache() != null ? server.getProfileCache().get(name) : java.util.Optional.<com.mojang.authlib.GameProfile>empty();
                if (cached.isPresent()) {
                    uuid = cached.get().getId();
                    resolvedName = cached.get().getName();
                }
            }
            if (uuid == null) {
                player.displayClientMessage(Component.literal("Player not found: " + name), true);
                return;
            }
            if (player.level().getBlockEntity(payload.pos()) instanceof CapacitorBlockEntity cap) {
                cap.addTrustedWithName(uuid, resolvedName);
            } else if (player.level().getBlockEntity(payload.pos()) instanceof MetallurgicInfuserBlockEntity mach) {
                mach.addTrustedWithName(uuid, resolvedName);
            } else if (player.level().getBlockEntity(payload.pos()) instanceof HeatGeneratorBlockEntity gen) {
                gen.addTrustedWithName(uuid, resolvedName);
            } else {
                sec.addTrusted(uuid);
            }
            player.displayClientMessage(Component.literal("Trusted: " + resolvedName), true);
        });
    }

    private static void handleRemoveTrusted(RemoveTrustedPlayerPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(payload.pos().getX() + 0.5, payload.pos().getY() + 0.5, payload.pos().getZ() + 0.5) > 64.0) return;
            if (!(player.level().getBlockEntity(payload.pos()) instanceof ISecurable sec)) return;
            if (!sec.canModifySecurity(player.getUUID(), player.hasPermissions(2))) return;
            if (player.level().getBlockEntity(payload.pos()) instanceof CapacitorBlockEntity cap) {
                cap.removeTrustedWithName(payload.targetUuid());
            } else if (player.level().getBlockEntity(payload.pos()) instanceof MetallurgicInfuserBlockEntity mach) {
                mach.removeTrustedWithName(payload.targetUuid());
            } else if (player.level().getBlockEntity(payload.pos()) instanceof HeatGeneratorBlockEntity gen) {
                gen.removeTrustedWithName(payload.targetUuid());
            } else {
                sec.removeTrusted(payload.targetUuid());
            }
        });
    }

    private static void handleCycleWrenchMode(CycleWrenchModePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            ItemStack main = player.getMainHandItem();
            if (main.getItem() instanceof JkeWrenchItem) {
                var next = JkeWrenchItem.cycleMode(main);
                player.displayClientMessage(Component.literal("Wrench: " + next.getDisplayName()), true);
            }
        });
    }
}
