# 02 — Machine System

**Previous:** [01 — Energy & Port Architecture](01-energy-and-ports.md) · **Next:** [03 — Recipe System](03-recipe-system.md)

This page covers machine tiers, declarative machine specifications, parallel processing lanes, redstone modes, on/off toggles, and player security controls.

## 1. Machine Tiers (`IMachineTier` & `CoreMachineTier`)

Machine capabilities scale cleanly through `IMachineTier`. JKE's four built-in tiers are defined in `CoreMachineTier`:

| Tier | `tierLevel` | Base Energy Buffer | Base Max IO/t | Speed Multiplier | Base Max Upgrades / Card | Parallel Lanes |
| --- | --- | --- | --- | --- | --- | --- |
| `BASIC` | `1` | `1,000 JKE` (`100,000 FE`) | `50 JKE/t` | `1.0×` | `16` | `1` |
| `ADVANCED` | `2` | `5,000 JKE` (`500,000 FE`) | `250 JKE/t` | `1.5×` | `24` | `2` |
| `ELITE` | `3` | `25,000 JKE` (`2.5M FE`) | `1,250 JKE/t` | `2.5×` | `32` | `3` |
| `ULTIMATE` | `4` | `100,000 JKE` (`10M FE`) | `5,000 JKE/t` | `4.0×` | `48` | `4` |

Addons can register additional tiers with `JkeMachineTierRegistry` or construct custom `IMachineTier` implementations.

## 2. Declarative Machine Specs (`IMachineSpec` & `MachineSpecBuilder`)

Use `MachineSpecBuilder` to define energy buffer, transfer limit, base speed multiplier, and supported upgrades without duplicating boilerplate:

```java
IMachineSpec spec = MachineSpecBuilder.create("my_addon_machine")
        .baseCapacityFe(tier.getBaseCapacityFe())
        .baseMaxIoFe(tier.getBaseMaxIoFe())
        .baseSpeedMultiplier(tier.getBaseSpeedMultiplier())
        .maxUpgradesPerCard(tier.getMaxUpgradesPerCard())
        .build();
```

`AbstractMachineProcessor` reads `baseSpeedMultiplier` directly from the spec when advancing craft ticks alongside installed `speed_upgrade` cards.

## 3. Metallurgic Infuser Slot & Lane Layout

The `MetallurgicInfuserBlockEntity` combines shared infusion reagents with per-tier parallel lanes:

| Slot Index | Role | Shared / Per-Lane | Default Side Config Channel |
| --- | --- | --- | --- |
| `0` | `EXTRA_1` | Shared across all lanes | `PortType.EXTRA_1` (yellow `#FACC15`, IN-only) |
| `1` | `EXTRA_2` | Shared across all lanes | `PortType.EXTRA_2` (yellow `#EAB308`, IN-only) |
| `2 + lane * 2` | Main Input | Per-lane (`0 .. lanes - 1`) | `PortType.ITEM` |
| `2 + lane * 2 + 1` | Main Output | Per-lane (`0 .. lanes - 1`) | `PortType.ITEM` |

Each lane maintains independent `laneProgress[]` and `laneMaxProgress[]` timers while sharing:
- One energy buffer (`IEnergyStorage`)
- Installed upgrade cards
- `EXTRA_1` and `EXTRA_2` reagent slots

The GUI expands horizontally based on the active lane count (`MetallurgicInfuserScreenController.panelWidthForLanes(lanes)`), keeping the player inventory centered underneath and reporting the dynamic width to JEI via `getJeiExtraAreas()`.

## 4. Redstone Control (`IRedstoneControllable`, `RedstoneMode`)

Blocks implementing `IRedstoneControllable` expose four modes:

| Mode | Runs When |
| --- | --- |
| `IGNORED` | Always runs regardless of redstone signal |
| `HIGH` | Runs only while receiving a non-zero signal |
| `LOW` | Runs only while receiving no signal |
| `DISABLED` | Always paused |

To implement `IRedstoneControllable`, provide `getRedstoneMode()`, `setRedstoneMode(RedstoneMode)`, and `hasRedstoneSignal()`. The default method `isRedstoneAllowed()` evaluates `mode.allowsOperation(hasRedstoneSignal())`.

**Invariant:** Pausing a machine via redstone must preserve all active `progressTicks` / `laneProgress[]` values without discarding items or energy.

## 5. On/Off State Toggle (`IStateToggleable`)

- For **machines**: `setEnabled(false)` pauses ticking while preserving progress and buffers.
- For **capacitors / energy banks**: `setEnabled(false)` freezes both `receiveEnergy` and `extractEnergy` at `0` while keeping stored energy intact.

## 6. Security (`ISecurable`, `SecurityMode`)

Blocks implementing `ISecurable` integrate automatically with JKE's network security checks (`CycleSecurityModePayload`, `AddTrustedPlayerPayload`, `RemoveTrustedPlayerPayload`):

- `PUBLIC`: Any player can open and configure.
- `PRIVATE`: Only the owner (or level-2+ operators) can open and configure.
- `TRUSTED`: Owner, trusted players listed by UUID, and level-2+ operators can access.

---

**Previous:** [01 — Energy & Port Architecture](01-energy-and-ports.md) · **Next:** [03 — Recipe System](03-recipe-system.md)
