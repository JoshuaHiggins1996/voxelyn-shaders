#version 330 compatibility

uniform sampler2D gtexture;
uniform float viewWidth;

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in vec3 normal;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 color;

void main() {
	if (texture(gtexture, texcoord).a < 0.1) discard;
	float x = gl_FragCoord.x / viewWidth;
	// Left third: vertex colour. Middle third: light coordinates and vertex alpha. Right third: vertex alpha alone. Pack asks for separate ambient occlusion.
	if (x < 0.333) color = vec4(glcolor.rgb, 1.0);
	else if (x < 0.666) color = vec4(lmcoord.x, lmcoord.y, glcolor.a, 1.0);
	else color = vec4(vec3(glcolor.a), 1.0);
}
