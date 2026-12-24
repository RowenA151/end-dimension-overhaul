// The bestiary's trailers: each creature on its own small set, shot like a film. A trailer plays by itself and loops;
// dragging swings the camera round. This file is the stage (sets, camera, particles, lights, sound cues); the trailers
// themselves are in trailers.<area>.js, one trailer(id, {...}) each. Scene ids are 'trailer_<creature id>'.
//
// trailer(id, {title, dur, biome, amb, key, fog:[near,far], set(X), upd(t, X, dt), shots, cues, caps, still})
//   shots: [t0, {on, a:[az, el, dist], b:[az, el, dist], fov, dy}]  az 0 looks at the set from +z; a moves to b until the next shot
//   say:   [t0, speaker, name, line, seconds] a line of the First: heard in their own voice (scripts/book-voices.py), its meaning in italics
//   more:  [{dur, set(X), upd(t, X, dt), shots, cues, caps, say, slow, uses:X => [creatures]}, ...]  further chapters after a dip to black, each on its own
//          clock from 0 (X.lt); see chapters()
//   cues:  [t0, X => ...]  one-shot events: X.emit (particles), X.flash (light), X.shake, X.snd (sound)
//   caps:  [t0, 'text']    '' clears it
{
const W = window.WK, {TH, C, V3, SC, RM, hn, rng, ss, seg, kf, M, bx, blk, isBlk, VB, atmos, skyBg, person, itemModel, btex} = W;
const rad = TH.MathUtils.degToRad, cl = (x, a=0, b=1) => Math.max(a, Math.min(b, x)), lerp = (a, b, u) => a + (b - a)*u;
const OPEN = /plant|flower|_fan|coral$|breathbloom|carpet|cluster|_bud|rod$|chain|lantern|fronds|vine|sprout|limb|slab|stairs|wall|tendril$|sac$|nest$|cocoon|litter$|puff$|crystal$|crystal_(tip|drop)$|torch|ladder|egg|joint|well$|stormglass|star$|glass|heart$|kelp|web|vein|dripstone/;
// a block that hides what is behind it: a whole cube, by its own model, whose six pictures have no holes; OPEN is for names without a model
const WHOLE = {}, solid = b => WHOLE[b] ?? (WHOLE[b] = (() => { if (!isBlk(b)) return !OPEN.test(b); const on = new Set(); for (const e of window.BLK.blocks[b].e) if (!e.rot && e.f.every(v => v === 0) && e.to.every(v => v === 16)) for (const d in e.fc){ const u = W.bcanvas(e.fc[d].t).userData || {}; if (!u.cut && !u.soft) on.add(d); } return on.size === 6; })());

// ---------- sound: off until the reader turns it on; one trailer plays at a time ----------
let AC = null, live = null, on = false; const BUF = {};
const packs = {}, pack = f => packs[f] = packs[f] || fetch(f).then(r => r.json()); // sounds.json holds every cue as base64 mp3, voices.json what the First say; each is fetched the first time it is wanted
// one sound or bed: from its own small pack where the book has one (SOUND_AT, more/places.js), else out of the whole file
const from = (n, key, all) => { const at = window.SOUND_AT || {}, a = at[key] || at.small; return (a ? pack(a.split('#')[0]).catch(() => ({})) : Promise.resolve({})).then(p => p[n] || pack(all).then(q => q[n])); };
const bytes = b => { const s = atob(b), a = new Uint8Array(s.length); for (let i=0;i<s.length;i++) a[i] = s.charCodeAt(i); return a.buffer; };
const buf = n => BUF[n] || (BUF[n] = (n.startsWith('voice/') ? pack('voices.json').then(p => p[n]) : from(n, n.split('/')[0], 'sounds.json')).then(d => new Promise((ok, no) => AC.decodeAudioData(bytes(d), ok, no))).catch(() => null));
const marks = () => document.querySelectorAll('[data-act=sound]').forEach(b => { const v = b.closest('figure').querySelector('.v3d')?._v, me = on && v && v.S === live; b.setAttribute('aria-pressed', me); b.textContent = me ? 'Sound on' : 'Sound'; });
// ---------- filmed trailers: the same trailer, filmed with the player and the game's own mobs on Fresh Moves and Fresh Animations ----------
// (scripts/book-film-trailer.js). The packs may be shown in a film but not handed on, so the page gets the film and never their files:
// uploaded beside the book (/_blob/<id>, a version of the book holds only 256 MiB), or films/<id>.mp4 where no address is given.
// The film lies over the live scene and takes its clock, so the timeline, keys, sound and full screen work alike; if it can't load, the live scene plays.
const FILMS = {peeled:'/_blob/ff13698716c919ec9495d66c2b752784', onlooker:'/_blob/6c7e6ae23d7441c5f8d07a1fd95ab4eb', custodian:'/_blob/29e91a7b12627e698edd8b6643f2463f', lith:'/_blob/5d322fe1579c321cbc2b2aaf8fe69b7f', 'shellless-shulker':'/_blob/e4351b477ace8ab3974633bf432bacb4', 'wyrm-shadow':'/_blob/75c05af1cc65ded2a72036433db94b61', enderman:'/_blob/10743d60440fe2f69e4048cbfd719560', shulker:'/_blob/09a67fb7cbc9a11235c3eb25086da402', meetings:'/_blob/65ca8ad45d116654142824aa1a7f0c4a'}; // the ones with an Enderman, a shulker or a cat in them
const REELS = new Map(); // whole films in memory, the last two: many hosts can't start a film from its middle, so the slider needs all of it
async function reel(id, e){
  if (REELS.has(id)) return REELS.get(id); const ctl = new AbortController(), gone = setInterval(() => { if (!e.isConnected) ctl.abort(); }, 700);
  try { const r = await fetch(FILMS[id] || `films/${id}.mp4`, {signal:ctl.signal}); if (!r.ok) return null; const u = URL.createObjectURL(new Blob([await r.arrayBuffer()], {type:'video/mp4'})); REELS.set(id, u);
    for (const [k, b] of REELS) if (REELS.size > 2 && k !== id){ URL.revokeObjectURL(b); REELS.delete(k); } return u; } catch (x) { return null; } finally { clearInterval(gone); }
}
function tape(S, v, id){
  if (window.REEL || window.FILMING) return; if (S.tape){ S.tape.pause(); S.tape = null; Object.assign(S.film, S.real.film); S.dark = S.real.dark; S.redo = true; } S.real = S.real || {film:{...S.film}, dark:S.dark};
  const e = document.createElement('video'); e.className = 'tape'; e.muted = e.defaultMuted = true; e.playsInline = true; e.setAttribute('playsinline', ''); e.preload = 'auto'; e.style.opacity = 0; v.cv.after(e);
  e.addEventListener('loadeddata', () => { if (S.tape || !e.isConnected || !(e.duration > 1)) return; hush(S); S.film.dur = e.duration; S.film.cam = () => ({p:V3(0,1,9), t:V3()}); S.dark = null; e.currentTime = Math.min(S.ft, e.duration - .1); S.tape = e; e.style.opacity = 1; v.el.classList.add('taped'); window.WORLD.mount(v.el); });
  // a host that won't play a film from memory gets it the plain way
  const ways = [FILMS[id] || `films/${id}.mp4`], plain = () => { const u = e.isConnected && ways.shift(); if (u) e.src = u; else e.remove(); };
  e.addEventListener('error', plain); setTimeout(() => reel(id, e).then(u => { if (u && e.isConnected) e.src = u; else plain(); }), 400);
  const w = setInterval(() => { if (!e.isConnected) return clearInterval(w); if (S.tape === e && !e.paused && performance.now() - S.rolled > 500) e.pause(); }, 400); // out of sight: stop
}
function roll(S){
  const e = S.tape; S.rolled = performance.now(); if (on && live !== S && !window.WORLD.views().some(v => v.S === live)){ live = S; marks(); } e.muted = !(on && live === S);
  if (S.ft >= e.duration - .02 || e.ended){ if (S.playing || S.ft > e.duration){ S.ft = 0; S.redo = true; } }
  if (S.redo || Math.abs(S.ft - e.currentTime) > (S.playing ? .4 : .05)){ if (!e.seeking || S.redo){ e.currentTime = S.ft; S.redo = false; } }
  else if (S.playing && !e.seeking) S.ft = e.currentTime;
  if (S.playing === e.paused){ if (S.playing) e.play().catch(() => {}); else e.pause(); }
}
// ---------- restart button and timeline, along the bottom of every trailer (they go to full screen with it) ----------
const css = document.createElement('style'); css.textContent = `
.tbar{position:absolute;left:0;right:0;bottom:0;z-index:2;display:flex;align-items:center;gap:10px;padding:14px 10px 4px;background:linear-gradient(transparent,rgba(10,6,18,.78));color:#f4efff;font:500 13px/1 "Pixelify Sans",sans-serif}
.tbar button{font:inherit;min-height:40px;padding:0 10px;border-radius:7px;border:1px solid #6a5a7a;background:rgba(20,12,32,.62);color:inherit;cursor:pointer}
.tbar input{flex:1;min-width:0;height:40px;margin:0;accent-color:#b98cff;cursor:pointer;touch-action:none}
.tbar .tc{color:inherit;font-size:13px;min-width:5.6em;text-align:right}
.v3d .capt.tongue{font-style:italic}.v3d .tape{position:absolute;inset:0;width:100%;height:100%;object-fit:cover;pointer-events:none}.v3d.taped .capt,.v3d.taped .ttl{display:none}
.f3.trailer .v3d .capt{bottom:60px}.f3.trailer .v3d .ttl{bottom:max(26%,112px)}`; document.head.appendChild(css);
// arrow keys on the timeline: listened for ahead of the full-screen view, which keeps keys to itself
addEventListener('keydown', e => { const d = e.target.nudge && {ArrowRight:2, ArrowUp:2, ArrowLeft:-2, ArrowDown:-2, PageUp:10, PageDown:-10, Home:-1e4, End:1e4}[e.key]; if (d){ e.preventDefault(); e.stopPropagation(); e.target.nudge(d); } }, true);
function bar(S, v){
  const el = document.createElement('div'), F = S.film; el.className = 'tbar';
  el.innerHTML = '<button type="button">Restart</button><input type="range" min="0" max="1000" step="1" value="0" aria-label="Timeline"><span class="tc"></span>'; v.el.appendChild(el);
  const [b, sk, tc] = el.children; let held = null; v.tc = tc; v.sk = {set value(x){ if (held === null) sk.value = x; }}; // the view moves the handle, except while it is held
  const show = () => { v.dirty = true; window.WORLD.mount(v.el); };
  const grab = () => { if (held === null){ held = S.playing; S.playing = false; } }, drop = () => { if (held !== null){ S.playing = held; held = null; show(); } };
  b.addEventListener('click', e => { e.stopPropagation(); hush(S); S.redo = true; S.ft = 0; S.playing = true; show(); });
  sk.addEventListener('pointerdown', grab); for (const n of ['pointerup', 'pointercancel', 'change', 'blur']) sk.addEventListener(n, drop);
  sk.addEventListener('input', e => { e.stopPropagation(); S.ft = sk.value/1000*F.dur; show(); });
  sk.nudge = d => { S.ft = Math.max(0, Math.min(F.dur - .1, S.ft + d)); show(); };
}
window.TRAILER = {
  sound(S){
    if (on && live === S){ on = false; marks(); return; }
    AC = AC || new (window.AudioContext || window.webkitAudioContext)(); if (AC.state === 'suspended') AC.resume();
    on = true; live = S; if (S.tape) S.tape.muted = false; else (S.sounds || []).concat([1,2,3,4,5].map(k => 'player/step' + k)).forEach(buf); marks();
  }};
// the last thing before the speaker: a limiter, so that a roar on top of a blow doesn't crackle
let OUT = null; const out = () => OUT || (OUT = AC.createDynamicsCompressor(), OUT.threshold.value = -7, OUT.knee.value = 4, OUT.ratio.value = 16, OUT.attack.value = .002, OUT.release.value = .18, OUT.connect(AC.destination), OUT);
function play(S, n, vol=1, rate=1){
  if (!on) return;
  if (live !== S){ if (window.WORLD.views().some(v => v.S === live)) return; live = S; marks(); } // the page was turned: the next trailer takes over
  buf(n).then(b => { if (!b || !on) return; const s = AC.createBufferSource(), g = AC.createGain(); s.buffer = b; s.playbackRate.value = rate; g.gain.value = vol*.8*((window.SOUND_LEVEL || {})[S.reel] || 1); s.connect(g); g.connect(out()); s.start(); NOW.set(s, S); s.onended = () => NOW.delete(s); });
}
// the air of the place: each biome's own bed from the mod, looped under a trailer for as long as it plays (book/beds.json, scripts/book-sounds.py)
const BEDS = {end_wastes:'wastes', chorus_grove:'domain', bone_shoals:'bones', crystal_shelf:'shelf', crystal_hollow:'crystal_hollow', deep_shelf:'deep', hanging_waters:'waters', void_kelp_forest:'kelp', first_margin:'margin', halo:'halo', high_roost:'roost', starward_shoals:'shoals', moult:'moult', wyrm_cradle:'cradle'}, BED = {};
const air = {n:null, g:null, s:null, at:0}, bedOf = n => BED[n] || (BED[n] = from(n, 'bed-' + n, 'beds.json').then(d => new Promise((ok, no) => AC.decodeAudioData(bytes(d.d), b => ok({b, s:d.s}), no))).catch(() => null));
const still = () => { if (air.g){ const g = air.g, s = air.s; g.gain.setTargetAtTime(0, AC.currentTime, .25); setTimeout(() => s.stop(), 1500); } air.n = air.g = air.s = null; };
function breathe(S, n){
  if (!on || live !== S) return; air.at = performance.now(); if (air.n === n) return; still(); air.n = n;
  bedOf(n).then(q => { if (!q || air.n !== n || air.g || !on) return; const s = AC.createBufferSource(), g = AC.createGain(), pad = (q.b.duration - q.s)/2; s.buffer = q.b; s.loop = true; s.loopStart = pad; s.loopEnd = pad + q.s; g.gain.value = 0; g.gain.setTargetAtTime(1.6, AC.currentTime, .5); s.connect(g); g.connect(out()); s.start(0, pad); air.g = g; air.s = s; });
}
setInterval(() => { if (air.n && (!on || performance.now() - air.at > 450)) still(); }, 200); // paused, or the page was turned
// what a creature sounds like when nothing happens: its ambient call, or for those without one the nearest thing
const CALLS = {'enderman@aberrant':'aberrant/ambient', 'cluster-dragon':'cluster_dragon/murmur', 'wild-dragon':'wild_dragon/murmur', 'sky-dragon':'sky_dragon/murmur', lith:'lith/drift', 'tear-cube':'tear_cube/murmur'}, callOf = id => CALLS[id] || CALLS[id.split('@')[0]] || id.split('@')[0].replace(/-/g, '_') + '/ambient', VANILLA = /^(enderman|endermite|shulker|cat|fox|cod|creeper|armadillo|end-crystal)$/;
const NOW = new Map(), hush = S => NOW.forEach((of, s) => { if (of === S){ s.stop(); NOW.delete(s); } }); // what each trailer is sounding right now, so a jump along its timeline can cut it off

// ---------- the sky: the mod's own dome (shaders/core/abyss_sky.fsh), so it has the same cloudy grain ----------
const SKY_F = `precision highp float; precision highp int;
uniform vec3 SkyColor, HazeColor; uniform vec2 Haze; uniform float Darken, Grain; in vec3 direction; out vec4 fragColor;
const float GRAIN_UP = 0.245;
const mat3 TURN = mat3(0.813019, 0.511292, -0.278534, -0.453759, 0.856168, 0.247141, 0.364833, -0.074543, 0.928084);

float hash(uint n) {
    n *= 1597334673u;
    n = (n ^ (n >> 15u)) * 2246822519u;
    return float((n ^ (n >> 13u)) >> 8u) / 16777215.0;
}

float noise(vec3 p) {
    const uvec3 K = uvec3(1597334673u, 3812015801u, 2798796415u);
    uvec3 a = uvec3(ivec3(floor(p))) * K, b = a + K;
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    vec4 near = vec4(hash(a.x ^ a.y ^ a.z), hash(b.x ^ a.y ^ a.z), hash(a.x ^ b.y ^ a.z), hash(b.x ^ b.y ^ a.z));
    vec4 far = vec4(hash(a.x ^ a.y ^ b.z), hash(b.x ^ a.y ^ b.z), hash(a.x ^ b.y ^ b.z), hash(b.x ^ b.y ^ b.z));
    vec4 z = mix(near, far, f.z);
    vec2 y = mix(z.xy, z.zw, f.y);
    return mix(y.x, y.y, f.x);
}

void main() {
    vec3 d = normalize(direction);
    float elev = asin(clamp(d.y, -1.0, 1.0)), up = max(d.y, 0.0);

    vec3 sky = SkyColor * (1.0 - Darken * up);
    float haze = mix(1.0, Haze.x, smoothstep(0.0, GRAIN_UP, elev)) * (1.0 - smoothstep(0.0, Haze.y, elev));
    vec3 color = mix(sky, HazeColor, haze);

    float grain = Grain * smoothstep(0.0, GRAIN_UP, elev);
    if (grain > 0.001) {
        vec3 p = TURN * d;
        float cloud = 0.5 * noise(p * 16.0);
        p = TURN * p;
        cloud += 0.3 * noise(p * 32.0 + 37.0);
        p = TURN * p;
        cloud += 0.2 * noise(p * 64.0 + 71.0);
        p = TURN * p;
        float speckle = noise(p * 260.0) - 0.5;
        color *= 1.0 - grain * (0.38 * (1.0 - cloud) - 0.12 * speckle);
    }
    float dither = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(color + dither / 255.0, 1.0);
}`;
function dome(s, top, haze){
  if (!W.gl2) return;
  const m = new TH.Mesh(new TH.SphereGeometry(400, 32, 20), new TH.ShaderMaterial({glslVersion:TH.GLSL3, side:TH.BackSide, depthWrite:false, depthTest:false, fog:false, fragmentShader:SKY_F,
    vertexShader:'out vec3 direction; void main(){ direction = position; gl_Position = projectionMatrix*modelViewMatrix*vec4(position, 1.); }',
    uniforms:{SkyColor:{value:new TH.Color(top)}, HazeColor:{value:haze}, Haze:{value:new TH.Vector2(.85, .95)}, Darken:{value:.35}, Grain:{value:1}}}));
  m.renderOrder = -10; m.frustumCulled = false; m.onBeforeRender = (r, sc, cam) => { m.position.copy(cam.position); m.updateMatrixWorld(); m.modelViewMatrix.multiplyMatrices(cam.matrixWorldInverse, m.matrixWorld); }; s.add(m); return m;
}
W.dome = dome;
// ---------- light, as the game has it ----------
// three.js r128 multiplies every light by the shadow in its plain (Lambert) material, so in the key light's shade no lantern, no
// flash and no fill light counted. Here each shadow takes away only the light that casts it. The edge of a shadow is soft.
{
  const L = TH.ShaderLib.lambert, SC = TH.ShaderChunk, cut = (s, a, b) => { if (!s.includes(a)) throw new Error('trailers: three.js has changed: ' + a.slice(0, 40)); return s.replace(a, b); };
  const OWN = ['DIR', 'POINT'], per = f => OWN.map(k => `#if NUM_${k}_LIGHT_SHADOWS > 0\n${f(k)}\n#endif\n`).join(''), own = per(k => `varying vec3 vOwnF${k}, vOwnB${k};`);
  L.vertexShader = cut(own + L.vertexShader, '#include <lights_lambert_vertex>', '#include <lights_lambert_vertex>\n' + per(k => `{ ${k === 'DIR' ? 'getDirectionalDirectLightIrradiance( directionalLights[ 0 ]' : 'getPointDirectLightIrradiance( pointLights[ 0 ]'}, geometry, directLight ); dotNL = dot( geometry.normal, directLight.direction ); vec3 q = PI*directLight.color; vOwnF${k} = saturate( dotNL )*q; vOwnB${k} = saturate( -dotNL )*q; vLightFront -= vOwnF${k};\n#ifdef DOUBLE_SIDED\nvLightBack -= vOwnB${k};\n#endif\n}`));
  L.fragmentShader = cut(own + L.fragmentShader, 'reflectedLight.directDiffuse *= BRDF_Diffuse_Lambert( diffuseColor.rgb ) * getShadowMask();', `reflectedLight.directDiffuse = max( reflectedLight.directDiffuse, vec3( 0. ) );
#ifdef USE_SHADOWMAP
#if NUM_DIR_LIGHT_SHADOWS > 0
  { DirectionalLightShadow q = directionalLightShadows[ 0 ]; reflectedLight.directDiffuse += ( gl_FrontFacing ? vOwnFDIR : vOwnBDIR )*( receiveShadow ? getShadow( directionalShadowMap[ 0 ], q.shadowMapSize, q.shadowBias, q.shadowRadius, vDirectionalShadowCoord[ 0 ] ) : 1. ); }
#endif
#if NUM_POINT_LIGHT_SHADOWS > 0
  { PointLightShadow q = pointLightShadows[ 0 ]; reflectedLight.directDiffuse += ( gl_FrontFacing ? vOwnFPOINT : vOwnBPOINT )*( receiveShadow ? getPointShadow( pointShadowMap[ 0 ], q.shadowMapSize, q.shadowBias, q.shadowRadius, vPointShadowCoord[ 0 ], q.shadowCameraNear, q.shadowCameraFar ) : 1. ); }
#endif
#endif
  reflectedLight.directDiffuse *= BRDF_Diffuse_Lambert( diffuseColor.rgb );
  // light adds up only so far, whatever stands in it: a block next to a lamp in full sun keeps its colours
  { vec3 q = reflectedLight.directDiffuse + reflectedLight.indirectDiffuse; float l = max( q.r, max( q.g, q.b ) )/max( max( diffuseColor.r, max( diffuseColor.g, diffuseColor.b ) ), .02 ); if ( l > 1.1 ){ l = ( 1.1 + .45*( 1. - exp( ( 1.1 - l )/.45 ) ) )/l; reflectedLight.directDiffuse *= l; reflectedLight.indirectDiffuse *= l; } }`);
  const F = SC.shadowmap_pars_fragment, a = F.indexOf('#elif defined( SHADOWMAP_TYPE_PCF_SOFT )'), b = F.indexOf('#elif defined( SHADOWMAP_TYPE_VSM )', a); if (a < 0 || b < 0) throw new Error('trailers: three.js has changed: soft shadows');
  SC.shadowmap_pars_fragment = F.slice(0, a) + `#elif defined( SHADOWMAP_TYPE_PCF_SOFT )
      { vec2 r = shadowRadius/shadowMapSize; float g = fract( 52.9829189*fract( dot( gl_FragCoord.xy, vec2( .06711056, .00583715 ) ) ) )*6.283; shadow = 0.;
        for ( int i = 0; i < 12; i ++ ){ float k = float( i ); shadow += texture2DCompare( shadowMap, shadowCoord.xy + r*sqrt( ( k + .5 )/12. )*vec2( cos( g + k*2.39996 ), sin( g + k*2.39996 ) ), shadowCoord.z ); } shadow /= 12.; }
    ` + F.slice(b);
}
// Blocks that glow light what stands round them, block by block and in their own colour, as the game's block light does: a
// flood from each of them through the open cells of the set, kept in one small 3D picture that every solid material looks up.
// [light level, colour]; a glowing block that isn't named here gets level 7 and the colour of its own bright pixels.
const GLOW = {torch:[14,'#ffb870'], wall_torch:[14,'#ffb870'], soul_wall_torch:[10,'#a9c8ff'], lantern:[15,'#ffc27c'], campfire:[15,'#ffb060'], soul_torch:[10,'#a9c8ff'], soul_lantern:[10,'#a9c8ff'], soul_campfire:[10,'#a9c8ff'], end_rod:[14,'#f4e9ff'], glowstone:[15,'#ffd89a'], sea_lantern:[15,'#d8f0ec'], shroomlight:[15,'#ffb274'], ochre_froglight:[15,'#ffe2a8'],
  verdant_froglight:[15,'#d6f5cf'], pearlescent_froglight:[15,'#f3d9ee'], lava:[15,'#ff9a4a'], beacon:[15,'#d5f6f2'], redstone_lamp:[15,'#ffcb8c'], crying_obsidian:[8,'#9a5cff'], respawn_anchor:[10,'#b06cff'], amethyst_cluster:[5], large_amethyst_bud:[4], glow_lichen:[7], cave_vines_plant:[10,'#ffc070'], spore_blossom:[0], sculk_catalyst:[6],
  end_portal_frame:[1], drift_crystal:[8], shelf_crystal:[7], hoard_crystal:[7], fixed_star:[15,'#e6f3ff'], mote_light:[12], breath_moss:[2], breath_moss_carpet:[2], veined_end_stone:[2], steeped_end_stone:[3], breathing_slate:[3], domain_coral_block:[4], void_tendril:[4], duskcap:[11], breathbloom:[8], stormglass:[8], upfall_crystal:[10], upfall_cluster:[11], wyrm_egg:[3], suspended_end_stone:[2]};
const toneOf = b => { const [, c] = GLOW[b.split('#')[0]] || []; if (c) return new TH.Color(c).lerp(new TH.Color('#ffffff'), .25); const cv = bgeo(b).mat.map.image, d = cv.getContext('2d').getImageData(0, 0, cv.width, cv.height).data, L = []; for (let i=0;i<d.length;i+=4) if (d[i+3] > 100) L.push([d[i]*.3 + d[i+1]*.59 + d[i+2]*.11, d[i], d[i+1], d[i+2]]);
  L.sort((p, q) => q[0] - p[0]); const n = Math.max(1, L.length*.25|0), q = [1,2,3].map(k => L.slice(0, n).reduce((a, p) => a + p[k], 0)/n), m = Math.max(...q, 1); return new TH.Color(...q.map(v => .25 + .75*Math.pow(v/m, 1.5))); }; // a quarter white: the game's own block light has hardly any colour
function flood(cells, solid){
  const src = []; for (const [x, y, z, b] of cells.values()) if (isBlk(b) && bgeo(b).mat.emissiveMap){ const l = (GLOW[b.split('#')[0]] || [7])[0]; if (l > 1) src.push([x, y, z, l, b]); } if (!src.length) return null;
  // parts of a set stand far apart: only the stretches of x with light in them are kept, side by side
  const xs = src.map(q => [q[0] - q[3], q[0] + q[3]]).sort((a, b) => a[0] - b[0]), runs = []; for (const [a, b] of xs){ const r = runs[runs.length-1]; if (r && a <= r[1] + 2) r[1] = Math.max(r[1], b); else runs.push([a, b]); }
  while (runs.length > 8){ let k = 1; for (let i=2;i<runs.length;i++) if (runs[i][0] - runs[i-1][1] < runs[k][0] - runs[k-1][1]) k = i; runs[k-1][1] = runs[k][1]; runs.splice(k, 1); }
  let w = 0; for (const r of runs){ r[0]--; r[1]++; r[2] = w; w += r[1] - r[0] + 1; } const lo = [1,2].map(k => Math.min(...src.map(q => q[k] - q[3])) - 1), h = Math.max(...src.map(q => q[1] + q[3])) + 2 - lo[0], d = Math.max(...src.map(q => q[2] + q[3])) + 2 - lo[1]; if (w*h*d > 6e6 || Math.max(w, h, d) > W.side3) return null;
  const at = (x, y, z) => { const r = runs.find(r => x >= r[0] && x <= r[1]); return r ? x - r[0] + r[2] + w*(y - lo[0] + h*(z - lo[1])) : -1; }, full = new Uint8Array(w*h*d), V = [0,1,2].map(() => new Float32Array(w*h*d));
  for (const [x, y, z] of cells.values()) if (y >= lo[0] && y < lo[0] + h && z >= lo[1] && z < lo[1] + d && solid(x, y, z)){ const i = at(x, y, z); if (i >= 0) full[i] = 1; }
  const step = [1, -1, w, -w, w*h, -w*h], tones = {}; for (let c=0;c<3;c++){ const v = V[c], Q = []; for (const [x, y, z, l, b] of src){ const i = at(x, y, z), k = l*(tones[b] = tones[b] || toneOf(b)).toArray()[c]; if (k > v[i]){ v[i] = k; Q.push(i); } }
    for (let n=0;n<Q.length;n++){ const i = Q[n], k = v[i] - 1; if (k > .5) for (const s of step){ const j = i + s; if (j >= 0 && j < v.length && !full[j] && v[j] < k){ v[j] = k; Q.push(j); } } } }
  // a face looks into the open cell before it, and at an edge a little into the wall beside: walls take what is next to them
  const out = new Uint8Array(w*h*d*4), f = v => Math.pow(v/15, 1.55)*255; for (let i=0;i<full.length;i++) for (let c=0;c<3;c++){ const v = V[c]; let k = v[i]; if (full[i]){ let s = 0, n = 0; for (const q of step){ const j = i + q; if (j >= 0 && j < v.length && v[j] > 0 && !full[j]){ s += v[j]; n++; } } k = Math.max(k*.0, n ? s/n : 0); } out[i*4+c] = f(k); }
  const t = new TH.DataTexture3D(out, w, h, d); t.format = TH.RGBAFormat; t.type = TH.UnsignedByteType; t.minFilter = t.magFilter = TH.LinearFilter; t.unpackAlignment = 1; t.needsUpdate = true;
  return {map:{value:t}, runs:{value:Array.from({length:8}, (_, i) => new TH.Vector3(...(runs[i] || [1e6, 1e6-1, 0])))}, lo:{value:new TH.Vector3(0, lo[0], lo[1])}, size:{value:new TH.Vector3(w, h, d)}, k:{value:1}};
}
// lets a solid material see that light. Materials the whole page shares, or another set has lit, get a copy of their own for this set.
function glowlit(root, G, mine){
  root.traverse(m => { let q = m.material; if (!m.isMesh || !q || !q.isMeshLambertMaterial || q.userData.lit === G) return;
    if (q.userData.pool || q.userData.lit){ if (!mine.has(q)){ const c = q.clone(); c.onBeforeCompile = q.userData.raw || q.onBeforeCompile; c.userData = {...q.userData, pool:false, lit:null, raw:null, lis:false}; mine.set(q, c); } q = m.material = mine.get(q); if (q.userData.lit === G) return; }
    q.userData.lit = G; const was = q.userData.raw = q.onBeforeCompile; q.customProgramCacheKey = () => 'glowlit' + was; q.needsUpdate = true;
    q.onBeforeCompile = (s, r) => { was.call(q, s, r); Object.assign(s.uniforms, {gMap:G.map, gRuns:G.runs, gLo:G.lo, gSize:G.size, gK:G.k});
      s.vertexShader = 'uniform vec3 gRuns[8], gLo, gSize; varying vec4 vGlow;\n' + s.vertexShader.replace('#include <fog_vertex>', `#include <fog_vertex>
        { mat4 gm = modelMatrix;
        #ifdef USE_INSTANCING
          gm = modelMatrix*instanceMatrix;
        #endif
          vec3 p = ( gm*vec4( transformed, 1. ) ).xyz + normalize( mat3( gm )*objectNormal )*.52; vGlow = vec4( 0. );
          for ( int i = 0; i < 8; i ++ ) if ( p.x >= gRuns[i].x - .5 && p.x <= gRuns[i].y + .5 ){ vGlow = vec4( ( p.x - gRuns[i].x + gRuns[i].z + .5 )/gSize.x, ( p.y - gLo.y + 1. )/gSize.y, ( p.z - gLo.z + .5 )/gSize.z, 1. ); break; } }`);
      s.fragmentShader = 'precision highp sampler3D; uniform sampler3D gMap; uniform float gK; varying vec4 vGlow;\n' + s.fragmentShader.replace('#include <lightmap_fragment>', '#include <lightmap_fragment>\nif ( vGlow.w > .99 && all( greaterThan( vGlow.yz, vec2( 0. ) ) ) && all( lessThan( vGlow.yz, vec2( 1. ) ) ) ) reflectedLight.indirectDiffuse += PI*gK*texture( gMap, vGlow.xyz ).rgb;'); }; });
}
// ---------- the lens: a trailer is drawn in high range, then developed like film ----------
// Highlights roll off instead of clipping (a lamp on End Stone stays warm, never lime), what glows spills light, corners
// and bellies are shaded, and what the camera isn't looking at falls out of focus. world.js calls S.paint for each frame;
// where the browser can't (no WebGL 2) it draws the plain way.
const QUAD_V = 'out vec2 uv0; void main(){ uv0 = position.xy*.5 + .5; gl_Position = vec4(position.xy, 0., 1.); }';
const DEPTH_F = 'uniform sampler2D tD; uniform vec2 NF; float dist(vec2 u){ float z = texture(tD, u).r*2. - 1.; return 2.*NF.x*NF.y/(NF.y + NF.x - z*(NF.y - NF.x)); }\n';
const FX = {
  // what is bright enough to glow, at a quarter of the size
  pick:'in vec2 uv0; out vec4 o; uniform sampler2D tA; uniform vec2 px; void main(){ vec3 c = vec3(0.); for (int i=0;i<4;i++){ vec2 d = vec2(i&1, i>>1)*2. - 1.; vec3 q = min(texture(tA, uv0 + d*px).rgb, vec3(6.)); float m = max(q.r, max(q.g, q.b)); c += q*smoothstep(.95, 1.7, m); } o = vec4(c*.25, 1.); }',
  blur:'in vec2 uv0; out vec4 o; uniform sampler2D tA; uniform vec2 dir; void main(){ vec3 c = texture(tA, uv0).rgb*.2; float w = .2; for (int i=1;i<7;i++){ float g = exp(-float(i*i)*.07)*.2; c += (texture(tA, uv0 + dir*float(i)*1.5).rgb + texture(tA, uv0 - dir*float(i)*1.5).rgb)*g; w += 2.*g; } o = vec4(c/w, 1.); }',
  // shade where surfaces meet, from depth alone; half size
  ao:DEPTH_F + `in vec2 uv0; out vec4 o; uniform vec2 px; uniform float K;
    vec3 at(vec2 u){ float d = dist(u); return vec3((u*2. - 1.)*vec2(K*px.y/px.x, K)*d, d); }
    void main(){ vec3 p = at(uv0); if (p.z > 60.){ o = vec4(1.); return; } vec3 a = at(uv0 + vec2(px.x, 0.)) - p, a2 = p - at(uv0 - vec2(px.x, 0.)), b = at(uv0 + vec2(0., px.y)) - p, b2 = p - at(uv0 - vec2(0., px.y));
      if (abs(a2.z) < abs(a.z)) a = a2; if (abs(b2.z) < abs(b.z)) b = b2; vec3 n = normalize(cross(b, a)); if (n.z > 0.) n = -n;
      float r = .55, s = 0., t = fract(52.9829189*fract(dot(gl_FragCoord.xy, vec2(.06711056, .00583715))))*6.283; float sr = min(r/(p.z*K)*.5, .12);
      for (int i=0;i<10;i++){ float f = (float(i) + .5)/10., g = t + float(i)*2.4; vec3 v = at(uv0 + vec2(cos(g)*px.x/px.y, sin(g))*sr*f) - p; float l = length(v); s += max(dot(v/max(l, .001), n) - .12, 0.)*smoothstep(r*1.6, r*.5, l); }
      o = vec4(clamp(1. - s*.2, 0., 1.)); }`,
  // soft focus, half size: a disc of samples, each let in only as far as its own blur reaches
  soft:DEPTH_F + `in vec2 uv0; out vec4 o; uniform sampler2D tA; uniform vec2 px, foc; float coc(float d){ return clamp(foc.y*abs(d - foc.x)/d, 0., 1.); }
    void main(){ float d0 = dist(uv0), c0 = coc(d0); vec3 c = min(texture(tA, uv0).rgb, vec3(4.)); float w = 1., m = c0; float t = fract(52.9829189*fract(dot(gl_FragCoord.xy, vec2(.06711056, .00583715))))*6.283;
      for (int i=0;i<22;i++){ float f = sqrt((float(i) + .5)/22.), g = t*.35 + float(i)*2.39996; vec2 u = uv0 + vec2(cos(g)*px.x/px.y, sin(g))*f*.017; float d = dist(u), k = coc(d); if (d > d0) k = min(k, c0*1.5); float q = smoothstep(f - .25, f + .1, k); c += min(texture(tA, u).rgb, vec3(4.))*q; w += q; m = max(m, d < d0 ? k*q : 0.); }
      o = vec4(c/w, m); }`,
  // Glowing, as the game draws it: a white line round the shape, through whatever stands before it
  edge:'in vec2 uv0; out vec4 o; uniform sampler2D tA; uniform vec2 px; void main(){ float a = texture(tA, uv0).r, m = 0.; for (int i=0;i<12;i++){ float g = float(i)*.5236; m = max(m, texture(tA, uv0 + vec2(cos(g), sin(g))*px).r); } o = vec4(vec3(1.), clamp(m - a, 0., 1.)*.95 + a*.1); }',
  // develop: focus, shade, glow, the film curve, colour, edges, grain
  out:`in vec2 uv0; out vec4 o; uniform sampler2D tA, tB1, tB2, tO, tS; uniform vec2 px; uniform float bloom, grade, time, expo; uniform vec3 tint, lift;
    void main(){ vec2 e = px*2.; vec3 c = texture(tA, uv0).rgb; vec4 s = texture(tS, uv0);
      float ao = (texture(tO, uv0 + e*vec2(-1., -.5)).r + texture(tO, uv0 + e*vec2(.5, -1.)).r + texture(tO, uv0 + e*vec2(1., .5)).r + texture(tO, uv0 + e*vec2(-.5, 1.)).r)*.25;
      c = mix(c, s.rgb, smoothstep(.12, .5, s.a)); float lum = dot(c, vec3(.3, .59, .11)); c *= mix(vec3(1.), mix(vec3(.62, .58, .78)*ao + ao*.2, vec3(1.), ao), 1. - smoothstep(.8, 1.4, lum));
      c += (texture(tB1, uv0).rgb*.5 + texture(tB2, uv0).rgb*.75)*bloom;
      c *= mix(vec3(1.), tint, grade)*expo;
      float gr = c.g - c.r; if (gr > 0. && c.r > c.b) c.g -= gr*(1. - smoothstep(.17, .28, gr/c.g))*.85; // End Stone in blue shade stays stone; real greens are greener than this
      float m = max(c.r, max(c.g, c.b)), k = .62, n = m < k ? m : k + (1. - k)*(1. - exp(-(m - k)/(1. - k)*.85)); c *= n/max(m, 1e-4); c = mix(c, vec3(n), smoothstep(.7, 1.5, m)*.34 + smoothstep(1.5, 4., m)*.41);
      lum = dot(c, vec3(.3, .59, .11)); vec3 cc = mix(c, c*c*(3. - 2.*c), .2*grade); c = mix(vec3(dot(cc, vec3(.3, .59, .11))), cc, 1. + .1*grade); c += lift*(1. - smoothstep(0., .35, lum))*grade;
      vec2 v = (uv0 - vec2(.5, .52))*vec2(1.05, 1.); c *= mix(1., 1. - smoothstep(.3, .92, length(v))*.26, grade);
      c += (fract(sin(dot(gl_FragCoord.xy + time*61., vec2(12.9898, 78.233)))*43758.5453) - .5)*.007*grade; o = vec4(clamp(c, 0., 1.), 1.); }`};
const MASK = new TH.MeshBasicMaterial({color:'#ffffff', fog:false, depthTest:false, depthWrite:false, side:TH.DoubleSide});
let LENS, used = 0, idle = 0; const FR = new Map(), free = f => Object.values(f).forEach(t => { if (t.depthTexture) t.depthTexture.dispose(); t.dispose(); });
// the lens's buffers are big: once no trailer has been drawn for a few seconds they are given back
const rest = () => { if (performance.now() - used < 4000) idle = setTimeout(rest, 4000); else { idle = 0; FR.forEach(free); FR.clear(); } };
function draws(gl){
  const b = gl.createRenderbuffer(), f = gl.createFramebuffer(), n = Math.min(4, gl.getParameter(gl.MAX_SAMPLES)); gl.bindRenderbuffer(gl.RENDERBUFFER, b); gl.renderbufferStorageMultisample(gl.RENDERBUFFER, n, gl.RGBA16F, 8, 8);
  gl.bindFramebuffer(gl.FRAMEBUFFER, f); gl.framebufferRenderbuffer(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.RENDERBUFFER, b); const ok = gl.checkFramebufferStatus(gl.FRAMEBUFFER) === gl.FRAMEBUFFER_COMPLETE;
  gl.bindFramebuffer(gl.FRAMEBUFFER, null); gl.bindRenderbuffer(gl.RENDERBUFFER, null); gl.deleteFramebuffer(f); gl.deleteRenderbuffer(b); return ok; }
function lens(R){
  if (LENS !== undefined) return LENS; const gl = R.getContext();
  if (!R.capabilities.isWebGL2) return LENS = null;
  // some phones can't draw into float pictures, or say they can and then don't: they get the same lens on plain ones, whose brightest lights clip
  const type = (gl.getExtension('EXT_color_buffer_float') || gl.getExtension('EXT_color_buffer_half_float')) && draws(gl) ? TH.HalfFloatType : TH.UnsignedByteType; gl.getExtension('OES_texture_float_linear');
  const s = new TH.Scene(), m = new TH.Mesh(new TH.PlaneGeometry(2, 2)), cam = new TH.OrthographicCamera(-1, 1, 1, -1, 0, 1); m.frustumCulled = false; s.add(m); const M = {};
  for (const n in FX) M[n] = new TH.ShaderMaterial({glslVersion:TH.GLSL3, vertexShader:QUAD_V, fragmentShader:'precision highp float;\n' + FX[n], depthTest:false, depthWrite:false, blending:TH.NoBlending, toneMapped:false,
    uniforms:Object.fromEntries(['tA','tB1','tB2','tO','tS','tD'].map(k => [k, {value:null}]).concat([['px', {value:new TH.Vector2()}], ['dir', {value:new TH.Vector2()}], ['NF', {value:new TH.Vector2()}], ['foc', {value:new TH.Vector2()}], ['K', {value:1}], ['bloom', {value:1}], ['expo', {value:1}], ['grade', {value:1}], ['time', {value:0}], ['tint', {value:new TH.Color()}], ['lift', {value:new TH.Color()}]]))});
  M.edge.blending = TH.NormalBlending; M.edge.transparent = true;
  const U = M; return LENS = {type, run(n, to, set){ const u = U[n].uniforms; for (const k in set) if (Array.isArray(set[k])) u[k].value.set(...set[k]); else if (set[k] && set[k].isColor) u[k].value.copy(set[k]); else u[k].value = set[k]; m.material = U[n]; R.setRenderTarget(to); R.render(s, cam); }};
}
function frames(w, h, type){
  used = performance.now(); if (!idle) idle = setTimeout(rest, 4000);
  const id = w + 'x' + h; let f = FR.get(id); if (f){ FR.delete(id); FR.set(id, f); return f; }
  if (FR.size > 2){ const [k, old] = FR.entries().next().value; free(old); FR.delete(k); }
  const T = (k, o={}) => new TH.WebGLRenderTarget(Math.max(2, w/k|0), Math.max(2, h/k|0), {type, format:TH.RGBAFormat, minFilter:TH.LinearFilter, magFilter:TH.LinearFilter, depthBuffer:false, stencilBuffer:false, ...o});
  const main = new TH.WebGLMultisampleRenderTarget(w, h, {type, format:TH.RGBAFormat, minFilter:TH.LinearFilter, magFilter:TH.LinearFilter, stencilBuffer:false}); main.samples = 4; main.depthTexture = new TH.DepthTexture(w, h, TH.UnsignedIntType);
  f = {main, ao:T(2), soft:T(2), a:T(4), b:T(4), c:T(12), d:T(12)}; FR.set(id, f); return f;
}
function develop(S, o, R, cam, w, h){
  const L = lens(R); if (!L) return false; const f = frames(w, h, L.type), q = S.shot || {}, px = [1/w, 1/h], K = Math.tan(rad(cam.fov)/2), NF = [cam.near, cam.far], tD = f.main.depthTexture, at = q.focus || S.look || V3(), fd = Math.max(.6, cam.position.distanceTo(at));
  R.setRenderTarget(f.main); R.clear(); R.render(S.scene, cam); const tA = f.main.texture;
  L.run('pick', f.a, {tA, px:[2/w, 2/h]}); const bl = (a, b, k) => { L.run('blur', b, {tA:a.texture, dir:[k/a.width, 0]}); L.run('blur', a, {tA:b.texture, dir:[0, k/a.height]}); };
  bl(f.a, f.b, 1); L.run('blur', f.c, {tA:f.a.texture, dir:[1/f.a.width, 0]}); bl(f.c, f.d, 1);
  L.run('ao', f.ao, {tD, NF, px:[2/w, 2/h], K}); const blur = (q.dof ?? o.dof ?? 1)*cl(4/fd, .1, 1)*.17; // the closer the subject, the softer what's behind it; only a little: the blocks' own pixels are the look
  L.run('soft', f.soft, {tA, tD, NF, px:[1/w, 1/h], foc:[fd, blur]});
  L.run('out', null, {tA, tB1:f.a.texture, tB2:f.c.texture, tO:f.ao.texture, tS:f.soft.texture, px, bloom:o.bloom ?? 1, grade:o.grade ?? 1, expo:o.expo ?? 1.14, time:S.X.t % 10, tint:S.tint, lift:S.lift});
  const lit = S.X.mobs.filter(A => A.glowing && A.g.visible && A.ready); if (lit.length){ // A.glowing = true: it has the Glowing effect
    const m = f.mask = f.mask || new TH.WebGLRenderTarget(w, h, {depthBuffer:false, stencilBuffer:false}), on = []; for (const A of lit) A.g.traverse(q => { if (q.isMesh && !q.material.transparent){ q.layers.enable(5); on.push(q); } });
    S.scene.overrideMaterial = MASK; cam.layers.set(5); R.setRenderTarget(m); R.clear(); R.render(S.scene, cam); cam.layers.set(0); S.scene.overrideMaterial = null; on.forEach(q => q.layers.disable(5)); const ac = R.autoClear; R.autoClear = false; L.run('edge', null, {tA:m.texture, px:[2.2*h/620/w, 2.2/620]}); R.autoClear = ac; }
  return true;
}
// ---------- the stage ----------
const AO = [1, .8, .64, .5], SWAY = /_fan|coral$|breathbloom|sprout|tendril|kelp|fern|roots|litter$/;
// a head that wanders on its own while its clip leaves it free: glances, held a moment, then somewhere else
const BUSY = /attack|bite|death|hurt|sleep|rest|roll|curl|swoop|leap|glide|charge|slam|pounce|spit|breath|roar|stare|gaze|shriek|scream|lash|bash|land|eat|feed|drink|graze|dig|burrow|sit|mourn|offer|consider|teleport|blink|swell|burst|windup|stomp|raise|pull|dive|tongue/;
function alive(A, X, i, dt){
  if (!A.ready || !A.g.visible || A.still) return;
  const h = A.bone('head'); if (!h) return;
  const free = BUSY.test(A.cur || '') || Math.abs(A.g.rotation.x) > .5 ? 0 : 1; A.lk = lerp(A.lk || 0, free, 1 - Math.exp(-dt*5));
  if (A.lk < .01) return;
  const beat = 1.7 + hn(i, 3, 9)*1.6, k = Math.floor(X.t/beat + i*.37), r = hn(k, i*7 + 1, 5), r2 = hn(k, i*7 + 2, 6);
  let yw = (r - .5)*1.1, pt = (r2 - .45)*.35;
  // half of the time it looks at whoever is nearest in front of it
  const who = r2 > .42 && X.people.concat(X.mobs).filter(o => o !== A && o.g.visible).map(o => ({o, d:o.g.position.distanceTo(A.g.position)})).filter(q => q.d > .8 && q.d < 11).sort((a, b) => a.d - b.d)[0];
  if (who){ const o = who.o, to = o.g.position.clone(); to.y += o.parts ? 1.5 : (o.h || 1)*o.g.scale.y*.7; A.wpos('head', EY); const y = Math.atan2(to.x - EY.x, to.z - EY.z) - A.g.rotation.y, a = Math.atan2(Math.sin(y), Math.cos(y)); if (Math.abs(a) < 1.7){ yw = cl(a, -.85, .85); pt = cl(Math.atan2(to.y - EY.y, Math.hypot(to.x - EY.x, to.z - EY.z)), -.45, .45); } }
  const e = 1 - Math.exp(-dt*7); A.ly = lerp(A.ly || 0, yw, e); A.lp = lerp(A.lp || 0, pt, e);
  h.rotation.y += A.ly*A.lk; h.rotation.x += A.lp*A.lk;
}
const EY = V3();
// bodies with weight: what trails (tails, long backs) follows the line the body took, a beat behind it bone by bone, and what
// is loose (feelers, whiskers, frills, fins) swings back from every start, stop and knock. Set A.stiff = true to leave one out.
const TRAIL = /^(tail(_\d+|_tip|_fan|_fin)?|body_([2-9]|1\d)|abdomen(_\d+)?)$/, LOOSE = /antenna|feeler|whisker|filament|frill|^ear|orb|lure|stalk|tentacle|tendril|ribbon|streamer|robe|cloth|cape|tassel|shawl|sash|veil|hood_tail|crest|wattle|lash|chain_/, ang = a => Math.atan2(Math.sin(a), Math.cos(a));
const HV = V3(), HA = V3();
function weight(A, i, t, dt, back){
  if (!A.ready || A.stiff) return;
  if (!A.wt){ const b = A.M.bones, tr = Object.keys(b).filter(n => TRAIL.test(n)); A.wt = {tr, lo:Object.keys(b).filter(n => LOOSE.test(n)), h:[], p:V3(), v:V3(), sx:0, sz:0, vx:0, vz:0, j:0}; }
  const w = A.wt, g = A.g, rx = g.rotation.x, ry = g.rotation.y; if (back || !g.visible || dt <= 0 || dt > .15){ w.h.length = 0; w.p.copy(g.position); w.v.set(0,0,0); w.sx = w.sz = w.vx = w.vz = w.j = 0; A.inner.scale.set(1,1,1); return; }
  // a cut in the action (a jump to another place) isn't movement
  if (w.p.distanceTo(g.position) > 60*dt + .6 || (w.h.length && Math.abs(ang(ry - w.h[w.h.length-1][1])) > 12*dt + .5)){ w.h.length = 0; w.p.copy(g.position); w.v.set(0,0,0); }
  w.h.push([t, w.h.length ? w.h[w.h.length-1][1] + ang(ry - w.h[w.h.length-1][1]) : ry, rx]); while (w.h.length > 2 && w.h[1][0] < t - 1.6) w.h.shift();
  if (w.tr.length && !A.onWall){ const at = s => { let k = w.h.length-1; while (k > 0 && w.h[k-1][0] > s) k--; const b = w.h[k], a = w.h[k-1] || b, u = b[0] === a[0] ? 1 : cl((s - a[0])/(b[0] - a[0])); return [lerp(a[1], b[1], u), lerp(a[2], b[2], u)]; };
    const lag = (A.lag ?? .85)/w.tr.length; let q = at(t); w.tr.forEach((n, k) => { const e = at(t - lag*(k+1)), b = A.M.bones[n]; b.rotation.y += cl(e[0] - q[0], -.34, .34); b.rotation.x -= cl(e[1] - q[1], -.3, .3); q = e; }); }
  HV.copy(g.position).sub(w.p).divideScalar(dt); HA.copy(HV).sub(w.v).divideScalar(dt).clampLength(0, 60); w.v.lerp(HV, .6); w.p.copy(g.position);
  const c = Math.cos(-ry), s = Math.sin(-ry), fz = HA.x*-s + HA.z*c, fx = HA.x*c + HA.z*s;
  w.vx += (-w.sx*150 - w.vx*9 + (fz - HA.y*.7)*.5)*dt; w.vz += (-w.sz*150 - w.vz*9 - fx*.5)*dt; w.sx = cl(w.sx + w.vx*dt, -.6, .6); w.sz = cl(w.sz + w.vz*dt, -.6, .6);
  w.lo.forEach((n, k) => { const b = A.M.bones[n], f = .8 + (k%3)*.2, br = Math.sin(t*(1.3 + (k%4)*.23) + k*1.9)*.045; b.rotation.x += w.sx*f + br; b.rotation.z += w.sz*f + br*.6; });
  // a knock runs through the whole body
  if (w.j > .005){ w.j *= Math.exp(-dt*7); const q = w.j*Math.cos((t - w.jt)*26); A.inner.scale.set(1 + q*.1, 1 - q*.13, 1 + q*.1); } else A.inner.scale.set(1,1,1);
}
// players wear Fresh Moves (more/fresh.js); vanilla mobs wear Fresh Animations only in films made on our own machine, never on the live page
// where the game puts an item in a hand: item/handheld for tools, item/generated for the rest, unless the item's model says otherwise
const HANDS = {tool:[[0,-90,55],[0,4,.5],.85], flat:[[0,0,0],[0,3,1],.55]};
function grip(n, left){ const own = window.ITEMS3D && window.ITEMS3D.items[n], [r, t, k] = own && own[1] || HANDS.flat, m = left ? -1 : 1, i = itemModel(n, 1/16), h = new TH.Group();
  new TH.Matrix4().makeRotationX(Math.PI).multiply(new TH.Matrix4().makeRotationX(-Math.PI/2)).multiply(new TH.Matrix4().makeRotationY(Math.PI)).multiply(new TH.Matrix4().makeTranslation(m*(1 + t[0])/16, .125 + t[1]/16, -.625 + t[2]/16))
    .multiply(new TH.Matrix4().makeRotationFromEuler(new TH.Euler(rad(r[0]), m*rad(r[1]), m*rad(r[2]), 'XYZ'))).scale(V3(k, k, k)).decompose(h.position, h.quaternion, h.scale); h.add(i); return i; }
const FILM = () => !!(window.FRESH && window.FRESHRIG);
function stage(id, o){
  const s = new TH.Scene(), bi = window.BLK.biomes[o.biome] || {}, X = {s, mobs:[], people:[], fresh:[], wind:{value:0}, t:0, dt:0};
  const fc = new TH.Color(o.haze || bi.fog_color || '#24606e').multiplyScalar(o.hazeK ?? .55), f = o.fog || [14, 46];
  atmos(s, {biome:o.biome, R:o.motes || 16, n:o.moteN ?? 70, y0:-1, h:12, size:o.moteSize || 2, particle:o.mote, col:o.moteCol});
  s.traverse(m => { if (m.isPoints && m.material.fog === false){ X.stars = m; m.frustumCulled = false; m.onBeforeRender = (r, sc, cam) => { m.position.set(cam.position.x, 0, cam.position.z); m.updateMatrixWorld(); }; /* they stand round the camera, for the parts played far off */ m.material.opacity = .7; m.material.size = 4; } });
  s.background = skyBg(o.top || bi.sky_color || '#09181c', '#' + fc.getHexString()); s.fog = new TH.Fog(fc, f[0], f[1]); if (o.cave !== true) dome(s, new TH.Color(o.top || bi.sky_color || '#09181c').multiplyScalar(1.5), fc);
  s.add(new TH.AmbientLight(o.ambCol || '#b9c4ff', (o.amb ?? .5)*.62));
  s.add(new TH.HemisphereLight(o.skyCol || '#8fb4e8', o.bounce || '#5a4a34', (o.amb ?? .5)*.42)); // sky from above, ground from below
  const key = new TH.DirectionalLight(o.keyCol || '#fff3e0', (o.key ?? .85)*1.42), S0 = o.shadow || 13; key.position.set(...(o.keyAt || [7,15,9])); key.castShadow = true;
  Object.assign(key.shadow.camera, {left:-S0, right:S0, top:S0, bottom:-S0, near:1, far:o.far || 50}); key.shadow.mapSize.set(2048,2048); key.shadow.bias = -.0015; key.shadow.normalBias = .04; key.shadow.radius = (o.soft ?? .1)*1024/S0; s.add(key, key.target);
  const rim = new TH.DirectionalLight(o.rimCol || '#9d86ff', (o.rim ?? .5)*1.9); rim.position.set(-7,5,-9); s.add(rim); const fill = new TH.DirectionalLight(o.fillCol || '#c4b8ff', o.fill ?? .3); s.add(fill, fill.target); X.fill = fill; X.key = key; X.rim = rim; // it follows the camera: always from behind and to one side, so a dark creature keeps its outline
  // blocks: put(x,y,z,id) by cell; y 0 is the layer whose top is the floor. Buried ones are never drawn.
  const cells = new Map(), K = (x,y,z) => ((x + 2048)*1024 + z + 512)*512 + y + 256;
  X.put = (x, y, z, b) => { x = Math.round(x); y = Math.round(y); z = Math.round(z); if (b) cells.set(K(x,y,z), [x,y,z,b]); else cells.delete(K(x,y,z)); };
  X.cell = (x, y, z) => (cells.get(K(x,y,z)) || [])[3];
  X.has = (x, y, z) => cells.has(K(x,y,z));
  X.floor = (x, z) => { for (let y=14; y>-12; y--) if (cells.has(K(Math.round(x),y,Math.round(z)))) return y; return -99; };
  // land(R, top): an island; top(x, z, d) gives {h, b} (its height over the floor and top block) or null for no ground
  X.land = (R, top, o2={}) => { const cx = o2.x || 0, cz = o2.z || 0; for (let x=-R;x<=R;x++) for (let z=-R;z<=R;z++){ const d = Math.hypot(x,z), n = hn(x+cx, z+cz, o2.seed || 3); if (d > R - n*1.6) continue; const r = top(x, z, d, n); if (!r) continue;
    const h = Math.round(r.h || 0), low = Math.round(Math.max(1, (1 - d/R)*(o2.deep || 4) + n*1.5)); for (let y=h; y>=Math.min(0,h)-low; y--) X.put(cx+x, (o2.y||0)+y, cz+z, y === h ? r.b || 'end_stone' : y > h-3 ? 'end_stone' : (o2.core || 'void_slate')); } };
  X.blk = (n, x, y, z, q={}) => { const m = blk(q.g || s, n, x, y, z, q); if (q.rx) m.rotation.x = q.rx; if (q.rz) m.rotation.z = q.rz; return m; };
  // one mesh a block type: buried faces left out, corners shaded where blocks meet (as the game's smooth lighting does),
  // and small plants that sway
  X.build = () => {
    const full = (x,y,z) => { const c = cells.get(K(x,y,z)); return !!c && solid(c[3]); }, by = new Map(), rest = new VB();
    for (const c of cells.values()){ const b = c[3]; if (b === '~') continue; /* solid, but nobody ever sees it (places.js) */ if (!W.isBlk(b)){ rest.add(c[0], c[1]-.5, c[2], b); continue; } if (!by.has(b)) by.set(b, []); by.get(b).push(c); }
    rest.build(s).forEach(m => { m.castShadow = m.receiveShadow = true; });
    for (const [b, list] of by){
      const {geo, mat} = bgeo(b), P = geo.attributes.position.array, N = geo.attributes.normal.array, U = geo.attributes.uv.array, q = P.length/12, pos = [], nor = [], uv = [], col = [], idx = [], lit = !!mat.emissiveMap, sway = SWAY.test(b);
      for (const [x,y,z] of list) for (let f=0;f<q;f++){
        const o = f*12, n = [Math.round(N[o]), Math.round(N[o+1]), Math.round(N[o+2])], ax = n[0] ? 0 : n[1] ? 1 : 2, square = Math.abs(n[0]) + Math.abs(n[1]) + Math.abs(n[2]) === 1 && Math.abs(N[o+ax]) > .99, rim = square && Math.abs(P[o+ax]) > .49;
        if (rim && full(x+n[0], y+n[1], z+n[2])) continue;
        const base = pos.length/3, ao = [];
        for (let k=0;k<4;k++){
          const px = P[o+k*3], py = P[o+k*3+1], pz = P[o+k*3+2]; pos.push(x+px, y-.5+py, z+pz); nor.push(N[o+k*3], N[o+k*3+1], N[o+k*3+2]); uv.push(U[(f*4+k)*2], U[(f*4+k)*2+1]);
          let a = 1;
          if (rim && !lit){ const v = [px,py,pz].map(w => w > .25 ? 1 : w < -.25 ? -1 : 0), t = [0,1,2].filter(w => w !== ax), at = (i1, i2) => { const c = [x+n[0], y+n[1], z+n[2]]; if (i1) c[t[0]] += v[t[0]]; if (i2) c[t[1]] += v[t[1]]; return full(...c) ? 1 : 0; };
            const e1 = at(1,0), e2 = at(0,1), c = at(1,1); a = AO[e1 && e2 ? 3 : e1 + e2 + c]; if (n[1] < 0) a *= .82; }
          else if (!lit && !square && py < 0) a = .72; // a plant's foot sits in shade
          ao.push(a); col.push(a, a, a);
        }
        // split the face along its brighter diagonal, so a dark corner doesn't smear across it
        if (ao[0] + ao[2] >= ao[1] + ao[3]) idx.push(base, base+2, base+1, base, base+3, base+2); else idx.push(base+1, base+3, base+2, base+1, base, base+3);
      }
      if (!idx.length) continue;
      const g = new TH.BufferGeometry(), F = TH.Float32BufferAttribute; g.setAttribute('position', new F(pos,3)); g.setAttribute('normal', new F(nor,3)); g.setAttribute('uv', new F(uv,2)); g.setAttribute('color', new F(col,3)); g.setIndex(idx);
      const m2 = mat.clone(); m2.vertexColors = true; m2.shadowSide = TH.DoubleSide; /* or a wall lit from behind casts its shadow from its own dark face, and light seeps in along every joint */ if (sway) m2.onBeforeCompile = h => { h.uniforms.uT = X.wind; h.vertexShader = 'uniform float uT;\n' + h.vertexShader.replace('#include <begin_vertex>', 'vec3 transformed = vec3(position); float hk = fract(position.y + .5 + 100.); hk = hk < .01 ? 0. : hk; transformed.x += hk*(sin(uT*1.7 + position.x*.9 + position.z*.6)*.07 + sin(uT*3.1 + position.z*1.7)*.025); transformed.z += hk*cos(uT*1.3 + position.x*.7)*.05;'); };
      const m = new TH.Mesh(g, m2); m.castShadow = m.receiveShadow = true; s.add(m);
    } };
  // a creature, and a player; both cast shadows
  X.mob = (mid, q={}) => { const A = W.actor(q.on || s, mid, q); A.kind = mid; X.mobs.push(A); A.seq2 = seqOf(A); A.fly = flyOf(A);
    A.jolt = (k=1) => { const w = A.wt; if (!w) return; w.j = k; w.jt = X.t; w.vx += 5*k; w.vz += (hn(X.t*9|0, 3, 3) - .5)*8*k; };
    A.hurt = k => { if (k > .5 && !A.sore) A.jolt(1); A.sore = k > .5; if (A.mats) A.mats.forEach(m => { m.color.setRGB(1, 1-.62*k, 1-.62*k); }); }; A.tone = c => { if (A.mats) A.mats.forEach(m => m.color.copy(c)); }; if (FILM()) window.FRESHRIG.mob(A, mid, q, X); return A; };
  // a player's own sounds, quieter with distance: a step for every block and a half on solid ground, the swing, the knock of a blow
  const foley = (n, P, v) => { if (!X.mute) X.play(n, v/(1 + EYE.distanceTo(P.g.position)/14), .94 + hn(X.t*20|0, 5, 2)*.12); };
  const steps = (P, step) => { const p = P.g.position, was = P.was, sore = P.pain > .5; if (sore && !P.sore && step) foley('player/knock', P, .7); P.sore = sore; // once a frame, by the last word on it: some parts say 0 first and then 1
    P.was = p.clone(); if (!was || !step || !P.g.visible || P.g.userData.away) return; const d = Math.hypot(p.x - was.x, p.z - was.z), v = d/step; if (v < .4 || v > 9 || Math.abs(p.y - was.y) > .3) return;
    const y = Math.round(p.y); if (Math.abs(p.y - y) > .2) return; const b = X.cell(Math.round(p.x), y, Math.round(p.z)); if (!b || !solid(b) || X.cell(Math.round(p.x), y+1, Math.round(p.z)) === 'water') return;
    P.trod = (P.trod || 0) + d; if (P.trod < 1.5) return; P.trod = 0; foley('player/step' + (/grass|moss|loam|leaves|fronds|dirt/.test(b) ? '_grass' : '') + (1 + (hn(X.t*30|0, 2, 8)*5|0)), P, .5); };
  // and when nothing has sounded for a while, the nearest creature in the picture gives one of its idle calls
  const LOOK = new TH.Frustum(), eye = new TH.PerspectiveCamera(48, 1.45, .1, 90); const idle = t => {
    if (X.mute || t - (X.heard || 0) < 2.2 + hn(X.heard*10|0, 3, 9)*1.2 || cues.some(c => c[0] > t && c[0] < t + .9) || t > o.dur - 1.5) return; eye.position.copy(EYE); eye.lookAt(S.look || EYE); eye.updateMatrixWorld(); LOOK.setFromProjectionMatrix(new TH.Matrix4().multiplyMatrices(eye.projectionMatrix, eye.matrixWorldInverse));
    const A = X.mobs.filter(A => A.g.visible && !A.g.userData.away && !VANILLA.test(A.kind) && !/death|die|dead|sleep|doze/.test(A.cur || '') && LOOK.containsPoint(A.g.position)).map(A => [EYE.distanceTo(A.g.position), A]).filter(q => q[0] < 40).sort((a, b) => a[0] - b[0])[0]; if (!A){ X.heard = t - 1.6; return; }
    const k = hn(t*10|0, 4, 7)*3|0; X.snd(callOf(A[1].kind) + (k ? k + 1 : ''), .6/(1 + A[0]/16), .95 + hn(t*10|0, 1, 6)*.1); };
  X.player = shirt => { const g = person(shirt), P = {g, parts:g.userData.parts}; X.people.push(P); s.add(g); g.traverse(m => { if (m.isMesh){ m.castShadow = true; } });
    const mat = P.parts.body.material; P.hurt = k => { P.pain = k; mat.color.setRGB(1, 1-.62*k, 1-.62*k); };
    P.at = (x, y, z, yaw) => { g.position.set(x, y, z); if (yaw !== undefined) g.rotation.y = yaw; };
    P.walk = (t, k=1) => { g.userData.walk(t, true); for (const n of ['right_leg','left_leg','right_arm','left_arm']) P.parts[n].rotation.x *= k; P.carry(); const b = .05 + Math.cos(t*1.8)*.05; P.parts.right_arm.rotation.z = b; P.parts.left_arm.rotation.z = -b; };
    P.path = (keys, t) => { const p = kf(keys, t), q = kf(keys, t+.12), b = kf(keys, t-.12), d = q.clone().sub(b); d.y = 0; g.position.copy(p); const sp = d.length()/.24; if (sp > .15) g.rotation.y = Math.atan2(d.x, d.z); P.walk(t, cl(sp/3)); return p; };
    P.look = (p, k=1) => { const d = p.clone().sub(g.position), y = Math.atan2(d.x, d.z) - g.rotation.y; const h = P.parts.head, a = cl(Math.atan2(Math.sin(y), Math.cos(y)), -1.1, 1.1)*k, e = cl(-Math.atan2(d.y - 1.6, Math.hypot(d.x, d.z)), -.75, .75)*k; h.rotation.set(e, a, 0, 'YXZ'); if (P.parts.hat) P.parts.hat.rotation.set(e, a, 0, 'YXZ'); };
    P.face = p => { g.rotation.y = Math.atan2(p.x - g.position.x, p.z - g.position.z); };
    // swing(t, t0): the game's own sword swing begun at t0, with the shoulders turning into it; k tones it down
    P.swing = (t, t0, k=1) => { const u = (t - t0)/.34; if (u <= 0 || u >= 1) return; if (P.swung !== t0 && u < .5) foley('player/swing', P, .5*k); P.swung = t0; const b = P.parts, tw = Math.sin(Math.sqrt(u)*6.283)*.2*k, f = 1 - Math.pow(1 - u, 4), a = Math.sin(f*Math.PI), c = Math.sin(u*Math.PI)*.7*.75; b.body.rotation.y = tw; b.right_arm.rotation.x -= (a*1.2 + c)*k; b.right_arm.rotation.y += tw*2; b.right_arm.rotation.z += Math.sin(u*Math.PI)*-.4*k; b.left_arm.rotation.y += tw; };
    P.arm = (x, z=0) => { P.parts.right_arm.rotation.set(-x, 0, -z); };
    // hold(icon, size, left): the item in the hand, where the game puts it (ItemInHandLayer, with the model's own hand position; the size is the model's too). What comes back can be turned about the item's own middle
    P.hold = (n, sc, left) => { const i = grip(n, left); P.parts[left ? 'left_arm' : 'right_arm'].add(i.parent); (X.held = X.held || []).push(i); (P.held = P.held || [[],[]])[left ? 1 : 0].push(i); i.traverse(m => { if (m.isMesh) m.castShadow = true; }); return i; };
    // spyglass(): the glass in the hand; .up(0..1) brings the arm up as the game does, and near the top the glass is at the eye, looking where he looks
    P.spyglass = () => { const i = P.hold('spyglass'), g = new TH.Group(), m = W.itemModel('spyglass', .022); m.rotation.z = -Math.PI/4; g.rotation.y = -Math.PI/2; g.position.set(-.125, .25, .5); g.add(m); g.visible = false; P.parts.head.add(g); (X.held = X.held || []).push(g);
      i.up = (k, on=true) => { g.visible = on && k > .8; i.visible = on && !g.visible; const h = P.parts.head.rotation, a = P.parts.right_arm.rotation; a.set(lerp(a.x, cl(h.x - 1.92, -2.4, 3.3), k), lerp(a.y, h.y - .26, k), lerp(a.z, 0, k)); }; return i; };
    // archer(left): a bow in the hand, the game's own; pull(0..1) draws it
    P.archer = left => { const b = new TH.Group(), f = ['bow','bow-0','bow-1','bow-2'].map(n => { const i = grip(n, left); b.add(i.parent); return i; }); b.pull = k => { const at = k < .03 ? 0 : k < .65 ? 1 : k < .9 ? 2 : 3; f.forEach((i, j) => { i.visible = j === at; }); }; b.pull(0);
      b.traverse(m => { if (m.isMesh) m.castShadow = true; }); P.parts[left ? 'left_arm' : 'right_arm'].add(b); (P.held = P.held || [[],[]])[left ? 1 : 0].push(b); return b; };
    // the game holds the arm out a little while there's something in the hand
    P.carry = () => { [['right_arm',0],['left_arm',1]].forEach(([n, k]) => { if (P.held && P.held[k].some(i => i.visible)) P.parts[n].rotation.x = P.parts[n].rotation.x*.5 - Math.PI/10; }); };
    if (FILM()){ // Fresh Moves leans a sneaking player so far that his hips end a quarter block behind his legs; as in the game's own crouch, the legs go back under them
      const b = P.parts, y0 = b.body.position.y, hip = V3(); let k = 0; X.fresh.push({back(){}, draw(){ k = P.sneak !== undefined ? cl(+P.sneak) : b.body.rotation.x > .02 ? cl((y0 - b.body.position.y)/.2) : 0; }});
      window.FRESHRIG.player(P, X); X.fresh.push({back(){}, draw(){ if (!P.rig || k < .02) return; hip.set(0,-.75,.06).applyEuler(b.body.rotation).add(b.body.position); const L = [b.right_leg, b.left_leg], d = Math.min(0, hip.z - (L[0].position.z + L[1].position.z)/2)*k*(1 - P.rig.seat); for (const l of L) l.position.z += d; }}); }
    return P; };
  // particles: real sprites from the game, pooled; they age through the particle's own frames
  const POOL = [];
  const sprite = () => { let p = POOL.find(q => !q.on); if (!p){ if (POOL.length > 260) return null; const m = new TH.Sprite(new TH.SpriteMaterial({transparent:true, depthWrite:false})); s.add(m); p = {m}; POOL.push(p); } p.on = true; p.m.visible = true; return p; };
  X.emit = (kind, at, q={}) => { const ks = window.BLK.particles[kind] || window.BLK.particles.portal, n = q.n ?? 12, r = q.r ?? .3, v = q.v || [0,.6,0], sp = q.sp ?? .8;
    for (let i=0;i<n;i++){ const p = sprite(); if (!p) return; const a = Math.random()*6.283, u = Math.random()*2-1, c = Math.sqrt(1-u*u), d = V3(c*Math.cos(a), u, c*Math.sin(a));
      if (q.flat) d.set(Math.cos(a), 0, Math.sin(a));
      p.k = ks; p.a = 0; p.life = (q.life ?? .9)*(.7 + Math.random()*.6); p.s = (q.size ?? .3)*(.7 + Math.random()*.6); p.g = q.g ?? 0; p.drag = q.drag ?? 1; p.fade = q.fade ?? true; p.grow = q.grow || 0;
      p.v = V3(...v).addScaledVector(d, sp*(.5 + Math.random()*.5)); p.m.position.copy(at).addScaledVector(d, q.shell ? r : r*Math.random());
      p.m.material.color.set(q.col || '#ffffff'); p.m.material.blending = q.add === false ? TH.NormalBlending : TH.AdditiveBlending; p.m.material.map = btex(ks[0]); p.m.material.opacity = q.op ?? 1; p.op = q.op ?? 1; p.m.material.needsUpdate = true; } };
  // block bits flying off something
  X.bits = (b, at, n=14, q={}) => { for (let i=0;i<n;i++) chips.push(Object.assign(chip(b), {a:0, life:.7 + Math.random()*.5, v:V3((Math.random()-.5)*(q.sp||3), 1 + Math.random()*(q.up||2.4), (Math.random()-.5)*(q.sp||3)), at:at.clone().add(V3((Math.random()-.5)*.6, Math.random()*.3, (Math.random()-.5)*.6))})); };
  const chips = [], free = {}; const chip = b => { const m = (free[b] = free[b] || []).pop() || blk(s, b, 0, 0, 0, {s:.12}); m.visible = true; if (X.relight) X.relight(m); return {m, b}; };
  const lamps = []; X.lamp = (p, col, i, dist=9) => { const l = new TH.PointLight(col, i, dist, 1.6); l.position.copy(p); s.add(l); return l; };
  // shaft(from, to, r, col, op): light you can see in the air, wide at the far end
  X.shaft = (a, b, r, col, op=.25) => { const d = b.clone().sub(a), g = new TH.CylinderGeometry(r, r*.25, 1, 24, 1, true); g.translate(0, .5, 0);
    const m = new TH.Mesh(g, new TH.ShaderMaterial({transparent:true, depthWrite:false, side:TH.DoubleSide, blending:TH.AdditiveBlending, uniforms:{c:{value:new TH.Color(col)}, o:{value:op}, t:X.wind},
      vertexShader:'varying vec3 n, v; varying float h; void main(){ vec4 p = modelViewMatrix*vec4(position, 1.); n = normalize(normalMatrix*normal); v = normalize(-p.xyz); h = position.y; gl_Position = projectionMatrix*p; }',
      fragmentShader:'uniform vec3 c; uniform float o, t; varying vec3 n, v; varying float h; void main(){ float e = abs(dot(normalize(n), normalize(v))); gl_FragColor = vec4(c, o*e*e*(1. - h)*(1. - h)*smoothstep(0., .06, h)*(.88 + .12*sin(t*1.3 + h*9.))); }'}));
    m.set = (p, q, k) => { const e = q.clone().sub(p), l = e.length(); m.position.copy(p); m.quaternion.setFromUnitVectors(V3(0,1,0), e.divideScalar(l)); m.scale.set(1, l, 1); if (k !== undefined) m.material.uniforms.o.value = k; }; m.set(a, b); s.add(m); return m; };
  const flashes = [0,1].map(() => X.lamp(V3(), '#ffffff', 0, 14)); let fi = 0;
  X.flash = (p, col, i=2.4, d=.5) => { const l = flashes[fi++ % 2]; l.position.copy(p); l.color.set(col); l.userData = {i, d, a:0}; };
  // a ring of light on the ground
  X.ring = (col, op=.8) => { const m = new TH.Mesh(new TH.RingGeometry(.94, 1, 64), new TH.MeshBasicMaterial({color:col, transparent:true, opacity:op, side:TH.DoubleSide, blending:TH.AdditiveBlending, depthWrite:false})); m.rotation.x = -Math.PI/2; m.visible = false; s.add(m); return m; };
  X.beam = (col, w=.08) => { const m = W.beamMesh(s, col, w); m.visible = false; m.set = (a, b, op=.85) => { m.visible = op > .01; m.material.opacity = op; W.beamBetween(m, a, b); }; return m; };
  X.orb = (col, r=.25) => { const m = new TH.Mesh(new TH.SphereGeometry(r, 14, 10), new TH.MeshBasicMaterial({color:col})); m.visible = false; s.add(m); return m; };
  // steady streams, by the second rather than the frame: pour(key, rate, n => X.emit(...)) from upd
  const acc = {}; X.pour = (k, rate, f) => { acc[k] = (acc[k] || 0) + rate*X.dt; const n = acc[k]|0; if (n > 0){ acc[k] -= n; f(Math.min(n, 12)); } };
  // breath: a cone of the game's dragon breath from a mouth along dir
  X.breath = (k, at, dir, q={}) => X.pour(k, q.rate || 70, n => X.emit('dragon_breath', at, {n, r:.15, v:dir.clone().multiplyScalar(q.speed || 12).toArray(), sp:q.wide || 2, drag:q.drag ?? .6, g:q.g ?? 0, life:q.life || 1.1, size:q.size || .8, grow:1.4, col:q.col || '#4fc6d6', op:.42}));
  let shk = 0; X.shake = a => { shk = Math.max(shk, a); };
  X.play = (n, v, r) => play(S, n, v, r); X.snd = (n, v, r) => { X.heard = X.t + (n.startsWith('voice/') ? 4 : 0); if (!X.mute) X.play(n, v, r); }; // X.play is where sounds leave the stage: the film script listens there
  o.set(X);
  if (X.noBuild !== true) X.build();
  const G = W.gl2 && flood(cells, (x, y, z) => { const b = X.cell(x, y, z); return b && solid(b); }), mine = new Map(); if (G) G.k.value = o.glowK ?? .72; X.relight = r => { if (G) glowlit(r || s, G, mine); };
  s.traverse(m => { if (m.isInstancedMesh) m.frustumCulled = false; });
  X.relight(); o.upd(0, X, 0); // places everything, so the camera has something to look at from the first frame
  // ---------- camera ----------
  const FO = V3(), EYE = V3(); let shot = -1, lastT = -1;
  const cam = t => {
    let i = 0; while (i+1 < o.shots.length && o.shots[i+1][0] <= t) i++;
    const [t0, q] = o.shots[i], t1 = i+1 < o.shots.length ? o.shots[i+1][0] : o.dur, u = q.lin ? cl((t-t0)/(t1-t0)) : ss((t-t0)/(t1-t0)), f = (q.on ? q.on(X, t) : X.focus || V3()).clone(); f.y += q.dy || 0;
    if (i !== shot || t === lastT || Math.abs(t - lastT) > .4) FO.copy(f); else FO.lerp(f, 1 - Math.exp(-Math.max(0, t - lastT)*(q.follow || 6))); shot = i; lastT = t;
    const a = q.a || [0,0,4], b = q.b || a, az = rad(lerp(a[0], b[0], u)), el = rad(lerp(a[1], b[1], u)), d = lerp(a[2], b[2], u)*(o.zoom || 1), c = Math.cos(el), n = k => Math.sin(t*1.1*k + k*7)*.6 + Math.sin(t*2.3*k + k)*.4;
    const p = q.at ? q.at(X, t, u).clone() : V3(FO.x + d*c*Math.sin(az), FO.y + d*Math.sin(el), FO.z + d*c*Math.cos(az)), w = (q.at ? FO.distanceTo(p) : d)*.004*(q.hand ?? 1) + shk*.12;
    p.x += n(1)*w; p.y += n(1.31)*w; if (shk > .01){ p.x += (Math.random()-.5)*shk*.3; p.y += (Math.random()-.5)*shk*.3; }
    if (o.cave !== true){ const fy = X.floor(p.x, p.z); if (p.y > fy - 6 && p.y < fy + .35) p.y = fy + .35; } // never under the ground
    if (o.dig) for (let k=0, b; k<8 && (b = X.cell(Math.round(p.x), Math.ceil(p.y - .2), Math.round(p.z))) && solid(b); k++) p.y = Math.ceil(p.y - .2) + .4; // on real, uneven ground: never inside a block
    const back = Math.atan2(p.x - FO.x, p.z - FO.z) + 2.25; X.rim.position.set(Math.sin(back)*10, 1.6, Math.cos(back)*10); fill.target.position.copy(FO); fill.position.copy(p); fill.position.y = FO.y + (p.y - FO.y)*.3; // a little light from the camera, flat along the ground: it finds faces, not floors
    S.shot = {dof:q.dof, focus:q.focus && q.focus(X, t, u)}; S.look = FO; EYE.copy(p);
    if (o.key !== 0 && !o.fixKey){ const k = o.keyAt || [7,15,9]; key.target.position.set(Math.round(FO.x), Math.round(FO.y), Math.round(FO.z)); key.position.set(k[0], k[1], k[2]).add(key.target.position); }
    return {p, t:FO.clone(), fov:lerp(q.fov || 40, q.fov2 || q.fov || 40, u), roll:rad(typeof q.roll === 'function' ? q.roll(X, t, u) : lerp(q.roll || 0, q.roll2 ?? q.roll ?? 0, u))};
  };
  const say = (o.say || []).map(([t, who, as, line, dur], i) => ({t, name:`voice/${id}-${i + 1}`, text:as ? as + ': ' + line : line})), tongue = new Set(say.map(q => q.text));
  const caps = (o.caps || []).concat(say.map(q => [q.t + .3, q.text])).sort((a, b) => a[0] - b[0]), cues = (o.cues || []).concat(say.map(q => [q.t, X => X.snd(q.name)])).sort((a, b) => a[0] - b[0]);
  const S = {reel:id, scene:s, tint:new TH.Color(o.tint || '#ffe8f4'), lift:new TH.Color(o.lift || '#0e0a20'), paint(R, cam, w, h){ if (this.tape) return true; const ok = develop(this, o, R, cam, w, h); if (ok) this.bloom = this.grade = 0; return ok; }, labels:[], cam:{fov:40}, still:o.still || 4, title:o.title, bloom:o.bloom ?? 1, grade:o.grade ?? 1, sounds:[...new Set(cues.flatMap(c => [...String(c[1]).matchAll(/snd\('([^']+)'/g)].map(m => m[1])).concat(say.map(q => q.name)))], X, tongue,
    ft:RM ? (o.still || 4) : 0, playing:!RM,
    dark:t => Math.max(1 - t/.25, (t - o.dur + .5)/.5, ...(o.breaks || []).map(b => 1 - Math.abs(t - b)/.3), 0) * (RM ? 0 : 1),
    film:{dur:o.dur, steps:[[0,'']].concat(caps), cam},
    update(T, dt, L, v){
      if (this.tape) return roll(this);
      if (v && v.cap) v.cap.classList.toggle('tongue', tongue.has(v.cap.textContent));
      if (!X.mobs.every(m => m.ready)){ if (!RM) this.ft = 0; return; }
      if (!X.lit){ X.lit = true; if (v) v.dirty = true; X.mobs.forEach(A => A.g.traverse(m => { if (m.isMesh && !m.material.transparent) m.castShadow = m.receiveShadow = true; })); X.relight(); }
      let t = this.ft; if (t > o.dur){ t = this.ft = 0; }
      if (t <= .05 && X.t > .5 && (!this.playing || X.t < o.dur - .5)) hush(this); // dragged back to the very start
      if (this.redo || t < X.t - .01 && t > .05 || t > X.t + .4){ if (!window.REEL) return this.jump(t); this.redo = false; }
      if (o.slow && this.playing && !window.REEL && t > X.t && t - X.t < .12) for (const [a, b, k] of o.slow) if (X.t >= a && X.t < b){ t = this.ft = X.t + (t - X.t)*k; break; } // slow: [[from, to, speed], ...] stretches a moment
      this.go(t);
    },
    init(v){ bar(this, v); if (id in FILMS) tape(this, v, id); },
    // a jump along the timeline: everything the trailer set up on the way is set again without sound or sparks, then the last second and a half runs, so the pose, the springs and the particles are what they would have been
    jump(t){
      const from = Math.max(0, t - 1.5), had = this.redo || t < X.t ? -1 : X.t, keep = [X.emit, X.bits, X.flash, X.shake]; this.redo = false; hush(this); X.mute = true;
      if (had < 0){ X.t = 1e9; this.go(0); }
      if (t > 0){
        X.emit = X.bits = X.flash = X.shake = () => {}; const ends = (o.breaks || []).flatMap(b => [b - .02, b + .001]).filter(b => b > had && b < from); // the end of every part passed over, so its creatures are left as it leaves them, and the start of the next, so its cues find what its first frame sets
        for (const [a, f] of cues) if (a > Math.max(0, had) && a <= from){ while (ends.length && ends[0] <= a + .002) this.go(ends.shift()); X.t = a; try { f(X); } catch (e){ X.t = a - .002; this.go(a - .001); X.t = a; f(X); } /* it reads what the frame before it sets: draw that one first */ } ends.forEach(b => this.go(b));
        [X.emit, X.bits, X.flash, X.shake] = keep; X.t = Math.max(from, had); this.go(X.t + 1e-4); while (X.t < t - 1e-3) this.go(Math.min(t, X.t + .05)); }
      X.mute = false;
    },
    go(t){
      const back = t < X.t, step = back ? 0 : Math.min(.1, t - X.t);
      if (!X.hands) X.hands = new Map((X.held || []).map(i => [i, i.visible]));
      if (back) (X.held || []).forEach(i => { i.visible = X.hands.get(i) || false; }); // and with what they held then: a sword drawn in the last chapter isn't there in the first
      if (!X.cast) X.cast = X.mobs.concat(X.people).map(A => A.g.userData.away ? A.g.userData.was : A.g.visible); // who was on stage before the first frame: a loop or a jump back starts with the same cast, not with the last chapter's
      if (back){ X.mobs.concat(X.people).forEach((A, i) => { if (A.g.userData.away) A.g.userData.was = X.cast[i]; else A.g.visible = X.cast[i]; }); POOL.forEach(p => { p.on = false; p.m.visible = false; }); chips.splice(0).forEach(c => { c.m.visible = false; free[c.b].push(c.m); }); }
      if (back) for (const P of X.people){ P.was = null; P.swung = undefined; P.sore = false; P.pain = P.trod = 0; }
      const t0 = back ? -1 : X.t; X.t = t; X.dt = step; X.wind.value = t; X.fresh.forEach(f => f.back()); o.upd(t, X, step); X.mobs.forEach((A, i) => { alive(A, X, i, step); weight(A, i, t, step, back); }); X.fresh.forEach(f => f.draw(t, step, back));
      (X.crystals || []).forEach(c => c.tick(t)); for (const [a, f] of cues) if (a > t0 && a <= t) f(X);
      if (back) X.heard = t; if (step) idle(t); X.people.forEach(P => steps(P, step)); S.air = X.air || o.air || BEDS[o.biome] || 'wastes'; X.air = null; if (!X.mute && this.playing) breathe(S, S.air);
      for (const p of POOL){ if (!p.on) continue; p.a += step; if (p.a >= p.life){ p.on = false; p.m.visible = false; continue; }
        const u = p.a/p.life, mt = p.m.material, k = btex(p.k[Math.min(p.k.length-1, u*p.k.length|0)]); if (mt.map !== k) mt.map = k;
        p.v.y -= p.g*step; p.v.multiplyScalar(Math.exp(-p.drag*step)); p.m.position.addScaledVector(p.v, step); mt.opacity = p.op*(p.fade ? Math.min(1, (1-u)*1.8) : 1)*cl((p.m.position.distanceTo(EYE) - .5)/1.6); /* nothing sticks to the lens */ p.m.scale.setScalar(p.s*(1 + p.grow*u)); }
      for (let i=chips.length-1;i>=0;i--){ const c = chips[i]; c.a += step; c.v.y -= 12*step; c.at.addScaledVector(c.v, step); const fy = o.flat === undefined ? .06 : o.flat; if (c.at.y < fy){ c.at.y = fy; c.v.set(0,0,0); } c.m.position.copy(c.at); c.m.rotation.set(c.a*4, c.a*3, 0); if (c.a > c.life){ c.m.visible = false; free[c.b].push(c.m); chips.splice(i,1); } }
      flashes.forEach(l => { const q = l.userData; if (!q.i) return; q.a += step; l.intensity = q.a >= q.d ? 0 : q.i*(1 - q.a/q.d); if (q.a >= q.d) q.i = 0; });
      shk *= Math.exp(-step*5);
    }};
  return S;
}
// seq2([[t0, clip, speed], ...], t): the last entry at or before t plays (at its speed), blended from the one before
const seqOf = A => (sched, t, bl=.22) => { let i = 0; while (i+1 < sched.length && sched[i+1][0] <= t) i++;
  const c = sched[i], p = sched[i-1], lt = Math.max(0, t - c[0]), sp = c[2] || 1; A.cur = c[1]; A.since = lt;
  A.pose(c[1], lt*sp + (c[3] || 0), p && p[1], p ? (c[0]-p[0])*(p[2]||1) + (p[3] || 0) : 0, p ? Math.min(1, lt/bl) : 1); };

// ---------- pieces of set, shared ----------
const SET = {
  // open ground: a flat-topped island in the biome's own blocks. o.top(n) picks the ground, o.hill the height of its swells
  isle(X, R, o={}){ X.land(R, (x, z, d, n) => { const v = SET.vein(x+(o.sx||0), z, o.seed || 5, 5); return {h: d < (o.flat ?? 6) ? 0 : Math.max(0, (v-.45)*(o.hill ?? 3)) * cl((d-(o.flat ?? 6))/4) - (d > R*.86 ? 1 : 0), b: (o.top || (() => 'end_stone'))(SET.vein(x, z, 21, 2), n)}; }, o); },
  // islands far off in the haze
  far(X, list){ list.forEach(([x,y,z,R], i) => X.land(R, (a, b, d, n) => ({h: (1-d/R)*R*.35 + n, b: 'end_stone'}), {x, y, z, seed:30+i, deep:R*.9})); },
  // scatter small plants on open ground: [[id, n], ...] within R, clear of o.clear
  strew(X, list, R, o={}){ let i = o.seed || 1; for (const [b, n] of list) for (let k=0, tries=0; k<n && tries<n*8; tries++){ i++; const a = hn(i,3,1)*6.283, d = Math.sqrt(hn(i,5,2))*R, x = Math.round(Math.cos(a)*d), z = Math.round(Math.sin(a)*d); if (o.clear && o.clear(x, z)) continue; const y = X.floor(x, z); if (y < -3 || y > 4 || OPEN.test(cellAt(X, x, y, z))) continue; X.put(x, y+1, z, b); k++; } },
  // a Parasol tree as ParasolTree.java grows it: a Pith trunk, thin limbs stepping up and out, flat tiers of Chorus Fronds, Driftvine at the rims
  parasol(X, x, z, h, o={}){ const r = rng(o.seed || (x*31+z*17+h)), y0 = X.floor(x, z), great = h > 14, crown = (cx, cy, cz, R) => { for (let a=-R-1;a<=R+1;a++) for (let b=-R-1;b<=R+1;b++){ const d = Math.hypot(a,b), g = Math.atan2(b,a), e = R + .45*Math.sin(g*3+cx) + .35*Math.sin(g*5+cz); if (d > e) continue; if (!X.has(cx+a,cy,cz+b)) X.put(cx+a, cy, cz+b, 'chorus_fronds'); if (d <= e-1.9) X.put(cx+a, cy+1, cz+b, 'chorus_fronds'); if (d > e-1.15 && r() < .55){ X.put(cx+a, cy-1, cz+b, 'chorus_fronds'); if (r() < .3){ const n = 1+(r()*3|0); for (let k=0;k<n;k++) X.put(cx+a, cy-2-k, cz+b, k === n-1 ? 'driftvine' : 'driftvine_plant'); } } } };
    const a0 = r()*6.283; let cx = x, cz = z; for (let i=1;i<=h;i++){ if (!great){ const t = Math.sin(Math.min(i*2.6/h, 1.57))*(o.lean ?? 3); const nx = x+Math.round(Math.cos(a0)*t), nz = z+Math.round(Math.sin(a0)*t); if (nx !== cx || nz !== cz) X.put(nx, y0+i-1, nz, 'chorus_pith'); cx = nx; cz = nz; } X.put(cx, y0+i, cz, 'chorus_pith'); if (great && i <= 4) for (const [p,q] of [[1,0],[-1,0],[0,1],[0,-1]]) X.put(x+p, y0+i, z+q, i === 2 && p === 1 ? 'budding_amethyst' : 'chorus_pith'); }
    for (const [p,q] of [[1,0],[0,-1],[-1,0]]) X.put(x+p*(great?2:1), y0+1, z+q*(great?2:1), 'chorus_pith');
    const n = o.limbs || 3; for (let i=0;i<n;i++){ const a = a0+3.6+i*6.283/n, L = (o.reach || 4)+(r()*2|0), y = y0+h-(i%2 ? 3 : 1); let q = [cx,y,cz]; for (let k=1;k<=L;k++){ const w = [cx+Math.round(Math.cos(a)*k), y+Math.round(.8*k), cz+Math.round(Math.sin(a)*k)]; while (q.join() !== w.join()){ const j = q[0] !== w[0] ? 0 : q[2] !== w[2] ? 2 : 1; q = q.slice(); q[j] += Math.sign(w[j]-q[j]); X.put(q[0], q[1], q[2], 'pith_limb'); } } crown(q[0], q[1]+1, q[2], (o.crown || 3)+(r()*2|0)); }
    if (great) crown(cx, y0+h, cz, (o.crown || 3)+1); return V3(cx, y0+h, cz); },
  // chorus as it grows wild
  chorus(X, x, z, s=1, o={}){ return W.chorusPlant(X.s, x, (o.y ?? X.floor(x, z)), z, s, o.type); },
  // a pool of void tears set in the ground; returns its middle
  pool(X, x, z, R, col='#5a3f8a'){ const y = X.floor(x, z); for (let a=-R-1;a<=R+1;a++) for (let b=-R-1;b<=R+1;b++) if (Math.hypot(a,b) <= R + hn(a+x,b+z,3)*.6 - .2){ X.put(x+a, y, z+b, null); X.put(x+a, y-1, z+b, 'void_slate'); X.put(x+a, y-2, z+b, 'end_stone');
      const t = btex('v:water_still', true), m = new TH.Mesh(new TH.PlaneGeometry(1,1), new TH.MeshLambertMaterial({map:t, color:col, emissive:new TH.Color(col), emissiveMap:t, emissiveIntensity:.7, transparent:true, opacity:.9})); m.rotation.x = -Math.PI/2; m.position.set(x+a, y-.12, z+b); m.receiveShadow = true; X.s.add(m); } return V3(x, y-.12, z); },
  // an obsidian tower of the dragon's ring, with its End Crystal (the vanilla model); returns the crystal
  tower(X, x, z, h, w=2){ const y = X.floor(x, z); for (let k=0;k<=h;k++) for (let a=-w;a<=w;a++) for (let b=-w;b<=w;b++){ if (Math.hypot(a,b) > w+.3 + (k < 3 ? .6 : 0)) continue; const v = SET.vein(a*3+x+b*2, k, 9); X.put(x+a, y+k, z+b, k < 3 && Math.hypot(a,b) > w-.5 ? 'blackstone' : v > .93 ? 'crying_obsidian' : 'obsidian'); } X.put(x, y+h, z, 'bedrock'); return SET.crystal(X, V3(x, y+h, z)); },
  crystal(X, at, sc=1){ const tx = new TH.TextureLoader().load('creatures/end-crystal.png'); tx.magFilter = tx.minFilter = TH.NearestFilter; const box = (sz, u, v, op) => { const g = new TH.BoxGeometry(...sz.map(q => q/16)), a = g.attributes.uv, [w,h,d] = sz, F = [[0,d,d,h],[d+w,d,d,h],[d,0,w,d],[d+w,0,w,d],[d,d,w,h],[d+w+d,d,w,h]]; F.forEach(([x,y,p,q], n) => { const L = (u+x)/64, T = 1-(v+y)/32, Rr = (u+x+p)/64, B = 1-(v+y+q)/32; a.setXY(n*4,L,T); a.setXY(n*4+1,Rr,T); a.setXY(n*4+2,L,B); a.setXY(n*4+3,Rr,B); }); return new TH.Mesh(g, op ? new TH.MeshBasicMaterial({map:tx, transparent:true, alphaTest:.05, side:TH.DoubleSide}) : new TH.MeshBasicMaterial({map:tx})); };
    const g = new TH.Group(), base = box([12,4,12],0,16), a = box([8,8,8],0,0,1), b = box([8,8,8],0,0,1), c = box([8,8,8],32,0); g.scale.setScalar(2*sc); g.position.copy(at); base.position.y = .125; c.scale.setScalar(.77); b.scale.setScalar(.875); a.add(b); b.add(c); g.add(base, a); X.s.add(g); X.crystals = (X.crystals || []).concat(g);
    g.heart = at.clone().add(V3(0, 1.7*sc, 0)); g.tick = t => { const y = Math.sin(t*4)/2+.5; a.position.y = .62+(y*y+y)*.1; const q = new TH.Quaternion().setFromAxisAngle(V3(.7071,0,.7071), 1.0472), e = new TH.Quaternion().setFromAxisAngle(V3(0,1,0), t*3); a.quaternion.copy(e).multiply(q); b.quaternion.copy(q).multiply(e); c.quaternion.copy(q).multiply(e); }; g.tick(0); return g; },
  // patches, not speckle: a smooth random 0..1 over the wall, so blocks sit in veins as they do in the world
  vein(x, y, sd=8, k=2.6){ const a = x/k, b = y/k, i = Math.floor(a), j = Math.floor(b), u = ss(a-i), v = ss(b-j), h = (p, q) => hn(i+p, j+q, sd); return cl((lerp(lerp(h(0,0),h(1,0),u), lerp(h(0,1),h(1,1),u), v) - .5)*1.75 + .5 + (hn(x*3+y, y*5-x, sd)-.5)*.14); },
  // a cave cut open toward the camera: floor, curved back wall, a lip of roof. o: wall(n, x, y), floor(n) pick blocks
  cave(X, o={}){
    const R = o.R || 12, H = o.H || 9, back = o.back || -6, wall = o.wall || (n => n < .1 ? 'void_slate' : n < .16 ? 'cobbled_void_slate' : 'end_stone'), fl = o.floor || (n => n < .08 ? 'cracked_end_stone_bricks' : 'end_stone');
    const bw = x => Math.round(back + Math.pow(Math.abs(x)/R, 2.4)*9 + (hn(x>>1, 5, 2)-.5)*1.4);
    X.back = bw;
    for (let x=-R;x<=R;x++) for (let z=back-3;z<=8;z++){
      const w = bw(x), n = hn(x, z, 4), up = o.bumpy === false ? 0 : (hn(x>>1, z>>1, 9) > .84 && Math.abs(x) > 3 ? 1 : 0);
      if (z > w){ for (let y=-1;y<=up;y++) X.put(x, y, z, fl(SET.vein(x,z+y*7,4,1.8))); X.put(x,-2,z,'void_slate');
        const roof = H - Math.round(Math.max(0, 3 - (z-w))*1.1) + (hn(x>>1,z>>1,6) > .6 ? 0 : 1); if (z < w + (o.roof ?? 5)) for (let y=roof;y<=H+2;y++) X.put(x, y, z, wall(SET.vein(x+y*3,z,8), x, y)); }
      else for (let y=-1;y<=H+2;y++) if (z > w-3) X.put(x, y, z, wall(SET.vein(x+z*2, y+z, 8), x, y));
    }
  },
  // hanging or standing spikes of stone
  // (a Shelf Crystal has a foot, smooth sides and a glowing point)
  spike(X, x, y, z, n, b='end_stone', up=false){ for (let i=0;i<n;i++) X.put(x, y + (up ? i : -i), z, b !== 'shelf_crystal' || n === 1 ? b : i === n-1 ? b + (up ? '_tip' : '_drop') : b + (i ? '_shaft' : '_foot')); },
};
// ---------- flight: a smooth line through [t, x, y, z] keys at a steady pace ----------
const line = (K, t) => { const n = K.length; if (t <= K[0][0]) return V3(K[0][1],K[0][2],K[0][3]); if (t >= K[n-1][0]) return V3(K[n-1][1],K[n-1][2],K[n-1][3]);
  let i = 0; while (K[i+1][0] < t) i++; const a = K[i], b = K[i+1], h = b[0]-a[0], u = (t-a[0])/h, p = K[i-1] || a, q = K[i+2] || b, out = [0,0,0];
  for (let j=1;j<4;j++){ const m0 = b[0] === p[0] ? 0 : (b[j]-p[j])/(b[0]-p[0])*h, m1 = q[0] === a[0] ? 0 : (q[j]-a[j])/(q[0]-a[0])*h, u2 = u*u, u3 = u2*u; out[j-1] = (2*u3-3*u2+1)*a[j] + (u3-2*u2+u)*m0 + (3*u2-2*u3)*b[j] + (u3-u2)*m1; }
  return V3(...out); };
// fly(keys, t, {bank, pitch, mid, yaw}): faces along the line, leans into its turns, noses up and down; mid = the height it turns about
const flyOf = A => (K, t, q={}) => { const p = line(K, t), v = line(K, t+.12).sub(line(K, t-.12)), v2 = line(K, t+.5).sub(line(K, t+.3)), hz = Math.hypot(v.x, v.z), sp = v.length()/.24, k = cl(sp/(q.min || 2));
  if (hz > .02) A.fy = Math.atan2(v.x, v.z); const y2 = Math.hypot(v2.x, v2.z) > .02 ? Math.atan2(v2.x, v2.z) : A.fy || 0, dy = Math.atan2(Math.sin(y2 - A.fy), Math.cos(y2 - A.fy));
  const mid = q.mid || 0; A.inner.position.y = -mid; A.g.position.copy(p).y += mid; A.g.rotation.set(-Math.atan2(v.y, Math.max(hz, .001))*(q.pitch ?? .8)*k, q.yaw ?? (A.fy || 0), -cl(dy*(q.bank ?? 1.2), -.75, .75)*k, 'YXZ'); A.v = v.divideScalar(.24); return p; };

// ---------- chapters: o.more follows the first part, each with a clock of its own, and all of it is one trailer ----------
// What a chapter's set() adds to the scene (creatures, players, items, lamps) is seen in that chapter only; blocks it puts
// stay, so another stage goes far to the side (x + 200). The first part's creatures and players are put away unless uses(X) names
// them; its loose items and lamps are the chapter's to hide, by a cue at 0.
const chapters = o => {
  if (!o.more) return o; let at = 0; const P = [o, ...o.more].map(q => { const p = {q, t0:at, t1:at + q.dur}; at = p.t1; return p; }), local = (p, f) => typeof f !== 'function' ? f : (X, t, u) => f(X, t - p.t0, u), here = (p, k, w) => (p.q[k] || []).map(([t, ...r]) => [t + p.t0, ...(w ? w(r) : r)]);
  const part = t => P.find(p => t < p.t1) || P[P.length-1], put = (X, now) => { const use = new Set((now.q.uses ? now.q.uses(X) : []).filter(Boolean).map(a => a.g || a)); for (const p of P) for (const g of p.own){ const on = p === now || use.has(g); if (!on && !g.userData.away){ g.userData.away = true; g.userData.was = g.visible; g.visible = false; } else if (on && g.userData.away){ g.userData.away = false; g.visible = g.userData.was; } } };
  return {...o, dur:at, breaks:P.flatMap(p => (p === P[0] ? [] : [p.t0]).concat((p.q.dips || []).map(t => t + p.t0))), slow:P.flatMap(p => (p.q.slow || []).map(([a, b, k]) => [a + p.t0, b + p.t0, k])),
    set(X, ...z){ for (const p of P){ const was = new Set(X.s.children); if (p.q.set) p.q.set(X, ...z); p.own = X.s.children.filter(c => !was.has(c) && (p !== P[0] || X.mobs.some(A => A.g === c) || X.people.some(A => A.g === c))); } },
    upd(t, X, dt){ const p = part(t); put(X, p); X.lt = t - p.t0; p.q.upd(X.lt, X, dt); if (p !== P[0]) for (const A of P.flatMap(q => q.own)) if (A.userData.away) A.visible = false; },
    shots:P.flatMap(p => here(p, 'shots', ([q, ...r]) => [p === P[0] ? q : {...q, on:q.on && local(p, q.on), at:local(p, q.at), focus:local(p, q.focus), roll:local(p, q.roll)}, ...r])),
    caps:P.flatMap(p => (p === P[0] ? [] : [[p.t0, '']]).concat(here(p, 'caps'))), say:P.flatMap(p => here(p, 'say')), cues:P.flatMap(p => here(p, 'cues'))};
};
// ---------- a piece of the Overworld for a chapter that takes a creature home: rolling grass from x cx on, flat in the middle, and an evening sky ----------
// Its sky and light last for a frame: such a chapter calls X.day() first thing in upd, and every other chapter has the End's again.
const meadow = (X, cx, o={}) => {
  const R = o.R || 44, flat = o.flat || 9, high = (x, z) => { const d = Math.hypot(x, z); return d < flat ? 0 : Math.round(cl((d-flat)/14)*(SET.vein(x+80, z+80, o.seed || 6, 11)*5 - 1.4)); };
  for (let x=-R;x<=R;x++) for (let z=-R;z<=R;z++){ if (Math.hypot(x, z) > R) continue; const h = high(x, z); for (let y=h;y>h-4;y--) X.put(cx+x, y, z, y === h ? 'grass_block' : 'dirt');
    if (hn(x, z, 9) > (Math.hypot(x, z) < 6 ? .95 : .82) && !(o.bare && o.bare(x, z))) X.put(cx+x, h+1, z, 'short_grass'); }
  for (const [x, z, h] of o.trees || []){ const g = high(x, z); for (let y=h-1;y<=h+2;y++){ const r = y > h ? 1 : 2; for (let a=-r;a<=r;a++) for (let b=-r;b<=r;b++) if (!(Math.abs(a) === r && Math.abs(b) === r && (y === h+2 || hn(x+a, z+b, y) > .5))) X.put(cx+x+a, g+y, z+b, 'oak_leaves'); } for (let y=1;y<=h;y++) X.put(cx+x, g+y, z, 'oak_log'); }
  const hz = new TH.Color(o.haze || '#c79a86'), top = new TH.Color(o.sky || '#3d5f9c'), sky = dome(X.s, top, hz), fog = X.s.fog, was = {}, L = {key:X.key, fill:X.fill, rim:X.rim}, lit = {key:[o.keyCol || '#ffd9b0', o.key || 1.5], fill:['#c8d4f0', o.fill || .5], rim:['#ffcfa8', o.rim || .5]}; let on = 0; if (sky){ sky.renderOrder = -9; sky.visible = false; }
  X.day = () => { X.air = 'meadow'; if (on) return; on = 1; was.c = fog.color.clone(); was.n = fog.near; was.f = fog.far; fog.color.copy(hz); fog.near = 14; fog.far = R - 2; if (sky) sky.visible = true; if (X.stars) X.stars.visible = false; for (const k in L){ was[k] = [L[k].color.clone(), L[k].intensity]; L[k].color.set(lit[k][0]); L[k].intensity = lit[k][1]; } };
  X.fresh.push({back(){ if (!on) return; on = 0; fog.color.copy(was.c); fog.near = was.n; fog.far = was.f; if (sky) sky.visible = false; if (X.stars) X.stars.visible = true; for (const k in L){ L[k].color.copy(was[k][0]); L[k].intensity = was[k][1]; } }, draw(){}});
};
// ---------- how each takes a blow (anim/Throws, anim/Tossed): the same three hits for each that can be thrown, as the last chapter; the heavy ones only shake. The Onlooker, Peeled, Shellless and Custodian are films (FILMS): film them again after a change here ----------
// id: its idle clip; the clips stagger/regain, reel/recover and pitch/land are each creature's own (scripts/models/thrown.py, tossed.py). o: s its size, y how high it hovers, far how
// many blocks a hard blow sends it, wet: in the lake of WK.carried (x 1000), firm: it resists enough that a sprinting blow only staggers it (ThrownConfig.downFromSpeed .45)
const KNOCK = {
  vaulter:['idle','vaulter/hurt',{far:1.6, firm:1}], scutter:['idle','scutter/hurt',{s:1.1}], shardmole:['idle','shardmole/hurt',{s:1.1}], knucklebone:['idle','knucklebone/hurt',{}], 'tear-frog':['idle','tear_frog/hurt',{s:1.1}], 'chorus-crawler':['idle','chorus_crawler/hurt',{s:1.1}],
  'chime-crawler':['idle','chime_crawler/hurt',{}], 'seam-crawler':['idle','seam_crawler/hurt',{}], 'chainbound-crawler':['idle','chainbound_crawler/hurt',{}], 'end-brewer':['idle','end_brewer/hurt',{far:2.6}], 'the-first':['idle','the_first/hurt',{far:2.4}], stilled:['idle','stilled/hurt',{far:1.4, firm:1}], wick:['idle','wick/hurt',{lamp:1.3}],
  peeled:['idle','peeled/hurt',{far:2.8}], 'shellless-shulker':['idle','shellless_shulker/hurt',{s:1.1}], onlooker:['idle','onlooker/hurt',{air:1, y:1.1}], custodian:['idle','custodian/hurt',{heavy:1}],
  yoked:['idle','yoked/hurt',{heavy:1}], ingestor:['idle','ingestor/hurt',{heavy:1}], shellward:['idle','shellward/hurt',{heavy:1}],
  'breath-grazer':['idle','breath_grazer/hurt',{air:1, y:.1}], 'chorus-moth':['fly','chorus_moth/hurt',{air:1, y:1.1, s:1.3}], puffwisp:['idle','puffwisp/hurt',{air:1, y:.6}], rasp:['glide','rasp/hurt',{air:1, y:1.2, s:1.2}], 'void-drifter':['drift','void_drifter/hurt',{air:1, y:.7, s:1.2}],
  skyray:['swim','skyray/hurt',{air:1, y:1.2, s:1.2}], moonfish:['swim','moonfish/hurt',{air:1, y:1, s:1.1}], skylance:['swim','skylance/hurt',{air:1, y:1.1}], gloamfish:['swim','gloamfish/hurt',{lamp:.9, air:1, y:1, s:1.1}],
  bellfish:['swim','bellfish/hurt',{air:1, wet:1}], reedlance:['swim','reedlance/hurt',{air:1, wet:1}], tideray:['swim','tideray/hurt',{air:1, wet:1}], deepwisp:['swim','deepwisp/hurt',{air:1, wet:1, s:.8}],
};
const knock = id => { const [idle, voice, o] = KNOCK[id], cx = o.wet ? 1000 : 1700, y = o.wet ? 6 : o.y || 0, hv = o.heavy, air = o.air, firm = o.firm, s = o.s || 1, far = o.far || (air ? 3.8 : 3.2), T1 = 1.1, T2 = hv ? 4.3 : 4.5, T3 = 9.3, cut = 8.1, dur = hv ? 7.4 : 12.2, out = u => 1 - Math.pow(1 - cl(u), 3);
  return {dur, slow:hv ? [] : [[T2+.02, T2+.42, .45]], uses:() => [],
    set(X){ X.knock = {}; X.knock.A = X.mob(id, {s}); if (o.wet){ X.knock.W = window.TRSETS.WK.swimmer(X); X.knock.P = X.knock.W.P; } else { X.knock.P = X.player(); X.land(13, (x, z, d, n) => { const v = SET.vein(x, z, 17, 4); return {h:d < 7.5 ? 0 : d > 11.6 ? -1 : SET.vein(x, z, 9, 4) > .56 ? 1 : 0, b:v > .87 ? 'breath_moss' : v < .13 ? 'worn_end_stone' : 'end_stone'}; }, {x:cx, deep:8, seed:9});
        for (const [x,z,b] of [[-6,-5,'domain_coral'],[-7,2,'grove_sprout'],[-5,-7,'domain_coral_fan'],[-8,-2,'breathbloom'],[-6,6,'grove_sprout']]) X.put(cx+x, Math.max(0, X.floor(cx+x, z))+1, z, b); SET.far(X, [[cx-34,-3,-22,7],[cx-40,5,16,8],[cx-30,-8,44,7]]); } X.knock.P.hold('sword', .05); X.knock.light = [X.key, X.fill].map(l => l && [l, Math.min(l.intensity, 1)]); X.knock.lamp = X.lamp(V3(), '#dfe6ff', o.lamp || .25, o.lamp ? 14 : 9); },
    upd(t, X){ for (const l of X.knock.light) if (l) l[0].intensity = l[1]; const A = X.knock.A, P = X.knock.P, b = A.ready && A.box, front = b ? b.max.z*s : .8, back = b ? -b.min.z*s : .8, tall = b ? b.max.y*s : 1, len = c => A.an[c] ? A.an[c].len : .5, late = !hv && t >= cut, bob = air ? .06*Math.sin(t*1.7) : 0, reach = .95; if (o.wet){ X.wat.sun = 1; for (const w of [X.W, X.V, X.fw]) if (w && w.see) w.see(false); X.knock.W.see(true); }
      // where it is: it faces him, at +z, and goes back along -z; the last time it has turned its back, and goes the way it was looking
      const z1 = hv ? 0 : -.8, z2 = hv ? 0 : z1 - far, r2 = len(firm ? 'stagger' : 'reel'), fl = air ? .95 : firm ? .45 : r2, up = air || firm ? 0 : .75; let z = t < T2 ? z1*out((t-T1)/.4) : lerp(z1, z2, air ? out((t-T2)/fl) : cl((t-T2)/fl)), h = !air && t > T2 && t < T2+fl ? 4*up*((t-T2)/fl)*(1-(t-T2)/fl) : 0, yw = 0;
      if (late){ z = 1.2 - 1.9*(air ? out((t-T3)/.7) : cl((t-T3)/len('pitch'))); yw = Math.PI; h = !air && t > T3 && t < T3+len('pitch') ? .9*((t-T3)/len('pitch'))*(1-(t-T3)/len('pitch')) : 0; }
      A.stiff = false; A.g.visible = true; A.g.rotation.order = 'YXZ'; A.inner.position.y = 0; A.at(V3(cx, y + h + bob, z), yw); A.g.rotation.x = A.g.rotation.z = 0; A.hurt([T1, T2, ...(hv ? [] : [T3])].some(q => t > q && t < q+.4) ? 1 : 0);
      const I = [[-3,idle]], S = hv ? [...I,[T1,'rock'],[T1+len('rock'),idle],[T2,'rock'],[T2+len('rock'),idle]] : late ? [[cut-3,idle],[T3,'pitch'],...(air ? [[T3+len('pitch'),idle]] : [[T3+len('pitch'),'land'],[T3+len('pitch')+len('land')+.05,idle]])] : [...I,[T1,'stagger'],...(air ? [[T1+len('stagger'),idle]] : [[T1+len('stagger'),'regain'],[T1+len('stagger')+len('regain'),idle]]),[T2,firm ? 'stagger' : 'reel'],...(air ? [[T2+r2,idle]] : [[T2+r2,firm ? 'regain' : 'recover'],[T2+r2+len(firm ? 'regain' : 'recover'),idle]])]; A.seq2(S, t, .08);
      // him: a blow where he stands, a few steps back, and one at a run; then from behind
      const p1 = front + reach, p2 = z1 + front + reach, pb = 1.2 + back + reach, K = late ? [[cut-1,0,0,pb],[dur+1,0,0,pb]] : [[-1,0,0,p1],[1.9,0,0,p1],[2.9,0,0,p1+2.6],[3.55,0,0,p1+2.6],[T2,0,0,p2+.1],[T2+.35,0,0,p2-.3],[dur+9,0,0,p2-.3]], at = q => { const p = kf(K, q); return V3(cx, 0, p.z); }, p = at(t), look = V3(cx, y + Math.min(tall*.7, 3) + h, z);
      if (o.wet){ X.knock.W.line(K.map(k => [k[0], cx, y + .35, k[3]]), t, {lie:0, yaw:Math.PI, look}); for (const q of [T1, T2, T3]) X.knock.W.hit(t, q-.12); } else { P.path(K.map(k => [k[0], cx, 0, k[3]]), t); P.g.rotation.y = Math.PI; P.g.rotation.x = P.g.rotation.z = 0; for (const q of [T1, T2, T3]) P.swing(t, q-.12); P.look(look, 1); }
      X.knock.it = V3(cx, y + Math.max(.35, tall*.5) + h, z); X.knock.him = V3(cx, (o.wet ? y : 0) + 1.15, p.z); X.knock.tall = Math.max(tall, 1.6); X.knock.long = Math.max(front + back, 1); X.knock.y = y; X.knock.lamp.position.set(cx+1.5, y+2.6, z+1); },
    shots:[
      [0, {on:X => X.knock.it.clone().lerp(X.knock.him,.45), at:(X,t,u) => V3(cx + 3.3 + X.knock.tall*.75 + X.knock.long*.35 - u*.4, X.knock.y*.6 + .8 + X.knock.tall*.18, .9 + u*.3), a:[0,0,4], fov:50, fov2:47, follow:6, dof:.35}],
      ...(hv ? [[3.2, {on:X => X.knock.it.clone().lerp(X.knock.him,.4), at:(X,t,u) => V3(cx - 3.2 - X.knock.tall*.7 - X.knock.long*.3, X.knock.y*.6 + 1.1 + X.knock.tall*.2, 2.4 - u*.4), a:[0,0,4], fov:52, fov2:46, follow:7, dof:.35, hand:1.8}]] : [
        [3.4, {on:X => X.knock.it.clone().lerp(X.knock.him,.3), at:(X,t,u) => V3(cx + 4.4 + X.knock.tall*.7 + X.knock.long*.35, X.knock.y*.6 + 1 + X.knock.tall*.16, -2.2 - u*.7), a:[0,0,4], fov:54, fov2:48, follow:8, dof:.3, hand:2}],
        [cut, {on:X => X.knock.it.clone().lerp(X.knock.him,.35), at:(X,t,u) => V3(cx + 3.3 + X.knock.tall*.7 + X.knock.long*.35, X.knock.y*.6 + .8 + X.knock.tall*.16, -1.6 + u*.3), a:[0,0,4], fov:50, fov2:44, follow:7, dof:.35}]])],
    caps:hv ? [[.4,'Too heavy to throw.'],[2.2,'A hard blow goes through it where it stands.'],[6.9,'']] : [[.3,air ? 'A plain blow knocks it out of its stroke.' : 'A plain blow sends it back a step.'],[2.7,air ? 'Come at a run, and it tumbles,' : firm ? 'Come at a run, and it still keeps its feet.' : 'Come at a run, and it goes off its feet.'],...(air ? [[T2+.7,'and can’t strike until it has righted itself.']] : []),[cut,''],[cut+.2,'From behind, it goes the way it was looking.'],[dur-.4,'']],
    cues:[T1, T2, ...(hv ? [] : [T3])].map((q, i) => [q, X => { X.snd(voice, 1, i === 1 ? .95 : 1.05); X.shake(i === 1 ? .7 : .35); X.emit('crit', X.knock.it.clone().lerp(X.knock.him,.25), {n:i === 1 ? 16 : 9, r:.2, sp:2.6, v:[0,.5,0], size:.16, life:.45, g:o.wet ? 0 : 4, drag:o.wet ? 3 : 1}); }]).concat(hv || air || firm ? [] : [[T2+.5, X => { X.shake(.3); X.emit('poof', V3(cx,.15,X.knock.it.z), {n:12, flat:true, v:[0,.3,0], sp:1.6, r:.4, size:.4, life:.7, col:'#d8d6ae', add:false, op:.5}); X.bits('end_stone', V3(cx,.1,X.knock.it.z), 5, {sp:1.6}); }]])}; };
// ---------- the seven that charge a material (enhance/Charging): it is held out, the creature works it in plain sight, and it comes back charged ----------
// w: how long it works (the game's time, the Moonfish's and the Knucklebone's a little shorter); r: how far off he stands; at: [out, up] where it holds the thing; k: its size; set(X, Q), act(X, Q, t, u): what it does then (u 0..1); hold: the arm he holds out with
const CHARGE = {
  stilled:{item:'dragon-scale', mob:'stilled', w:6, r:1.75, at:[.55,1.5], y:1.5, clips:(G, E) => [[0,'free_idle'],[.7,'free_perk'],[G,'free_hands',.72],[E,'lay',1.6,.3],[E+1.1,'free_idle']], take:'stilled/lift', caps:['A freed Stilled still has good hands.','Give it a Dragon Scale,','and it works it, over and over,','until the scale holds a charge.','In a tool, what you dig comes to you.'],
    act(X, Q, t, u, G, E){ if (Q.A.ready) for (const n of ['collar','shackle_left','shackle_right','hod','load']) Q.A.bone(n).visible = false; if (Q.A.ready && t > G && t < E){ const l = Q.A.wpos('hand_left'), m = l.clone().lerp(Q.A.wpos('hand_right'), .5); Q.palm = Q.palm && X.dt ? Q.palm.lerp(m.add(V3(-.12,.12,0)), 1 - Math.exp(-X.dt*12)) : m; } },
    cues:(G, W, on) => [1.0,3.0,5.0].map((q, i) => [G+q, X => X.snd('enhancement/work',.6,.75+i*.12)])},
  moonfish:{item:'drift-crystal', mob:'moonfish', s:1.3, w:6.4, r:1.7, at:[0,.42], y:1.05, k:.45, air:1, clips:(G, E) => [[0,'swim'],[1.5,'glide'],[G,'greet'],[G+1.2,'glide'],[G+2.2,'play'],[G+4.2,'swim'],[E,'greet'],[E+1.2,'swim']], take:'moonfish/carry', caps:['A Moonfish carries a bubble of air.','A Drift Crystal goes in with it,','and the others come to swim round it.','When they are done, it is charged.','In a sword, it leaves what you hit hanging in the air.'],
    set(X, Q, cx){ Q.o = [0,1,2].map(i => X.mob('moonfish', {s:.85+.12*i})); Q.o0 = [V3(cx+5.5,2.6,-3.4), V3(cx+4.6,3.1,2.4), V3(cx+3.4,3.4,-5)]; },
    act(X, Q, t, u, G, E, cx){ Q.o.forEach((f, i) => { const a = q => q*1.8 + i*2.094, ring = q => V3(cx+Math.cos(a(q))*2.3, 1.75-Math.cos(a(q))*1.05+Math.sin(q+i)*.15, Math.sin(a(q))*1.9), far = q => Q.o0[i].clone().add(V3(Math.sin(q*.8+i)*.5, Math.sin(q*1.3+i*2)*.2, Math.cos(q*.7+i)*.5)), K = q => far(q).lerp(ring(q), ss(cl((q-G-.3)/1.5))*(1-ss(cl((q-E-.2)/2)))), p = K(t), v = K(t+.08).sub(K(t-.08)); f.at(p, Math.atan2(v.x, v.z)); f.seq2([[0,'swim',1+(t > G && t < E ? .3 : 0)]], t); }); if (t > G) Q.A.g.rotation.y += Math.min(t-G, E-G)*1.963; },
    cues:(G) => [1.2,3.6].map((q, i) => [G+q, X => X.snd('moonfish/carry',.7,1+i*.08)])},
  'storm-shardmole':{item:'upfall-shard', mob:'storm-shardmole', s:1.35, w:3.5, r:1.75, at:[.62,.3], y:.45, clips:(G, E, W) => [[0,'idle_sniff'],[1.3,'perk'],[G,'idle_eat',.6],[G+1.1,'look_up'],[G+W/2+.5,'idle_shake'],[E+.3,'idle']], take:'storm_shardmole/ambient', caps:['Lightning goes to a Storm Shardmole.','Give it an Upfall Shard, stand back,','and it calls one down on it.','What is left of the bolt is in the shard.','In a sword, it throws what you hit into the air.'],
    set(X, Q){ Q.bolt = window.TR.DF.bolt(X); Q.sl = X.lamp(V3(), '#8fe9ff', 0, 11); },
    act(X, Q, t, u, G, E, cx){ const B = (G+E)/2; Q.bolt.set(V3(cx,0,0), t-B); Q.sl.position.set(cx,1.5,.7); Q.sl.intensity = t < G || t > E ? 0 : t < B ? .5*u*(.7+.3*Math.sin(t*37)) : 1.6*Math.exp(-(t-B)*2.4); if (t > G && t < E+.2) X.pour('sp', t < B ? 10+26*u*2 : 18, n => X.emit('crit', Q.at.clone().add(V3(0,.25,0)), {n, r:.22, v:[0,.9,0], sp:1.4, life:.35, size:.12, col:'#8fe9ff', add:true})); },
    cues:(G, W, on) => [[G+.4, X => X.snd('storm_shardmole/charge',.6,1.1)],[G+W/2, X => { X.snd('weather/strike',1); X.shake(1); X.flash(V3(on().cx,2.6,.8), '#cff6ff', 2.2, .4); X.emit('crit', V3(on().cx,.8,0), {n:26, r:.3, v:[0,1.8,0], sp:3.2, life:.45, size:.13, col:'#8fe9ff', add:true}); X.emit('poof', V3(on().cx,.1,0), {n:10, flat:true, v:[0,.3,0], sp:1.6, r:.3, size:.36, life:.7, col:'#d8d6ae', add:false, op:.5}); }]]},
  'chainbound-crawler':{item:'chain', mob:'chainbound-crawler', s:1.12, w:3.5, r:1.75, at:[.76,.3], y:.6, k:.8, foe:1, clips:(G, E) => [[0,'stalk',1.5],[1.1,'bite_windup',2],[G-.3,'bite'],...[.9,1.8,2.7].map(q => [G+q,'attack']),[E+.1,'idle_shift'],[E+2,'idle']], take:'chainbound_crawler/bite', caps:['A Chainbound Crawler will come for you.','Hold a chain out in front of you,','and that is what it bites.','It shakes it like prey, then lets go.','In a sword, it chains what you hit to the ground.'],
    act(X, Q, t, u, G, E){ Q.tug = t > G && t < E ? Math.sin((t-G)*17)*.05*Math.max(0, Math.sin((t-G)*3.49)) : 0; Q.A.g.position.x += Q.tug; if (Q.A.ready) Q.A.g.rotation.y += Q.tug*3; },
    cues:(G, W, on) => [.9,1.8,2.7].map(q => [G+q, X => { X.snd('gear_chain/reel',.7,.9+q*.05); X.snd('chainbound_crawler/attack',.4); X.shake(.2); X.bits('chain', on().at, 4, {sp:1.6, up:1}); }])},
  knucklebone:{item:'ct-shell', mob:'knucklebone', s:1.35, w:5.6, r:1.55, at:[-.14,.8], y:.6, k:1.35, clips:(G, E) => [[0,'idle_look'],[1.2,'greet'],[G,'hide'],[G+.4,'hidden'],[E-.2,'come_out',1.3],[E+1.4,'idle']], take:'knucklebone/ambient', caps:['A Knucklebone is always looking for a better house.','Hold out a Shulker Shell,','and it tries it on, and knocks.','It is not the one.','In a shield, it sends an arrow back where it came from.'],
    act(X, Q, t, u, G, E){ const q = t - G - 1.2, k = q < 0 ? 9 : q % 1.7; if (t > G && t < E) Q.hop = k < .65 && k % .25 < .1 ? .05 : 0; else Q.hop = 0; if (Q.A.ready) for (const n of Object.keys(Q.A.M.bones)) if (/^shell_/.test(n)) Q.A.bone(n).visible = n === 'shell_block'; },
    cues:(G, W, on) => [1.2,2.9,4.6].flatMap(q => [0,.25,.5].map((d, i) => [G+q+d, X => { X.snd('enhancement/knock',.9,.9+i*.1); X.emit('crit', on().at.clone().add(V3(0,.45,0)), {n:3, r:.2, sp:.8, v:[0,.5,0], size:.1, life:.35, add:false}); }]))},
  'hushed-scutter':{item:'moth-dust', mob:'hushed-scutter', s:1.4, w:5.5, r:1.6, at:[.5,.2], y:.35, gone:1, clips:(G, E) => [[0,'walk'],[1.3,'idle_sniff'],[G+.1,'curl_in',2],[G+.4,'curled_roll',.7],[E-1.5,'uncurl'],[E-.9,'play'],[E+1.1,'idle_sniff']], take:'enhancement/take', caps:['A Hushed Scutter lives by not being heard.','Give it a pinch of Moth Dust,','and it rolls in it from end to end.','What it shakes off is charged.','In a bow, nothing learns who shot it.'],
    act(X, Q, t, u, G, E, cx){ if (t > G+.4 && t < E-1.5){ const a = (t-G-.4)*2.3, r = .42*ss(cl((t-G-.4)/.5))*(1-ss(cl((t-E+2)/.5))); Q.A.g.position.x += Math.cos(a)*r - r*.2; Q.A.g.position.z += Math.sin(a)*r; Q.A.g.rotation.y = -a; X.pour('md', 34, n => X.emit('poof', Q.A.g.position.clone().add(V3(0,.12,0)), {n, r:.25, sp:.5, v:[0,.45,0], size:.2, life:.8, col:'#d9c9ee', add:false, op:.7})); } else if (t > E-.7 && t < E) X.pour('ms', 60, n => X.emit('poof', Q.A.g.position.clone().add(V3(0,.3,0)), {n, r:.2, sp:1.5, v:[0,.6,0], size:.17, life:.7, col:'#e6dcf6', add:false, op:.7})); },
    cues:(G, W, on) => [[G+.1, X => X.snd('hushed_scutter/curl',.7)],...[.7,1.5,2.3,3.1].map((q, i) => [G+q, X => X.snd('hushed_scutter/dig',.7,.95+i*.04)]),[G+W-.8, X => X.snd('hushed_scutter/ambient',.6,1.2)]]},
};
const gleam = (g, k) => g.traverse(m => { if (m.isMesh){ if (!m.userData.own){ m.material = m.material.clone(); m.userData.own = true; m.material.emissive = new TH.Color('#a884ff'); m.material.emissiveMap = m.material.map; } m.material.emissiveIntensity = k; } });
const charge = id => { const o = CHARGE[id], cx = 2400, G = 2.7, E = G + o.w, HOME = E + .75, dur = HOME + 3.1, s = o.s || 1, kz = (o.k || .5)/16, face = -Math.PI/2; let Q;
  const mine = f => f && ((X, t, u) => { Q = X.lent; return f(X, t, u); }); // two views may show the same trailer
  return {dur, uses:() => [],
    set(X){ Q = X.lent = {cx}; Q.A = X.mob(o.mob, {s}); Q.A.still = true; Q.P = X.player(); Q.at = V3(cx, .6, 0); Q.h1 = Q.P.hold(o.item); Q.h2 = Q.P.hold(o.item); Q.it = [0,1].map(() => { const g = W.itemModel(o.item, 1/16); g.traverse(m => { m.castShadow = true; }); X.s.add(g); return g; });
      SET.isle(X, 13, {x:cx, sx:cx, hill:2.2, flat:8, deep:8, seed:15, top:n => n > .9 ? 'breath_moss' : n < .12 ? 'worn_end_stone' : 'end_stone'}); for (const [x,z,b] of [[4,-4,'breathbloom'],[-4,-5,'domain_coral'],[5,-2,'grove_sprout'],[-6,-3,'grove_sprout'],[2,-6,'domain_coral_fan'],[6,3,'breathbloom'],[-7,2,'domain_coral']]) X.put(cx+x, Math.max(0, X.floor(cx+x, z))+1, z, b); SET.far(X, [[cx-26,2,-34,8],[cx+28,-6,-40,10],[cx+2,7,-60,12]]);
      if (o.set) o.set(X, Q, cx); Q.lamp = X.lamp(V3(cx-.6,2.6,3.2), '#fff0dc', .4, 10); Q.shine = X.lamp(V3(), '#b79cff', 0, 6); X.fresh.push({back(){ Q.it.forEach(g => { g.visible = false; }); Q.lamp.intensity = Q.shine.intensity = 0; if (Q.sl) Q.sl.intensity = 0; if (Q.bolt) Q.bolt.visible = false; }, draw(){}}); },
    upd(t, X){ Q = X.lent; const {A, P} = Q, u = cl((t-G)/o.w), c0 = V3(cx, o.air ? o.y : 0, 0), bob = o.air ? .07*Math.sin(t*1.7) : 0, K = [[0,cx+(o.air ? 2.6 : o.foe ? 3.6 : 1.5),c0.y,o.air ? -1.6 : -.9],[o.foe ? 1.1 : 1.3,cx+(o.foe ? 1.5 : 0),c0.y,o.foe ? -.3 : 0],[o.foe ? G : 1.35,cx,c0.y,0],[99,cx,c0.y,0]], p = kf(K, t), sp = kf(K, t+.05).distanceTo(kf(K, t-.05));
      A.g.visible = true; A.hurt(0); A.g.rotation.order = 'YXZ'; A.g.rotation.x = A.g.rotation.z = 0; A.at(p.add(V3(0,bob,0)), sp > .01 && !o.foe ? yaw2(kf(K,0), c0) : face); const cl0 = o.clips(G, E, o.w); A.seq2(sp > .01 && !o.air && !o.foe && A.an && A.an.walk ? [[0,'walk',1.2]] : cl0, t, .18);
      // where it holds the thing, and he his
      const out = o.at[0]*s, back = t > G && t < HOME + .3 ? .3 : 0, px = cx - o.r - (o.foe ? .1 : 0); P.path([[-1,px-1.9,0,1.0],[.1,px-1.9,0,1.0],[1.5,px,0,.12],[G+.1,px,0,.12],[G+.8,px-back,0,.15],[99,px-back,0,.15]], t); P.g.rotation.x = P.g.rotation.z = 0; const eye = V3(cx, o.y, 0); if (t > 1.2) P.face(eye);
      if (o.act) o.act(X, Q, t, u, G, E, cx); Q.at.copy(A.g.position).add(V3(-out, o.at[1]*s, 0)); if (Q.palm && t > G && t < E) Q.at.copy(Q.palm); if (o.air) Q.at.set(A.g.position.x, A.g.position.y + o.at[1]*s, A.g.position.z);
      const hold = ss(cl((t-.9)/.5))*(1-ss(cl((t-G-.1)/.35))) + ss(cl((t-E-.1)/.35)), up = ss(cl((t-HOME-.5)/.6)); if (hold > .01){ P.parts.right_arm.rotation.x = lerp(P.parts.right_arm.rotation.x, -1.25 - .2*up, Math.min(1, hold)); P.parts.right_arm.rotation.z = lerp(P.parts.right_arm.rotation.z, .05 - .25*up, Math.min(1, hold)); }
      const hand = () => { P.g.updateMatrixWorld(true); return P.parts.right_arm.localToWorld(V3(0,-.72,.12)); }, H = hand(); Q.h1.visible = t < G; Q.h2.visible = t > HOME; gleam(Q.h2, .3+.18*Math.sin(t*4.5));
      const [a, b] = Q.it, lit = u > .5, away = cl((t-E)/(HOME-E)), give = cl((t-G)/.3), show = t >= G && t <= HOME && !(o.gone && give >= 1 && t < E); a.visible = show && !lit; b.visible = show && lit; const g = lit ? b : a; g.position.copy(give < 1 ? H.clone().lerp(Q.at, ss(give)) : t < E ? Q.at.clone().add(V3(0, Q.hop || 0, 0)) : arc3(Q.at, H, away, .55)); const k = t < E ? lerp(.5/16, kz, ss(give)) : lerp(kz, .5/16, ss(away)); g.scale.setScalar(k*16);
      g.rotation.order = 'YXZ'; g.rotation.set(o.mob === 'knucklebone' ? -Math.PI/2*Math.min(ss(give), 1-ss(away)) : o.air ? 0 : Math.sin(t*3.4)*.26, face + (o.air ? t*1.75 : o.mob === 'knucklebone' ? Math.PI/2 : Math.sin(t*2.4)*.6) + away*5, 0); if (lit) gleam(b, .15 + .4*cl((u-.5)*2) + .15*Math.sin(t*6));
      Q.lamp.intensity = .4; Q.shine.position.copy(t > HOME ? H : g.position).add(V3(0,.35,.4)); Q.shine.intensity = t < G || o.gone && t < E ? 0 : lit ? (t > HOME ? .3 : .25+.45*cl((u-.5)*2)) : 0; if (t > G && t < HOME && !o.gone) X.pour('mo', 5 + 9*u, n => X.emit('end_rod', Q.at, {n, r:.22, v:[0,.35,0], sp:.25, size:.08, life:.8, col:'#c9b4ff'})); if (t > HOME) X.pour('mh', 5, n => X.emit('end_rod', H, {n, r:.2, v:[0,.3,0], sp:.2, size:.07, life:.8, col:'#c9b4ff'}));
      P.look(t < E ? Q.at.clone().add(V3(0,.1,0)) : t < HOME ? g.position : H, 1); Q.H = H; Q.eye = V3(px, 1.2, .1); Q.m = V3(cx - o.r*.5, lerp(.95, o.y, .4), 0); Q.g = g.position.clone(); },
    shots:[
      [0, {on:X => Q.m.clone(), at:(X,t,u) => V3(cx - .5 + .3*u, 1.35, 5.1 - .5*u), a:[0,0,4], fov:48, dof:.35}],
      [G-.45, {on:X => Q.at.clone().lerp(Q.H, o.y < 1 ? .45 : .25), at:(X,t,u) => V3(cx - 1.45 + .35*u, Math.max(1, o.y + .3), 2.6 - .2*u), a:[0,0,4], fov:52, follow:5, dof:.55}],
      [G+o.w*.42, {on:X => V3(cx - (o.air ? 0 : .25), o.y + (o.bolt ? .4 : .05), 0), at:(X,t,u) => V3(cx - 1.5 - .3*u, Math.max(.8, o.y*.95), o.air ? 4.6 : o.y > 1 ? 2.9 : 2.5), a:[0,0,4], fov:id === 'storm-shardmole' ? 58 : 48, follow:5, dof:.4}],
      [E-.25, {on:X => Q.m.clone().add(V3(0,.05,0)), at:(X,t,u) => V3(cx - .6 - .2*u, 1.4, 4.6), a:[0,0,4], fov:48, dof:.35}],
      [HOME+.55, {on:X => Q.H.clone().add(V3(-.12,.1,0)), at:(X,t,u) => V3(cx - o.r + .95 - .15*u, 1.55, 1.75 - .2*u), a:[0,0,4], fov:46, follow:5, dof:.7, focus:X => Q.H}]].map(([t, q]) => [t, {...q, on:mine(q.on), at:mine(q.at), focus:mine(q.focus)}]),
    caps:[[.4,o.caps[0]],[G-.75,o.caps[1]],[G+o.w*.3,o.caps[2]],[E-.3,o.caps[3]],[HOME+.6,o.caps[4]],[dur-.3,'']],
    cues:[...(o.foe ? [[.4, X => X.snd('chainbound_crawler/ambient',.8)]] : []),[G, X => { X.snd(o.take,.9); X.snd('enhancement/take',.6); if (o.foe) X.shake(.5); }],...o.cues(G, o.w, () => Q),[E, X => { X.snd('enhancement/charged',1); X.flash(Q.at.clone().add(V3(0,.4,.6)), '#c4a8ff', 1, .5); X.emit('end_rod', Q.at, {n:20, r:.2, shell:true, v:[0,.6,0], sp:1.2, size:.11, life:.9, col:'#d6c4ff'}); }],[HOME, X => X.snd('enhancement/take',.5,1.2)]]}; };
const yaw2 = (a, b) => Math.atan2(b.x-a.x, b.z-a.z), arc3 = (a, b, u, h) => a.clone().lerp(b, u).add(V3(0, Math.sin(Math.PI*cl(u))*h, 0));
const trailer = (id, o) => { SC['trailer_' + id] = () => stage(id, chapters({...o, more:[...(o.more || []), ...(CHARGE[id] ? [charge(id)] : []), ...(KNOCK[id] ? [knock(id)] : [])]})); };
const cellAt = (X, x, y, z) => X.cell(x, y, z) || '';
window.TR = Object.assign({trailer, charge, gleam, SET, solid, meadow, line, cl, lerp, rad, yaw:(a, b) => Math.atan2(b.x-a.x, b.z-a.z), arc:(a, b, u, h) => a.clone().lerp(b, u).add(V3(0, Math.sin(Math.PI*cl(u))*h, 0))}, W);
}
