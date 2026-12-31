# 06 — GUI & Decorators

**Previous:** [05 — Multiblocks](05-multiblocks.md) · **Next:** [07 — JEI & Mod Compatibility](07-jei-and-compat.md)

JKE separates layout logic (`common` + `jke-api`) from Minecraft rendering (`neoforge`) so addon screens and decorators can reuse existing bars, side-config overlays, slot tints, and upgrade drawers without copying screen boilerplate.

## 1. Semantic Slot Roles (`SlotRole`)

Every slot uses the shared base texture (`jke:textures/gui/slot_base.png`) tinted with a crisp border color defined in `SlotRole`:

| `SlotRole` | Border Color (ARGB) | Purpose |
| --- | --- | --- |
| `NORMAL` | Transparent | Standard inventory slots |
| `INPUT` | `0xFFDC2626` (red) | Primary input slot |
| `OUTPUT` | `0xFF2563EB` (blue) | Primary output slot |
| `ENERGY_DISCHARGE` | `0xFF16A34A` (green) | Energy discharge slot |
| `ENERGY_CHARGE` | `0xFF0891B2` (cyan) | Energy charge slot |
| `EXTRA_1` | `0xFFFACC15` (yellow) | Shared `EXTRA 1` infusion slot |
| `EXTRA_2` | `0xFFEAB308` (yellow) | Shared `EXTRA 2` infusion slot |
| `UPGRADE_INSERT` / `UPGRADE_EXPORT` | Amber | Upgrade drawer insert/export slots |

## 2. Dynamic Screen Layout (`MetallurgicInfuserScreenController`)

`MetallurgicInfuserScreenController` computes coordinates dynamically from the active tier's lane count:

- Panel width scales via `panelWidthForLanes(lanes)` (`1..4` lanes).
- Player inventory centers horizontally via `invXForPanelWidth(panelW)`.
- `EXTRA 1` (`E1`) and `EXTRA 2` (`E2`) sit directly beside the vertical energy bar with yellow `SlotRole` borders.
- Each parallel lane renders its own `Input → Arrow → Output` row.
- `getJeiExtraAreas()` reports the active overlay bounds so JEI panels do not overlap open drawers.

## 3. Widgets & Canvas (`JkeWidget`, `JkeWidgetBuilder`, `JkeCanvas`, `JkeTheme`)

Build reusable controls through `JkeWidgetBuilder` and render them against `JkeCanvas` so logic remains loader-agnostic and testable. `GuiRect` encapsulates hitboxes and bounds consistently between layout calculation and mouse event handling.

## 4. Screen Decorators (`JkeScreenDecorators`, `OverlayDecorator`)

Addons can attach custom header badges, cycle buttons, or info widgets to existing JKE screens without replacing the screen class. Register a decorator under the target screen ID (such as `"metallurgic_infuser"` or `"capacitor"`):

```java
JkeScreenDecorators.register("metallurgic_infuser", myDecorator);
```

For example, `EnergyUnitDecorator` attaches to `"metallurgic_infuser"` using this exact hook so players can click to switch between all registered `JkeUnits.EnergyUnitDefinition` display units.

## 5. Side Config Overlay (`SideConfigOverlayController`)

The shared Side Config overlay renders interactive face tiles for every `PortType` where `supportsPortType(type)` returns `true`. Child ports such as `EXTRA_1` and `EXTRA_2` automatically pick up their accent color via `PortType.getAccentColorArgb()` (yellow for `EXTRA_1`/`EXTRA_2`) and only cycle through modes allowed by `IPortConfigurable.getAllowedPortModes(type)`.

---

**Previous:** [05 — Multiblocks](05-multiblocks.md) · **Next:** [07 — JEI & Mod Compatibility](07-jei-and-compat.md)
