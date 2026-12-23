#version 150

// Only writes a layer's depth (client/WaitingLight): the depth test then keeps whichever is nearer.

uniform sampler2D DepthSampler;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    gl_FragDepth = texture(DepthSampler, texCoord).r;
    fragColor = vec4(0.0);
}
