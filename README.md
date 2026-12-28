# Voxelyn Shaders

Shader packs for [Voxelyn](https://voxelyn.net), the Minecraft mod loader and launcher. Works with packs made for OptiFine and Iris.

**This is a modified version of [Iris](https://github.com/IrisShaders/Iris). It is not Iris, and it is not made or supported by the Iris team.** Please report problems [here](https://github.com/JoshuaHiggins1996/voxelyn-shaders/issues), not to them or to a pack's maker.

## Using it

1. Add Voxelyn Shaders to your mod pack in the Voxelyn launcher.
2. Add shader packs on the launcher's Mod pack screen, or put the .zip files in the pack's `shaderpacks` folder.
3. In a world, press **I** to choose a pack and change its settings. **K** turns shaders on and off, and **R** reloads them.

It is only needed on your own PC, and works on any server. No shader packs are included.

## What is different from Iris

- Terrain is drawn by the game's own renderer. Sodium is not used or needed.
- It runs on the Voxelyn loader without Fabric API.
- It never contacts a server: the update check is removed.
- The mod id is `voxelyn_shaders`. It also answers to `iris`, so mods that look for Iris still find it.

How the terrain part works, and what is left to do, is in [docs/voxelyn-port.md](docs/voxelyn-port.md). The other files in `docs` are Iris's own.

## Building

Needs a copy of the Voxelyn mod API; see `voxelynDir` in `fabric/build.gradle.kts`. Then run `./gradlew :fabric:build`. The jar is written to `build/libs`.

## Licence

LGPL-3.0, the same as Iris. One bundled library, glsl-transformer, is under the AGPL-3.0. See [NOTICE.md](NOTICE.md) for the full credits.
