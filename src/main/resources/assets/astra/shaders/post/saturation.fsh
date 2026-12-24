#version 330

uniform sampler2D InSampler;

in vec2 texCoord;

layout(std140) uniform SaturationConfig {
    float Saturation;
};

out vec4 fragColor;

// Color Saturation: mix every pixel between its grey value and a stronger version of its colour.
void main() {
    vec3 c = texture(InSampler, texCoord).rgb;
    float grey = dot(c, vec3(0.2126, 0.7152, 0.0722));
    fragColor = vec4(clamp(mix(vec3(grey), c, Saturation), 0.0, 1.0), 1.0);
}
