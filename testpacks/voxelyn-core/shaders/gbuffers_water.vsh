#version 330 core

// The voxelyn-test terrain program written in the core profile: the two packs must draw the same picture.
uniform mat4 modelViewMatrix;
uniform mat4 modelViewMatrixInverse;
uniform mat4 projectionMatrix;
uniform mat4 textureMatrix;
uniform mat3 normalMatrix;
uniform vec3 chunkOffset;

in vec3 vaPosition;
in vec4 vaColor;
in vec2 vaUV0;
in ivec2 vaUV2;
in vec3 vaNormal;
in vec2 mc_Entity;
in vec2 mc_midTexCoord;
in vec4 at_tangent;

out vec2 texcoord;
out vec2 lmcoord;
out vec4 glcolor;
out vec3 normal;
out float blockId;
out vec2 midOffset;
out vec3 tangent;

void main() {
	vec4 viewPos = modelViewMatrix * vec4(vaPosition + chunkOffset, 1.0);
	gl_Position = projectionMatrix * viewPos;
	texcoord = (textureMatrix * vec4(vaUV0, 0.0, 1.0)).xy;
	lmcoord = (vec2(vaUV2) + 8.0) / 256.0;
	glcolor = vaColor;
	normal = mat3(modelViewMatrixInverse) * (normalMatrix * vaNormal);
	blockId = mc_Entity.x;
	midOffset = texcoord - mc_midTexCoord;
	tangent = at_tangent.xyz;
}
