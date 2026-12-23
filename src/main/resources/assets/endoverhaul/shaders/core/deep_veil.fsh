#version 150

// The fog veil over the deep layer: a flat bank of navy fog between two heights, worked out per pixel from how much of
// its height lies between the camera and what the pixel shows (so a level view through it stays clear). It thickens smoothly with depth, so it draws no line across a
// pillar that stands through it (the flat sheets it replaces each did).

uniform sampler2D DepthSampler; // a copy of the frame's depth
uniform mat4 InverseMat;        // screen to camera-relative world
uniform vec2 Slab;              // the bank's lower and upper face, from the camera
uniform float Density;          // optical depth per block of height crossed
uniform int Samples;
uniform vec3 VeilColor;
uniform vec3 AirColor;          // the air's fog, which the bank melts into with distance
uniform vec3 AirFog;            // that fog's start and end, and how far the bank reaches
uniform float FarReach;         // how far it reaches over land past that (Distant Horizons')

in vec2 texCoord;

out vec4 fragColor;

void main() {
    float seenDepth = texture(DepthSampler, texCoord).r;
    vec4 p = InverseMat * vec4(vec3(texCoord, seenDepth) * 2.0 - 1.0, 1.0);
    vec3 seen = p.xyz / p.w;
    float len = length(seen);
    float rise = seen.y / len;
    // the part of the ray inside the bank
    float from = 0.0, to = min(len, AirFog.z);
    // Past the loaded chunks it lies only over what stands in it, and never over the open air: there it would be a dark band
    // along the horizon.
    bool far = FarReach > AirFog.z && len > AirFog.z && seenDepth < 0.9999999;
    if (far) to = min(len, FarReach);
    if (abs(rise) < 1.0e-5) discard; // a level ray crosses no height
    float a = Slab.x / rise, b = Slab.y / rise;
    from = max(from, min(a, b));
    to = min(to, max(a, b));
    if (to <= from) discard;

    float dt = (to - from) / float(Samples), depth = Density * dt * abs(rise);
    vec3 light = vec3(0.0);
    float through = 1.0;
    for (int i = 0; i < Samples; i++) {
        float f = clamp((from + dt * (float(i) + 0.5) - AirFog.x) / (AirFog.y - AirFog.x), 0.0, 1.0);
        float thick = far ? 1.0 : 1.0 - f * f; // on its own line: Veil's rewrite of our shaders loses brackets round a ?:
        float keep = exp(-depth * thick);
        light += through * (1.0 - keep) * mix(VeilColor, AirColor, f);
        through *= keep;
    }
    fragColor = vec4(light, 1.0 - through); // premultiplied
}
