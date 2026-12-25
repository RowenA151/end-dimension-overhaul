#version 150

// The End portal's stars (vanilla's rendertype_end_portal, its colours and layers) in a shape of whole pixels, sixty
// across, that has no edge: toward the outside, and all over as There falls, pixels drop out of it one by one.

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec2 ScreenSize;
uniform float GameTime;
uniform float There;
uniform vec2 Gaze;

in vec2 spot;

out vec4 fragColor;

const vec3[] COLORS = vec3[](
    vec3(0.022087, 0.098399, 0.110818),
    vec3(0.011892, 0.095924, 0.089485),
    vec3(0.027636, 0.101689, 0.100326),
    vec3(0.046564, 0.109883, 0.114838),
    vec3(0.064901, 0.117696, 0.097189),
    vec3(0.063761, 0.086895, 0.123646),
    vec3(0.084817, 0.111994, 0.166380),
    vec3(0.097489, 0.154120, 0.091064),
    vec3(0.106152, 0.131144, 0.195191),
    vec3(0.097721, 0.110188, 0.187229),
    vec3(0.133516, 0.138278, 0.148582),
    vec3(0.070006, 0.243332, 0.235792),
    vec3(0.196766, 0.142899, 0.214696),
    vec3(0.047281, 0.315338, 0.321970),
    vec3(0.204675, 0.390010, 0.302066),
    vec3(0.080955, 0.314821, 0.661491)
);

float hash(vec2 p) {
    vec2 q = fract(p * vec2(0.1031, 0.1030));
    q += dot(q, q.yx + 33.33);
    return fract((q.x + q.y) * q.x * 7.13);
}

// The order in which the pixels of a block of four by four drop out, 0..1.
float order(vec2 cell) {
    vec2 a = mod(cell, 2.0);
    vec2 b = mod(floor(cell / 2.0), 2.0);
    float x = mod(a.x + a.y, 2.0);
    float y = mod(b.x + b.y, 2.0);
    return (x * 8.0 + a.y * 4.0 + y * 2.0 + b.y + 0.5) / 16.0;
}

vec3 portal(vec2 screen) {
    vec3 c = texture(Sampler0, screen).rgb * COLORS[0];
    for (int i = 0; i < 16; i++) {
        float layer = float(i + 1);
        float turn = radians((layer * layer * 4321.0 + layer * 9.0) * 2.0);
        float size = (4.5 - layer / 4.0) * 2.0;
        vec2 p = size * vec2(cos(turn) * screen.x - sin(turn) * screen.y, sin(turn) * screen.x + cos(turn) * screen.y);
        p += vec2(17.0 / layer, (2.0 + layer / 1.5) * GameTime * 1.5);
        c += texture(Sampler1, p * 0.5 + 0.25).rgb * COLORS[i];
    }
    return c;
}

void main() {
    vec2 cell = floor(spot * 30.0);
    vec2 at = cell + 0.5;
    vec2 eye = at - floor(vec2(Gaze.x * 8.0, Gaze.y * 3.0) + 0.5);
    float far = length(eye);
    float high = abs(eye.y);

    float inside = 1.0 - length(at / vec2(29.0, 15.0)) - 0.1 * (hash(at) - 0.5);
    float keep = smoothstep(0.0, 0.62, inside);
    if (far < 10.5) {
        keep = max(keep, 1.0 - 0.75 * smoothstep(8.6, 10.6, far));
    }
    if (keep * There * 1.08 < order(cell) + (1.0 - There) * 0.35 * hash(at + 3.0)) {
        discard;
    }

    vec3 color = portal(gl_FragCoord.xy / ScreenSize) * 0.9;
    if (far < 10.5) {
        float lit = 0.12;
        if (far < 4.5) {
            lit = 1.0;
        } else if (far < 7.0) {
            lit = 0.62;
        } else if (far < 9.0) {
            lit = 0.32;
        }
        color = color * 1.6667 + mix(vec3(0.02, 0.20, 0.24), vec3(0.36, 0.85, 0.74), lit) * lit;
    }
    float slit = 0.0;
    if (high < 3.0) {
        slit = 2.0;
    } else if (high < 6.0) {
        slit = 1.0;
    }
    if (abs(eye.x) < slit + 0.1 && high < 8.0) {
        color = vec3(0.0);
    }
    fragColor = vec4(color, 1.0);
}
