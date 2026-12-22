#version 150

// Stretches the depth of a world a shader pack drew small, into the lower left of the frame, over all of it (client/PackScale).

uniform sampler2D Small;
uniform float Scale;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    gl_FragDepth = texelFetch(Small, ivec2(gl_FragCoord.xy * Scale), 0).r;
    fragColor = vec4(0.0);
}
