#version 150

// Takes out of Distant Horizons' far land all that is under one height or over another: empty sky again (client/FarLand).

uniform sampler2D FarSampler; // a copy of its depth
uniform mat4 FarToWorld;      // the far land's screen to the world round the camera
uniform vec2 Keep;            // the heights between which it stays, from the camera

in vec2 texCoord;

out vec4 fragColor;

void main() {
    float far = texture(FarSampler, texCoord).r;
    vec4 p = FarToWorld * vec4(vec3(texCoord, far) * 2.0 - 1.0, 1.0);
    float y = p.y / p.w;
    if (far >= 1.0 || (y > Keep.x && y < Keep.y)) discard;
    gl_FragDepth = 1.0;
    fragColor = vec4(0.0); // alpha 0: Distant Horizons drew nothing here
}
