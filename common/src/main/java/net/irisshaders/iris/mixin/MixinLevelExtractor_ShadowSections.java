package net.irisshaders.iris.mixin;

import net.irisshaders.iris.shadows.ShadowRenderer;
import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.state.level.SectionUpdateRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Voxelyn: the game only builds the sections the player can see, so a hill behind the player cast no shadow until they
 * turned round. After the game has queued its own, this queues a few the last shadow pass wanted.
 */
@Mixin(LevelExtractor.class)
public class MixinLevelExtractor_ShadowSections {
	/** Per frame, so that turning shaders on in a big world doesn't stall it. */
	@Unique
	private static final int VOXELYN_SHADOW_SECTIONS = 8;

	@Shadow
	private SectionUpdateTracker sectionUpdateTracker;

	@Shadow
	private ClientLevel level;

	@Shadow
	@Final
	private LevelRenderState levelRenderState;

	@Inject(method = "extract", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;extractVisibleEntities(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/culling/Frustum;Lnet/minecraft/client/DeltaTracker;Lnet/minecraft/client/renderer/state/level/LevelRenderState;)V"))
	private void voxelyn$buildShadowSections(CallbackInfo ci) {
		var wanted = ShadowRenderer.WANTED_SECTIONS;
		if (wanted.isEmpty()) {
			return;
		}
		if (sectionUpdateTracker != null && level != null) {
			RenderRegionCache regions = null;
			int left = VOXELYN_SHADOW_SECTIONS;
			for (SectionRenderDispatcher.RenderSection section : wanted) {
				long node = section.getSectionNode();
				var state = sectionUpdateTracker.getDirtyState(node);
				if (state == null || !state.isDirty() || !sectionUpdateTracker.hasAllNeighbors(level, node)) {
					continue;
				}
				if (regions == null) {
					regions = new RenderRegionCache();
				}
				levelRenderState.sectionUpdateRenderStates.add(
					new SectionUpdateRenderState(node, false, regions.createRegion(level, node)));
				state.setNotDirty();
				if (--left == 0) {
					break;
				}
			}
		}
		wanted.clear();
	}
}
