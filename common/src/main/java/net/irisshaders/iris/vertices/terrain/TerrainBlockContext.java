package net.irisshaders.iris.vertices.terrain;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Voxelyn: what a shader pack is told about the block a chunk build thread is meshing right now: its id from
 * block.properties, whether it is a fluid, and how much light it gives off. The section compiler sets these before each
 * block and fluid; the section buffer writes them into every face record, where {@code VanillaTerrainTransformer}
 * reads them back as {@code mc_Entity} (id, render type) and {@code at_midBlock.w} (light emission).
 */
public final class TerrainBlockContext {
	private static final ThreadLocal<int[]> CURRENT = ThreadLocal.withInitial(() -> new int[2]);

	private TerrainBlockContext() {
	}

	public static void begin(BlockState state, boolean fluid) {
		Object2IntMap<BlockState> ids = WorldRenderingSettings.INSTANCE.getBlockStateIds();
		// Stored plus one, so zero means "no id" and reads back as -1.
		int[] current = CURRENT.get();
		current[0] = ids == null ? 0 : ids.getOrDefault(state, -1) + 1;
		// Bit 0: render type (0 block, 1 fluid). Bits 8 to 15: light emission, 0 to 15.
		current[1] = (fluid ? 1 : 0) | (state.getLightEmission() << 8);
	}

	public static int currentMeta() {
		return CURRENT.get()[1];
	}

	public static int current() {
		return CURRENT.get()[0];
	}
}
