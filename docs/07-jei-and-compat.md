# 07 — JEI & Mod Compatibility

**Previous:** [06 — GUI & Decorators](06-gui-and-decorators.md) · **Next:** [Documentation Index](README.md)

JEI integration in Julihyro KrytaEnergi is **optional** at runtime. The mod loads and runs normally whether JEI is installed or not.

## 1. JEI Plugin Registration ([`JkeJeiPlugin`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/compat/jei/JkeJeiPlugin.java))

[`JkeJeiPlugin`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/compat/jei/JkeJeiPlugin.java) registers:
- **Recipe category:** [`MetallurgicInfuserRecipeCategory`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/compat/jei/MetallurgicInfuserRecipeCategory.java) for recipe type `jke:metallurgic_infuser`.
- **Catalysts:** All four machine tiers (`METALLURGIC_INFUSER`, `ADVANCED_METALLURGIC_INFUSER`, `ELITE_METALLURGIC_INFUSER`, `ULTIMATE_METALLURGIC_INFUSER`).
- **Ingredient info pages:** Concise, non-hardcoded descriptions generated dynamically from live registry values (for example, resolving maximum upgrade counts directly from [`JkeUpgradeRegistry`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-core/src/main/java/com/julihyro/jke/core/upgrade/JkeUpgradeRegistry.java) rather than static prose).

## 2. [`MetallurgicInfuserRecipeCategory`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/compat/jei/MetallurgicInfuserRecipeCategory.java)

- Renders `main`, yellow `E1` (`EXTRA_1`), and yellow `E2` (`EXTRA_2`) input slots alongside the output slot, animated progress arrow, energy cost (formatted via [`JkeUnits`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/JkeUnits.java)), duration, and required `Tier` label.
- Overrides `getWidth()` and `getHeight()` directly (avoiding the deprecated JEI `getBackground()` method).

## 3. Name Coexistence with Other Tech Mods

If a pack installs both JKE and another mod defining a block with the same display name (such as Mekanism's `Metallurgic Infuser`), Minecraft and JEI distinguish them automatically by mod namespace (`jke:metallurgic_infuser` vs. `mekanism:metallurgic_infuser`) and mod tooltip. JKE uses the descriptive name that matches the machine's role.

## 4. Energy & Item Interoperability

- Energy capabilities use standard NeoForge `Capabilities.EnergyStorage.BLOCK` / `Capabilities.EnergyStorage.ITEM` (`IEnergyStorage` in FE).
- Item capabilities use standard NeoForge `Capabilities.ItemHandler.BLOCK` (`IItemHandler`), respecting each face's configured [`PortMode`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/PortMode.java) for `ITEM`, `EXTRA_1`, and `EXTRA_2`.

---

**Previous:** [06 — GUI & Decorators](06-gui-and-decorators.md) · **Next:** [Documentation Index](README.md)

## Source Files

- [`JkeUnits.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/JkeUnits.java)
- [`PortMode.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/PortMode.java)
- [`JkeUpgradeRegistry.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-core/src/main/java/com/julihyro/jke/core/upgrade/JkeUpgradeRegistry.java)
- [`JkeJeiPlugin.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/compat/jei/JkeJeiPlugin.java)
- [`MetallurgicInfuserRecipeCategory.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/compat/jei/MetallurgicInfuserRecipeCategory.java)
