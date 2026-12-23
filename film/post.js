// The film's camera and darkroom: draws a stage scene to a float buffer, then sky-matched fog, ambient occlusion, light
// shafts through the real shadow map, depth of field, bloom, a filmic curve, grain and edge smoothing.
{
const TH = window.THREE, V = (x, y) => new TH.Vector2(x, y);
const SKY = `
uniform vec3 sTop, sHor, sLow, sGlow, sSun; uniform float sTime, sStars, sNeb;
float h3(vec3 p){ p = fract(p*vec3(.1031,.1030,.0973)); p += dot(p, p.yxz+33.33); return fract((p.x+p.y)*p.z); }
float n3(vec3 p){ vec3 i = floor(p), f = fract(p); f = f*f*(3.-2.*f); return mix(mix(mix(h3(i),h3(i+vec3(1,0,0)),f.x),mix(h3(i+vec3(0,1,0)),h3(i+vec3(1,1,0)),f.x),f.y),mix(mix(h3(i+vec3(0,0,1)),h3(i+vec3(1,0,1)),f.x),mix(h3(i+vec3(0,1,1)),h3(i+vec3(1,1,1)),f.x),f.y),f.z); }
float fb(vec3 p){ return n3(p)*.5+n3(p*2.03)*.26+n3(p*4.1)*.14+n3(p*8.3)*.08; }
vec3 haze(vec3 d){ float u = d.y; vec3 c = u > 0. ? mix(sHor, sTop, 1.-exp(-u*3.4)) : mix(sHor, sLow, 1.-exp(u*4.)); float s = max(dot(d, sSun), 0.); return c + sGlow*(pow(s, 5.)*.35 + pow(s, 48.)*.9); }
vec3 sky(vec3 d){ vec3 c = haze(d); float up = smoothstep(-.35, .5, d.y);
  float n = fb(d*2.6+vec3(0.,sTime*.006,0.)), m = fb(d*5.+vec3(n*2.2,0.,sTime*.01)); c += sNeb*up*(vec3(.10,.20,.34)*pow(m,2.4)*1.6 + vec3(.30,.13,.42)*pow(n,3.2)*2.);
  vec3 q = d*150., g = floor(q); float r = h3(g); if (r > .9965){ float t = length(fract(q)-.5); c += sStars*vec3(.75,.92,1.)*smoothstep(.34,.0,t)*(.5+.5*sin(sTime*(1.+r*900.-896.)+r*4000.))*smoothstep(-.25,.25,d.y)*2.2; }
  vec3 q2 = d*320., g2 = floor(q2); float r2 = h3(g2+7.); if (r2 > .996) c += sStars*.35*vec3(.8,.85,1.)*smoothstep(.45,.0,length(fract(q2)-.5));
  return c; }`;
const QUAD = `varying vec2 vUv; void main(){ vUv = uv; gl_Position = vec4(position.xy, 0., 1.); }`;
const su = () => ({sTop:{value:new TH.Color()}, sHor:{value:new TH.Color()}, sLow:{value:new TH.Color()}, sGlow:{value:new TH.Color()}, sSun:{value:new TH.Vector3(0,1,0)}, sTime:{value:0}, sStars:{value:1}, sNeb:{value:1}});
const rt = (w, h, o={}) => { const t = new TH.WebGLRenderTarget(w, h, Object.assign({type:TH.HalfFloatType, minFilter:TH.LinearFilter, magFilter:TH.LinearFilter, depthBuffer:false}, o)); t.texture.generateMipmaps = false; return t; };
class Post {
  constructor(R, w, h){
    this.R = R; this.w = w; this.h = h; const hw = w >> 1, hh = h >> 1, qw = w >> 2, qh = h >> 2;
    this.main = rt(w, h, {depthBuffer:true}); this.main.depthTexture = new TH.DepthTexture(w, h, TH.UnsignedIntType);
    this.ao = rt(hw, hh); this.ao2 = rt(hw, hh); this.sh = rt(qw, qh); this.sh2 = rt(qw, qh); this.lit = rt(w, h); this.dof = rt(hw, hh); this.foc = rt(w, h); this.ldr = rt(w, h, {type:TH.UnsignedByteType});
    this.bl = [1,2,3,4,5].map(i => [rt(Math.max(4, w >> i), Math.max(4, h >> i)), rt(Math.max(4, w >> i), Math.max(4, h >> i))]);
    this.cam = new TH.OrthographicCamera(-1,1,1,-1,0,1); this.q = new TH.Mesh(new TH.PlaneGeometry(2,2)); this.q.frustumCulled = false; this.s = new TH.Scene(); this.s.add(this.q);
    const m = (u, f, x={}) => new TH.ShaderMaterial(Object.assign({uniforms:u, vertexShader:QUAD, fragmentShader:f, depthTest:false, depthWrite:false}, x)), t = () => ({value:null});
    const cam = () => ({tD:t(), near:{value:.1}, far:{value:3000}, iP:{value:new TH.Matrix4()}, iV:{value:new TH.Matrix4()}});
    const POS = `uniform sampler2D tD; uniform float near, far; uniform mat4 iP, iV; varying vec2 vUv; float dz(vec2 u){ return texture2D(tD, u).x; } vec3 vp(vec2 u, float d){ vec4 p = iP*vec4(vec3(u, d)*2.-1., 1.); return p.xyz/p.w; }
      float ign(vec2 p){ return fract(52.9829189*fract(dot(p, vec2(.06711056,.00583715)))); }`;
    this.mAO = m({...cam(), pr:{value:1}, rad:{value:.9}}, POS + `uniform float pr, rad;
      void main(){ float d = dz(vUv); if (d >= .99999){ gl_FragColor = vec4(1.); return; } vec3 p = vp(vUv, d); vec2 px = 1./vec2(textureSize(tD, 0));
        vec3 a = vp(vUv+vec2(px.x,0.), dz(vUv+vec2(px.x,0.)))-p, b = p-vp(vUv-vec2(px.x,0.), dz(vUv-vec2(px.x,0.))), c = vp(vUv+vec2(0.,px.y), dz(vUv+vec2(0.,px.y)))-p, e = p-vp(vUv-vec2(0.,px.y), dz(vUv-vec2(0.,px.y)));
        vec3 n = normalize(cross(abs(a.z) < abs(b.z) ? a : b, abs(c.z) < abs(e.z) ? c : e)); float r = rad*pr/max(-p.z, .3), o = 0., an = ign(gl_FragCoord.xy)*6.283;
        for (int i=0;i<12;i++){ float k = (float(i)+.5)/12., g = an+float(i)*2.39996; vec2 u = vUv+vec2(cos(g)*px.x/px.y, sin(g))*r*sqrt(k)*.5; vec3 v = vp(u, dz(u))-p; float l = length(v); o += max(dot(v, n)/(l+.001)-.12, 0.)*smoothstep(rad*1.6, 0., l); }
        gl_FragColor = vec4(vec3(1.-clamp(o/12.*2.7, 0., 1.)), 1.); }`);
    this.mBlur = m({tA:t(), tD:t(), px:{value:V()}, near:{value:.1}, far:{value:3000}}, `uniform sampler2D tA, tD; uniform vec2 px; uniform float near, far; varying vec2 vUv; float L(float d){ return near*far/(far-d*(far-near)); }
      void main(){ float d0 = L(texture2D(tD, vUv).x), w = 0.; vec4 s = vec4(0.); for (int i=-3;i<=3;i++){ vec2 u = vUv+px*float(i); float k = exp(-abs(L(texture2D(tD, u).x)-d0)*3./(1.+d0*.1))*(1.-abs(float(i))*.2); s += texture2D(tA, u)*k; w += k; } gl_FragColor = s/max(w, .001); }`);
    this.mShaft = m({...cam(), tS:t(), sM:{value:new TH.Matrix4()}, eye:{value:new TH.Vector3()}, sun:{value:new TH.Vector3()}, len:{value:40}, sOn:{value:1}, tim:{value:0}}, `#include <packing>\n` + POS + `uniform sampler2D tS; uniform mat4 sM; uniform vec3 eye, sun; uniform float len, tim, sOn;
      float h(vec3 p){ p = fract(p*.1031); p += dot(p, p.yzx+33.33); return fract((p.x+p.y)*p.z); } float nz(vec3 p){ vec3 i = floor(p), f = fract(p); f = f*f*(3.-2.*f); return mix(mix(mix(h(i),h(i+vec3(1,0,0)),f.x),mix(h(i+vec3(0,1,0)),h(i+vec3(1,1,0)),f.x),f.y),mix(mix(h(i+vec3(0,0,1)),h(i+vec3(1,0,1)),f.x),mix(h(i+vec3(0,1,1)),h(i+vec3(1,1,1)),f.x),f.y),f.z); }
      void main(){ vec3 p = (iV*vec4(vp(vUv, min(dz(vUv), .99999)), 1.)).xyz, r = p-eye; float L = min(length(r), len); r = normalize(r); float s = 0., j = ign(gl_FragCoord.xy);
        for (int i=0;i<26;i++){ vec3 q = eye+r*L*(float(i)+j)/26.; vec4 c = sM*vec4(q, 1.); c.xyz /= c.w; float v = 1.; if (c.x > 0. && c.x < 1. && c.y > 0. && c.y < 1. && c.z < 1.) v = step(c.z-.002, unpackRGBAToDepth(texture2D(tS, c.xy))); s += v*(.45+1.1*nz(q*.33+vec3(tim*.12,-tim*.05,tim*.07))); }
        float g = max(dot(r, sun), 0.); s *= L/len/26.*(.25+1.1*pow(g, 3.)); gl_FragColor = vec4(vec3(s*sOn), 1.); }`);
    this.mLit = m({...cam(), ...su(), tC:t(), tAO:t(), tSh:t(), eye:{value:new TH.Vector3()}, fN:{value:14}, fF:{value:60}, fMax:{value:1}, fH:{value:0}, fHk:{value:0}, shC:{value:new TH.Color()}, aoK:{value:1}}, POS + SKY + `uniform sampler2D tC, tAO, tSh; uniform vec3 eye, shC; uniform float fN, fF, fMax, fH, fHk, aoK;
      void main(){ vec3 c = texture2D(tC, vUv).rgb; float d = dz(vUv); if (d < .99999){ vec3 v = vp(vUv, d), w = (iV*vec4(v, 1.)).xyz, r = w-eye; float l = length(r); r /= l; float a = mix(1., texture2D(tAO, vUv).r, aoK*smoothstep(90., 20., l)); float lum = dot(c, vec3(.3,.6,.1)); c *= mix(vec3(a), mix(vec3(a*.96, a*.98, a), vec3(1.), .1), 1.-smoothstep(.8, 2.5, lum)); 
          float f = 1.-exp(-pow(max(l-fN*.4, 0.)/(fF*.62), 1.5)); f = max(f, fHk*smoothstep(0., 1., (fH-w.y)*.12)*smoothstep(2., 26., l)); c = mix(c, haze(r), min(f, fMax)); }
        c += texture2D(tSh, vUv).r*shC; gl_FragColor = vec4(c, 1.); }`);
    this.mDof = m({tC:t(), tD:t(), near:{value:.1}, far:{value:3000}, foc:{value:8}, ap:{value:.5}, asp:{value:2}}, `uniform sampler2D tC, tD; uniform float near, far, foc, ap, asp; varying vec2 vUv; float L(vec2 u){ float d = texture2D(tD, u).x; return near*far/(far-d*(far-near)); } float coc(float z){ return clamp(abs(z-foc)/z*ap, 0., 1.); }
      void main(){ float z = L(vUv), c = coc(z); vec3 s = min(texture2D(tC, vUv).rgb, 9.); float w = 1.; for (int i=0;i<30;i++){ float k = sqrt((float(i)+.5)/30.), g = float(i)*2.39996; vec2 u = vUv+vec2(cos(g)/asp, sin(g))*k*.0165; float q = L(u), b = coc(q); if (q > z) b = min(b, c*1.6); float a = smoothstep(k-.25, k+.05, b); s += min(texture2D(tC, u).rgb, 9.)*a; w += a; } gl_FragColor = vec4(s/w, c); }`);
    this.mFoc = m({tC:t(), tB:t()}, `uniform sampler2D tC, tB; varying vec2 vUv; void main(){ vec4 b = texture2D(tB, vUv); gl_FragColor = vec4(mix(texture2D(tC, vUv).rgb, b.rgb, smoothstep(.06, .3, b.a)), 1.); }`);
    this.mDown = m({tC:t(), px:{value:V()}, first:{value:0}, th:{value:1}}, `uniform sampler2D tC; uniform vec2 px; uniform float first, th; varying vec2 vUv; vec3 g(vec2 o){ vec3 c = texture2D(tC, vUv+o*px).rgb; if (first > .5){ float l = max(c.r, max(c.g, c.b)); c *= smoothstep(th*.6, th*1.7, l)/(1.+l*.12); } return c; } void main(){ gl_FragColor = vec4((g(vec2(-1,-1))+g(vec2(1,-1))+g(vec2(-1,1))+g(vec2(1,1)))*.2+g(vec2(0))*.2, 1.); }`);
    this.mUp = m({tC:t(), tB:t(), px:{value:V()}}, `uniform sampler2D tC, tB; uniform vec2 px; varying vec2 vUv; void main(){ vec3 s = vec3(0.); for (int i=-1;i<=1;i++) for (int j=-1;j<=1;j++) s += texture2D(tC, vUv+vec2(i,j)*px).rgb*(2.-abs(float(i)))*(2.-abs(float(j))); gl_FragColor = vec4(texture2D(tB, vUv).rgb+s/16., 1.); }`);
    this.mTone = m({tC:t(), tB:t(), ex:{value:1}, bk:{value:.09}, dark:{value:0}, white:{value:0}, sat:{value:1.06}, con:{value:0}, lift:{value:new TH.Vector3(.0,.004,.012)}, gain:{value:new TH.Vector3(1.03,1,.98)}}, `uniform sampler2D tC, tB; uniform float ex, bk, dark, white, sat, con; uniform vec3 lift, gain; varying vec2 vUv;
      vec3 aces(vec3 v){ v = mat3(.59719,.076,.0284,.35458,.90834,.13383,.04823,.01566,.83777)*v; v = (v*(v+.0245786)-.000090537)/(v*(.983729*v+.432951)+.238081); return clamp(mat3(1.60475,-.10208,-.00327,-.53108,1.10813,-.07276,-.07367,-.00605,1.07602)*v, 0., 1.); }
      void main(){ vec2 d = vUv-.5; vec3 c = texture2D(tC, vUv).rgb+texture2D(tB, vUv).rgb*bk; c *= ex*(1.-dot(d*vec2(1.,.8), d*vec2(1.,.8))*.95); c = aces(c*1.35); float l = dot(c, vec3(.3,.59,.11)); c = mix(vec3(l), c, sat); c = c*gain+lift*(1.-l); c = pow(max(c, 0.), vec3(.4545)); c = mix(c, c*c*(3.-2.*c), con); c = mix(c, vec3(.93,.97,1.), white)*(1.-dark); gl_FragColor = vec4(c, 1.); }`);
    this.mEnd = m({tC:t(), px:{value:V()}, seed:{value:0}, gr:{value:.022}}, `uniform sampler2D tC; uniform vec2 px; uniform float seed, gr; varying vec2 vUv; float l(vec3 c){ return dot(c, vec3(.3,.59,.11)); } float r(vec2 p){ vec3 q = fract(vec3(p.xyx)*.1031); q += dot(q, q.yzx+33.33); return fract((q.x+q.y)*q.z); }
      void main(){ vec3 m = texture2D(tC, vUv).rgb; float a = l(texture2D(tC, vUv+px*vec2(-1,-1)).rgb), b = l(texture2D(tC, vUv+px*vec2(1,-1)).rgb), c = l(texture2D(tC, vUv+px*vec2(-1,1)).rgb), d = l(texture2D(tC, vUv+px*vec2(1,1)).rgb), e = l(m), lo = min(e, min(min(a,b), min(c,d))), hi = max(e, max(max(a,b), max(c,d)));
        vec3 o = m; if (hi-lo > max(.04, hi*.1)){ vec2 v = vec2(-((a+b)-(c+d)), (a+c)-(b+d)); float k = max((a+b+c+d)*.03, .0078); v = clamp(v/(min(abs(v.x), abs(v.y))+k), -6., 6.)*px; vec3 A = .5*(texture2D(tC, vUv+v*(-.1667)).rgb+texture2D(tC, vUv+v*.1667).rgb), B = A*.5+.25*(texture2D(tC, vUv-v*.5).rgb+texture2D(tC, vUv+v*.5).rgb); float q = l(B); o = q < lo || q > hi ? A : B; }
        o += (r(gl_FragCoord.xy+seed*vec2(37.,91.))-.5)*gr*(1.2-l(o)); gl_FragColor = vec4(o, 1.); }`);
    this.dome = new TH.Mesh(new TH.SphereGeometry(900, 32, 20), new TH.ShaderMaterial({uniforms:su(), side:TH.BackSide, depthWrite:false, depthTest:false, vertexShader:`varying vec3 vD; void main(){ vD = position; gl_Position = projectionMatrix*modelViewMatrix*vec4(position, 1.); }`, fragmentShader:SKY + `varying vec3 vD; void main(){ gl_FragColor = vec4(sky(normalize(vD)), 1.); }`})); this.dome.renderOrder = -99; this.dome.frustumCulled = false; this.dome.castShadow = false;
  }
  pass(m, out){ this.q.material = m; this.R.setRenderTarget(out || null); this.R.render(this.s, this.cam); }
  // o: the scene's look (see FILM.look in stage.js), plus {t, focus, dark, white}
  render(scene, cam, key, o){
    const R = this.R, U = (m, v) => { for (const k in v) if (m.uniforms[k]) m.uniforms[k].value = v[k]; }, w = this.w, h = this.h;
    const sky = {sTop:o.top, sHor:o.hor, sLow:o.low, sGlow:o.glow, sSun:o.sun, sTime:o.t, sStars:o.stars, sNeb:o.neb};
    U(this.dome.material, sky); this.dome.position.copy(cam.position); if (this.dome.parent !== scene) scene.add(this.dome); scene.background = null; scene.fog = null;
    R.setClearColor(0x000000, 1); R.setRenderTarget(this.main); R.clear(); R.render(scene, cam);
    const c = {tD:this.main.depthTexture, near:cam.near, far:cam.far, iP:cam.projectionMatrixInverse, iV:cam.matrixWorld, eye:cam.position}, r = R.autoClear; R.autoClear = false;
    U(this.mAO, {...c, pr:cam.projectionMatrix.elements[5], rad:o.aoR || .9}); this.pass(this.mAO, this.ao);
    U(this.mBlur, {tA:this.ao.texture, tD:c.tD, near:cam.near, far:cam.far, px:V(2/w, 0)}); this.pass(this.mBlur, this.ao2); U(this.mBlur, {tA:this.ao2.texture, px:V(0, 2/h)}); this.pass(this.mBlur, this.ao);
    const S = key && key.castShadow && key.shadow.map; U(this.mShaft, {...c, tS:S ? S.texture : null, sM:key.shadow.matrix, sun:key.position.clone().sub(key.target.position).normalize(), len:o.shLen || 40, sOn:S ? 1 : 0, tim:o.t}); this.pass(this.mShaft, this.sh);
    U(this.mBlur, {tA:this.sh.texture, px:V(4/w, 0)}); this.pass(this.mBlur, this.sh2); U(this.mBlur, {tA:this.sh2.texture, px:V(0, 4/h)}); this.pass(this.mBlur, this.sh);
    U(this.mLit, {...c, ...sky, tC:this.main.texture, tAO:this.ao.texture, tSh:this.sh.texture, fN:o.fog[0], fF:o.fog[1], fMax:o.fMax ?? .97, fH:o.fH ?? -99, fHk:o.fHk ?? 0, shC:o.shaft, aoK:o.ao ?? 1}); this.pass(this.mLit, this.lit);
    let img = this.lit; if ((o.ap ?? .5) > .01){ U(this.mDof, {tC:img.texture, tD:c.tD, near:cam.near, far:cam.far, foc:o.focus, ap:o.ap ?? .5, asp:w/h}); this.pass(this.mDof, this.dof); U(this.mFoc, {tC:img.texture, tB:this.dof.texture}); this.pass(this.mFoc, this.foc); img = this.foc; }
    let src = img; this.bl.forEach(([a], i) => { U(this.mDown, {tC:src.texture, px:V(1/src.width, 1/src.height), first:i ? 0 : 1, th:o.th ?? 1}); this.pass(this.mDown, a); src = a; });
    for (let i=this.bl.length-2;i>=0;i--){ U(this.mUp, {tC:src.texture, tB:this.bl[i][0].texture, px:V(1/src.width, 1/src.height)}); this.pass(this.mUp, this.bl[i][1]); src = this.bl[i][1]; }
    U(this.mTone, {tC:img.texture, tB:src.texture, ex:o.ex ?? 1, bk:o.bloom ?? .12, dark:o.dark || 0, white:o.white || 0, sat:o.sat ?? 1.06, con:o.con ?? 0}); this.pass(this.mTone, this.ldr);
    U(this.mEnd, {tC:this.ldr.texture, px:V(1/w, 1/h), seed:Math.floor(o.t*24)%97, gr:o.gr ?? .022}); this.pass(this.mEnd, null); R.autoClear = r;
  }
}
window.Post = Post;
}
