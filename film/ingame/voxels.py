#!/usr/bin/env python3
"""Rethinking Voxels (by gri573, on Complementary by EminGT) for the film stage: its traced lamp light, with our key light and without its own End (beams, purple fog and stars).

  python3 film/ingame/voxels.py [high] [rethinking-voxels.zip] [NAME=VALUE ...]   makes run-film/shaderpacks/voxels-film (high: voxels-high, its settings turned up); then pack='voxels-film' in a film

Only this recipe is ours. The pack and what comes out of it stay on this computer: its license allows no edited copies to be passed on."""
import hashlib, os, re, shutil, sys, urllib.request, zipfile

HERE = os.path.dirname(os.path.abspath(__file__)); PACKS = os.path.abspath(f'{HERE}/../../run-film/shaderpacks')
URL = 'https://cdn.modrinth.com/data/kmwfVOoi/versions/cpD4esk9/rethinking-voxels_r0.1-beta9.zip'

# what the player picks in the pack's menu; the desktop can take more, the cloud less
MENU = dict(SHADOW_QUALITY=4, shadowDistance='96.0', ENTITY_SHADOWS_DEFINE=1, SSAO_QUALI_DEFINE=3, DETAIL_QUALITY=3, VX_VOL_SIZE=1, VOXEL_DETAIL_AMOUNT=7, GI_SAMPLE_COUNT=13, BLOCKLIGHT_RESOLUTION=1,
            GI_AMBIENT_MIN='0.90', VBL_END_MULT='0.1', COLORED_LIGHT_FOG_I='0.15', LIGHT_COLOR_SATURATION='0.6', T_SATURATION='1.15', WORLD_BLUR=0,
            CLOUD_STYLE_DEFINE=50)  # no clouds of its own: in the Overworld the Better Clouds mod draws them

# "high": as far as its settings go for one graphics card of 12 GB and pictures that may take a second each
HIGH = dict(SHADOW_QUALITY=5, shadowDistance='128.0', VX_VOL_SIZE=2, RT_STEPS=100, GI_STRENGTH=2, GI_AMBIENT_MIN='0.60')
HIGH_ON = ('GENERATED_NORMALS', 'COATED_TEXTURES')

STAGE = '''
#ifdef END
    uniform sampler2D stagelight;
    float stageDial(int i) { vec4 c = texelFetch(stagelight, ivec2(i, 0), 0); return dot(floor(c.rgb * 255.0 + 0.5), vec3(65536.0, 256.0, 1.0)) / 16777215.0 * 2048.0 - 1024.0; }
    vec3 stageColor(int i) { return sqrt(max(vec3(stageDial(i), stageDial(i + 1), stageDial(i + 2)), vec3(0.0))); } // this pack counts light in roots
    vec3 stageSky(float up) {
        vec3 c = mix(stageColor(15), stageColor(12), pow(smoothstep(-0.05, 0.85, up), 0.7));
        return mix(c, stageColor(15) * 0.74, smoothstep(0.0, -0.6, up));
    }
    vec3 stageLamps(vec3 feet, vec3 n) { // the director's own two lamps, as in our pack's lib/stage.glsl
        vec3 l = vec3(0.0);
        for (int i = 34; i < 48; i += 7) {
            float far = stageDial(i + 6);
            if (far <= 0.0) continue;
            vec3 d = vec3(stageDial(i), stageDial(i + 1), stageDial(i + 2)) - feet;
            float q = length(d), k = max(1.0 - q / far, 0.0);
            l += vec3(stageDial(i + 3), stageDial(i + 4), stageDial(i + 5)) * k * k / (1.0 + 0.35 * q * q) * max(dot(n, d / max(q, 0.001)) * 0.85 + 0.15, 0.0);
        }
        return l;
    }
#endif
'''


def main(args):
    src = next((a for a in args if a.endswith('.zip')), None)
    high = 'high' in args
    menu = {**MENU, **(HIGH if high else {}), **dict(a.split('=', 1) for a in args if '=' in a)}
    if not src:
        src = f'{PACKS}/rethinking-voxels.zip'
        if not os.path.exists(src): os.makedirs(PACKS, exist_ok=True); urllib.request.urlretrieve(URL, src + '.part'); os.replace(src + '.part', src)
    out = f'{PACKS}/voxels-' + ('high' if high else 'film')
    shutil.rmtree(out, ignore_errors=True)
    with zipfile.ZipFile(src) as z: z.extractall(out)

    def edit(path, *changes):
        path = f'{out}/shaders/{path}'
        s = open(path, encoding='utf-8').read()
        for old, new in changes:
            s, n = re.subn(old, lambda m: m.expand(new) if '\\' in new else new, s)
            if not n: sys.exit(f'{path}: nothing there like {old!r}: another version of the pack?')
        open(path, 'w', encoding='utf-8', newline='\n').write(s)

    edit('lib/common.glsl',
         (r'\n *const vec3 endSkyColor = [^\n]*', '\n' + STAGE + '    #define endSkyColor stageColor(15)\n'),
         (r'(LIGHTSHAFT_QUALI > 0 && defined OVERWORLD && SHADOW_QUALITY > -1) \|\| defined END', r'\1'),
         *((rf'(#define {k}) \S+( *//\[)' if not k == 'shadowDistance' else r'(const float shadowDistance =) [\d.]+(;)', rf'\g<1> {v}\2') for k, v in menu.items()),
         *((rf'//(#define {k}\b)', r'\1') for k in HIGH_ON if high))
    edit('lib/materials/materialMethods/reflections.glsl', (r'\(endSkyColor \+ 0\.4 \* DrawEnderBeams\(RVdotU, playerPos\)\)', 'stageSky(RVdotU)'))
    edit('program/composite.glsl', (r'(SHADOW_QUALITY >= 1 && defined OVERWORLD) \|\| defined END', r'\1'))
    # the light stands where the shadow map looks from, and the director turns that
    edit('lib/util/commonFunctions.glsl', (r'float ang = 0\.0;\s*return normalize\(\(gbufferModelView \* vec4\(vec3\(0\.0, sunRotationData \* 2000\.0\), 1\.0\)\)\.xyz\);',
                                           'return normalize(mat3(gbufferModelView) * vec3(shadowModelView[0][2], shadowModelView[1][2], shadowModelView[2][2]));'))
    edit('lib/colors/lightAndAmbientColors.glsl', (r'vec3 endLightColor = [^;]*;\s*float endLightBalancer[^;]*;\s*vec3 lightColor[^;]*;\s*vec3 ambientColor[^;]*;',
                                                   # light that bounces twice as strongly turns pale End Stone white unless less of it comes in
                                                   f'vec3 lightColor = {.95 if high else 1.6} * pow(stageColor(0), vec3(1.4)) * stageDial(21);\n        vec3 ambientColor = {1 if high else 1.35} * stageColor(3) * stageDial(21);'))
    edit('lib/lighting/mainLighting.glsl', (r'NdotLM = sqrt3\(NdotLM\);', ''),
         # the rim behind and the soft light beside the camera, on bodies
         (r'(vec3 sceneLighting = lightColorM \* shadowMult \+ ambientColorM \* ambientMult;)', r'''\1
    #if defined END && defined GBUFFERS_ENTITIES
        sceneLighting = sqrt(pow2(sceneLighting) + pow2(stageColor(22)) * pow(max0(dot(normalM, normalize(vec3(0.0, 0.0, -1.0) + 0.55 * upVec))), 1.5) + vec3(1.6 * stageDial(25)) * max0(dot(normalM, normalize(vec3(0.0, 0.0, 1.0) + 0.35 * upVec))));
    #endif'''),
         (r'(vec3 finalDiffuse = pow2\(directionShade \* vanillaAO\) \* \(blockLighting) \+', r'''#ifdef END
        blockLighting += stageLamps(playerPos, worldGeoNormal);
    #endif
    \1 +'''))
    edit('program/deferred1.glsl', (r'color\.rgb = endSkyColor;\s*color\.rgb \+= GetEnderStars\(viewPos\.xyz, VdotU\);', 'color.rgb = stageSky(VdotU) + GetEnderStars(viewPos.xyz, VdotU) * stageDial(33);'),
         (r'(waterRefColor = color;\s*#endif\s*)(DoFog\(color, skyFade, lViewPos, playerPos, VdotU, VdotS, dither\);)', r'''\1\2
        #ifdef END
            color = mix(color, stageSky(VdotU * 0.35), 1.0 - exp(-max0(lViewPos - stageDial(19)) * stageDial(18)));
        #endif'''))
    with open(f'{out}/shaders/shaders.properties', 'a', newline='\n') as f: f.write('\ncustomTexture.stagelight=endfilm:stagelight\n')
    with open(f'{out}/recipe.txt', 'w') as f: f.write(hashlib.md5(open(src, 'rb').read() + open(__file__, 'rb').read()).hexdigest() + f' {menu}')
    print(out)


if __name__ == '__main__': main(sys.argv[1:])
