# 05 — Multiblocks

**Previous:** [04 — Upgrades & Overrides](04-upgrades-and-overrides.md) · **Next:** [06 — GUI & Decorators](06-gui-and-decorators.md)

The `jke-api` multiblock package provides loader-agnostic geometry and structure validation helpers for addons building multi-block capacitors, reactors, or industrial machines.

## 1. Core Types

| Class | Responsibility |
| --- | --- |
| `BlockCoord` | Immutable integer `(x, y, z)` coordinate offset or world position |
| `Footprint` | 2D horizontal `(width × depth)` footprint description |
| `MultiblockBounds` | Axis-aligned 3D bounding box with containment and dimension helpers |
| `MultiblockPatternConfig` | Declarative rule configuration (allowed sizes, casing/port requirements, etc.) |
| `AbstractMultiblockBuilder` | Base class implementing rotated pattern matching and structure assembly validation |

## 2. Rotation & Validation Flow

1. Subclass `AbstractMultiblockBuilder` and define expected roles at relative `BlockCoord` offsets using `MultiblockPatternConfig`.
2. When a controller block validates its structure, pass the world-read callback for checking block roles at computed positions.
3. Validate bounds via `MultiblockBounds` and cache the resolved footprint so neighbor updates can trigger fast re-validation when a casing or port block is broken.

Because these types live in `jke-api` with no direct Minecraft block dependency, validation logic can be unit-tested cleanly with plain Java tests before wiring it into a NeoForge `BlockEntity`.

---

**Previous:** [04 — Upgrades & Overrides](04-upgrades-and-overrides.md) · **Next:** [06 — GUI & Decorators](06-gui-and-decorators.md)
