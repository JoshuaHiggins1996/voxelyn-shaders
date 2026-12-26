#version 330 compatibility
// Diagnostic pack 4: the terrain texture and its alpha, with and without the cut-out test.
uniform sampler2D gtexture;
uniform float viewWidth;
uniform float alphaTestRef;
in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in vec3 normal;
/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 color;
void main() {
	vec4 t = texture(gtexture, texcoord);
	float x = gl_FragCoord.x / viewWidth;
	// Quarter 1: texture colour, the loader's own alpha test decides what is cut out.
	if (x < 0.25) color = vec4(t.rgb, t.a);
	// Quarter 2: texture alpha as grey, nothing cut out.
	else if (x < 0.5) color = vec4(vec3(t.a), 1.0);
	// Quarter 3: texture colour, nothing cut out.
	else if (x < 0.75) color = vec4(t.rgb, 1.0);
	// Quarter 4: the alpha test value (red), mip level (green), sky light (blue), cut out by the loader.
	else color = vec4(alphaTestRef * 2.0, textureQueryLod(gtexture, texcoord).x / 4.0, lmcoord.y, t.a);
}
