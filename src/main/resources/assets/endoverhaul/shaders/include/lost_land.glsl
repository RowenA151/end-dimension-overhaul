#version 150

// Which land the fog has hidden, for the storm clouds behind it (client/CloudLight; cloud_open and cloud_layer).

uniform mat4 InverseMat;       // screen to camera-relative world
uniform vec4 Lost;             // the fog's start and end, 1 for a cylinder of it (0: a ball), and how thick it gets (0: hides nothing)
uniform float AirCurve;        // over Distant Horizons' land the End's air stands in for the fog, and this is its curve (far_air); 0: plain fog
uniform sampler2D FarSampler;  // that land's own depth: past the game's far plane the game's tells no distance
uniform mat4 FarToWorld;

vec3 placeAt(vec2 uv, float depth) {
    vec4 p = InverseMat * vec4(vec3(uv, depth) * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

// How much of a cloud behind the land at this depth shows: none until the fog hides more than half of the land.
float lostAt(vec2 uv, float depth) {
    if (Lost.w <= 0.0) return 0.0;
    vec3 at = placeAt(uv, depth);
    float d = Lost.z > 0.5 ? max(length(at.xz), abs(at.y)) : length(at), hidden;
    if (AirCurve > 0.0) {
        float far = depth > 0.999999 ? texture(FarSampler, uv).r : 1.0;
        if (far > 0.0 && far < 1.0) {
            vec4 p = FarToWorld * vec4(vec3(uv, far) * 2.0 - 1.0, 1.0);
            d = length(p.xyz / p.w);
        }
        hidden = (1.0 - exp(-AirCurve * pow(clamp((d - Lost.x) / (Lost.y - Lost.x), 0.0, 1.0), 1.5))) / (1.0 - exp(-AirCurve));
    } else hidden = smoothstep(Lost.x, Lost.y, d);
    return smoothstep(0.55, 0.95, Lost.w * hidden);
}
