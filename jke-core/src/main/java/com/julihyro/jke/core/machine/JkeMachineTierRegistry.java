package com.julihyro.jke.core.machine;

import com.julihyro.jke.api.machine.IMachineTier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe registry for {@link IMachineTier} definitions (mirrors {@code JkeCapacitorRegistry}).
 * Addons may register new tiers or override existing ones by ID.
 */
public final class JkeMachineTierRegistry {
    private static final JkeMachineTierRegistry INSTANCE = new JkeMachineTierRegistry();
    private final Map<String, IMachineTier> tiers = new ConcurrentHashMap<>();

    private JkeMachineTierRegistry() {
        for (CoreMachineTier tier : CoreMachineTier.values()) {
            register(tier);
        }
    }

    public static JkeMachineTierRegistry getInstance() {
        return INSTANCE;
    }

    /** Registers a new machine tier or overrides an existing tier with the same {@code id}. */
    public void register(IMachineTier tier) {
        if (tier == null || tier.getId() == null || tier.getId().isBlank()) return;
        tiers.put(tier.getId().toLowerCase(), tier);
    }

    public Optional<IMachineTier> get(String id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(tiers.get(id.toLowerCase()));
    }

    public List<IMachineTier> getAllSorted() {
        List<IMachineTier> list = new ArrayList<>(tiers.values());
        list.sort(Comparator.comparingInt(IMachineTier::getOrder));
        return list;
    }
}
