#version 150

// The light and shade on the Hanging Waters' faces, in one pass: premultiplied, so the light adds and the shade covers.

uniform sampler2D Sampler0; // the ripples
uniform vec4 Shade;         // the shade's colour and strength
uniform float Glow;
uniform float FogReach;

in vec3 seen;
in vec2 uvNear;
in vec2 uvFar;
flat in float side;

out vec4 fragColor;

void main() {
    float dist = length(seen), clear = 1.0 - dist / FogReach;
    if (clear <= 0.0) discard;
    // the shade lies only on a face turned to the eye
    float shade = seen.y * side < 0.0 ? Shade.a * clear : 0.0;
    // seen almost edge-on the thin lines would only shimmer: they fade there
    float lit = Glow * clear * clear * min(1.0, abs(seen.y) / dist * 5.0);
    vec3 light = (texture(Sampler0, uvNear).rgb + texture(Sampler0, uvFar).rgb) * lit;
    fragColor = vec4(Shade.rgb * shade + light, shade);
}
