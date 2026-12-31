package com.julihyro.jke.core.multiblock;

import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.PortMode;
import com.julihyro.jke.api.multiblock.AbstractMultiblockBuilder;
import com.julihyro.jke.api.multiblock.BlockCoord;
import com.julihyro.jke.api.multiblock.MultiblockBounds;
import com.julihyro.jke.api.multiblock.MultiblockPatternConfig;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Core Multiblock Engine for Julihyro KrytaEnergi Capacitors.
 * - Distributed real storage per block (breaking returns single node with its exact energy).
 * - Unified logical pool, GUI, and I/O routing when formed.
 * - Internal faces of a formed multiblock are silently DISABLED without overwriting configuredMode.
 * - Shared ProgressBarConfig while formed; reverts to each block's single config when disbanded.
 */
public final class JkeMultiblockEngine extends AbstractMultiblockBuilder {
    private final Map<BlockCoord, CapacitorNodeState> nodes = new HashMap<>();
    private final Map<UUID, FormedMultiblock> formedClusters = new HashMap<>();

    public JkeMultiblockEngine(MultiblockPatternConfig patternConfig) {
        super(patternConfig);
    }

    public JkeMultiblockEngine() {
        super(MultiblockPatternConfig.defaultJkeConfig());
    }

    @Override
    protected boolean onValidateDomain(Set<BlockCoord> members, MultiblockBounds bounds) {
        String tierId = null;
        for (BlockCoord c : members) {
            CapacitorNodeState node = nodes.get(c);
            if (node == null) return false;
            if (tierId == null) {
                tierId = node.getTier().getId();
            } else if (!tierId.equals(node.getTier().getId())) {
                return false;
            }
        }
        return true;
    }

    public void addNode(CapacitorNodeState node) {
        nodes.put(node.getCoord(), node);
        tryFormAround(node.getCoord());
    }

    /**
     * Removes a block from the engine and returns its intact single node state (preserving FE and face config).
     */
    public Optional<CapacitorNodeState> removeNode(BlockCoord coord) {
        CapacitorNodeState removed = nodes.remove(coord);
        if (removed == null) {
            return Optional.empty();
        }
        UUID oldClusterId = removed.getMultiblockId();
        if (oldClusterId != null) {
            disbandCluster(oldClusterId);
            removed.setMultiblockId(null);
            // Attempt to reform remaining neighbor blocks if they still match a valid pattern.
            for (JkeFace face : JkeFace.values()) {
                BlockCoord neighbor = coord.offset(face);
                if (nodes.containsKey(neighbor)) {
                    tryFormAround(neighbor);
                }
            }
        }
        return Optional.of(removed);
    }

    public Optional<CapacitorNodeState> getNode(BlockCoord coord) {
        return Optional.ofNullable(nodes.get(coord));
    }

    public Optional<FormedMultiblock> getCluster(BlockCoord coord) {
        CapacitorNodeState node = nodes.get(coord);
        if (node == null || node.getMultiblockId() == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(formedClusters.get(node.getMultiblockId()));
    }

    public Collection<FormedMultiblock> getAllClusters() {
        return List.copyOf(formedClusters.values());
    }

    public void tryFormAround(BlockCoord coord) {
        CapacitorNodeState seed = nodes.get(coord);
        if (seed == null) return;
        String seedTier = seed.getTier().getId();

        Optional<FormedCandidate> candidateOpt = tryForm(coord, c -> {
            CapacitorNodeState n = nodes.get(c);
            return n != null && n.getTier().getId().equals(seedTier);
        });

        if (candidateOpt.isEmpty()) {
            // Disband seed cluster and any touching cluster of the same tier whose shape just became invalid.
            if (seed.getMultiblockId() != null) {
                disbandCluster(seed.getMultiblockId());
            }
            for (JkeFace face : JkeFace.values()) {
                CapacitorNodeState neighbor = nodes.get(coord.offset(face));
                if (neighbor != null && neighbor.getTier().getId().equals(seedTier) && neighbor.getMultiblockId() != null) {
                    disbandCluster(neighbor.getMultiblockId());
                }
            }
            return;
        }

        FormedCandidate candidate = candidateOpt.get();
        // Disband any previously overlapping cluster IDs cleanly
        for (BlockCoord c : candidate.members()) {
            CapacitorNodeState n = nodes.get(c);
            if (n != null && n.getMultiblockId() != null) {
                disbandCluster(n.getMultiblockId());
            }
        }

        UUID clusterId = UUID.randomUUID();
        ProgressBarConfig sharedConfig = ProgressBarConfig.allEnabled();
        FormedMultiblock cluster = new FormedMultiblock(clusterId, candidate.bounds(), candidate.members(), sharedConfig);
        formedClusters.put(clusterId, cluster);
        for (BlockCoord c : candidate.members()) {
            CapacitorNodeState n = nodes.get(c);
            if (n != null) {
                n.setMultiblockId(clusterId);
            }
        }
    }

    public void disbandCluster(UUID clusterId) {
        FormedMultiblock cluster = formedClusters.remove(clusterId);
        if (cluster == null) return;
        for (BlockCoord c : cluster.members()) {
            CapacitorNodeState n = nodes.get(c);
            if (n != null && clusterId.equals(n.getMultiblockId())) {
                n.setMultiblockId(null);
                // Reverts automatically to n.getSingleProgressConfig() and n.getConfiguredMode(face)
            }
        }
    }

    /**
     * Effective port mode for a face.
     * Silently returns DISABLED when touching another block inside the SAME formed multiblock,
     * leaving the underlying configuredMode untouched.
     */
    public PortMode getEffectivePortMode(BlockCoord coord, JkeFace face) {
        CapacitorNodeState node = nodes.get(coord);
        if (node == null) return PortMode.DISABLED;
        if (node.isFormed()) {
            CapacitorNodeState neighbor = nodes.get(coord.offset(face));
            if (neighbor != null && node.getMultiblockId().equals(neighbor.getMultiblockId())) {
                return PortMode.DISABLED;
            }
        }
        return node.getConfiguredMode(face);
    }

    /**
     * Effective progress bar visibility for a face (uses shared config if formed, single config otherwise).
     */
    public boolean isProgressBarVisible(BlockCoord coord, JkeFace face) {
        if (!face.isHorizontal()) return false;
        CapacitorNodeState node = nodes.get(coord);
        if (node == null) return false;
        if (node.isFormed()) {
            FormedMultiblock cluster = formedClusters.get(node.getMultiblockId());
            return cluster != null && cluster.sharedProgressConfig().isEnabled(face);
        }
        return node.getSingleProgressConfig().isEnabled(face);
    }

    public ProgressBarConfig getActiveProgressBarConfig(BlockCoord coord) {
        CapacitorNodeState node = nodes.get(coord);
        if (node == null) return ProgressBarConfig.allEnabled();
        if (node.isFormed()) {
            FormedMultiblock cluster = formedClusters.get(node.getMultiblockId());
            if (cluster != null) return cluster.sharedProgressConfig();
        }
        return node.getSingleProgressConfig();
    }

    public long getTotalStoredFe(BlockCoord coord) {
        CapacitorNodeState node = nodes.get(coord);
        if (node == null) return 0L;
        if (!node.isFormed()) return node.getStoredFe();
        FormedMultiblock cluster = formedClusters.get(node.getMultiblockId());
        if (cluster == null) return node.getStoredFe();
        long total = 0L;
        for (BlockCoord c : cluster.members()) {
            CapacitorNodeState m = nodes.get(c);
            if (m != null) total += m.getStoredFe();
        }
        return total;
    }

    public long getTotalCapacityFe(BlockCoord coord) {
        CapacitorNodeState node = nodes.get(coord);
        if (node == null) return 0L;
        if (!node.isFormed()) return node.getEffectiveCapacityFe();
        FormedMultiblock cluster = formedClusters.get(node.getMultiblockId());
        if (cluster == null) return node.getEffectiveCapacityFe();
        long total = 0L;
        for (BlockCoord c : cluster.members()) {
            CapacitorNodeState m = nodes.get(c);
            if (m != null) total += m.getEffectiveCapacityFe();
        }
        return total;
    }

    public long getMaxTransferFe(BlockCoord coord) {
        CapacitorNodeState node = nodes.get(coord);
        if (node == null) return 0L;
        if (!node.isFormed()) return node.getEffectiveMaxTransferFe();
        FormedMultiblock cluster = formedClusters.get(node.getMultiblockId());
        if (cluster == null) return node.getEffectiveMaxTransferFe();
        long total = 0L;
        for (BlockCoord c : cluster.members()) {
            CapacitorNodeState m = nodes.get(c);
            if (m != null) total += m.getEffectiveMaxTransferFe();
        }
        return total;
    }

    /**
     * Inserts FE into the single block or unified multiblock pool, distributing across member storage slices.
     */
    public long insertEnergy(BlockCoord coord, JkeFace face, long maxReceiveFe, boolean simulate) {
        if (maxReceiveFe <= 0 || getEffectivePortMode(coord, face) != PortMode.INPUT) {
            return 0L;
        }
        return insertEnergyInternal(coord, maxReceiveFe, simulate);
    }

    /**
     * Inserts FE from an internal GUI slot (Discharge slot) bypassing external face port checks.
     * Callers MUST still enforce the shared per-tick IO budget on the budget holder.
     */
    public long insertEnergyInternal(BlockCoord coord, long maxReceiveFe, boolean simulate) {
        if (maxReceiveFe <= 0) return 0L;
        CapacitorNodeState node = nodes.get(coord);
        if (node == null) return 0L;

        long allowed = Math.min(maxReceiveFe, getMaxTransferFe(coord));
        if (!node.isFormed()) {
            long space = node.getEffectiveCapacityFe() - node.getStoredFe();
            long accepted = Math.min(allowed, space);
            if (!simulate && accepted > 0) {
                node.setStoredFe(node.getStoredFe() + accepted);
            }
            return accepted;
        }

        FormedMultiblock cluster = formedClusters.get(node.getMultiblockId());
        if (cluster == null) return 0L;
        List<CapacitorNodeState> members = orderedMembers(cluster);
        long remaining = allowed;
        long totalAccepted = 0L;
        for (CapacitorNodeState m : members) {
            if (remaining <= 0) break;
            long space = m.getEffectiveCapacityFe() - m.getStoredFe();
            long accepted = Math.min(remaining, space);
            if (accepted > 0) {
                if (!simulate) {
                    m.setStoredFe(m.getStoredFe() + accepted);
                }
                remaining -= accepted;
                totalAccepted += accepted;
            }
        }
        return totalAccepted;
    }

    /**
     * Extracts FE from the single block or unified multiblock pool.
     */
    public long extractEnergy(BlockCoord coord, JkeFace face, long maxExtractFe, boolean simulate) {
        if (maxExtractFe <= 0 || getEffectivePortMode(coord, face) != PortMode.OUTPUT) {
            return 0L;
        }
        return extractEnergyInternal(coord, maxExtractFe, simulate);
    }

    /**
     * Extracts FE into an internal GUI slot (Charge slot) bypassing external face port checks.
     * Callers MUST still enforce the shared per-tick IO budget on the budget holder.
     */
    public long extractEnergyInternal(BlockCoord coord, long maxExtractFe, boolean simulate) {
        if (maxExtractFe <= 0) return 0L;
        CapacitorNodeState node = nodes.get(coord);
        if (node == null) return 0L;

        long allowed = Math.min(maxExtractFe, getMaxTransferFe(coord));
        if (!node.isFormed()) {
            long extracted = Math.min(allowed, node.getStoredFe());
            if (!simulate && extracted > 0) {
                node.setStoredFe(node.getStoredFe() - extracted);
            }
            return extracted;
        }

        FormedMultiblock cluster = formedClusters.get(node.getMultiblockId());
        if (cluster == null) return 0L;
        List<CapacitorNodeState> members = orderedMembers(cluster);
        long remaining = allowed;
        long totalExtracted = 0L;
        for (CapacitorNodeState m : members) {
            if (remaining <= 0) break;
            long extracted = Math.min(remaining, m.getStoredFe());
            if (extracted > 0) {
                if (!simulate) {
                    m.setStoredFe(m.getStoredFe() - extracted);
                }
                remaining -= extracted;
                totalExtracted += extracted;
            }
        }
        return totalExtracted;
    }

    private List<CapacitorNodeState> orderedMembers(FormedMultiblock cluster) {
        List<CapacitorNodeState> list = new ArrayList<>(cluster.members().size());
        for (BlockCoord c : cluster.members()) {
            CapacitorNodeState m = nodes.get(c);
            if (m != null) list.add(m);
        }
        list.sort(Comparator.comparing(CapacitorNodeState::getCoord));
        return list;
    }

    public record FormedMultiblock(
            UUID id,
            MultiblockBounds bounds,
            Set<BlockCoord> members,
            ProgressBarConfig sharedProgressConfig
    ) {
        public BlockCoord controller() {
            return bounds.origin();
        }
    }
}
