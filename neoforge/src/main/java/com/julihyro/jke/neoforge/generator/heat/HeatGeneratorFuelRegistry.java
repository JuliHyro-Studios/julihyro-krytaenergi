package com.julihyro.jke.neoforge.generator.heat;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.julihyro.jke.api.generator.GeneratorDataRegistry;
import com.julihyro.jke.api.generator.IGeneratorDisplayDescriptor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Concrete schema parser &amp; runtime lookup for {@code jke:heat_generator}.
 * Reads the {@code "fuels"} array from any {@code data/<ns>/generators/*.json} targeting
 * {@code "generator": "jke:heat_generator"} and merges entries across datapacks.
 */
public final class HeatGeneratorFuelRegistry {
    public static final String GENERATOR_ID = "jke:heat_generator";

    private static final Logger LOGGER = LoggerFactory.getLogger(HeatGeneratorFuelRegistry.class);
    private static final Gson GSON = new Gson();
    private static final AtomicBoolean REGISTERED = new AtomicBoolean(false);
    private static final List<HeatFuelEntry> ENTRIES = new ArrayList<>();

    private static final IGeneratorDisplayDescriptor DISPLAY_DESCRIPTOR = new IGeneratorDisplayDescriptor() {
        @Override public String getGeneratorId() { return GENERATOR_ID; }
        @Override public String getDisplayName() { return "Heat Generator"; }

        @Override
        public List<String> getCatalystItemIds() {
            return List.of(
                    "jke:heat_generator",
                    "jke:advanced_heat_generator",
                    "jke:elite_heat_generator",
                    "jke:ultimate_heat_generator"
            );
        }

        @Override
        public List<DisplayEntry> getEntries() {
            synchronized (ENTRIES) {
                List<DisplayEntry> out = new ArrayList<>(ENTRIES.size());
                for (HeatFuelEntry e : ENTRIES) {
                    out.add(new DisplayEntry(
                            e.inputId(),
                            e.isTag(),
                            e.remainderItemId(),
                            "+" + e.fluidMb() + " mB",
                            e.remainderItemId() != null ? "Returns container" : "Hot fluid fuel"
                    ));
                }
                return out;
            }
        }
    };

    private HeatGeneratorFuelRegistry() {}

    /** Registers this parser and its generic display descriptor into {@link GeneratorDataRegistry}. */
    public static void bootstrap() {
        if (REGISTERED.compareAndSet(false, true)) {
            GeneratorDataRegistry.register(
                    GENERATOR_ID,
                    HeatGeneratorFuelRegistry::parseAndMerge,
                    HeatGeneratorFuelRegistry::clear,
                    DISPLAY_DESCRIPTOR
            );
        }
    }

    private static void clear() {
        synchronized (ENTRIES) {
            ENTRIES.clear();
        }
    }

    private static void parseAndMerge(String sourceId, String rawJson) {
        JsonObject root = GSON.fromJson(rawJson, JsonObject.class);
        if (root == null || !root.has("fuels") || !root.get("fuels").isJsonArray()) {
            LOGGER.warn("Heat generator file {} missing \"fuels\" array", sourceId);
            return;
        }
        JsonArray arr = root.getAsJsonArray("fuels");
        synchronized (ENTRIES) {
            for (JsonElement el : arr) {
                if (!el.isJsonObject()) continue;
                JsonObject obj = el.getAsJsonObject();
                boolean isTag = obj.has("tag") && obj.get("tag").isJsonPrimitive();
                String inputId = isTag
                        ? obj.get("tag").getAsString()
                        : (obj.has("item") ? obj.get("item").getAsString() : "");
                if (inputId.isBlank()) continue;
                int fluidMb = obj.has("fluid_mb") ? Math.max(1, obj.get("fluid_mb").getAsInt()) : 0;
                if (fluidMb <= 0) continue;
                String remainder = (obj.has("remainder") && obj.get("remainder").isJsonPrimitive())
                        ? obj.get("remainder").getAsString()
                        : null;
                ENTRIES.add(new HeatFuelEntry(inputId, isTag, fluidMb, remainder));
            }
        }
    }

    public static List<HeatFuelEntry> getAllEntries() {
        synchronized (ENTRIES) {
            return Collections.unmodifiableList(new ArrayList<>(ENTRIES));
        }
    }

    @Nullable
    public static HeatFuelEntry findMatch(ItemStack stack) {
        if (stack.isEmpty()) return null;
        ResourceLocation itemKey = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String keyStr = itemKey.toString();
        synchronized (ENTRIES) {
            for (HeatFuelEntry e : ENTRIES) {
                if (!e.isTag()) {
                    if (e.inputId().equals(keyStr)) return e;
                } else {
                    ResourceLocation tagLoc = ResourceLocation.tryParse(e.inputId());
                    if (tagLoc != null) {
                        TagKey<Item> tagKey = TagKey.create(Registries.ITEM, tagLoc);
                        if (stack.is(tagKey)) return e;
                    }
                }
            }
        }
        return null;
    }

    public static ItemStack createRemainderStack(@Nullable HeatFuelEntry entry) {
        if (entry == null || entry.remainderItemId() == null || entry.remainderItemId().isBlank()) {
            return ItemStack.EMPTY;
        }
        ResourceLocation rl = ResourceLocation.tryParse(entry.remainderItemId());
        if (rl == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.get(rl);
        return new ItemStack(item);
    }
}
