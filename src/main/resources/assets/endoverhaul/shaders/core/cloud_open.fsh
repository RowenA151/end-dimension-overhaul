#version 150

// Takes land that the fog has begun to hide out of the depth the storm clouds are drawn against (client/CloudLight): they
// are drawn behind it too, and cloud_layer lets them show there by as much as the fog hides of the land.

uniform sampler2D SolidDepth; // the world's depth without the clouds
uniform mat4 InverseMat;      // screen to camera-relative world
uniform vec4 Lost;            // the fog's start and end, 1 for a cylinder of it (0: a ball), and how much of it counts

in vec2 texCoord;

out vec4 fragColor;

void main() {
    float depth = texture(SolidDepth, texCoord).r;
    if (depth >= 1.0) discard;
    vec4 p = InverseMat * vec4(vec3(texCoord, depth) * 2.0 - 1.0, 1.0);
    vec3 at = p.xyz / p.w;
    float d = Lost.z > 0.5 ? max(length(at.xz), abs(at.y)) : length(at);
    if (Lost.w * smoothstep(Lost.x, Lost.y, d) < 0.004) discard;
    gl_FragDepth = 1.0;
    fragColor = vec4(0.0);
}
