#version 150

// What stands over the origin in the Lattice (client/LatticeMarker): one square on the sky, UV0 -1..1 from its middle.

in vec3 Position;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 spot;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    spot = UV0;
}
