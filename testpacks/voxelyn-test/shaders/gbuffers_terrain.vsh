#version 330 compatibility

// Test pack for the Voxelyn port: shows that terrain reaches a pack's program with its extra vertex data.
in vec2 mc_Entity;
in vec2 mc_midTexCoord;
in vec4 at_tangent;

out vec2 texcoord;
out vec2 lmcoord;
out vec4 glcolor;
out float blockId;
out vec2 midOffset;
out vec3 tangent;

void main() {
	gl_Position = ftransform();
	texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
	lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
	glcolor = gl_Color;
	blockId = mc_Entity.x;
	midOffset = texcoord - mc_midTexCoord;
	tangent = at_tangent.xyz;
}
