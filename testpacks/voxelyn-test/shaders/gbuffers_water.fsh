#version 330 compatibility

uniform sampler2D gtexture;
uniform sampler2D lightmap;

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 color;

void main() {
	// Translucent terrain goes magenta-tinted so it is easy to tell this program ran.
	color = texture(gtexture, texcoord) * glcolor * texture(lightmap, lmcoord);
	color.rgb = mix(color.rgb, vec3(1.0, 0.0, 1.0), 0.5);
}
