#version 150

// Distant Horizons' far depth with everything over a height made empty sky (client/FarLand).

uniform sampler2D FarSampler;
uniform mat4 FarToWorld; // the far land's screen to the world round the camera
uniform float CutFrom;   // the height, from the camera

in vec2 texCoord;

out vec4 fragColor;

void main() {
    float far = texture(FarSampler, texCoord).r;
    vec4 p = FarToWorld * vec4(vec3(texCoord, far) * 2.0 - 1.0, 1.0);
    gl_FragDepth = p.y / p.w >= CutFrom ? 1.0 : far;
    fragColor = vec4(0.0);
}
