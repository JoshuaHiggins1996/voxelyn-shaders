# Voxelyn port: status

Forked from Iris `26.4` at `82c5f0ad2` on 26 December 2026. Upstream is the `upstream` remote; our work is on the `voxelyn` branch.

## Done

- Sodium removed as a dependency: `compat/sodium`, `vertices/sodium` and the Sodium mixins are gone.
- Replaced the Sodium helpers Iris used:
  - fog start, end and colour now come from the vanilla `FogData` (captured in `MixinFogRenderer`);
  - the level projection matrix now comes from `CameraRenderState.projectionMatrix` (captured in `MixinLevelRenderer`);
  - colour packing is in `helpers/ColorABGR` and `helpers/ColorARGB`.
- Terrain vertex format is the vanilla block format, extended to `IrisVertexFormats.TERRAIN` when a pack is on.
- NeoForge build removed.
- **Loads on Voxelyn with shaders off** (26 December 2026): with Fabric API 0.169.2 in the Voxelyn dev client the mod
  starts, reports "Shaders are disabled because no valid shaderpack is selected", and a flat world renders like
  vanilla. This needed loader changes (Voxelyn's `docs/fabric-compatibility.md`, "Rule for our own patches").

## Not done (search for `TODO(voxelyn)`)

- **Terrain with a pack on.** Upstream wrote the extra per-vertex data (block id, mid-texture coordinate, tangent, mid-block) inside Sodium's chunk mesher. That has to be written in the vanilla section mesher. Until then terrain is missing that data under a shader pack.
- **Shadow-pass terrain.** `ShadowRenderer` no longer sets up or draws terrain into the shadow map; block entities in the shadow pass are not collected either.
- **Chunk debug lines** in the F3 overlay (they came from Sodium).
- **PBR sprite animation marking** (`MixinSpriteContents` hooked a Sodium method to keep normal and specular sprites animating).
- **Voxelyn's own faster terrain renderer.** Not yet checked against this mod; it may need to turn itself off while a shader pack is on.
- **Names and links inside the game** still say Iris and point at Iris's pages.
- **To verify by eye:** the projection matrix swap (reverse-Z handling) and fog values.

## Building

`./gradlew :fabric:build` writes `build/libs/voxelyn-shaders-<version>.jar`.
