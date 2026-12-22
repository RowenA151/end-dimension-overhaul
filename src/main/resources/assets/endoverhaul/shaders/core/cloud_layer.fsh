#version 150

// Lays the storm clouds' layer over the world (client/CloudLight): the boxes were drawn into it as flat, evenly lit
// faces; here each pixel is lit by the shape round it, fades with distance and is soft where it meets the land.

uniform sampler2D CloudSampler; // the layer: colour times coverage, coverage
uniform sampler2D CloudDepth;   // and its depth
uniform sampler2D SolidDepth;   // the world's depth without the clouds
uniform mat4 InverseMat;        // screen to camera-relative world
uniform vec2 Focal;             // blocks at one block's distance to a share of the screen
uniform float Opacity;
uniform float Body;             // coverage from here on is solid cloud
uniform vec2 Soften;            // how much its boxes run into each other, and over how many blocks
uniform vec3 Relief;            // how far round (blocks), how dark a fold is, how light a crest is
uniform vec4 Billow;            // how much lighter and darker patches of a cloud are; the camera's place, for them to stay put
uniform vec3 Crest;             // the crests' light
uniform float Air;              // blocks to where a third of a cloud is left; 0: no haze
uniform float Contact;          // blocks before the land over which it thins; 0: cut off sharply
uniform vec2 Near;             // what stands nearer than half of this shows through (0: nothing does); how much cloud is left before it
uniform vec4 Lost;              // the fog that hides far land: start, end, 1 for a cylinder of it (0: a ball), how much of it counts

in vec2 texCoord;

out vec4 fragColor;

const int PAIRS = 11;

vec3 placeAt(vec2 uv, float depth) {
    vec4 p = InverseMat * vec4(vec3(uv, depth) * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

float distanceAt(vec2 uv, float depth) {
    return length(placeAt(uv, depth));
}

float hash(vec3 c) {
    c = fract(c * 0.1031);
    c += dot(c, c.zyx + 31.32);
    return fract((c.x + c.y) * c.z);
}

// Smooth between the corners of a grid of cells: -1 .. 1
float noise(vec3 at) {
    vec3 c = floor(at), f = at - c;
    f = f * f * (3.0 - 2.0 * f);
    float low = mix(mix(hash(c), hash(c + vec3(1, 0, 0)), f.x), mix(hash(c + vec3(0, 0, 1)), hash(c + vec3(1, 0, 1)), f.x), f.z);
    c.y += 1.0;
    float high = mix(mix(hash(c), hash(c + vec3(1, 0, 0)), f.x), mix(hash(c + vec3(0, 0, 1)), hash(c + vec3(1, 0, 1)), f.x), f.z);
    return mix(low, high, f.y) * 2.0 - 1.0;
}

void main() {
    vec4 cloud = texture(CloudSampler, texCoord);
    if (cloud.a < 0.004) {
        discard;
    }
    float depth = texture(CloudDepth, texCoord).r;
    vec3 at = placeAt(texCoord, depth);
    float dist = length(at);

    // A box's soft edges leave a crack where two of its faces meet, and the dark inside of the cloud showed through as a
    // thin line: what is much farther than both its close neighbours takes their place.
    vec2 beside = max(Focal * 0.5 / max(dist, 1.0), 1.5 / vec2(textureSize(CloudDepth, 0)));
    vec4 filled = vec4(0.0);
    float covers = 0.0, front = 0.0;
    for (int i = 0; i < 4; i++) {
        vec2 o = vec2(i == 1 ? 0.0 : 1.0, i == 0 ? 0.0 : i == 3 ? -1.0 : 1.0) * beside;
        float da = distanceAt(texCoord + o, texture(CloudDepth, texCoord + o).r), db = distanceAt(texCoord - o, texture(CloudDepth, texCoord - o).r);
        if (max(da, db) < dist - 1.5 && abs(da - db) < 3.0) {
            filled += texture(CloudSampler, texCoord + o) + texture(CloudSampler, texCoord - o);
            front += da + db;
            covers += 2.0;
        }
    }
    if (covers > 0.0) {
        cloud = filled / covers;
        at *= front / covers / dist;
        dist = front / covers;
        if (cloud.a < 0.004) {
            discard;
        }
    }

    // The boxes' edges run into each other where they lie on one cloud: not past its rim, nor into what lies behind it.
    // What lies deeper than most of what is round it is a crack the two neighbours above did not close.
    if (Soften.x > 0.0) {
        vec2 round = min(Focal * Soften.y / max(dist, 1.0), vec2(0.03));
        vec4 sum = cloud * 1.5, over = vec4(0.0);
        float share = 1.5, overs = 0.0, overAt = 0.0;
        for (int i = 0; i < 12; i++) {
            float a = float(i) * 2.39996323 + 0.4, r = sqrt((float(i) + 0.5) / 12.0);
            vec2 uv = texCoord + vec2(cos(a), sin(a)) * r * round;
            vec4 c = texture(CloudSampler, uv);
            if (c.a < 0.004) continue;
            float d = distanceAt(uv, texture(CloudDepth, uv).r), w = (1.2 - r) * smoothstep(3.0 * Soften.y, Soften.y, abs(d - dist));
            sum += c * w;
            share += w;
            if (d < dist - 1.5) {
                over += c;
                overAt += d;
                overs += 1.0;
            }
        }
        if (overs > 7.5) {
            cloud = over / overs;
            at *= overAt / overs / dist;
            dist = overAt / overs;
        } else cloud = mix(cloud, sum / share, Soften.x);
    }
    vec3 colour = cloud.rgb / cloud.a;

    // Folds and crests: on a flat face the depth half way between two opposite neighbours is this pixel's own, however
    // slanted the face is; in a fold it is nearer, on a crest farther.
    float shape = 0.0;
    vec2 reach = min(Focal * Relief.x / max(dist, 1.0), vec2(0.12));
    float turn = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) * 0.7;
    for (int i = 0; i < PAIRS; i++) {
        float a = turn + float(i) * 2.39996323, r = sqrt((float(i) + 0.5) / float(PAIRS));
        vec2 o = vec2(cos(a), sin(a)) * r * reach;
        float da = texture(CloudDepth, texCoord + o).r, db = texture(CloudDepth, texCoord - o).r;
        float gap = (distanceAt(texCoord, 0.5 * (da + db)) - dist) / (Relief.x * r);
        // much nearer: another cloud in front, or this is a crack between two boxes, not a fold
        shape += gap < 0.0 ? max(gap, -1.0) * smoothstep(-2.5, -0.8, gap) : min(gap, 1.0);
    }
    shape /= float(PAIRS);
    colour *= 1.0 + Relief.y * min(shape, 0.0);
    colour += (Crest - colour) * Relief.z * max(shape, 0.0) * dot(colour, vec3(0.3, 0.59, 0.11));

    // Billows: soft patches in steps of whole blocks, finer ones close by.
    vec3 spot = floor((at + Billow.yzw) * 0.5 + 0.01) * 2.0;
    colour *= 1.0 + Billow.x * (noise(spot / 17.0) + 0.6 * noise(spot / 6.0 + 40.0) * smoothstep(260.0, 60.0, dist));

    float a = smoothstep(0.0, Body, cloud.a);
    if (Air > 0.0) a *= exp(-pow(dist / Air, 1.6));
    float solid = Contact > 0.0 || Near.x > 0.0 || Lost.w > 0.0 ? texture(SolidDepth, texCoord).r : 1.0;
    if (solid < 0.9999999) {
        vec3 ground = placeAt(texCoord, solid);
        float land = length(ground);
        // Land the fog has hidden hides no cloud: it stood before them as a hole of the sky's colour.
        float lost = Lost.w * smoothstep(Lost.x, Lost.y, Lost.z > 0.5 ? max(length(ground.xz), abs(ground.y)) : land);
        if (Contact > 0.0) a *= mix(smoothstep(0.0, Contact, land - dist), 1.0, lost);
        else if (dist > land) a *= lost;
        if (Near.x > 0.0) a *= mix(Near.y, 1.0, smoothstep(0.5, 1.0, land / Near.x));
    }
    fragColor = vec4(colour * a, a) * Opacity;
}
