#version 330 compatibility

// Diagnostic pack 2 for the Voxelyn port: the extra per-vertex data and the shadow map, to compare against Iris.
in vec2 mc_Entity;
in vec2 mc_midTexCoord;
in vec4 at_tangent;
in vec4 at_midBlock;

out vec2 texcoord;
out vec2 entity;
out vec2 midOffset;
out vec4 tangent;
out vec4 midBlock;

void main() {
	gl_Position = ftransform();
	texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
	entity = mc_Entity;
	midOffset = texcoord - mc_midTexCoord;
	tangent = at_tangent;
	midBlock = at_midBlock;
}
