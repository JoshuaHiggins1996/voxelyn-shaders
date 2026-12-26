#version 330 compatibility
uniform sampler2D gtexture;
in vec2 texcoord;
in vec4 glcolor;
in vec2 entity;
layout(location = 0) out vec4 color;
void main() {
	vec4 c = texture(gtexture, texcoord);
	if (c.a < 0.1) discard;
	color = vec4(fract(entity.x / 7.0), c.g * glcolor.g, c.a, 1.0);
}
