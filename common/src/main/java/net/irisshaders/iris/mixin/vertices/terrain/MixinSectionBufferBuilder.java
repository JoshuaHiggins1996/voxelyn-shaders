package net.irisshaders.iris.mixin.vertices.terrain;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.SectionBufferBuilder;
import net.irisshaders.iris.pipeline.transform.transformer.VanillaTerrainTransformer;
import net.irisshaders.iris.vertices.terrain.TerrainBlockContext;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Voxelyn: writes the current block's shader pack id into bytes of each terrain face record the game leaves unused.
 * Written every time (zero when there is no id), because the reserved memory is not cleared.
 *
 * <p>Two methods write face records: the game's own, and the copy Fabric API's renderer adds for its quad type (the
 * one actually used when Fabric API is installed). Both reserve the record the same way, so both are hooked there;
 * the late priority is so Fabric API's method exists by the time this applies.
 */
@Mixin(value = SectionBufferBuilder.class, priority = 1500)
public class MixinSectionBufferBuilder {
	@ModifyExpressionValue(method = {
		"addQuad(Lnet/minecraft/client/resources/model/geometry/BakedQuad;FFFIIJ)V",
		"addQuad(Lnet/fabricmc/fabric/api/client/renderer/v1/mesh/QuadView;FFFIIJ)V"
	}, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/ByteBufferBuilder;reserve(I)J"), require = 1)
	private long iris$writeBlockId(long pointer) {
		MemoryUtil.memPutInt(pointer + VanillaTerrainTransformer.BLOCK_ID_OFFSET, TerrainBlockContext.current());
		MemoryUtil.memPutInt(pointer + VanillaTerrainTransformer.BLOCK_META_OFFSET, TerrainBlockContext.currentMeta());
		return pointer;
	}
}
