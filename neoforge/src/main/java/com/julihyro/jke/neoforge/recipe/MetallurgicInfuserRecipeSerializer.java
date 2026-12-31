package com.julihyro.jke.neoforge.recipe;

import com.julihyro.jke.api.machine.RecipeIngredient;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JSON &amp; network serializer for {@code jke:metallurgic_infuser} recipes.
 * Supports optional {@code slot} pinning ({@code "main"}, {@code "extra_1"}, {@code "extra_2"})
 * and optional {@code min_tier} gating (defaults to {@code 1}).
 */
public final class MetallurgicInfuserRecipeSerializer implements RecipeSerializer<MetallurgicInfuserRecipe> {
    private static final Codec<RecipeIngredient> INGREDIENT_CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("item").forGetter(RecipeIngredient::itemId),
            Codec.INT.optionalFieldOf("count", 1).forGetter(RecipeIngredient::count),
            Codec.STRING.optionalFieldOf("slot").forGetter(ing -> Optional.ofNullable(ing.slot()))
    ).apply(inst, (item, count, slot) -> new RecipeIngredient(item, count, slot.orElse(null))));

    private record ResultSpec(String id, int count) {}

    private static final Codec<ResultSpec> RESULT_CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("id").forGetter(ResultSpec::id),
            Codec.INT.optionalFieldOf("count", 1).forGetter(ResultSpec::count)
    ).apply(inst, ResultSpec::new));

    public static final MapCodec<MetallurgicInfuserRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            INGREDIENT_CODEC.listOf().fieldOf("ingredients").forGetter(MetallurgicInfuserRecipe::getRecipeIngredients),
            RESULT_CODEC.fieldOf("result").forGetter(r -> new ResultSpec(r.getResultItemId(), r.getResultCount())),
            Codec.LONG.optionalFieldOf("energy_fe", 4000L).forGetter(MetallurgicInfuserRecipe::getEnergyFe),
            Codec.INT.optionalFieldOf("process_ticks", 80).forGetter(MetallurgicInfuserRecipe::getProcessTicks),
            Codec.INT.optionalFieldOf("min_tier", 1).forGetter(MetallurgicInfuserRecipe::getMinTier)
    ).apply(inst, (ingredients, result, energyFe, ticks, minTier) ->
            new MetallurgicInfuserRecipe(ingredients, result.id(), result.count(), energyFe, ticks, minTier)));

    public static final StreamCodec<RegistryFriendlyByteBuf, MetallurgicInfuserRecipe> STREAM_CODEC = StreamCodec.of(
            (buf, recipe) -> {
                buf.writeVarInt(recipe.getRecipeIngredients().size());
                for (RecipeIngredient ing : recipe.getRecipeIngredients()) {
                    buf.writeUtf(ing.itemId(), 256);
                    buf.writeVarInt(ing.count());
                    buf.writeBoolean(ing.slot() != null && !ing.slot().isBlank());
                    if (ing.slot() != null && !ing.slot().isBlank()) {
                        buf.writeUtf(ing.slot(), 32);
                    }
                }
                buf.writeUtf(recipe.getResultItemId(), 256);
                buf.writeVarInt(recipe.getResultCount());
                buf.writeVarLong(recipe.getEnergyFe());
                buf.writeVarInt(recipe.getProcessTicks());
                buf.writeVarInt(recipe.getMinTier());
            },
            buf -> {
                int size = buf.readVarInt();
                List<RecipeIngredient> ings = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    String id = buf.readUtf(256);
                    int count = buf.readVarInt();
                    String slot = buf.readBoolean() ? buf.readUtf(32) : null;
                    ings.add(new RecipeIngredient(id, count, slot));
                }
                String resId = buf.readUtf(256);
                int resCount = buf.readVarInt();
                long energy = buf.readVarLong();
                int ticks = buf.readVarInt();
                int minTier = buf.readVarInt();
                return new MetallurgicInfuserRecipe(ings, resId, resCount, energy, ticks, minTier);
            }
    );

    @Override
    public MapCodec<MetallurgicInfuserRecipe> codec() {
        return CODEC;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, MetallurgicInfuserRecipe> streamCodec() {
        return STREAM_CODEC;
    }
}
