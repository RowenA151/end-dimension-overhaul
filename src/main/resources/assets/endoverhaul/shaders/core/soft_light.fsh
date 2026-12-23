#version 150

// Light in the air that fades out before what it would cut into (client/SoftLight).

uniform sampler2D DepthSampler; // the world's, as large as the frame
uniform mat4 ProjMat;
uniform float Soft;             // over how many blocks

in vec4 vertexColor;

out vec4 fragColor;

float away(float depth) {
    // the game puts its view bobbing and the tilt of a hurt player into the projection: undone here, or a tilt puts far things elsewhere
    vec3 z = vec3(ProjMat[0][2], ProjMat[1][2], ProjMat[2][2]), w = vec3(ProjMat[0][3], ProjMat[1][3], ProjMat[2][3]);
    return ProjMat[3][2] / (depth * 2.0 - 1.0 - dot(z, w) / dot(w, w));
}

void main() {
    float behind = texelFetch(DepthSampler, ivec2(gl_FragCoord.xy), 0).r;
    float room = behind >= 1.0 ? 1.0 : clamp((away(behind) - away(gl_FragCoord.z)) / Soft, 0.0, 1.0);
    fragColor = vec4(vertexColor.rgb, vertexColor.a * room * room * (3.0 - 2.0 * room));
}
