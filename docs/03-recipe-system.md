# 03 — Recipe System

**Previous:** [02 — Machine System](02-machine-system.md) · **Next:** [04 — Upgrades & Overrides](04-upgrades-and-overrides.md)

This page documents the `jke:metallurgic_infuser` recipe format, slot-pinned matching via [`MachineRecipeMatcher`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/machine/MachineRecipeMatcher.java), tier gating (`min_tier`), and how addons can reuse the matching engine for custom machines.

## 1. Recipe Type & Slot Names

- **Recipe type ID:** `jke:metallurgic_infuser`
- **Serializer class:** [`MetallurgicInfuserRecipeSerializer`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/recipe/MetallurgicInfuserRecipeSerializer.java)
- **Runtime class:** [`MetallurgicInfuserRecipe`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/recipe/MetallurgicInfuserRecipe.java) (implements [`IMachineRecipe`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/machine/IMachineRecipe.java) and NeoForge `Recipe<RecipeInput>`)

Every ingredient can optionally specify a `"slot"` pin matching one of the three named slots:

| Slot Name | Meaning |
| --- | --- |
| `"main"` | Per-lane primary input slot (`2 + lane * 2`) |
| `"extra_1"` | Shared yellow `EXTRA 1` slot (`0`) |
| `"extra_2"` | Shared yellow `EXTRA 2` slot (`1`) |

If `"slot"` is omitted, [`MachineRecipeMatcher`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/machine/MachineRecipeMatcher.java) treats that ingredient as shapeless and matches it against any remaining unpinned slot.

## 2. Example Recipe JSON

Place datapack recipes under `data/<namespace>/recipe/<name>.json`:

```json
{
  "type": "jke:metallurgic_infuser",
  "ingredients": [
    { "item": "minecraft:iron_ingot", "count": 1, "slot": "main" },
    { "item": "minecraft:redstone", "count": 2, "slot": "extra_1" },
    { "tag": "c:silicon", "count": 1, "slot": "extra_2" }
  ],
  "result": {
    "id": "jke:iron_chip",
    "count": 1
  },
  "energy_fe": 4000,
  "process_ticks": 80,
  "min_tier": 1
}
```

### Fields

| Field | Type | Default | Description |
| --- | --- | --- | --- |
| `type` | `string` | required | Must be `"jke:metallurgic_infuser"` |
| `ingredients` | `array` | required | List of `{ item \| tag, count?, slot? }` entries |
| `result.id` | `string` | required | Output item registry ID |
| `result.count` | `int` | `1` | Base output count before Bonus Output upgrades |
| `energy_fe` | `long` | `4000` | Total energy cost in **FE** (`100 FE = 1 JKE`) |
| `process_ticks` | `int` | `80` | Base duration in ticks at `1.0×` speed |
| `min_tier` | `int` | `1` | Minimum `IMachineTier.getTierLevel()` required to run this recipe |

## 3. Built-in Progression Ingredients

- `jke:silicon` (tagged `#c:silicon`) can be smelted or blasted from quartz (`2×`) or sand (`1×`).
- Capacitor chips (`iron_chip`, `gold_chip`, `diamond_chip`, `emerald_chip`, `netherite_chip`, `nether_star_chip`) use metal/gem in `"main"`, `minecraft:redstone` in `"extra_1"`, and `#c:silicon` in `"extra_2"`.
- Machine chips (`basic_machine_chip`, `advanced_machine_chip`, `elite_machine_chip`, `ultimate_machine_chip`) use metal/gem in `"main"`, `minecraft:lapis_lazuli` in `"extra_1"`, and `#c:silicon` in `"extra_2"`.

## 4. Reusing [`MachineRecipeMatcher`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/machine/MachineRecipeMatcher.java) in Addons

[`MachineRecipeMatcher`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/machine/MachineRecipeMatcher.java) lives in `jke-api` and has zero NeoForge dependency. Custom machines can implement [`IMachineRecipe`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/machine/IMachineRecipe.java) with their own slot name list (for example `List.of("main", "extra_1", "extra_2")` or `List.of("catalyst", "input_a", "input_b")`) and call `MachineRecipeMatcher.computeConsumption(...)` to validate both slot pins and counts atomically before starting or completing a craft.

---

**Previous:** [02 — Machine System](02-machine-system.md) · **Next:** [04 — Upgrades & Overrides](04-upgrades-and-overrides.md)

## Source Files

- [`IMachineRecipe.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/machine/IMachineRecipe.java)
- [`MachineRecipeMatcher.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/machine/MachineRecipeMatcher.java)
- [`MetallurgicInfuserRecipe.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/recipe/MetallurgicInfuserRecipe.java)
- [`MetallurgicInfuserRecipeSerializer.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/recipe/MetallurgicInfuserRecipeSerializer.java)
