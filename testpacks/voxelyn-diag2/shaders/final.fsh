#version 330 compatibility
uniform sampler2D colortex0;
uniform sampler2D shadowtex0;
uniform sampler2D shadowcolor0;
uniform float viewWidth;
uniform float viewHeight;
const int shadowMapResolution = 2048;
const float shadowDistance = 96.0;
in vec2 uv;
layout(location = 0) out vec4 color;
void main() {
	color = texture(colortex0, uv);
	// Bottom half: the middle of the shadow map, depth on the left and colour on the right.
	vec2 p = gl_FragCoord.xy / vec2(viewWidth, viewHeight);
	if (p.y < 0.5) {
		vec2 s = vec2(fract(p.x * 2.0), p.y * 2.0);
		s = 0.5 + (s - 0.5) * vec2(0.5, 0.28);
		if (p.x < 0.5) color = vec4(vec3(fract(texture(shadowtex0, s).r * 30.0)), 1.0);
		else color = texture(shadowcolor0, s);
	}
}
