#version 150

// Which land the fog has hidden, for the storm clouds behind it (client/CloudLight; cloud_open and cloud_layer).

uniform mat4 InverseMat;       // screen to camera-relative world
uniform vec4 Lost;             // the fog's start and end, 1 for a cylinder of it (0: a ball), and how thick it gets (0: hides nothing)
uniform vec3 Shut;             // over Distant Horizons' land a fog of ours may close in as well (a storm's): its start, its end, 1 for a cylinder; end 0: none does
uniform float AirCurve;        // over Distant Horizons' land the End's air stands in for the fog, and this is its curve (far_air); 0: plain fog
uniform float AirMost;         // how much that air hides at the most
uniform sampler2D FarSampler;  // that land's own depth: past the game's far plane the game's tells no distance
uniform mat4 FarToWorld;

vec3 placeAt(vec2 uv, float depth) {
    vec4 p = InverseMat * vec4(vec3(uv, depth) * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

float fogWay(vec3 at, float cylinder) {
    return cylinder > 0.5 ? max(length(at.xz), abs(at.y)) : length(at);
}

// How much of a cloud behind the land at this depth shows: none until the fog hides more than half of the land.
float lostAt(vec2 uv, float depth) {
    if (Lost.w <= 0.0) return 0.0;
    vec3 at = placeAt(uv, depth);
    float d = fogWay(at, Lost.z), hidden;
    if (AirCurve > 0.0) {
        float far = depth > 0.999999 ? texture(FarSampler, uv).r : 1.0;
        if (far > 0.0 && far < 1.0) {
            vec4 p = FarToWorld * vec4(vec3(uv, far) * 2.0 - 1.0, 1.0);
            at = p.xyz / p.w;
            d = length(at);
        }
        hidden = AirMost * (1.0 - exp(-AirCurve * pow(clamp((d - Lost.x) / (Lost.y - Lost.x), 0.0, 1.0), 1.5))) / (1.0 - exp(-AirCurve));
        if (Shut.y > Shut.x) hidden = max(hidden, smoothstep(Shut.x, Shut.y, fogWay(at, Shut.z)));
    } else hidden = smoothstep(Lost.x, Lost.y, d);
    return smoothstep(0.55, 0.95, Lost.w * hidden);
}
