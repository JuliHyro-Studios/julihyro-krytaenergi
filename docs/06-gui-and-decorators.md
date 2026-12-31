# 06 — GUI & Decorators

**Previous:** [05 — Multiblocks](05-multiblocks.md) · **Next:** [07 — JEI & Mod Compatibility](07-jei-and-compat.md)

JKE separates layout logic (`common` + `jke-api`) from Minecraft rendering (`neoforge`) so addon screens and decorators can reuse existing bars, side-config overlays, slot tints, and upgrade drawers without copying screen boilerplate.

## 1. Semantic Slot Roles ([`SlotRole`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/SlotRole.java))

Every slot uses the shared base texture (`jke:textures/gui/slot_base.png`) tinted with a crisp border color defined in [`SlotRole`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/SlotRole.java):

| [`SlotRole`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/SlotRole.java) | Border Color (ARGB) | Purpose |
| --- | --- | --- |
| `NORMAL` | Transparent | Standard inventory slots |
| `INPUT` | `0xFFDC2626` (red) | Primary input slot |
| `OUTPUT` | `0xFF2563EB` (blue) | Primary output slot |
| `ENERGY_DISCHARGE` | `0xFF16A34A` (green) | Energy discharge slot |
| `ENERGY_CHARGE` | `0xFF0891B2` (cyan) | Energy charge slot |
| `EXTRA_1` | `0xFFFACC15` (yellow) | Shared `EXTRA 1` infusion slot |
| `EXTRA_2` | `0xFFEAB308` (yellow) | Shared `EXTRA 2` infusion slot |
| `UPGRADE_INSERT` / `UPGRADE_EXPORT` | Amber | Upgrade drawer insert/export slots |

## 2. Dynamic Screen Layout ([`MetallurgicInfuserScreenController`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/common/src/main/java/com/julihyro/jke/common/ui/MetallurgicInfuserScreenController.java))

[`MetallurgicInfuserScreenController`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/common/src/main/java/com/julihyro/jke/common/ui/MetallurgicInfuserScreenController.java) computes coordinates dynamically from the active tier's lane count:

- Panel width scales via `panelWidthForLanes(lanes)` (`1..4` lanes).
- Player inventory centers horizontally via `invXForPanelWidth(panelW)`.
- `EXTRA 1` (`E1`) and `EXTRA 2` (`E2`) sit directly beside the vertical energy bar with yellow [`SlotRole`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/SlotRole.java) borders.
- Each parallel lane renders its own `Input → Arrow → Output` row.
- `getJeiExtraAreas()` reports the active overlay bounds so JEI panels do not overlap open drawers.

## 3. Widgets & Canvas ([`JkeWidget`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/JkeWidget.java), [`JkeWidgetBuilder`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/JkeWidgetBuilder.java), [`JkeCanvas`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/JkeCanvas.java), [`JkeTheme`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/JkeTheme.java))

Build reusable controls through [`JkeWidgetBuilder`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/JkeWidgetBuilder.java) and render them against [`JkeCanvas`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/JkeCanvas.java) so logic remains loader-agnostic and testable. [`GuiRect`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/GuiRect.java) encapsulates hitboxes and bounds consistently between layout calculation and mouse event handling.

## 4. Screen Decorators ([`JkeScreenDecorators`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/JkeScreenDecorators.java), [`OverlayDecorator`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/OverlayDecorator.java))

Addons can attach custom header badges, cycle buttons, or info widgets to existing JKE screens without replacing the screen class. Register a decorator under the target screen ID (such as `"metallurgic_infuser"` or `"capacitor"`):

```java
JkeScreenDecorators.register("metallurgic_infuser", myDecorator);
```

For example, [`EnergyUnitDecorator`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/common/src/main/java/com/julihyro/jke/common/ui/EnergyUnitDecorator.java) attaches to `"metallurgic_infuser"` using this exact hook so players can click to switch between all registered `JkeUnits.EnergyUnitDefinition` display units.

## 5. Side Config Overlay ([`SideConfigOverlayController`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/common/src/main/java/com/julihyro/jke/common/ui/SideConfigOverlayController.java))

The shared Side Config overlay renders interactive face tiles for every [`PortType`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/PortType.java) where `supportsPortType(type)` returns `true`. Child ports such as `EXTRA_1` and `EXTRA_2` automatically pick up their accent color via `PortType.getAccentColorArgb()` (yellow for `EXTRA_1`/`EXTRA_2`) and only cycle through modes allowed by `IPortConfigurable.getAllowedPortModes(type)`.

---

**Previous:** [05 — Multiblocks](05-multiblocks.md) · **Next:** [07 — JEI & Mod Compatibility](07-jei-and-compat.md)

## Source Files

- [`EnergyUnitDecorator.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/common/src/main/java/com/julihyro/jke/common/ui/EnergyUnitDecorator.java)
- [`MetallurgicInfuserScreenController.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/common/src/main/java/com/julihyro/jke/common/ui/MetallurgicInfuserScreenController.java)
- [`SideConfigOverlayController.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/common/src/main/java/com/julihyro/jke/common/ui/SideConfigOverlayController.java)
- [`PortType.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/PortType.java)
- [`GuiRect.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/GuiRect.java)
- [`JkeCanvas.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/JkeCanvas.java)
- [`JkeScreenDecorators.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/JkeScreenDecorators.java)
- [`JkeTheme.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/JkeTheme.java)
- [`JkeWidget.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/JkeWidget.java)
- [`JkeWidgetBuilder.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/JkeWidgetBuilder.java)
- [`OverlayDecorator.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/OverlayDecorator.java)
- [`SlotRole.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/ui/SlotRole.java)
