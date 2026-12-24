#version 150

#moj_import <endoverhaul:lost_land.glsl>

// Lays the storm clouds' layer over the world (client/CloudLight): many see-through boxes add up in it to
// how thick the cloud is, each in the light its place in the cloud gets; here folds between heaps are deepened, the cloud
// fades with distance and is soft where it meets the land.

uniform sampler2D CloudSampler; // the layer: colour times coverage, coverage
uniform sampler2D CloudDepth;   // and its depth
uniform sampler2D SolidDepth;   // the world's depth without the clouds
uniform vec2 Focal;             // blocks at one block's distance to a share of the screen
uniform float Opacity;
uniform float Body;             // coverage from here on is solid cloud
uniform vec3 Relief;            // how far round (blocks), how dark a fold is, how light a crest is
uniform vec4 Billow;            // how much lighter and darker patches of a cloud are; the camera's place, for them to stay put
uniform vec3 Crest;             // the crests' light
uniform float Air;              // blocks to where a third of a cloud is left; 0: no haze
uniform float Contact;          // blocks before the land over which it thins; 0: cut off sharply
uniform vec2 Shows;            // the same for land farther off, in the sky biomes: islands stay in sight through the storm
uniform vec2 Near;             // what stands nearer than half of this shows through (0: nothing does); how much cloud is left before it

in vec2 texCoord;

out vec4 fragColor;

const int PAIRS = 8;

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
    float depth = texture(CloudDepth, texCoord).r, solid = texture(SolidDepth, texCoord).r;
    bool known = depth < solid; // a cloud too faint to leave a depth has the world's: how far off it is is then not known
    vec3 at = placeAt(texCoord, depth);
    float dist = length(at);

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
    if (!known) shape = 0.0;
    shape *= smoothstep(0.35, 0.9, cloud.a) * smoothstep(8.0, 45.0, dist); // a thin rim has no folds, and round the eye they would be single blocks' edges
    colour *= 1.0 + Relief.y * min(shape, 0.0);
    colour += (Crest - colour) * Relief.z * max(shape, 0.0) * dot(colour, vec3(0.3, 0.59, 0.11));

    // Billows: soft patches in steps of whole blocks, finer ones close by.
    vec3 spot = floor((at + Billow.yzw) * 0.5 + 0.01) * 2.0;
    colour *= 1.0 + Billow.x * (noise(spot / 17.0) + 0.6 * noise(spot / 6.0 + 40.0) * smoothstep(260.0, 60.0, dist));

    float a = min(1.0, cloud.a / Body);
    if (Air > 0.0 && known) a *= exp(-pow(dist / Air, 1.6));
    if (solid < 0.9999999) {
        float land = distanceAt(texCoord, solid);
        // Land the fog has hidden hides no cloud: it stood before them as a hole of the sky's colour.
        float lost = lostAt(texCoord, solid);
        if (Contact > 0.0 && known) a *= mix(smoothstep(0.0, Contact, land - dist), 1.0, lost);
        else if (dist > land) a *= lost;
        if (Near.x > 0.0) a *= mix(Near.y, 1.0, smoothstep(0.5, 1.0, land / Near.x));
        if (Shows.x > 0.0) a *= mix(mix(Shows.y, 1.0, smoothstep(0.5, 1.0, land / Shows.x)), 1.0, lost);
    }
    fragColor = vec4(colour * a, a) * Opacity;
}
