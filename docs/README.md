# Julihyro KrytaEnergi — Addon & Developer Documentation

This documentation covers the public API (`jke-api`), shared core logic (`jke-core` / `common`), and NeoForge integration (`neoforge`) for **Julihyro KrytaEnergi** on Minecraft `1.21.1` / NeoForge.

## Reading Order

| Page | Topic | Key Contracts |
| --- | --- | --- |
| [01 — Energy & Port Architecture](01-energy-and-ports.md) | Energy storage units, display registries, per-face IO, and **parent/child sub-ports** | `JkeUnits`, `PortType`, `PortMode`, `IPortConfigurable`, `JkeFace` |
| [02 — Machine System](02-machine-system.md) | Machine tiers, specs, parallel lanes, redstone, state toggles, and security | `IMachineTier`, `IMachineSpec`, `MachineSpecBuilder`, `AbstractMachineProcessor`, `IRedstoneControllable`, `IStateToggleable`, `ISecurable` |
| [03 — Recipe System](03-recipe-system.md) | `jke:metallurgic_infuser` JSON format, slot-pinned matching, `min_tier`, and custom serializers | `IMachineRecipe`, `RecipeIngredient`, `MachineRecipeMatcher`, `MetallurgicInfuserRecipe` |
| [04 — Upgrades & Overrides](04-upgrades-and-overrides.md) | Registering upgrade cards, tier scaling caps, and per-machine overrides | `IUpgradeCard`, `IUpgradeable`, `UpgradeRegistry`, `JkeUpgradeRegistry` |
| [05 — Multiblocks](05-multiblocks.md) | Declarative multiblock patterns, footprints, and validation builders | `AbstractMultiblockBuilder`, `MultiblockPatternConfig`, `Footprint`, `BlockCoord`, `MultiblockBounds` |
| [06 — GUI & Decorators](06-gui-and-decorators.md) | Shared layout controllers, semantic slot roles, widgets, and screen decorators | `SlotRole`, `JkeWidget`, `JkeWidgetBuilder`, `JkeScreenDecorators`, `OverlayDecorator`, `JkeTheme` |
| [07 — JEI & Mod Compatibility](07-jei-and-compat.md) | Optional JEI recipe categories, dynamic catalyst/info registration, and FE compatibility | `JkeJeiPlugin`, `MetallurgicInfuserRecipeCategory` |
| [08 — Generator System](08-generator-system.md) | Pure generator abstraction, JSON schema dispatch, Heat Generator 4 tiers, `tank_upgrade`, and auto JEI | `IGeneratorSpec`, `AbstractGeneratorProcessor`, `IGeneratorDisplayDescriptor`, `GeneratorDataRegistry` |

## Module Layout

| Module | Responsibility | Loader Dependency |
| --- | --- | --- |
| `jke-api` | Public interfaces, enums, builders, registries, and contracts for addons | None (pure Java) |
| `jke-core` | Built-in tiers, upgrade cards, unit definitions, and unit tests | `jke-api` only |
| `common` | Shared GUI controllers, side-config logic, overlay decorators | `jke-api`, `jke-core` |
| `neoforge` | Blocks, BlockEntities, Menus, Screens, Recipes, Capabilities, Networking, JEI plugin | NeoForge `21.1.x` |

Addons should depend primarily on `jke-api` (and optionally `neoforge` classes if interacting directly with JKE's NeoForge registries or recipe types).

---

**Next:** [01 — Energy & Port Architecture](01-energy-and-ports.md)
