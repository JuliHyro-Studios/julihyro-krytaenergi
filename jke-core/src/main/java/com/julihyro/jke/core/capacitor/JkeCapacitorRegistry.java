package com.julihyro.jke.core.capacitor;

import com.julihyro.jke.api.capacitor.ICapacitorTier;

import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Single centralized registry for all Capacitor tiers.
 * Adding a new tier only requires registering it here rather than scattering hardcoded logic.
 */
public final class JkeCapacitorRegistry {
    private static final JkeCapacitorRegistry INSTANCE = new JkeCapacitorRegistry();

    private final Map<String, ICapacitorTier> tiers = new LinkedHashMap<>();

    private JkeCapacitorRegistry() {
        for (CoreCapacitorTier tier : CoreCapacitorTier.values()) {
            register(tier);
        }
    }

    public static JkeCapacitorRegistry getInstance() {
        return INSTANCE;
    }

    public synchronized void register(ICapacitorTier tier) {
        if (tiers.containsKey(tier.getId())) {
            throw new IllegalArgumentException("Duplicate capacitor tier id: " + tier.getId());
        }
        tiers.put(tier.getId(), tier);
    }

    public synchronized Optional<ICapacitorTier> get(String id) {
        return Optional.ofNullable(tiers.get(id));
    }

    public synchronized Collection<ICapacitorTier> getAllSorted() {
        return Collections.unmodifiableList(
                tiers.values().stream()
                        .sorted(Comparator.comparingInt(ICapacitorTier::getOrder))
                        .toList()
        );
    }
}
