# 08 — Generator System

Julihyro KrytaEnergi provides a pure, generator-agnostic abstraction layer in `jke-api` so concrete generators (including addons) declare their own specs, JSON data schemas, and JEI display descriptors without leaking concrete mechanics into the API.

## Core Principle

`jke-api` (`com.julihyro.jke.api.generator.*`) has **zero knowledge** of any specific generator mechanic (such as lava, mB tanks, fuel lists, buckets, solar light, or wind height).

| Class | Module | Responsibility |
| --- | --- | --- |
| `IGeneratorSpec` | `jke-api` | Immutable spec contract (id, display name, base buffer, base output rate, supported upgrades, per-card max counts) |
| `GeneratorSpecBuilder` | `jke-api` | Fluent builder for `IGeneratorSpec` |
| `AbstractGeneratorProcessor` | `jke-api` | Shared runtime state: energy buffer, output budget, upgrade multipliers (`energy`, `io`, `speed`, `efficiency`, `tank`), ON/OFF toggle, status code |
| `IGeneratorDisplayDescriptor` | `jke-api` | Loader-agnostic recipe/fuel display contract consumed automatically by JEI |
| `GeneratorDataRegistry` | `jke-api` | Dispatches `data/<ns>/generators/*.json` by `"generator"` ID and exposes registered display descriptors |

## Data-Driven JSON Schema

All generator data files live under:

```text
data/<namespace>/generators/<name>.json
```

The only field parsed by the abstraction loader (`GeneratorDataReloadListener`) is `"generator"`:

```json
{
  "generator": "jke:heat_generator",
  "fuels": [
    { "item": "minecraft:coal", "fluid_mb": 250 },
    { "item": "minecraft:lava_bucket", "fluid_mb": 1000, "remainder": "minecraft:bucket" }
  ]
}
```

Each concrete generator registers a parser handler in `GeneratorDataRegistry` and overrides/extends its own payload schema (for example, `HeatGeneratorFuelRegistry` parses a merged `"fuels": [...]` array of item/tag entries with `fluid_mb` and optional `remainder`).

## Built-in Heat Generator Tiers

Heat Generators reuse JKE's 4 machine chip tiers (`basic_machine_chip` → `ultimate_machine_chip`):

| Tier | Block ID | Tank (mB) | Output (FE/t) | JKE/t | Drain (mB/t) | Efficiency (FE/mB) | Buffer (FE) | Max Out | Max Upgrades/Card |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Basic | `jke:heat_generator` | 4,000 | 100 | 1 | 1 | 100 | 100,000 | 50 JKE/t | 16 |
| Advanced | `jke:advanced_heat_generator` | 12,000 | 400 | 4 | 3 | ~133 | 500,000 | 250 JKE/t | 24 |
| Elite | `jke:elite_heat_generator` | 36,000 | 1,600 | 16 | 10 | 160 | 2,500,000 | 1,250 JKE/t | 32 |
| Ultimate | `jke:ultimate_heat_generator` | 100,000 | 6,400 | 64 | 32 | 200 | 10,000,000 | 5,000 JKE/t | 48 |

### Port Restrictions
- `ENERGY`: `{DISABLED, OUTPUT}` only (auto-pushes FE to adjacent receivers).
- `ITEM`: `{DISABLED, INPUT}` only (accepts registered fuels; output is disallowed).

## Shared Tank Upgrade Card

`jke:tank_upgrade` (`CoreUpgradeCards.TANK_ID = "tank_upgrade"`, default max `16`) increases any generator's internal tank capacity by **+50% per card**.

## Automatic JEI Integration

`JkeJeiPlugin` iterates over `GeneratorDataRegistry.getInstance().getDisplayDescriptors()` and creates a `GenericGeneratorRecipeCategory` for each descriptor automatically, registering its catalysts and entries with zero hardcoded generator logic.

---

**Back to:** [Documentation Index](README.md)
