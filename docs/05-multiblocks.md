# 05 — Multiblocks

**Previous:** [04 — Upgrades & Overrides](04-upgrades-and-overrides.md) · **Next:** [06 — GUI & Decorators](06-gui-and-decorators.md)

The `jke-api` multiblock package provides loader-agnostic geometry and structure validation helpers for addons building multi-block capacitors, reactors, or industrial machines.

## 1. Core Types

| Class | Responsibility |
| --- | --- |
| [`BlockCoord`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/multiblock/BlockCoord.java) | Immutable integer `(x, y, z)` coordinate offset or world position |
| [`Footprint`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/multiblock/Footprint.java) | 2D horizontal `(width × depth)` footprint description |
| [`MultiblockBounds`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/multiblock/MultiblockBounds.java) | Axis-aligned 3D bounding box with containment and dimension helpers |
| [`MultiblockPatternConfig`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/multiblock/MultiblockPatternConfig.java) | Declarative rule configuration (allowed sizes, casing/port requirements, etc.) |
| [`AbstractMultiblockBuilder`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/multiblock/AbstractMultiblockBuilder.java) | Base class implementing rotated pattern matching and structure assembly validation |

## 2. Rotation & Validation Flow

1. Subclass [`AbstractMultiblockBuilder`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/multiblock/AbstractMultiblockBuilder.java) and define expected roles at relative [`BlockCoord`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/multiblock/BlockCoord.java) offsets using [`MultiblockPatternConfig`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/multiblock/MultiblockPatternConfig.java).
2. When a controller block validates its structure, pass the world-read callback for checking block roles at computed positions.
3. Validate bounds via [`MultiblockBounds`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/multiblock/MultiblockBounds.java) and cache the resolved footprint so neighbor updates can trigger fast re-validation when a casing or port block is broken.

Because these types live in `jke-api` with no direct Minecraft block dependency, validation logic can be unit-tested cleanly with plain Java tests before wiring it into a NeoForge `BlockEntity`.

---

**Previous:** [04 — Upgrades & Overrides](04-upgrades-and-overrides.md) · **Next:** [06 — GUI & Decorators](06-gui-and-decorators.md)

## Source Files

- [`AbstractMultiblockBuilder.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/multiblock/AbstractMultiblockBuilder.java)
- [`BlockCoord.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/multiblock/BlockCoord.java)
- [`Footprint.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/multiblock/Footprint.java)
- [`MultiblockBounds.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/multiblock/MultiblockBounds.java)
- [`MultiblockPatternConfig.java`](https://github.com/JuliHyro-Studios/julihyro-krytaenergi/blob/main/jke-api/src/main/java/com/julihyro/jke/api/multiblock/MultiblockPatternConfig.java)
