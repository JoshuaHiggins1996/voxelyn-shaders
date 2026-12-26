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

## Terrain through a shader pack (26 December 2026)

Chunk terrain now draws with the pack's own `gbuffers_terrain` and `gbuffers_water` programs, on the game's own renderer.

How it works:

- 26.4 does not send terrain as vertex attributes. Each face is a 32-byte record in a texel buffer (`TerrainVertexBuffer`) that points into a shared table of baked quads. The game's `core/terrain.vsh` fetches both by vertex index.
- `VanillaTerrainTransformer` rewrites a pack's terrain program to do the same fetch, and derives the normal, tangent, mid-texture coordinate and mid-block offset from the quad's four corners. It replaces `SodiumTransformer` on the `Patch.SODIUM` path, and the `SODIUM_TERRAIN_*` shader keys are now the vanilla terrain keys.
- `IrisPipelines.getPipeline` routes any pipeline with the `PER_FACE_INCREMENT` define (the game's terrain pipelines) to those keys.
- The block id for `mc_Entity` is written into four bytes of the face record the game leaves unused (offset 24). `MixinSectionCompiler` notes the block being meshed, `MixinSectionBufferBuilder` writes the id. Fabric API's renderer adds its own copy of the face writer, so both are hooked.
- The game's multi-draw terrain path is turned off while a pack is in use (`MixinLevelRenderer`), so programs only handle the per-section `ChunkSection` uniform block.
- `ExtendedShader` accepts a uniform block bound as a whole buffer (the game binds `Globals` that way).

Checked with `testpacks/voxelyn-test` (stone tinted by block id, planks show the tangent, bricks show the mid-texture quadrants, water and glass through `gbuffers_water`) and with Complementary Reimagined r5.10.1, which loads and draws terrain, water, glass, sky and clouds. With shaders off the game still looks like vanilla.

Not done yet:

- Shadow pass terrain (the three `TODO(voxelyn)` in `ShadowRenderer`), so packs draw no terrain shadows.
- Core-profile packs: `SodiumCoreTransformer` still expects Sodium's data.
- The built-in fallback terrain program has not been checked on its own.
- `at_midBlock.w` (light emission) is always 0, and the render type in `mc_Entity.y` is always 0.
- Multi-draw terrain under a pack.
- One run crashed with "missing world UBO ... Globals" on the translucent pass; three later runs were clean. The error now lists what was bound.
- No comparison against upstream Iris yet.
