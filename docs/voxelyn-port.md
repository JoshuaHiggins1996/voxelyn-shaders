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

## Not done

- Chunk debug lines in the F3 overlay (they came from Sodium).
- Distant Horizons support is still in the code but has not been tried.
- Packs that draw terrain through tessellation or geometry programs have not been tried.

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

## Shadows and the comparison with Iris (26 December 2026)

Shadow pass. The middle of `ShadowRenderer.renderShadowPass` (cut with Sodium) is back: terrain, entities, block
entity drawing, the pre-translucent depth copy and translucent terrain. Terrain comes from the game's own section
renderer: the player's visible-section list is already swapped out for the pass (`CullingDataCache`), so we fill the
spare list with every loaded section whose box the shadow frustum sees and call `LevelRenderer.prepareChunkRenders`
with the shadow model view. The shadow pass does not bind the game's default blocks, so `ExtendedShader` now takes
`Globals`, `Projection` and `Fog` from `RenderSystem` when the pass has none. That is also the likely cause of the
one-off "missing world UBO ... Globals" crash seen earlier. Block entities are still not extracted for the shadow
pass (one `TODO(voxelyn)` left in `extractVisibleBlockEntities`).

Texture sampler. The game samples terrain with a linear sampler and sharpens it in its own terrain shader. A pack
samples the atlas plainly, so terrain looked blurred. Under a pack the terrain draw now gets the nearest sampler with
mipmaps (anisotropic filtering keeps the game's sampler). This was the largest single difference from Iris.

Data for packs. `separateAo` is honoured (brightness goes in the colour's alpha). Each face record now also carries
a second int at byte 28: bit 0 is the render type (0 block, 1 fluid, read as `mc_Entity.y`), bits 8 to 15 the block's
light emission (read as `at_midBlock.w`).

Comparison. `testpacks/compare/scene.txt` is a fixed scene (flat world, frozen time and weather, no mobs, spectator
camera) and `diff.py` prints the difference between two screenshots by region. Reference: unmodified Minecraft 26.4.1
with Fabric Loader 0.20.1, Sodium 0.9.4 and Iris 1.12.5, same world, same options, Complementary Reimagined r5.10.1.
Numbers are the mean absolute difference per channel, out of 255, at 854x480.

| | whole image | sky | ground | wall | pillar | water | leaves |
|---|---|---|---|---|---|---|---|
| Iris against a second Iris run | 0.32 | 0.11 | 0.08 | 0.26 | 0.12 | 5.40 | 5.80 |
| Voxelyn against Iris, before this work | 2.61 | | | | | | |
| Voxelyn against Iris, now | 0.80 | 0.12 | 0.36 | 2.36 | 0.75 | 6.33 | 9.75 |
| Voxelyn against itself 3 s later | 0.49 | | | | | | 14.05 |

What is left: leaves, plants and water are animated and caught at different moments (our own two frames differ more
there than we differ from Iris). The two-block wall is about 2% darker than Iris on average while the tall pillar and
the ground match to within 0.5; that points at ambient occlusion where blocks meet the ground, which Sodium computes
with its own code and we take from the game. Only one pack and one scene have been compared.

## Frame rate and multi-draw terrain (26 December 2026)

Measured in a normal world (seed 20261220, jungle, spectator at 0.5 125 0.5 facing yaw 0 pitch 15), 1920x1080, 16
chunks, vsync off, the game's idle frame limit off, Complementary Reimagined r5.10.1, 20 to 30 second averages, on a
Ryzen 9 9950X3D and RTX 5080 with ordinary desktop apps running.

| | average fps |
|---|---|
| Voxelyn, pack on, before | 176, 167 |
| Voxelyn, pack on, now | 477, 400 |
| Iris 1.12.5 + Sodium 0.9.4, pack on | 430, 404, 421 |
| Voxelyn, shaders off | 2765, 2572 |
| Iris + Sodium, shaders off | 2954 |

A sampling profile of the render thread showed 67% of a frame inside `WorldRenderPass.beforeDraw`: the per-section
draw path makes one draw call per chunk section, and every draw re-applied the whole pack program (pipeline bind,
sampler resolve, a new descriptor set). Pack terrain now uses the game's multi-draw path instead. There the
per-section data (`ChunkPosition`, `ChunkVisibility`, `BufferStartOffsets`) arrives as per-instance vertex inputs
(`DefaultVertexFormat.CHUNK_DATA_INSTANCED`) and a group of sections is one indirect draw. `VanillaTerrainTransformer`
declares those inputs when `multiDraw()` is true (`RenderSystem.isMultidrawIndirectAvailable()`), and falls back to the
`ChunkSection` uniform block otherwise; `MixinLevelRenderer` and the shadow pass make the game build the matching draw
list. After the change the render thread mostly waits on the GPU. The picture is unchanged (0.79 against Iris in the
comparison scene). The per-section fallback is as slow as before and has not been re-tested since.

Still costing time on the render thread: the shadow pass tests every loaded section against the shadow frustum and
builds a new draw list each frame (about a quarter of the remaining CPU time).

## Separate ambient occlusion and tangents (26 December 2026)

Leaf canopies under Complementary Reimagined were darker than Iris, with near-black gaps in the leaf texture.

- **Cause:** the pack sets `separateAo = true`, which asks for ambient occlusion in vertex alpha and an unshaded vertex
  colour. The terrain vertex code is generated for that setting, but the setting was applied after the terrain programs
  were built, so occlusion stayed multiplied into the colour and the pack darkened those areas a second time.
- **Fix:** `IrisRenderingPipeline` applies the setting before any program is built, and `SodiumParameters` carries it,
  so it is part of the transform cache key.
- **Also fixed:** the tangent's handedness was the opposite of Iris's (`NormalHelper.computeTangentHandedness`). Not the
  cause of the leaves, but wrong for packs that use normal maps.
- **Result:** jungle canopy close-up in `perfworld`, average colour of the same patch: ours (55.3, 139.9, 19.9), Iris
  (55.4, 139.9, 20.0). Before: ours (47.3, 120.2, 17.7) against Iris (49.9, 122.5, 19.6) with shadows off. The fixed
  comparison scene went from a mean difference of 0.79 to 0.61.

The packs in `testpacks/voxelyn-diag*` draw raw inputs so they can be compared with Iris pixel by pixel: vertex colour,
light and normals (1), block ids, mid-block, tangents and the shadow map (2), depth and projection (3), texture alpha
and the cut-out test (4), and vertex colour and alpha with `separateAo` on (5). Pack 5 is the one that showed this.

The empty band in the shadow map (seen with pack 2) is explained below.

## Ready for release (28 December 2026)

- **No Fabric API.** Keys and the settings screen are registered through Voxelyn's own client entry point
  (`VoxelynClient`). The mixin configs ask for Java 25: without Fabric API nothing else raises Mixin's level, and three
  mixins with nested classes were skipped.
- **Block entities cast shadows** (chests, banners, lecterns) for packs that ask for it. Complementary only does with
  its Entity Shadows option on Full.
- **Terrain behind the player casts shadows.** The game only builds the sections the player can see, so a wall behind
  the player had no shadow until they looked at it. `MixinLevelExtractor_ShadowSections` queues up to eight sections a
  frame that the shadow pass wanted. This was the empty band in the shadow map.
- **Core-profile packs** go through `VanillaTerrainTransformer.transformCore`. `testpacks/voxelyn-core` is
  `voxelyn-test` rewritten that way and draws the same picture (its water is not tinted).
- **Packs with no terrain program** failed to load, because the built-in one still read Sodium's fog. It now reads the
  game's fog block (`testpacks/voxelyn-fallback`).
- **Checked with Complementary Reimagined r5.10.1:** Vulkan and OpenGL, day, night, rain, underwater, Nether, End, the
  shader menu, the on/off key, and with 17 other Voxelyn mods. Also the per-section draw path
  (`-Dvoxelyn.shaders.noMultiDraw=true`), which cards without multi-draw use. One graphics card (NVIDIA) only.

## 0.1.2 (28 December 2026)

- **Other mods can ask whether a pack is on.** `VoxelynClient` provides Voxelyn's `ShaderStatus`, so `ctx.shaders()`
  answers for us: `active()` only in a world that a pack is drawing, `drawingShadows()` during the shadow pass.
- **Plain Fabric Loader starts again.** Making the keys loaded `VoxelynClient`, which needs Voxelyn's classes.
  `VoxelynClient` now hands its key registration to `IrisFabricHelpers` instead. On Fabric the keys work with their
  default letters; they aren't in the Controls screen, which would take Fabric API.

## 0.1.3 (31 December 2026)

- **Outlines meant to show through walls do so with a pack on.** The game draws its "always on top" shapes against an
  empty depth texture of their own; the pack's programs used the world's depth, so walls hid them. They now wait until
  the pack is done and are drawn the game's own way. Voxelyn Sort's chest search and `WorldMarkers` need this. They are
  drawn over the player's hand too, because a pack draws the hand earlier than the game does.
