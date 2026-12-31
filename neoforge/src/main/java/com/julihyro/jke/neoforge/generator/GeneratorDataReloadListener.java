package com.julihyro.jke.neoforge.generator;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.julihyro.jke.api.generator.GeneratorDataRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Datapack reload listener scanning {@code data/<namespace>/generators/*.json} and
 * dispatching each file to the parser registered for its {@code "generator"} ID.
 *
 * <p>Deliberately knows nothing about concrete generator types or their fuel/schema fields.
 */
public final class GeneratorDataReloadListener extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(GeneratorDataReloadListener.class);
    private static final Gson GSON = new Gson();

    public GeneratorDataReloadListener() {
        super(GSON, "generators");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager resourceManager, ProfilerFiller profiler) {
        GeneratorDataRegistry.clearAllData();
        int loaded = 0;
        for (Map.Entry<ResourceLocation, JsonElement> entry : objects.entrySet()) {
            ResourceLocation id = entry.getKey();
            JsonElement element = entry.getValue();
            if (!element.isJsonObject()) {
                LOGGER.warn("Ignoring non-object generator data file: {}", id);
                continue;
            }
            JsonObject obj = element.getAsJsonObject();
            if (!obj.has("generator") || !obj.get("generator").isJsonPrimitive()) {
                LOGGER.warn("Generator data file {} is missing required \"generator\" string field", id);
                continue;
            }
            String generatorId = obj.get("generator").getAsString();
            boolean handled = GeneratorDataRegistry.dispatch(generatorId, id.toString(), obj.toString());
            if (handled) {
                loaded++;
            } else {
                LOGGER.warn("No generator parser registered for \"{}\" (from {})", generatorId, id);
            }
        }
        LOGGER.info("Loaded {} generator data file(s).", loaded);
    }
}
