package net.irisshaders.iris.uniforms;

import net.irisshaders.iris.gl.blending.BlendMode;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3d;
import org.joml.Vector4i;

public class CapturedRenderingState {
	private final Matrix4f levelProjection = new Matrix4f();
	private net.minecraft.client.renderer.fog.FogData fogData;

	/** The level projection matrix as the game built it this frame (reverse-Z, not undone). */
	public Matrix4fc getLevelProjection() {
		return levelProjection;
	}

	public void setLevelProjection(Matrix4fc projection) {
		this.levelProjection.set(projection);
	}

	public float getFogStart() {
		return fogData == null ? 0.0f : fogData.environmentalStart;
	}

	public float getFogEnd() {
		return fogData == null ? 0.0f : fogData.environmentalEnd;
	}

	/** The fog the game set up for this frame, or null before the first frame. */
	public net.minecraft.client.renderer.fog.FogData getFogData() {
		return fogData;
	}

	public void setFogData(net.minecraft.client.renderer.fog.FogData fogData) {
		this.fogData = fogData;
	}


	public static final CapturedRenderingState INSTANCE = new CapturedRenderingState();

	private static final Vector3d ZERO_VECTOR_3d = new Vector3d();

	private Matrix4fc gbufferModelView;
	private Matrix4fc gbufferProjection;
	private Vector3d fogColor;
	private float fogDensity;
	private float darknessLightFactor;
	private float tickDelta;
	private float realTickDelta;
	private int currentRenderedBlockEntity;

	private int currentRenderedEntity = -1;
	private int currentRenderedItem = -1;
	private int textureReloadCount = 0;

	private float currentAlphaTest;
	private float cloudTime;
	private BlendMode blend;

	public Matrix4fc getGbufferModelView() {
		return gbufferModelView;
	}

	public void setGbufferModelView(Matrix4fc gbufferModelView) {
		this.gbufferModelView = gbufferModelView;
	}

	public Matrix4fc getGbufferProjection() {
		return gbufferProjection;
	}

	public void setGbufferProjection(Matrix4f gbufferProjection) {
		this.gbufferProjection = new Matrix4f(gbufferProjection);
	}

	public Vector3d getFogColor() {
		if (Minecraft.getInstance().level == null || fogColor == null) {
			return ZERO_VECTOR_3d;
		}

		return fogColor;
	}

	public void setFogColor(float red, float green, float blue) {
		fogColor = new Vector3d(red, green, blue);
	}

	public float getFogDensity() {
		return fogDensity;
	}

	public void setFogDensity(float fogDensity) {
		this.fogDensity = fogDensity;
	}

	public float getTickDelta() {
		return tickDelta;
	}

	public void setTickDelta(float tickDelta) {
		this.tickDelta = tickDelta;
	}

	public float getRealTickDelta() {
		return realTickDelta;
	}

	public void setRealTickDelta(float tickDelta) {
		this.realTickDelta = tickDelta;
	}

	public void setCurrentBlockEntity(int entity) {
		this.currentRenderedBlockEntity = entity;
	}

	public int getCurrentRenderedBlockEntity() {
		return currentRenderedBlockEntity;
	}

	public void setCurrentEntity(int entity) {
		this.currentRenderedEntity = entity;
	}

	public int getCurrentRenderedEntity() {
		return currentRenderedEntity;
	}

	public int getCurrentRenderedItem() {
		return currentRenderedItem;
	}

	public void setCurrentRenderedItem(int item) {
		this.currentRenderedItem = item;
	}

	public float getCurrentAlphaTest() {
		return currentAlphaTest;
	}

	public void setCurrentAlphaTest(float alphaTest) {
		this.currentAlphaTest = alphaTest;
	}

	public float getDarknessLightFactor() {
		return darknessLightFactor;
	}

	public void setDarknessLightFactor(float factor) {
		darknessLightFactor = factor;
	}

	public float getCloudTime() {
		return this.cloudTime;
	}

	public void setCloudTime(float cloudTime) {
		this.cloudTime = cloudTime;
	}

	public int getTextureReloadCount() {
		return textureReloadCount;
	}

	public void incrementTextureReloadCount() {
		this.textureReloadCount++;
	}

	public void resetTextureReloadCount() {
		this.textureReloadCount = 0;
	}

	public void setBlendMode(BlendMode value) {
		this.blend = value;
	}

	public Vector4i getBlendFunction() {
		return this.blend == null ? new Vector4i() : new Vector4i(this.blend.srcRgb(), this.blend.dstRgb(), this.blend.srcAlpha(),
			this.blend.dstAlpha());
	}


}
