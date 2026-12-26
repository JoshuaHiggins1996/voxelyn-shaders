#version 330 compatibility
// Diagnostic pack 3: the depth data and camera values a pack's later passes receive.
uniform sampler2D colortex0;
uniform sampler2D depthtex0;
uniform sampler2D depthtex1;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferProjection;
uniform float near;
uniform float far;
uniform float viewWidth;
uniform float viewHeight;
uniform float aspectRatio;
in vec2 uv;
layout(location = 0) out vec4 color;
void main() {
	vec2 p = gl_FragCoord.xy / vec2(viewWidth, viewHeight);
	float d0 = texture(depthtex0, uv).r;
	float d1 = texture(depthtex1, uv).r;
	vec4 v = gbufferProjectionInverse * vec4(uv * 2.0 - 1.0, d0 * 2.0 - 1.0, 1.0);
	float viewZ = -v.z / v.w;
	float lin = (2.0 * near) / (far + near - (d0 * 2.0 - 1.0) * (far - near));
	if (p.x < 0.25) color = vec4(vec3(fract(d0 * 400.0)), 1.0);
	else if (p.x < 0.5) color = vec4(vec3(fract(viewZ / 4.0)), 1.0);
	else if (p.x < 0.75) color = vec4(vec3(fract(lin * 40.0)), 1.0);
	else color = vec4(vec3(fract(d1 * 400.0)), 1.0);
	// Bottom strip: constants. near, far, the projection's scale terms and its depth terms.
	if (p.y < 0.08) {
		if (p.x < 0.125) color = vec4(near * 4.0, far / 1024.0, aspectRatio / 4.0, 1.0);
		else if (p.x < 0.25) color = vec4(gbufferProjection[0][0] / 4.0, gbufferProjection[1][1] / 4.0, 0.0, 1.0);
		else if (p.x < 0.375) color = vec4(-gbufferProjection[2][2] / 2.0, -gbufferProjection[3][2] * 2.0, -gbufferProjection[2][3], 1.0);
		else if (p.x < 0.5) color = vec4(fract(-gbufferProjection[3][2] * 100.0), fract(-gbufferProjection[2][2] * 1000.0), 0.0, 1.0);
	}
}
