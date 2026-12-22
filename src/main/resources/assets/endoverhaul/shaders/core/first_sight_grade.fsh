#version 150

// First-sight's violet grade (docs/19, docs/20): the look of the mod clash on Rowen's test install. The sky goes deep
// violet (its bright points stay bright), End Stone and other pale yellows go dark olive, chorus, purpur and crystal
// purples go cold teal, and everything else has its shadows pulled toward violet.

uniform sampler2D DiffuseSampler; // a copy of the frame
uniform sampler2D DepthSampler;   // a copy of its depth: 1.0 is sky
uniform float Strength;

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

// 1 at hue centre, 0 past width (hues wrap at 1).
float hueNear(float h, float centre, float width) {
    float d = abs(fract(h - centre + 0.5) - 0.5);
    return 1.0 - smoothstep(width * 0.6, width, d);
}

void main() {
    vec3 c = texture(DiffuseSampler, texCoord).rgb;
    float depth = texture(DepthSampler, texCoord).r;
    float lum = dot(c, vec3(0.299, 0.587, 0.114));
    vec3 g;
    if (depth >= 0.9999999) { // exactly the sky: far land (Distant Horizons') lies just inside the far plane
        // Deep violet whatever the hour: a bright day sky only lifts it a little; the sun, moon and stars stay bright.
        vec3 deep = vec3(0.10, 0.03, 0.22);
        vec3 lit = vec3(0.30, 0.13, 0.56);
        g = mix(deep, lit, smoothstep(0.0, 0.85, lum)) + smoothstep(0.82, 1.0, lum) * vec3(0.7, 0.62, 0.8);
    } else {
        vec3 hsv = rgb2hsv(c);
        float yellow = hueNear(hsv.x, 0.16, 0.085) * smoothstep(0.05, 0.16, hsv.y);
        float purple = hueNear(hsv.x, 0.81, 0.15) * smoothstep(0.04, 0.14, hsv.y);
        vec3 olive = hsv2rgb(vec3(0.17, clamp(hsv.y * 2.0, 0.4, 0.75), hsv.z * 0.45));
        vec3 teal = hsv2rgb(vec3(0.49, clamp(hsv.y * 1.4, 0.35, 0.8), min(1.0, hsv.z * 1.05 + 0.04)));
        vec3 rest = mix(c, vec3(lum) * vec3(0.8, 0.62, 1.05), 0.45);
        g = mix(rest, olive, yellow);
        g = mix(g, teal, purple);
    }
    fragColor = vec4(mix(c, clamp(g, 0.0, 1.0), Strength), 1.0);
}
