#version 150

// The End's air over near and far land alike (client/FarLand): with distance everything turns into the very sky behind it,
// as abyss_sky draws it, so no island ends in a hard edge and none stands crisp a thousand blocks out.

uniform sampler2D FarSampler;  // Distant Horizons' depth, with its own near and far planes
uniform sampler2D NearSampler; // the game's, before the far land was written into it: 1.0 is sky
uniform mat4 FarToWorld;       // each one's screen to the world round the camera
uniform mat4 NearToWorld;
uniform vec3 SkyColor;         // as in abyss_sky
uniform vec3 HazeColor;
uniform vec2 Haze;
uniform float Darken;
uniform float Grain;
uniform vec2 Glow;
uniform float Strength;
uniform vec3 Air;              // where it starts, where all is sky, and how fast it thickens between

uniform vec4 Shut;             // a fog of ours that closes in as well (a storm's, a grove's): its start, its end, 1 for a cylinder of it, how much of it counts (0: none)

in vec2 texCoord;

out vec4 fragColor;

const vec2 LIT = vec2(0.608, 0.794);
const float GRAIN_UP = 0.245;

vec3 skyAt(vec3 d) {
    float elev = asin(clamp(d.y, -1.0, 1.0));
    float in_ = smoothstep(0.0, GRAIN_UP, elev);
    float haze = mix(1.0, Haze.x, in_) * (1.0 - smoothstep(0.0, Haze.y, elev));
    float side = max(dot(d.xz, LIT), 0.0);
    vec3 glow = HazeColor * Glow.x * side * side * in_ * (1.0 - smoothstep(0.0, Glow.y, elev));
    return (mix(SkyColor * (1.0 - Darken * max(d.y, 0.0)), HazeColor, haze) + glow) * (1.0 - Grain * in_ * 0.19); // the grain's mean
}

void main() {
    float near = texture(NearSampler, texCoord).r, far = texture(FarSampler, texCoord).r;
    vec4 p;
    if (near < 1.0) p = NearToWorld * vec4(vec3(texCoord, near) * 2.0 - 1.0, 1.0);
    else if (far > 0.0 && far < 1.0) p = FarToWorld * vec4(vec3(texCoord, far) * 2.0 - 1.0, 1.0);
    else discard;
    vec3 seen = p.xyz / p.w;
    float d = length(seen), x = clamp((d - Air.x) / (Air.y - Air.x), 0.0, 1.0);
    float a = Strength * (1.0 - exp(-Air.z * pow(x, 1.5))) / (1.0 - exp(-Air.z));
    if (Shut.w > 0.0) { // its fog has made the land one flat colour, but the sky over it still shows: into that sky with it
        float way = Shut.z > 0.5 ? max(length(seen.xz), abs(seen.y)) : d, hid = smoothstep(Shut.x, Shut.y, way);
        a = max(a, Shut.w * hid * hid);
    }
    if (a <= 0.0) discard;
    float dither = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(skyAt(seen / d) + dither / 255.0, a);
}
