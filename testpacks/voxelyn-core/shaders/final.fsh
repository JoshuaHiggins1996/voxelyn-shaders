#version 330 compatibility

uniform sampler2D colortex0;

in vec2 texcoord;

layout(location = 0) out vec4 color;

void main() {
	// A blue band down the left edge shows the pack's final pass ran.
	color = texture(colortex0, texcoord);
	if (texcoord.x < 0.03) color.rgb = vec3(0.0, 0.3, 1.0);
}
