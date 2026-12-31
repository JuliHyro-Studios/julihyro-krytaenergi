# 01 — Energy & Port Architecture

**Previous:** [Documentation Index](README.md) · **Next:** [02 — Machine System](02-machine-system.md)

This page documents how Julihyro KrytaEnergi represents energy internally, converts it to player-facing display units, and routes per-face capabilities through a hierarchical parent/child port model.

## 1. Internal Energy vs. Display Units ([`JkeUnits`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/JkeUnits.java))

All energy storage, transfer rates, and recipe costs use **FE** (`long` / NeoForge `IEnergyStorage`) internally. This guarantees direct compatibility with any NeoForge energy cable, pipe, or generator.

Display formatting is decoupled through `JkeUnits.EnergyUnitDefinition`:

| Unit ID | Conversion | Notes |
| --- | --- | --- |
| `jke` | `1 JKE = 100 FE` | Default display unit |
| `fe` | `1 FE = 1 FE` | Direct 1:1 Forge Energy display |
| `rf` | `1 RF = 1 FE` | Equivalent 1:1 Redstone Flux display |

Addons can register additional energy units in [`JkeUnits`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/JkeUnits.java) without modifying JKE's screen code. Screens that attach [`EnergyUnitDecorator`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/common/src/main/java/com/julihyro/jke/common/ui/EnergyUnitDecorator.java) (such as capacitors and the Metallurgic Infuser) cycle through all registered units automatically.

## 2. Faces & Modes ([`JkeFace`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/JkeFace.java), [`PortMode`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/PortMode.java))

- [`JkeFace`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/JkeFace.java) represents world faces (`NORTH`, `SOUTH`, `EAST`, `WEST`, `UP`, `DOWN`). Use [`RelativeFace`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/RelativeFace.java) helpers when mapping block-facing directions to player-oriented Side Config tiles.
- [`PortMode`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/PortMode.java) defines the three transfer states:
  - `DISABLED` (0): No capability access on that face for that port.
  - `INPUT` (1): Allows insertion / receiving.
  - `OUTPUT` (2): Allows extraction / pushing.

## 3. Parent & Child Port Architecture ([`PortType`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/PortType.java))

Blocks often expose more than one logical item channel on the same block face. Instead of flattening every slot group into unrelated enums, [`PortType`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/PortType.java) supports hierarchical **parent → child** relationships:

```java
ENERGY("energy", "Energy", null, 0xFF38BDF8),   // Root port
ITEM("item", "Item", null, 0xFFE2E8F0),         // Root parent port
EXTRA_1("extra_1", "Extra 1", ITEM, 0xFFFACC15), // Child of ITEM (yellow)
EXTRA_2("extra_2", "Extra 2", ITEM, 0xFFEAB308); // Child of ITEM (yellow)
```

### Helper Methods on [`PortType`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/PortType.java)

| Method | Return | Description |
| --- | --- | --- |
| `getId()` | `String` | Stable identifier used for NBT/network lookup (e.g. `"extra_1"`) |
| `getDisplayName()` | `String` | Human-readable label shown in Wrench messages and UI tooltips |
| `getParent()` | [`PortType`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/PortType.java) (nullable) | Returns the parent channel (`ITEM` for `EXTRA_1`/`EXTRA_2`), or `null` for root ports |
| `isChild()` | `boolean` | `true` when `getParent() != null` |
| `getAccentColorArgb()` | `int` | ARGB accent color for Side Config badges and GUI slot borders |
| `getChildrenOf(PortType)` | `List<PortType>` | Returns all direct child sub-ports registered under the given parent |

### Why Child Sub-Ports Are Separate from `ITEM`

In the **Metallurgic Infuser**, `ITEM` controls the parallel main processing lanes (`mainInput` / `mainOutput`), while `EXTRA_1` and `EXTRA_2` independently route the two shared infusion slots beside the energy bar. Because each face stores its own [`PortMode`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/PortMode.java) per [`PortType`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/PortType.java), a player can configure a face to accept **only** `EXTRA_1`, **only** `EXTRA_2`, **both**, or **neither**, without interfering with main input/output automation.

## 4. Mode Restrictions Are Block-Defined ([`IPortConfigurable`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/IPortConfigurable.java))

Child ports are **not** restricted to `INPUT` only at the API level. An addon may give a child port any semantic role (reagent input, catalyst slot, byproduct output, bidirectional buffer, etc.).

By default, `IPortConfigurable.getAllowedPortModes(PortType)` permits all modes (`DISABLED`, `INPUT`, `OUTPUT`) for both parent and child ports:

```java
default Set<PortMode> getAllowedPortModes(PortType type) {
    return EnumSet.allOf(PortMode.class);
}
```

Override `getAllowedPortModes(PortType)` on your BlockEntity to enforce block-specific rules. For example, JKE's [`MetallurgicInfuserBlockEntity`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/block/MetallurgicInfuserBlockEntity.java) restricts `EXTRA_1` and `EXTRA_2` to input-only:

```java
private static final Set<PortMode> INPUT_ONLY = EnumSet.of(PortMode.DISABLED, PortMode.INPUT);

@Override
public Set<PortMode> getAllowedPortModes(PortType type) {
    if (type == PortType.EXTRA_1 || type == PortType.EXTRA_2) {
        return INPUT_ONLY;
    }
    return EnumSet.allOf(PortMode.class);
}
```

All default helpers on [`IPortConfigurable`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/IPortConfigurable.java) (`setAllPortModes`, `cyclePortMode`, `cyclePortModeReverse`, `isPortModeAllowed`) automatically honor `getAllowedPortModes(PortType)`.

### Implementing a Custom Capability Handler for Split Sub-Ports

When exposing NeoForge `IItemHandler` per face, compose the handler from the subset of slots enabled on that face:

1. Check `getPortMode(PortType.ITEM, face)` to expose main input/output slots.
2. Check `getPortMode(PortType.EXTRA_1, face)` to expose the `EXTRA_1` slot.
3. Check `getPortMode(PortType.EXTRA_2, face)` to expose the `EXTRA_2` slot.
4. Return `null` when no channel is enabled on that face so pipes do not connect unnecessarily.
5. In `setPortMode(...)`, always call `setChanged()`, invalidate capabilities (`level.invalidateCapabilities(worldPosition)`), notify neighbors, and sync to clients so the 4-corner port indicators and Side Config UI stay consistent.

### Auto-Eject Support

- `supportsAutoEject(PortType)` defaults to `true` only for `PortType.ITEM`.
- Override `allowsAutoEjectWithoutUpgrade()` to return `true` if your addon machine provides built-in auto-eject without requiring an `auto_eject_upgrade` card.

---

**Previous:** [Documentation Index](README.md) · **Next:** [02 — Machine System](02-machine-system.md)

## Source Files

- [`EnergyUnitDecorator.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/common/src/main/java/com/julihyro/jke/common/ui/EnergyUnitDecorator.java)
- [`IPortConfigurable.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/IPortConfigurable.java)
- [`JkeFace.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/JkeFace.java)
- [`JkeUnits.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/JkeUnits.java)
- [`PortMode.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/PortMode.java)
- [`PortType.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/PortType.java)
- [`RelativeFace.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/energy/RelativeFace.java)
- [`MetallurgicInfuserBlockEntity.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/neoforge/src/main/java/com/julihyro/jke/neoforge/block/MetallurgicInfuserBlockEntity.java)
