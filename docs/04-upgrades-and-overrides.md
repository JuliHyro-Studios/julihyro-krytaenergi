# 04 — Upgrades & Overrides

**Previous:** [03 — Recipe System](03-recipe-system.md) · **Next:** [05 — Multiblocks](05-multiblocks.md)

This page documents JKE's upgrade card registry, built-in cards, tier-based cap scaling, and how addons register custom cards or override upgrade acceptance on their own blocks.

## 1. Built-in Upgrade Cards

| Card ID | Applies To | Base Max Count | Role |
| --- | --- | --- | --- |
| `capacity_upgrade` | Capacitors | `32` | Increases stored energy capacity |
| `io_upgrade` | Capacitors | `64` | Increases max energy transfer rate per tick |
| `energy_upgrade` | Machines | `16` | Increases internal energy buffer and IO rate |
| `speed_upgrade` | Machines | `16` | Speeds up processing ticks (with higher energy draw) |
| `efficiency_upgrade` | Machines | `5` | Reduces energy cost per operation |
| `bonus_output_upgrade` | Machines | `6` | Adds chance/multiplier for extra output items |
| `auto_eject_upgrade` | Machines | `1` | Unlocks automatic output pushing on `OUTPUT` item faces |

## 2. How Tier Scaling Works

Upgrade caps scale against the host block's `maxUpgradesPerCard` relative to the baseline (`32` for capacitors / machines). Toggle cards with `baseMax == 1` (such as `auto_eject_upgrade`) always remain capped at `1` across all tiers.

Because caps are resolved dynamically from [`UpgradeRegistry`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/upgrade/UpgradeRegistry.java) / [`JkeUpgradeRegistry`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-core/src/main/java/com/julihyro/jke/core/upgrade/JkeUpgradeRegistry.java), addon cards and custom machine tiers stay consistent between server validation, GUI overlays, and JEI info entries without hardcoding numbers.

## 3. Implementing Custom Upgrade Cards ([`IUpgradeCard`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/upgrade/IUpgradeCard.java), [`UpgradeRegistry`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/upgrade/UpgradeRegistry.java))

Register new cards against [`UpgradeRegistry`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/upgrade/UpgradeRegistry.java) during mod setup:

```java
UpgradeRegistry.register(myCustomCard);
```

Your BlockEntity implements [`IUpgradeable`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/upgrade/IUpgradeable.java) to expose installed card counts, accept insertions, export cards back to player inventory, and enforce any block-specific whitelist or cap overrides.

## 4. Per-Block Overrides

- Override `getMaxUpgradeCount(String cardId)` on your [`IUpgradeable`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/upgrade/IUpgradeable.java) implementation to tighten or raise limits for a specific machine or tier.
- Override `supportsUpgrade(String cardId)` to accept only the subset of cards meaningful to your machine.
- Use `JkeNetwork.ExportUpgradePayload` (already wired into [`CapacitorMenu`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/menu/CapacitorMenu.java) and [`MetallurgicInfuserMenu`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/menu/MetallurgicInfuserMenu.java)) to safely return installed cards to the player when clicked in the Upgrade Overlay.

---

**Previous:** [03 — Recipe System](03-recipe-system.md) · **Next:** [05 — Multiblocks](05-multiblocks.md)

## Source Files

- [`IUpgradeCard.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/upgrade/IUpgradeCard.java)
- [`IUpgradeable.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/upgrade/IUpgradeable.java)
- [`UpgradeRegistry.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/upgrade/UpgradeRegistry.java)
- [`JkeUpgradeRegistry.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-core/src/main/java/com/julihyro/jke/core/upgrade/JkeUpgradeRegistry.java)
- [`CapacitorMenu.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/menu/CapacitorMenu.java)
- [`MetallurgicInfuserMenu.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/menu/MetallurgicInfuserMenu.java)
