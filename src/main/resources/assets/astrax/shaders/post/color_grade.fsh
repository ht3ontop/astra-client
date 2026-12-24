#version 330

// Farben des Spielbilds: Farbton drehen, Saettigung, Helligkeit, Kontrast (Werte in einer 1x1-Textur).

uniform sampler2D InSampler;
uniform sampler2D ParamsSampler;

in vec2 texCoord;

out vec4 fragColor;

vec3 rgb2hsv(vec3 c) {
    vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
    vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
    vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));
    float d = q.x - min(q.w, q.y);
    float e = 1.0e-10;
    return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
}

vec3 hsv2rgb(vec3 c) {
    vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
    vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
    return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
}

void main() {
    vec3 col = texture(InSampler, texCoord).rgb;
    vec4 p = texture(ParamsSampler, vec2(0.5, 0.5));
    float hue = (p.r * 2.0 - 1.0) * 0.5;
    float sat = p.g * 2.0;
    float bri = p.b * 2.0;
    float con = p.a * 2.0;
    if (abs(hue) > 0.002) {
        vec3 h = rgb2hsv(col);
        h.x = fract(h.x + hue);
        col = hsv2rgb(h);
    }
    float l = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(vec3(l), col, sat);
    col *= bri;
    col = (col - 0.5) * con + 0.5;
    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}