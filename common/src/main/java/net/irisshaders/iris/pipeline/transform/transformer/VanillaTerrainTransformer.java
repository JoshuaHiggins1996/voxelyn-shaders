package net.irisshaders.iris.pipeline.transform.transformer;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.douira.glsl_transformer.ast.node.Identifier;
import io.github.douira.glsl_transformer.ast.node.TranslationUnit;
import io.github.douira.glsl_transformer.ast.node.declaration.TypeAndInitDeclaration;
import io.github.douira.glsl_transformer.ast.node.external_declaration.DeclarationExternalDeclaration;
import io.github.douira.glsl_transformer.ast.node.type.specifier.BuiltinNumericTypeSpecifier;
import io.github.douira.glsl_transformer.ast.query.Root;
import io.github.douira.glsl_transformer.ast.transform.ASTInjectionPoint;
import io.github.douira.glsl_transformer.ast.transform.ASTParser;
import io.github.douira.glsl_transformer.util.Type;
import net.irisshaders.iris.gl.shader.ShaderType;
import net.irisshaders.iris.pipeline.transform.parameter.SodiumParameters;
import net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.variant.TerrainRenderPipelineVariant;

/**
 * Voxelyn: rewrites a pack's terrain program (compatibility profile) to read the game's own terrain data.
 *
 * <p>The game does not send terrain as vertex attributes. Each face is a 32-byte record in a texel buffer
 * ({@code TerrainVertexBuffer}), pointing at a shared table of baked quads that holds the corner positions and
 * texture coordinates. The vertex shader fetches both by {@code gl_VertexID}. This transformer injects that decoding
 * (the same as the game's {@code core/terrain.vsh}) and derives what packs expect on top of it: the normal, the
 * tangent, the mid-texture coordinate and the mid-block offset, all from the four corners of the quad.
 *
 * <p>The block id for {@code mc_Entity} is not in the game's data. {@code MixinSectionBufferBuilder} writes it into
 * four unused bytes of each face record.
 *
 * <p>Both of the game's terrain draw paths are handled. With multi-draw (the default where the GPU supports it) the
 * per-section data arrives as per-instance vertex inputs, one draw call per group of sections; otherwise it is the
 * {@code ChunkSection} uniform block, one draw call per section. {@link #multiDraw()} picks, and
 * {@code MixinLevelRenderer} and the shadow pass make the game use the same path.
 */
public class VanillaTerrainTransformer {
	/** Byte offset, inside a face record, of the bytes the game leaves unused and we store the block id in. */
	public static final int BLOCK_ID_OFFSET = 24;
	public static final int BLOCK_META_OFFSET = 28;

	/** Whether pack terrain is drawn through the game's multi-draw path. Fixed for the session (a device capability). */
	public static boolean multiDraw() {
		// The switch is for testing the path that graphics cards without multi-draw take.
		return !Boolean.getBoolean("voxelyn.shaders.noMultiDraw") && RenderSystem.isMultidrawIndirectAvailable();
	}

	public static void transform(ASTParser t, TranslationUnit tree, Root root, SodiumParameters parameters) {
		CommonTransformer.transform(t, tree, root, parameters, false);

		boolean vertex = parameters.type.glShaderType == ShaderType.VERTEX;

		if (vertex) {
			replaceAttribute(t, tree, root, "mc_midTexCoord", "iris_MidTex", "vec4(vox_v.midUv, 0.0, 1.0)");
			replaceAttribute(t, tree, root, "mc_Entity", "iris_Entity", "vec4(vox_v.entity, 0.0, 1.0)");
			replaceAttribute(t, tree, root, "at_midBlock", "iris_MidBlock", "vec4(vox_v.midBlock * 64.0, vox_v.emission)");
			replaceAttribute(t, tree, root, "at_tangent", "iris_Tangent", "vox_v.tangent");
		}

		root.replaceExpressionMatches(t, CommonTransformer.glTextureMatrix0, "mat4(1.0)");
		root.replaceExpressionMatches(t, CommonTransformer.glTextureMatrix1, "iris_LightmapTextureMatrix");
		tree.parseAndInjectNode(t, ASTInjectionPoint.BEFORE_FUNCTIONS, "uniform mat4 iris_LightmapTextureMatrix;");
		root.replaceReferenceExpressions(t, "gl_ProjectionMatrix", "iris_undoRevZ(vox_projection.ProjMat)");

		if (vertex) {
			// Alias of gl_MultiTexCoord1 on 1.15+ for OptiFine
			root.rename("gl_MultiTexCoord2", "gl_MultiTexCoord1");
			root.replaceReferenceExpressions(t, "gl_MultiTexCoord0", "vec4(vox_v.uv, 0.0, 1.0)");
			root.replaceReferenceExpressions(t, "gl_MultiTexCoord1", "vec4(vox_v.light, 0.0, 1.0)");
			CommonTransformer.patchMultiTexCoord3(t, tree, root, parameters);
			CommonTransformer.replaceGlMultiTexCoordBounded(t, root, 4, 7);

			root.replaceReferenceExpressions(t, "gl_Color", "vox_v.color");
			root.replaceReferenceExpressions(t, "gl_Normal", "vox_v.normal");

			if (root.identifierIndex.has("ftransform")) {
				tree.parseAndInjectNodes(t, ASTInjectionPoint.BEFORE_FUNCTIONS,
					"vec4 ftransform() { return gl_ModelViewProjectionMatrix * gl_Vertex; }");
			}
			root.replaceReferenceExpressions(t, "gl_Vertex", "vec4(vox_v.position, 1.0)");
		}

		root.replaceReferenceExpressions(t, "gl_NormalMatrix", "mat3(transpose(inverse(vox_terrain.ModelViewMat)))");
		root.replaceReferenceExpressions(t, "gl_ModelViewMatrixInverse", "inverse(vox_terrain.ModelViewMat)");
		root.replaceReferenceExpressions(t, "gl_ProjectionMatrixInverse", "inverse(iris_undoRevZ(vox_projection.ProjMat))");
		root.replaceReferenceExpressions(t, "gl_ModelViewProjectionMatrix",
			"(iris_undoRevZ(vox_projection.ProjMat) * vox_terrain.ModelViewMat)");
		root.replaceReferenceExpressions(t, "gl_ModelViewMatrix", "vox_terrain.ModelViewMat");

		if (vertex) {
			injectDecoding(t, tree, parameters.separateAo);
		}

		injectUniforms(t, tree);

		CommonTransformer.injectForwardZProjection(t, tree);
		CommonTransformer.applyIntelHd4000Workaround(root);
	}

	/**
	 * The same for a pack written in the core profile, which names its inputs {@code vaPosition}, {@code modelViewMatrix}
	 * and so on. The pack's own declarations of those are left in place: nothing reads them any more, so the driver
	 * drops them.
	 */
	public static void transformCore(ASTParser t, TranslationUnit tree, Root root, SodiumParameters parameters) {
		boolean vertex = parameters.type.glShaderType == ShaderType.VERTEX;

		root.rename("alphaTestRef", "iris_currentAlphaTest");
		root.replaceReferenceExpressions(t, "modelViewMatrix", "vox_terrain.ModelViewMat");
		root.replaceReferenceExpressions(t, "modelViewMatrixInverse", "inverse(vox_terrain.ModelViewMat)");
		root.replaceReferenceExpressions(t, "projectionMatrix", "iris_undoRevZ(vox_projection.ProjMat)");
		root.replaceReferenceExpressions(t, "projectionMatrixInverse", "inverse(iris_undoRevZ(vox_projection.ProjMat))");
		root.replaceReferenceExpressions(t, "normalMatrix", "mat3(transpose(inverse(vox_terrain.ModelViewMat)))");
		root.replaceReferenceExpressions(t, "textureMatrix", "mat4(1.0)");
		// Positions are already relative to the camera.
		root.replaceReferenceExpressions(t, "chunkOffset", "vec3(0.0)");

		if (vertex) {
			replaceAttribute(t, tree, root, "mc_midTexCoord", "iris_MidTex", "vec4(vox_v.midUv, 0.0, 1.0)");
			replaceAttribute(t, tree, root, "mc_Entity", "iris_Entity", "vec4(vox_v.entity, 0.0, 1.0)");
			replaceAttribute(t, tree, root, "at_midBlock", "iris_MidBlock", "vec4(vox_v.midBlock * 64.0, vox_v.emission)");
			replaceAttribute(t, tree, root, "at_tangent", "iris_Tangent", "vox_v.tangent");
			root.replaceReferenceExpressions(t, "vaPosition", "vox_v.position");
			root.replaceReferenceExpressions(t, "vaColor", "vox_v.color");
			root.replaceReferenceExpressions(t, "vaNormal", "vox_v.normal");
			root.replaceReferenceExpressions(t, "vaUV0", "vox_v.uv");
			root.replaceReferenceExpressions(t, "vaUV1", "ivec2(0, 10)");
			root.replaceReferenceExpressions(t, "vaUV2", "ivec2(vox_v.light)");
			injectDecoding(t, tree, parameters.separateAo);
		}

		injectUniforms(t, tree);
		CommonTransformer.injectForwardZProjection(t, tree);
	}

	private static void injectUniforms(ASTParser t, TranslationUnit tree) {
		tree.parseAndInjectNodes(t, ASTInjectionPoint.BEFORE_DECLARATIONS, """
			layout(std140) uniform TerrainUniform {
			    mat4 ModelViewMat;
			    ivec2 TextureSize;
			} vox_terrain;
			""", """
			layout(std140) uniform Projection {
			    mat4 ProjMat;
			} vox_projection;
			""");
	}

	private static void injectDecoding(ASTParser t, TranslationUnit tree, boolean separateAo) {
		// The same sizes the game gives its own terrain shader as defines (RenderPipelines.terrain).
		TerrainRenderPipelineVariant variant = TerrainRenderPipelineVariant.SOLID;
		int texel = BindGroupLayouts.TERRAIN_VERTEX_TEXEL_FORMAT.blockSize();
		int perFace = variant.vertexFaceSize() / texel;
		int perBakedFace = variant.vertexBakedFaceSize() / texel;
		int perBakedVertex = variant.vertexBakedFaceSize() / 4 / texel;
		if (perFace < 2 || BLOCK_META_OFFSET + 4 > variant.vertexFaceSize()) {
			throw new IllegalStateException("The game's terrain face record changed size; the block id has nowhere to go");
		}

		boolean multiDraw = multiDraw();
		String section = multiDraw ? "" : "vox_section.";

		tree.parseAndInjectNodes(t, ASTInjectionPoint.BEFORE_DECLARATIONS,
			"const float mc_chunkFade = -1.0;",
			"uniform usamplerBuffer TerrainVertexBuffer;",
			multiDraw ? """
				in ivec3 ChunkPosition;
				""" : """
				layout(std140) uniform ChunkSection {
				    ivec3 ChunkPosition;
				    float ChunkVisibility;
				    ivec2 BufferStartOffsets;
				} vox_section;
				""",
			multiDraw ? "in ivec2 BufferStartOffsets;" : "const float vox_unusedSection = 0.0;",
			"""
				layout(std140) uniform Globals {
				    ivec3 CameraBlockPos;
				    float GlintAlpha;
				    vec3 CameraOffset;
				    float GameTime;
				    vec2 ScreenSize;
				    int MenuBlurRadius;
				    int UseRgss;
				} vox_globals;
				""",
			"""
				struct VoxVertex {
				    vec3 position;
				    vec4 color;
				    vec2 uv;
				    vec2 light;
				    vec3 normal;
				    vec4 tangent;
				    vec2 midUv;
				    vec3 midBlock;
				    vec2 entity;
				    float emission;
				};
				""",
			"""
				vec3 vox_corner(int base, int corner, out vec2 uv) {
				    int index = base + corner * %d;
				    vec4 data = uintBitsToFloat(texelFetch(TerrainVertexBuffer, index));
				    uv = vec2(data.w, uintBitsToFloat(texelFetch(TerrainVertexBuffer, index + 1).r));
				    return data.xyz;
				}
				""".formatted(perBakedVertex),
			"""
				VoxVertex vox_decode() {
				    int face = gl_VertexID >> 2;
				    int corner = gl_VertexID & 3;
				    int start = %sBufferStartOffsets.x + face * %d;
				    uvec4 a = texelFetch(TerrainVertexBuffer, start);
				    uvec4 b = texelFetch(TerrainVertexBuffer, start + 1);

				    // Where the block is inside its section: 15 steps a block, biased by 7.
				    vec3 packedPos = vec3(a.x & 0xFFu, (a.x >> 8u) & 0xFFu, (a.x >> 16u) & 0xFFu);
				    vec3 offset = (packedPos - 7.0) / 15.0;
				    vec3 block = floor(offset + 0.5);

				    int base = %sBufferStartOffsets.y + int(b.y) * %d;
				    vec2 uv0; vec2 uv1; vec2 uv2; vec2 uv3;
				    vec3 p0 = vox_corner(base, 0, uv0);
				    vec3 p1 = vox_corner(base, 1, uv1);
				    vec3 p2 = vox_corner(base, 2, uv2);
				    vec3 p3 = vox_corner(base, 3, uv3);
				    vec3 p = corner == 0 ? p0 : corner == 1 ? p1 : corner == 2 ? p2 : p3;
				    vec2 uv = corner == 0 ? uv0 : corner == 1 ? uv1 : corner == 2 ? uv2 : uv3;

				    vec3 normal = cross(p2 - p0, p3 - p1);
				    float normalLength = length(normal);
				    normal = normalLength > 0.0 ? normal / normalLength : vec3(0.0, 1.0, 0.0);

				    vec3 e1 = p1 - p0;
				    vec3 e2 = p2 - p0;
				    vec2 d1 = uv1 - uv0;
				    vec2 d2 = uv2 - uv0;
				    float det = d1.x * d2.y - d2.x * d1.y;
				    vec4 tangent = vec4(1.0, 0.0, 0.0, 1.0);
				    if (abs(det) > 1.0e-12) {
				        vec3 tan = (e1 * d2.y - e2 * d1.y) / det;
				        vec3 bitan = (e2 * d1.x - e1 * d2.x) / det;
				        float tanLength = length(tan);
				        if (tanLength > 0.0) {
				            tangent = vec4(tan / tanLength, dot(cross(tan, normal), bitan) < 0.0 ? -1.0 : 1.0);
				        }
				    }

				    float brightness = float((a.z >> (8u * uint(corner))) & 0xFFu) / 255.0;
				    uint lightPair = (corner >> 1) == 1 ? b.x : a.w;
				    uint lightPacked = (lightPair >> (16u * (uint(corner) & 1u))) & 0xFFFFu;

				    VoxVertex v;
				    vec3 inSection = offset + p;
				    v.position = inSection + vec3(%sChunkPosition - vox_globals.CameraBlockPos) + vox_globals.CameraOffset;
				    vec3 tint = vec3((a.y >> 8u) & 0xFFu, (a.y >> 16u) & 0xFFu, (a.y >> 24u) & 0xFFu) / 255.0;
				    v.color = %s;
				    v.uv = uv;
				    v.light = vec2(lightPacked & 0xFFu, (lightPacked >> 8u) & 0xFFu);
				    v.normal = normal;
				    v.tangent = tangent;
				    v.midUv = (uv0 + uv1 + uv2 + uv3) * 0.25;
				    v.midBlock = block + 0.5 - inSection;
				    v.entity = vec2(float(int(b.z)) - 1.0, float(b.w & 1u));
				    v.emission = float((b.w >> 8u) & 0xFFu);
				    return v;
				}
				""".formatted(section, perFace, section, perBakedFace, section,
					// The separateAo directive: the pack wants ambient occlusion in the alpha channel, not baked in.
					separateAo ? "vec4(tint, brightness)" : "vec4(tint * brightness, 1.0)"),
			"VoxVertex vox_v = vox_decode();");
	}

	/**
	 * Takes a pack's declaration of a terrain attribute out and gives it a global of the same type instead, read from
	 * {@code source} (a vec4 expression).
	 */
	private static void replaceAttribute(ASTParser t, TranslationUnit tree, Root root, String name, String alias, String source) {
		if (!root.identifierIndex.has(name)) {
			return;
		}

		Type type = null;
		for (Identifier id : root.identifierIndex.get(name)) {
			TypeAndInitDeclaration initDeclaration = (TypeAndInitDeclaration) id.getAncestor(2, 0,
				TypeAndInitDeclaration.class::isInstance);
			if (initDeclaration == null) {
				continue;
			}
			DeclarationExternalDeclaration declaration = (DeclarationExternalDeclaration) initDeclaration.getAncestor(1, 0,
				DeclarationExternalDeclaration.class::isInstance);
			if (declaration == null) {
				continue;
			}
			if (initDeclaration.getType().getTypeSpecifier() instanceof BuiltinNumericTypeSpecifier numeric) {
				type = numeric.type;

				declaration.detachAndDelete();
				initDeclaration.detachAndDelete();
				id.detachAndDelete();
				break;
			}
		}

		root.replaceReferenceExpressions(t, name, alias);

		if (type == null) {
			type = Type.F32VEC4;
		}

		String declaration = switch (type) {
			case FLOAT32 -> "float " + alias + " = (" + source + ").x;";
			case F32VEC2 -> "vec2 " + alias + " = (" + source + ").xy;";
			case F32VEC3 -> "vec3 " + alias + " = (" + source + ").xyz;";
			case F32VEC4 -> "vec4 " + alias + " = " + source + ";";
			case INT32 -> "int " + alias + " = int((" + source + ").x);";
			case I32VEC2 -> "ivec2 " + alias + " = ivec2((" + source + ").xy);";
			case I32VEC3 -> "ivec3 " + alias + " = ivec3((" + source + ").xyz);";
			case I32VEC4 -> "ivec4 " + alias + " = ivec4(" + source + ");";
			default -> throw new IllegalStateException("Terrain attribute " + name + " has a type that isn't handled: " + type);
		};
		tree.parseAndInjectNode(t, ASTInjectionPoint.BEFORE_DECLARATIONS, declaration);
	}
}
