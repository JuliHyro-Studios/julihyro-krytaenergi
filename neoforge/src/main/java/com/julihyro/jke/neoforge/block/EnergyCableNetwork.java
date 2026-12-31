package com.julihyro.jke.neoforge.block;

import com.julihyro.jke.api.cable.AbstractCableProcessor;
import com.julihyro.jke.api.cable.CableSideMode;
import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.neoforge.util.FaceConversion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Connected network graph for JKE Universal Energy Cables.
 *
 * <ul>
 *   <li>All cable tiers can connect freely within a single network.</li>
 *   <li>Total network capacity is the sum of every segment's {@code bufferCapacity}
 *       (equivalent to {@code tierBuffer * length} for uniform networks).</li>
 *   <li>Cross-tier flow is bottlenecked along each traversed edge by
 *       {@link AbstractCableProcessor#effectiveEdgeRate}.</li>
 * </ul>
 */
public final class EnergyCableNetwork {
    private static final long NO_TICK = Long.MIN_VALUE;

    private final List<EnergyCableBlockEntity> nodes = new ArrayList<>();
    private final Set<BlockPos> nodePositions = new HashSet<>();
    private long totalCapacityFe;
    private long lastTickedGameTime = NO_TICK;

    private EnergyCableNetwork() {}

    public long getTotalCapacityFe() {
        return totalCapacityFe;
    }

    public long getTotalStoredFe() {
        long sum = 0L;
        for (EnergyCableBlockEntity node : nodes) {
            sum += node.getProcessor().getStored();
        }
        return sum;
    }

    public double getFillRatio() {
        if (totalCapacityFe <= 0L) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, (double) getTotalStoredFe() / (double) totalCapacityFe));
    }

    public int getQuantizedFill() {
        return AbstractCableProcessor.quantizeFill(getFillRatio());
    }

    public boolean isLeader(EnergyCableBlockEntity be) {
        return !nodes.isEmpty() && nodes.get(0) == be;
    }

    public static EnergyCableNetwork discover(Level level, BlockPos origin) {
        EnergyCableNetwork net = new EnergyCableNetwork();
        if (!(level.getBlockEntity(origin) instanceof EnergyCableBlockEntity start)) {
            return net;
        }
        Deque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        queue.add(origin.immutable());
        visited.add(origin.immutable());

        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            if (!(level.getBlockEntity(pos) instanceof EnergyCableBlockEntity current)) {
                continue;
            }
            net.nodes.add(current);
            net.nodePositions.add(pos);
            net.totalCapacityFe += current.getProcessor().getBufferCapacity();

            for (Direction dir : Direction.values()) {
                JkeFace jkeDir = FaceConversion.toJkeFace(dir);
                if (!current.getProcessor().getSavedMode(jkeDir).allowsConnection()) {
                    continue;
                }
                BlockPos nextPos = pos.relative(dir);
                if (visited.contains(nextPos)) {
                    continue;
                }
                if (level.getBlockEntity(nextPos) instanceof EnergyCableBlockEntity neighbor) {
                    JkeFace opp = FaceConversion.toJkeFace(dir.getOpposite());
                    if (neighbor.getProcessor().getSavedMode(opp).allowsConnection()) {
                        visited.add(nextPos.immutable());
                        queue.add(nextPos.immutable());
                    }
                }
            }
        }

        // Deterministic leader order so only 1 node executes the network tick
        net.nodes.sort((a, b) -> Long.compare(a.getBlockPos().asLong(), b.getBlockPos().asLong()));
        for (EnergyCableBlockEntity node : net.nodes) {
            node.attachNetwork(net);
        }
        return net;
    }

    public void invalidate() {
        for (EnergyCableBlockEntity node : nodes) {
            node.detachNetwork(this);
        }
        nodes.clear();
        nodePositions.clear();
    }

    public void serverTick(Level level) {
        long gameTime = level.getGameTime();
        if (lastTickedGameTime == gameTime) {
            return;
        }
        lastTickedGameTime = gameTime;
        if (nodes.isEmpty()) {
            return;
        }

        // 1. Gather current stored energy across all segments
        long pool = getTotalStoredFe();

        // 2. Compute per-node max reachable throughput (respects cross-tier bottlenecks from any INPUT)
        Map<BlockPos, Long> inputLimit = new HashMap<>();
        List<Endpoint> pulls = new ArrayList<>();
        List<Endpoint> pushes = new ArrayList<>();

        for (EnergyCableBlockEntity node : nodes) {
            long nodeRate = node.getProcessor().getTransferRatePerTick();
            for (Direction dir : Direction.values()) {
                BlockPos neighborPos = node.getBlockPos().relative(dir);
                if (nodePositions.contains(neighborPos)) {
                    continue; // internal cable-to-cable edge
                }
                JkeFace face = FaceConversion.toJkeFace(dir);
                CableSideMode mode = node.getProcessor().getSavedMode(face);
                if (mode == CableSideMode.DISABLED) {
                    continue;
                }
                IEnergyStorage storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, neighborPos, dir.getOpposite());
                if (storage == null) {
                    continue;
                }
                if ((mode == CableSideMode.INPUT || mode == CableSideMode.NORMAL) && storage.canExtract()) {
                    pulls.add(new Endpoint(node, storage, nodeRate, mode == CableSideMode.INPUT));
                }
                if ((mode == CableSideMode.OUTPUT || mode == CableSideMode.NORMAL) && storage.canReceive()) {
                    pushes.add(new Endpoint(node, storage, nodeRate, mode == CableSideMode.OUTPUT));
                }
            }
        }

        // 3. Pull energy from INPUT (priority) and NORMAL sources into the network pool
        pulls.sort((a, b) -> Boolean.compare(b.explicit, a.explicit));
        long space = Math.max(0L, totalCapacityFe - pool);
        for (Endpoint src : pulls) {
            if (space <= 0L) {
                break;
            }
            int want = (int) Math.min(Integer.MAX_VALUE, Math.min(space, src.nodeRate));
            int sim = src.storage.extractEnergy(want, true);
            if (sim > 0) {
                int got = src.storage.extractEnergy(sim, false);
                if (got > 0) {
                    pool += got;
                    space -= got;
                    inputLimit.merge(src.node.getBlockPos(), (long) got, Long::sum);
                }
            }
        }

        // 4. Push energy out to OUTPUT (priority) and NORMAL sinks, respecting cross-tier edge bottlenecks
        if (pool > 0L && !pushes.isEmpty()) {
            Map<BlockPos, Long> reachableRate = computeBottleneckedRates(level, inputLimit);
            pushes.sort((a, b) -> Boolean.compare(b.explicit, a.explicit));
            for (Endpoint dst : pushes) {
                if (pool <= 0L) {
                    break;
                }
                long pathCap = reachableRate.getOrDefault(dst.node.getBlockPos(), dst.nodeRate);
                long limit = Math.min(dst.nodeRate, pathCap);
                int send = (int) Math.min(Integer.MAX_VALUE, Math.min(pool, limit));
                if (send <= 0) {
                    continue;
                }
                int sim = dst.storage.receiveEnergy(send, true);
                if (sim > 0) {
                    int accepted = dst.storage.receiveEnergy(sim, false);
                    if (accepted > 0) {
                        pool -= accepted;
                    }
                }
            }
        }

        // 5. Distribute remaining pool proportionally to each segment's buffer capacity
        long remaining = Math.max(0L, Math.min(pool, totalCapacityFe));
        int quantized = AbstractCableProcessor.quantizeFill(
                totalCapacityFe <= 0L ? 0.0 : (double) remaining / (double) totalCapacityFe
        );
        long distributed = 0L;
        for (int i = 0; i < nodes.size(); i++) {
            EnergyCableBlockEntity node = nodes.get(i);
            long cap = node.getProcessor().getBufferCapacity();
            long share;
            if (i == nodes.size() - 1) {
                share = Math.min(cap, Math.max(0L, remaining - distributed));
            } else if (totalCapacityFe > 0L) {
                share = Math.min(cap, (long) (((double) remaining * (double) cap) / (double) totalCapacityFe));
            } else {
                share = 0L;
            }
            distributed += share;
            if (node.getProcessor().getStored() != share) {
                node.getProcessor().setStored(share);
                node.setChanged();
            }
            node.setSyncedFillLevel(quantized);
        }
    }

    /**
     * Widest-path propagation from active nodes so a lower-tier segment in between
     * naturally bottlenecks throughput across that boundary without breaking the network.
     */
    private Map<BlockPos, Long> computeBottleneckedRates(Level level, Map<BlockPos, Long> activeSources) {
        Map<BlockPos, Long> best = new HashMap<>();
        Deque<EnergyCableBlockEntity> queue = new ArrayDeque<>();

        if (activeSources.isEmpty()) {
            for (EnergyCableBlockEntity node : nodes) {
                best.put(node.getBlockPos(), node.getProcessor().getTransferRatePerTick());
            }
            return best;
        }

        for (EnergyCableBlockEntity node : nodes) {
            if (activeSources.containsKey(node.getBlockPos())) {
                best.put(node.getBlockPos(), node.getProcessor().getTransferRatePerTick());
                queue.add(node);
            }
        }

        while (!queue.isEmpty()) {
            EnergyCableBlockEntity curr = queue.poll();
            long currRate = best.getOrDefault(curr.getBlockPos(), curr.getProcessor().getTransferRatePerTick());
            for (Direction dir : Direction.values()) {
                JkeFace face = FaceConversion.toJkeFace(dir);
                if (!curr.getProcessor().getSavedMode(face).allowsConnection()) {
                    continue;
                }
                BlockPos nextPos = curr.getBlockPos().relative(dir);
                if (!nodePositions.contains(nextPos)) {
                    continue;
                }
                if (!(level.getBlockEntity(nextPos) instanceof EnergyCableBlockEntity neighbor)) {
                    continue;
                }
                JkeFace opp = FaceConversion.toJkeFace(dir.getOpposite());
                if (!neighbor.getProcessor().getSavedMode(opp).allowsConnection()) {
                    continue;
                }
                long edgeCap = AbstractCableProcessor.effectiveEdgeRate(curr.getProcessor(), neighbor.getProcessor());
                long candidate = Math.min(currRate, edgeCap);
                if (candidate > best.getOrDefault(nextPos, 0L)) {
                    best.put(nextPos, candidate);
                    queue.add(neighbor);
                }
            }
        }
        return best;
    }

    private record Endpoint(EnergyCableBlockEntity node, IEnergyStorage storage, long nodeRate, boolean explicit) {}
}
