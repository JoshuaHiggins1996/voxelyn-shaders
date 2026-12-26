#version 330 compatibility
in vec2 mc_Entity;
out vec2 texcoord;
out vec4 glcolor;
out vec2 entity;
void main() {
	gl_Position = ftransform();
	texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
	glcolor = gl_Color;
	entity = mc_Entity;
}
