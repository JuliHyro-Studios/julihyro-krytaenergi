package com.julihyro.jke.api.multiblock;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Pattern rules for a multiblock type.
 * Default JKE rules: footprints 2x2, 3x3, 4x4, 4x3 (and 3x4), maxHeight = 10.
 * Addon builders may override any constraint for their own multiblocks.
 */
public final class MultiblockPatternConfig {

    @FunctionalInterface
    public interface CustomValidator {
        boolean isValid(Set<BlockCoord> members, int width, int depth, int height);
    }

    private final List<Footprint> allowedFootprints;
    private final int minHeight;
    private final int maxHeight;
    private final boolean requireSolidCuboid;
    private final CustomValidator customValidator;

    private MultiblockPatternConfig(Builder builder) {
        this.allowedFootprints = Collections.unmodifiableList(new ArrayList<>(builder.allowedFootprints));
        this.minHeight = builder.minHeight;
        this.maxHeight = builder.maxHeight;
        this.requireSolidCuboid = builder.requireSolidCuboid;
        this.customValidator = builder.customValidator;
    }

    public static MultiblockPatternConfig defaultJkeConfig() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public List<Footprint> getAllowedFootprints() {
        return allowedFootprints;
    }

    public int getMinHeight() {
        return minHeight;
    }

    public int getMaxHeight() {
        return maxHeight;
    }

    public boolean isRequireSolidCuboid() {
        return requireSolidCuboid;
    }

    public boolean matchesFootprint(int width, int depth) {
        for (Footprint fp : allowedFootprints) {
            if (fp.matches(width, depth)) {
                return true;
            }
        }
        return false;
    }

    public boolean passesCustomValidator(Set<BlockCoord> members, int width, int depth, int height) {
        return customValidator == null || customValidator.isValid(members, width, depth, height);
    }

    public static final class Builder {
        private List<Footprint> allowedFootprints = new ArrayList<>(List.of(
                new Footprint(2, 2),
                new Footprint(3, 3),
                new Footprint(4, 4),
                new Footprint(4, 3)
        ));
        private int minHeight = 1;
        private int maxHeight = 10;
        private boolean requireSolidCuboid = true;
        private CustomValidator customValidator;

        public Builder allowedFootprints(Footprint... footprints) {
            this.allowedFootprints = new ArrayList<>(List.of(footprints));
            return this;
        }

        public Builder allowedFootprints(Collection<Footprint> footprints) {
            this.allowedFootprints = new ArrayList<>(footprints);
            return this;
        }

        public Builder minHeight(int minHeight) {
            if (minHeight < 1) throw new IllegalArgumentException("minHeight must be >= 1");
            this.minHeight = minHeight;
            return this;
        }

        public Builder maxHeight(int maxHeight) {
            if (maxHeight < 1) throw new IllegalArgumentException("maxHeight must be >= 1");
            this.maxHeight = maxHeight;
            return this;
        }

        public Builder requireSolidCuboid(boolean requireSolidCuboid) {
            this.requireSolidCuboid = requireSolidCuboid;
            return this;
        }

        public Builder customValidator(CustomValidator customValidator) {
            this.customValidator = customValidator;
            return this;
        }

        public MultiblockPatternConfig build() {
            if (allowedFootprints.isEmpty()) {
                throw new IllegalStateException("At least one footprint is required");
            }
            if (minHeight > maxHeight) {
                throw new IllegalStateException("minHeight cannot exceed maxHeight");
            }
            return new MultiblockPatternConfig(this);
        }
    }
}
