#version 150

uniform vec4 ColorModulator;
uniform float Least; // a box fainter than this is not drawn

in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 color = vertexColor * ColorModulator;
    if (color.a < Least) {
        discard;
    }
    fragColor = color;
}
