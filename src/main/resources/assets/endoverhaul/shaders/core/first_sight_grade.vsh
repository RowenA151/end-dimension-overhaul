#version 150

// First-sight's violet grade (client/FirstSightClient): one quad over the whole screen, Position in 0..1.

in vec3 Position;

out vec2 texCoord;

void main() {
    gl_Position = vec4(Position.xy * 2.0 - 1.0, 0.0, 1.0);
    texCoord = Position.xy;
}
