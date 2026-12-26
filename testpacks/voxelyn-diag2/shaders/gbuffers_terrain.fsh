#version 330 compatibility

uniform sampler2D gtexture;
uniform float viewWidth;
uniform float alphaTestRef;

in vec2 texcoord;
in vec2 entity;
in vec2 midOffset;
in vec4 tangent;
in vec4 midBlock;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 color;

void main() {
	if (texture(gtexture, texcoord).a < 0.1) discard;
	float x = gl_FragCoord.x / viewWidth;
	// Quarters: block id and render type; mid-block offset and emission; tangent; mid-texture offset and alpha test value.
	if (x < 0.25) color = vec4(fract(entity.x / 7.0), fract(entity.x / 61.0), entity.y * 0.5 + 0.25, 1.0);
	else if (x < 0.5) color = vec4(midBlock.xyz / 128.0 + 0.5, 1.0) * (midBlock.w > 0.5 ? 0.5 : 1.0);
	else if (x < 0.75) color = vec4(tangent.xyz * 0.5 + 0.5, 1.0) * (tangent.w > 0.0 ? 1.0 : 0.6);
	else color = vec4(midOffset * 2000.0 + 0.5, alphaTestRef, 1.0);
}
