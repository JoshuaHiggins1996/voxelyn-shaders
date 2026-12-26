#version 330 compatibility

uniform sampler2D gtexture;
uniform sampler2D lightmap;

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in float blockId;
in vec2 midOffset;
in vec3 tangent;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 color;

void main() {
	color = texture(gtexture, texcoord) * glcolor;
	if (color.a < 0.1) discard;
	color *= texture(lightmap, lmcoord);

	// Block ids from block.properties: stone goes red, oak planks show the tangent, bricks show the mid-texture offset.
	if (abs(blockId - 10001.0) < 0.5) color.rgb = mix(color.rgb, vec3(1.0, 0.0, 0.0), 0.6);
	if (abs(blockId - 10002.0) < 0.5) color.rgb = abs(tangent);
	if (abs(blockId - 10003.0) < 0.5) color.rgb = vec3(step(0.0, midOffset.x), step(0.0, midOffset.y), 0.0);
}
