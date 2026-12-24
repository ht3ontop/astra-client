#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

uniform sampler2D Sampler0;

in vec2 local;
in vec4 tint;
flat in vec2 halfSize;
flat in vec2 shape;
// mode > 0: inner border of that width, 0: filled shape,
// -1: glyph from the atlas, -2: soft shadow, -3: soft shadow outside of the shape only
flat in float mode;

out vec4 fragColor;

float roundedBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

void main() {
    float a;
    if (mode > -1.5 && mode < -0.5) {
        a = texture(Sampler0, local).a;
    } else {
        float d = roundedBox(local, halfSize, min(shape.x, min(halfSize.x, halfSize.y)));
        float px = max(length(vec2(dFdx(local.x), dFdy(local.y))) * 0.7071, 0.0001);
        if (mode < -1.5) {
            float t = clamp(0.5 - d / (2.0 * shape.y), 0.0, 1.0);
            a = t * t * (3.0 - 2.0 * t);
            a *= a;
            if (mode < -2.5) a *= clamp(d / px + 0.5, 0.0, 1.0);
        } else {
            a = clamp(0.5 - d / px, 0.0, 1.0);
            if (mode > 0.0) a *= clamp(0.5 + (d + mode) / px, 0.0, 1.0);
        }
    }
    fragColor = vec4(tint.rgb, tint.a * a) * ColorModulator;
}
