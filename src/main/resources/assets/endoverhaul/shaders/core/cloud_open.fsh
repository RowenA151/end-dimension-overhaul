#version 150

#moj_import <endoverhaul:lost_land.glsl>

// Takes land that the fog has mostly hidden out of the depth the storm clouds are drawn against (client/CloudLight): they
// are drawn behind it too, and cloud_layer lets them show there by as much as the land is lost.

uniform sampler2D SolidDepth; // the world's depth without the clouds

in vec2 texCoord;

out vec4 fragColor;

void main() {
    float depth = texture(SolidDepth, texCoord).r;
    if (depth >= 1.0 || lostAt(texCoord, depth) < 0.004) discard;
    gl_FragDepth = 1.0;
    fragColor = vec4(0.0);
}
