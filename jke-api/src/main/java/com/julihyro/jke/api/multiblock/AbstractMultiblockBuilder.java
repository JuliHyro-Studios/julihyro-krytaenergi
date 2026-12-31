package com.julihyro.jke.api.multiblock;

import com.julihyro.jke.api.energy.JkeFace;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * Reusable Multiblock Builder Engine exposed to addon developers.
 * Subclasses may override {@link MultiblockPatternConfig} limits or add custom domain validation.
 */
public abstract class AbstractMultiblockBuilder {
    private final MultiblockPatternConfig patternConfig;

    protected AbstractMultiblockBuilder(MultiblockPatternConfig patternConfig) {
        this.patternConfig = patternConfig;
    }

    protected AbstractMultiblockBuilder() {
        this(MultiblockPatternConfig.defaultJkeConfig());
    }

    public MultiblockPatternConfig getPatternConfig() {
        return patternConfig;
    }

    /**
     * Flood-fills adjacent candidate blocks starting from {@code start} and validates the cluster
     * against this builder's {@link MultiblockPatternConfig}.
     */
    public Optional<FormedCandidate> tryForm(BlockCoord start, Predicate<BlockCoord> isValidMember) {
        if (!isValidMember.test(start)) {
            return Optional.empty();
        }

        int maxAllowedVolume = computeMaxAllowedVolume();
        Set<BlockCoord> members = new TreeSet<>();
        Deque<BlockCoord> queue = new ArrayDeque<>();
        members.add(start);
        queue.add(start);

        while (!queue.isEmpty()) {
            BlockCoord current = queue.poll();
            for (JkeFace face : JkeFace.values()) {
                BlockCoord next = current.offset(face);
                if (!members.contains(next) && isValidMember.test(next)) {
                    members.add(next);
                    if (members.size() > maxAllowedVolume) {
                        return Optional.empty();
                    }
                    queue.add(next);
                }
            }
        }

        return validateCluster(members);
    }

    public Optional<FormedCandidate> validateCluster(Set<BlockCoord> members) {
        if (members.isEmpty()) {
            return Optional.empty();
        }

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

        for (BlockCoord c : members) {
            if (c.x() < minX) minX = c.x();
            if (c.y() < minY) minY = c.y();
            if (c.z() < minZ) minZ = c.z();
            if (c.x() > maxX) maxX = c.x();
            if (c.y() > maxY) maxY = c.y();
            if (c.z() > maxZ) maxZ = c.z();
        }

        MultiblockBounds bounds = new MultiblockBounds(minX, minY, minZ, maxX, maxY, maxZ);
        int w = bounds.width();
        int h = bounds.height();
        int d = bounds.depth();

        if (h < patternConfig.getMinHeight() || h > patternConfig.getMaxHeight()) {
            return Optional.empty();
        }
        if (!patternConfig.matchesFootprint(w, d)) {
            return Optional.empty();
        }
        if (patternConfig.isRequireSolidCuboid() && members.size() != bounds.volume()) {
            return Optional.empty();
        }
        if (!patternConfig.passesCustomValidator(members, w, d, h)) {
            return Optional.empty();
        }
        if (!onValidateDomain(members, bounds)) {
            return Optional.empty();
        }

        return Optional.of(new FormedCandidate(bounds, Set.copyOf(members)));
    }

    /**
     * Hook for addon developers to enforce additional domain checks (e.g., matching tiers, casings).
     */
    protected boolean onValidateDomain(Set<BlockCoord> members, MultiblockBounds bounds) {
        return true;
    }

    private int computeMaxAllowedVolume() {
        int maxArea = 1;
        for (Footprint fp : patternConfig.getAllowedFootprints()) {
            maxArea = Math.max(maxArea, fp.width() * fp.depth());
        }
        return maxArea * patternConfig.getMaxHeight();
    }

    public record FormedCandidate(MultiblockBounds bounds, Set<BlockCoord> members) {
        public BlockCoord controller() {
            return bounds.origin();
        }
    }
}
