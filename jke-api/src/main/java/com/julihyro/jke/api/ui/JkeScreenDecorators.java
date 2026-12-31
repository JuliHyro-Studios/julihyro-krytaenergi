package com.julihyro.jke.api.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Global registry where addon mods can register {@link OverlayDecorator} instances
 * to extend built-in JKE screens (e.g., {@code "capacitor"}, {@code "metallurgic_infuser"},
 * {@code "side_config"}, {@code "upgrade_overlay"}) without modifying JKE source code.
 */
public final class JkeScreenDecorators {
    private static final Map<String, List<OverlayDecorator>> REGISTRY = new ConcurrentHashMap<>();

    private JkeScreenDecorators() {}

    /**
     * Registers a decorator for the given screen ID (e.g., {@code "capacitor"}, {@code "metallurgic_infuser"}).
     */
    public static void register(String screenId, OverlayDecorator decorator) {
        if (screenId == null || decorator == null) return;
        REGISTRY.computeIfAbsent(screenId, k -> Collections.synchronizedList(new ArrayList<>())).add(decorator);
    }

    /**
     * Returns all decorators registered for {@code screenId}.
     */
    public static List<OverlayDecorator> get(String screenId) {
        List<OverlayDecorator> list = REGISTRY.get(screenId);
        if (list == null || list.isEmpty()) return List.of();
        return List.copyOf(list);
    }
}
