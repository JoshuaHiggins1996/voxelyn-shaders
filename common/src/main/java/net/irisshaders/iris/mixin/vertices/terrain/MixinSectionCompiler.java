package net.irisshaders.iris.mixin.vertices.terrain;

import net.irisshaders.iris.vertices.terrain.TerrainBlockContext;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Voxelyn: tells {@link TerrainBlockContext} which block is being meshed. The vanilla calls stay where they are.
 */
@Mixin(SectionCompiler.class)
public class MixinSectionCompiler {
	@ModifyArg(method = "compile", index = 6, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;tesselateBlock(Lnet/minecraft/client/renderer/block/BlockQuadOutput;FFFLnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;J)V"))
	private BlockState iris$beginBlock(BlockState state) {
		TerrainBlockContext.begin(state, false);
		return state;
	}

	@ModifyArg(method = "compile", index = 4, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/block/FluidRenderer;tesselate(Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/client/renderer/block/FluidRenderer$Output;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)V"))
	private FluidState iris$beginFluid(FluidState state) {
		TerrainBlockContext.begin(state.createLegacyBlock(), true);
		return state;
	}
}
