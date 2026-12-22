#version 150

// Writes the depth of Distant Horizons' far land into the game's own, where no loaded chunk was drawn (client/FarLand).

uniform sampler2D FarSampler;  // the far land's depth, with its own near and far planes
uniform sampler2D NearSampler; // a copy of the game's: 1.0 is sky
uniform mat4 FarToNear;        // the far land's screen to the game's

in vec2 texCoord;

out vec4 fragColor;

void main() {
    float far = texture(FarSampler, texCoord).r;
    if (far >= 1.0 || far <= 0.0 || texture(NearSampler, texCoord).r < 1.0) discard;
    vec4 p = FarToNear * vec4(vec3(texCoord, far) * 2.0 - 1.0, 1.0);
    // land past the game's far plane goes just inside it (a step of a 24-bit depth or two)
    gl_FragDepth = clamp(p.z / p.w * 0.5 + 0.5, 0.0, 0.9999998);
    fragColor = vec4(0.0);
}
