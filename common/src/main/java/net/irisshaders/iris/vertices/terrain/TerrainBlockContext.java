package net.irisshaders.iris.vertices.terrain;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Voxelyn: the shader pack's id (from block.properties) of the block a chunk build thread is meshing right now.
 * The section compiler sets it before each block and fluid; the section buffer writes it into every face record,
 * where {@code VanillaTerrainTransformer} reads it back as {@code mc_Entity}.
 */
public final class TerrainBlockContext {
	private static final ThreadLocal<int[]> CURRENT = ThreadLocal.withInitial(() -> new int[1]);

	private TerrainBlockContext() {
	}

	public static void begin(BlockState state) {
		Object2IntMap<BlockState> ids = WorldRenderingSettings.INSTANCE.getBlockStateIds();
		// Stored plus one, so zero means "no id" and reads back as -1.
		CURRENT.get()[0] = ids == null ? 0 : ids.getOrDefault(state, -1) + 1;
	}

	public static int current() {
		return CURRENT.get()[0];
	}
}
