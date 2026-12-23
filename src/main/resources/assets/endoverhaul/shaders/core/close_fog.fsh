#version 150

// Our own close fog laid over a shader pack's finished frame (client/CloseFog).

uniform sampler2D DiffuseSampler; // a copy of the frame
uniform sampler2D DepthSampler;   // and of its depth: 1.0 is sky
uniform mat4 InverseMat;          // screen to camera-relative world
uniform vec3 AirColor;
uniform vec2 AirFog;              // the fog's start and end
uniform float Amount;             // how much of it shows, over the land as over the sky

uniform float Water;               // eyes under water: how far its colour turns to AirColor; else -1
uniform float Hush;                // in the deep under Bliss: how far its hot pink light turns to AirColor, near by too

in vec2 texCoord;

out vec4 fragColor;

const vec3 LUMA = vec3(0.299, 0.587, 0.114);

float shine(vec3 c) {
    return max(c.r, max(c.g, c.b));
}

void main() {
    vec3 c = texture(DiffuseSampler, texCoord).rgb;
    float depth = texture(DepthSampler, texCoord).r;
    // motes and other lights that float before the sky leave no depth: what shines brighter than any sky stays
    float light = smoothstep(0.72, 0.92, shine(c));
    // but a pack's whole sky may flash (Bliss's magenta lightning): a light is small, and brighter than what is round it
    if (light > 0.0) {
        float round = 0.0;
        vec2 wide = vec2(0.045 * float(textureSize(DiffuseSampler, 0).y) / float(textureSize(DiffuseSampler, 0).x), 0.045);
        for (int i = 0; i < 8; i++) round += shine(texture(DiffuseSampler, texCoord + vec2(cos(float(i) * 0.785398), sin(float(i) * 0.785398)) * wide).rgb);
        light *= smoothstep(0.08, 0.3, shine(c) - round / 8.0);
    }
    vec3 hazed = AirColor * min(1.0, dot(c, LUMA) / max(dot(AirColor, LUMA), 0.001));
    // Bliss's sky flashes magenta, and its light lies on near water and rock in the deep, where no such sky is seen
    // (crying obsidian and violet lights are bluer, so they stay)
    float pink = smoothstep(0.2, 0.45, (min(c.r, c.b) - c.g) / max(shine(c), 0.001)) * smoothstep(0.7, 0.85, c.r / max(c.b, 0.001));
    c = mix(c, hazed, Hush * pink);
    if (Water >= 0.0) {
        // the pack's water has its own fog, and looks through its own faces: only its colour becomes the End's, evenly
        fragColor = vec4(mix(c, hazed, Amount * Water * (1.0 - light)), 1.0);
    } else if (depth >= 0.9999999) {
        fragColor = vec4(AirColor, Amount * (1.0 - light));
    } else { // no bare return: Veil's rewrite of our shaders fails on one
        vec4 p = InverseMat * vec4(vec3(texCoord, depth) * 2.0 - 1.0, 1.0);
        vec3 at = p.xyz / p.w;
        float dist = max(length(at.xz), abs(at.y)); // as the game's own terrain fog
        // the pack has hazed far rock with its own sky's colour (purple, brown): the haze takes our air's colour, no brighter than it
        c = mix(c, hazed, Amount * (1.0 - light) * smoothstep(0.05, 0.45, dist / AirFog.y));
        fragColor = vec4(mix(c, AirColor, Amount * clamp((dist - AirFog.x) / (AirFog.y - AirFog.x), 0.0, 1.0)), 1.0);
    }
}
