#version 150

// The light and shade on the Hanging Waters' faces (client/WaterSheen): the faces are uploaded once and moved here each frame.

in vec3 Position; // from the block the mesh was built round
in vec4 Color;    // red 1: a surface, 0: an underside

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 Offset; // that block, from the camera
uniform vec4 Drift;  // where the two layers of ripples start, in repeats
uniform vec2 Sizes;  // blocks a repeat of each

out vec3 seen;
out vec2 uvNear;
out vec2 uvFar;
flat out float side;

void main() {
    seen = Position + Offset;
    gl_Position = ProjMat * ModelViewMat * vec4(seen, 1.0);
    uvNear = Drift.xy + Position.xz / Sizes.x;
    uvFar = Drift.zw + Position.xz / Sizes.y;
    side = Color.r * 2.0 - 1.0;
}
