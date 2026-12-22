#version 150

// The End's sky, worked out per pixel from the direction looked in alone, so it is truly round: the colour runs with the
// height over the horizon, and the grain is noise in space cut by the unit sphere. No texture lies on a surface, so there
// is no face, edge or corner to see.

uniform vec3 SkyColor;
uniform vec3 HazeColor; // the fog, which the sky melts into at the horizon and is under it
uniform vec2 Haze;      // how strongly it does, and how high that reaches (radians)
uniform float Darken;   // how much darker the zenith is
uniform float Grain;

in vec3 direction;

out vec4 fragColor;

const float GRAIN_UP = 0.245; // the grain is at full strength this high (radians); at the horizon the sky is the plain fog

// Turned off the axes, so the noise's own lattice never lines up with the world's (each octave turns once more).
const mat3 TURN = mat3(0.00, 0.80, 0.60, -0.80, 0.36, -0.48, -0.60, -0.48, 0.64);

float hash(ivec3 p) {
    uvec3 q = uvec3(p) * uvec3(1597334673u, 3812015801u, 2798796415u);
    uint n = (q.x ^ q.y ^ q.z) * 1597334673u;
    n = (n ^ (n >> 15u)) * 2246822519u;
    return float((n ^ (n >> 13u)) >> 8u) / 16777215.0;
}

float noise(vec3 p) {
    ivec3 i = ivec3(floor(p));
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    vec4 near = vec4(hash(i), hash(i + ivec3(1, 0, 0)), hash(i + ivec3(0, 1, 0)), hash(i + ivec3(1, 1, 0)));
    vec4 far = vec4(hash(i + ivec3(0, 0, 1)), hash(i + ivec3(1, 0, 1)), hash(i + ivec3(0, 1, 1)), hash(i + ivec3(1, 1, 1)));
    vec4 z = mix(near, far, f.z);
    vec2 y = mix(z.xy, z.zw, f.y);
    return mix(y.x, y.y, f.x);
}

void main() {
    vec3 d = normalize(direction);
    float elev = asin(clamp(d.y, -1.0, 1.0)), up = max(d.y, 0.0);

    vec3 sky = SkyColor * (1.0 - Darken * up);
    float haze = elev <= 0.0 ? 1.0 : Haze.x * (1.0 - smoothstep(0.0, Haze.y, elev));
    vec3 color = mix(sky, HazeColor, haze);

    float grain = Grain * smoothstep(0.0, GRAIN_UP, elev);
    if (grain > 0.001) {
        vec3 p = TURN * d;
        float cloud = 0.5 * noise(p * 8.0);
        p = TURN * p;
        cloud += 0.3 * noise(p * 16.0 + 37.0);
        p = TURN * p;
        cloud += 0.2 * noise(p * 32.0 + 71.0);
        p = TURN * p;
        float speckle = noise(p * 260.0) - 0.5;
        color *= 1.0 - grain * (0.38 * (1.0 - cloud) - 0.12 * speckle);
    }
    // under one step of an 8-bit colour, so the slow dark gradient shows no rings
    float dither = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(color + dither / 255.0, 1.0);
}
