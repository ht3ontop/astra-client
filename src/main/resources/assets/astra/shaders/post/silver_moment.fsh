#version 330

// Silver Moment: a wave from the body of the player you killed turns the world silver.
// Params (8 x 1): positions in view space (blocks), the wave radius, the camera, flags.

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;
uniform sampler2D ParamsSampler;

in vec2 texCoord;

out vec4 fragColor;

vec4 px(int i) {
    return texelFetch(ParamsSampler, ivec2(i, 0), 0);
}

float hi(vec4 p) {
    return (floor(p.r * 255.0 + 0.5) * 256.0 + floor(p.g * 255.0 + 0.5)) / 65535.0;
}

float lo(vec4 p) {
    return (floor(p.b * 255.0 + 0.5) * 256.0 + floor(p.a * 255.0 + 0.5)) / 65535.0;
}

float pos(float v) {
    return v * 256.0 - 128.0;
}

void main() {
    vec3 col = texture(InSampler, texCoord).rgb;
    float d = texture(DepthSampler, texCoord).r;
    vec4 p0 = px(0), p1 = px(1), p2 = px(2), p3 = px(3), p4 = px(4), p5 = px(5), p6 = px(6), p7 = px(7);
    vec3 victim = vec3(pos(hi(p0)), pos(lo(p0)), pos(hi(p1)));
    float R = lo(p1) * 128.0 - 8.0;
    vec3 feet = vec3(pos(hi(p2)), pos(lo(p2)), pos(hi(p3)));
    vec3 head = vec3(pos(lo(p3)), pos(hi(p4)), pos(lo(p4)));
    float tanX = hi(p5) * 8.0;
    float tanY = lo(p5) * 8.0;
    float far = hi(p6) * 4096.0;
    float near = lo(p6);
    float E = p7.r;
    bool third = p7.g > 0.5;
    float flags = floor(p7.a * 255.0 + 0.5);
    bool reversed = flags >= 128.0;
    bool late = mod(flags, 128.0) >= 64.0;

    bool sky;
    float lin;
    if (reversed) {
        sky = d <= 0.0000001;
        lin = near * far / (d * (far - near) + near);
    } else {
        sky = d >= 0.99999;
        lin = 2.0 * near * far / (far + near - (2.0 * d - 1.0) * (far - near));
    }

    vec2 ndc = texCoord * 2.0 - 1.0;
    vec3 v = vec3(ndc.x * tanX * lin, ndc.y * tanY * lin, -lin);
    float D = sky ? 40.0 + (1.0 - texCoord.y) * 6.0 : length(v - victim);
    float sk = sky ? 1.0 : 0.0;

    // You keep your colours: the hand (very close, only when there is no depth) and, in third person, your body.
    float keep = 0.0;
    if (late && !sky && lin < 1.2) {
        keep = 1.0;
    }
    if (third && !sky) {
        // A standing cylinder round you (not the ground under your feet).
        vec3 ab = head + (head - feet) * 0.12 - feet;
        vec3 ap = v - feet;
        float t = dot(ap, ab) / max(dot(ab, ab), 1e-4);
        float r = length(ap - ab * t);
        keep = max(keep, (1.0 - smoothstep(0.5, 0.65, r)) * smoothstep(0.015, 0.04, t) * (1.0 - smoothstep(1.0, 1.06, t)));
    }

    float k = (1.0 - smoothstep(R - 0.3 - sk * 2.8, R, D)) * (1.0 - keep);
    float l = dot(col, vec3(0.3, 0.59, 0.11));
    vec3 silver = pow(vec3(l), vec3(1.25)) * vec3(1.02, 1.08, 1.2) * 1.12;
    col = mix(col, silver, k * 0.97);
    float e = smoothstep(R - 0.7, R - 0.06, D) * (1.0 - smoothstep(R - 0.06, R + 0.1, D));
    col += (1.0 - sk) * (1.0 - keep) * e * E * vec3(0.62, 0.68, 0.8);
    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
