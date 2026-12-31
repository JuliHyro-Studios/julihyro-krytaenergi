package com.julihyro.jke.api.generator;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registry dispatching {@code data/<namespace>/generators/*.json} payloads to the parser
 * registered for each {@code "generator"} ID.
 *
 * <p>This registry intentionally stores raw JSON strings/objects via callbacks so {@code jke-api}
 * remains completely free of Gson/NeoForge dependencies and knows nothing about concrete
 * generator data schemas.
 */
public final class GeneratorDataRegistry {
    @FunctionalInterface
    public interface RawJsonHandler {
        /**
         * Parses and merges a single JSON file targeting this generator ID.
         *
         * @param sourceId logical resource ID (e.g. {@code "jke:heat_generator"}) for logging.
         * @param rawJson full JSON content of the file.
         */
        void accept(String sourceId, String rawJson);
    }

    private static final Map<String, RawJsonHandler> PARSERS = new LinkedHashMap<>();
    private static final Map<String, Runnable> RESET_HOOKS = new LinkedHashMap<>();
    private static final Map<String, IGeneratorDisplayDescriptor> DISPLAY_DESCRIPTORS = new LinkedHashMap<>();

    private GeneratorDataRegistry() {}

    /**
     * Registers a concrete generator's schema parser, optional reload reset hook, and optional
     * generic display descriptor (for automatic JEI integration).
     */
    public static synchronized void register(
            String generatorId,
            RawJsonHandler parser,
            Runnable onReloadClear,
            IGeneratorDisplayDescriptor displayDescriptor
    ) {
        if (generatorId == null || generatorId.isBlank() || parser == null) {
            throw new IllegalArgumentException("generatorId and parser are required");
        }
        PARSERS.put(generatorId, parser);
        if (onReloadClear != null) {
            RESET_HOOKS.put(generatorId, onReloadClear);
        }
        if (displayDescriptor != null) {
            DISPLAY_DESCRIPTORS.put(generatorId, displayDescriptor);
        }
    }

    /** Clears all registered generators' runtime data before a datapack reload. */
    public static synchronized void clearAllData() {
        for (Runnable r : RESET_HOOKS.values()) {
            r.run();
        }
    }

    /** Dispatches a raw JSON payload to the parser registered for {@code generatorId}. */
    public static synchronized boolean dispatch(String generatorId, String sourceId, String rawJson) {
        RawJsonHandler handler = PARSERS.get(generatorId);
        if (handler == null) {
            return false;
        }
        handler.accept(sourceId, rawJson);
        return true;
    }

    public static synchronized Collection<IGeneratorDisplayDescriptor> getDisplayDescriptors() {
        return Collections.unmodifiableCollection(DISPLAY_DESCRIPTORS.values());
    }
}
