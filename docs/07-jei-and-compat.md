# 07 — JEI & Mod Compatibility

**Previous:** [06 — GUI & Decorators](06-gui-and-decorators.md) · **Next:** [Documentation Index](README.md)

JEI integration in Julihyro KrytaEnergi is **optional** at runtime. The mod loads and runs normally whether JEI is installed or not.

## 1. JEI Plugin Registration (`JkeJeiPlugin`)

`JkeJeiPlugin` registers:
- **Recipe category:** `MetallurgicInfuserRecipeCategory` for recipe type `jke:metallurgic_infuser`.
- **Catalysts:** All four machine tiers (`METALLURGIC_INFUSER`, `ADVANCED_METALLURGIC_INFUSER`, `ELITE_METALLURGIC_INFUSER`, `ULTIMATE_METALLURGIC_INFUSER`).
- **Ingredient info pages:** Concise, non-hardcoded descriptions generated dynamically from live registry values (for example, resolving maximum upgrade counts directly from `JkeUpgradeRegistry` rather than static prose).

## 2. `MetallurgicInfuserRecipeCategory`

- Renders `main`, yellow `E1` (`EXTRA_1`), and yellow `E2` (`EXTRA_2`) input slots alongside the output slot, animated progress arrow, energy cost (formatted via `JkeUnits`), duration, and required `Tier` label.
- Overrides `getWidth()` and `getHeight()` directly (avoiding the deprecated JEI `getBackground()` method).

## 3. Name Coexistence with Other Tech Mods

If a pack installs both JKE and another mod defining a block with the same display name (such as Mekanism's `Metallurgic Infuser`), Minecraft and JEI distinguish them automatically by mod namespace (`jke:metallurgic_infuser` vs. `mekanism:metallurgic_infuser`) and mod tooltip. JKE uses the descriptive name that matches the machine's role.

## 4. Energy & Item Interoperability

- Energy capabilities use standard NeoForge `Capabilities.EnergyStorage.BLOCK` / `Capabilities.EnergyStorage.ITEM` (`IEnergyStorage` in FE).
- Item capabilities use standard NeoForge `Capabilities.ItemHandler.BLOCK` (`IItemHandler`), respecting each face's configured `PortMode` for `ITEM`, `EXTRA_1`, and `EXTRA_2`.

---

**Previous:** [06 — GUI & Decorators](06-gui-and-decorators.md) · **Next:** [Documentation Index](README.md)
