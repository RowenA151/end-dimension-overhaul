#version 150

// The storm deck's boxes (client/DeckMesh, client/BreathSky): uploaded once per rebuild, moved here each frame
// exactly as BreathSky.cube moves them on the CPU.

in vec3 Position; // the box's centre, from where the camera stood at the build
in vec4 Color;    // its lit colour on this face
in vec4 Box;      // half-width, half-height, churn phase, opacity
in float Pull;    // a far wall mass: how far it was pulled in toward the camera (0 for the deck's own)
in vec4 Corner;   // x, y, z side (0 or 2), face + 8 * sprite + 32 * corner

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 DeckOffset;
uniform vec3 WallOffset;
uniform vec3 Churn; // churn, heave phase, swell phase
uniform float Clearing; // blocks: a box this far from the eye or farther is whole, nearer it shrinks, within a quarter of it it is gone (0: only the box the eye is in thins)
uniform float Foot; // the light left at the foot of a side

out vec2 texCoord0;
out vec4 vertexColor;

void main() {
    float r0 = Box.x, phase = Box.z;
    float heave = sin(Churn.y + phase) * Churn.x;
    float swell = 1.0 + 0.5 * Churn.x * sin(Churn.z + phase * 1.7);
    vec3 offset = Pull > 0.0 ? WallOffset * Pull : DeckOffset;
    vec3 c = Position + offset;
    c.y += heave * r0;
    float hx = r0 * swell, hy = Box.y * swell;
    // A box the camera is in (or nearly) thins away.
    float d = length(c);
    float a = Box.w * clamp((d - hx * 0.5) / (hx * 1.2), 0.0, 1.0);
    // It shrinks as the eye comes near: faded instead, it would still hide the boxes behind it that are drawn after it.
    if (Clearing > 0.0) {
        float whole = smoothstep(0.25, 1.0, length(max(abs(c) - vec3(hx, hy, hx), 0.0)) / Clearing);
        hx *= whole;
        hy *= whole;
        a *= min(1.0, whole * 4.0);
    }
    float code = Corner.w + 0.5;
    float face = mod(floor(code), 8.0), sprite = mod(floor(code / 8.0), 4.0), k = floor(code / 32.0);
    // The camera is at the origin: a face shows when the camera is on its outer side.
    bool seen;
    if (face < 0.5) seen = c.y + hy < 0.0;
    else if (face < 1.5) seen = c.y - hy > 0.0;
    else if (face < 2.5) seen = c.x + hx < 0.0;
    else if (face < 3.5) seen = c.x - hx > 0.0;
    else if (face < 4.5) seen = c.z + hx < 0.0;
    else seen = c.z - hx > 0.0;
    if (!seen || a < 0.01) {
        gl_Position = vec4(2.0, 2.0, 2.0, 1.0); // all four corners on one point outside the view: nothing drawn
        texCoord0 = vec2(0.0);
        vertexColor = vec4(0.0);
    } else { // not a bare return: Veil, which rewrites every shader, fails on one and leaves this shader out
        vec3 pos = c + (Corner.xyz - 1.0) * vec3(hx, hy, hx);
        gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
        float u0 = mod(sprite, 2.0) * 0.25, v0 = floor(sprite / 2.0) * 0.5;
        // Three texels inside the puff's soft rim: with it, the ground shows through in dots where two faces meet.
        vec2 rim = vec2(3.0 / 256.0, 3.0 / 128.0);
        texCoord0 = vec2(k > 1.5 ? u0 + 0.25 - rim.x : u0 + rim.x, (k > 0.5 && k < 2.5) ? v0 + rim.y : v0 + 0.5 - rim.y);
        // As a BufferBuilder stores a float opacity: times 255, truncated.
        float light = face > 1.5 && Corner.y < 0.5 ? Foot : 1.0;
        vertexColor = vec4(Color.rgb * light, floor(a * 255.0) / 255.0);
    }
}
