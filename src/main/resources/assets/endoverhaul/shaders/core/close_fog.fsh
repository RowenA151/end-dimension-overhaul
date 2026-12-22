#version 150

// Our own close fog laid over a shader pack's finished frame (client/CloseFog).

uniform sampler2D DiffuseSampler; // a copy of the frame
uniform sampler2D DepthSampler;   // and of its depth: 1.0 is sky
uniform mat4 InverseMat;          // screen to camera-relative world
uniform vec3 AirColor;
uniform vec2 AirFog;              // the fog's start and end
uniform vec2 Amount;              // how much of it shows: over the land, over the sky

uniform float Water;               // eyes under water: how far its colour turns to AirColor; else -1

in vec2 texCoord;

out vec4 fragColor;

const vec3 LUMA = vec3(0.299, 0.587, 0.114);

void main() {
    vec3 c = texture(DiffuseSampler, texCoord).rgb;
    float depth = texture(DepthSampler, texCoord).r;
    // motes and other lights that float before the sky leave no depth: what shines brighter than any sky stays
    float light = smoothstep(0.72, 0.92, max(c.r, max(c.g, c.b)));
    vec3 hazed = AirColor * min(1.0, dot(c, LUMA) / max(dot(AirColor, LUMA), 0.001));
    if (Water >= 0.0) {
        // the pack's water has its own fog, and looks through its own faces: only its colour becomes the End's, evenly
        fragColor = vec4(mix(c, hazed, Amount.y * Water * (1.0 - light)), 1.0);
        return;
    }
    if (depth >= 0.9999999) {
        fragColor = vec4(AirColor, Amount.y * (1.0 - light));
        return;
    }
    vec4 p = InverseMat * vec4(vec3(texCoord, depth) * 2.0 - 1.0, 1.0);
    vec3 at = p.xyz / p.w;
    float dist = max(length(at.xz), abs(at.y)); // as the game's own terrain fog
    // the pack has hazed far rock with its own sky's colour (purple, brown): the haze takes our air's colour, no brighter than it
    c = mix(c, hazed, Amount.y * (1.0 - light) * smoothstep(0.05, 0.45, dist / AirFog.y));
    fragColor = vec4(mix(c, AirColor, Amount.x * clamp((dist - AirFog.x) / (AirFog.y - AirFog.x), 0.0, 1.0)), 1.0);
}
