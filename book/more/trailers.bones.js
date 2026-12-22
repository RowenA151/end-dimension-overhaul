// Trailer of the Knucklebone, of the Bone Shoals.
{
const {trailer, SET, TH, V3, ss, seg, cl, lerp, hn, line} = window.TR, W = window.WK, PI = Math.PI, B = window.BLK.blocks;
const ang = a => Math.atan2(Math.sin(a), Math.cos(a)), yaw = (a, b) => Math.atan2(b.x-a.x, b.z-a.z);
const film = L => L.map(([t, q]) => [t, {a:[0,0,3], ...q}]); // shots placed outright by `at`

window.ICONDEF('dragon-marrow', 'dragon-marrow', {a:'#6b6038',b:'#fbf0bd',c:'#f2e3a6',d:'#fffef0',e:'#cdbb7c',f:'#a4935a',g:'#6f6a52',h:'#eeead8',i:'#c2bc9e',j:'#e2ddc6',k:'#d5cfb4',l:'#a59f82'}, null, ['................','......aaa.......','.....abbcaa.....','....abddbcea....','...abddbbccea...','...abdbcbccefa..','..gacbbccbcefag.','.ghaecbccceefaig','.ghjafeceeffakig','.ghjjaaaaaaakkig','..ghjjjkkkkkkig.','..ghjjkkjkkkiig.','...ghjjkkkkiig..','....ggkkkilgg...','......ggggg.....','................']);
window.ICONDEF('bone-plume', 'bone-plume', {a:'#0a2630',b:'#e6fffb',c:'#a6f3ea',d:'#56d3cb',e:'#279a9a',f:'#17606c',g:'#0f3a48',h:'#6f6a52',i:'#eeead8',j:'#e2ddc6',k:'#d5cfb4',l:'#c2bc9e'}, null, ['....a..aa..a....','...abaabbaaba...','..accacbbcacca..','..adcadccdacda..','.abadcdccdcadba.','.accaeddddeacca.','..adcaeddeacda..','...adeeeeeeea...','....aeeffeea....','.....afggfa.....','.....hijklh.....','.....hlkklh.....','.....hijklh.....','....hiijkklh....','....hlkkkllh....','.....hhhhhh.....']);
// a Bone Plume under a name that tells the stage it is a small plant: it hides no face of the bone behind it, and it sways
for (const d of ['','_n','_e','_s','_w']) B['plume'+d+'_sprout'] = B['bone_plume'+d];

// ---------- the Bone Shoals: Void Slate in tilted plates with cracks between them, End Stone dust in patches, and the skeleton (terrain/DragonBones) at .8 of its size ----------
const SPOTS = [[0,0,6.5],[18,5,6.5],[-19,3,7],[-16.5,12,5],[-14.5,18,5],[-13,24,5]], SC8 = .8, Z0 = 14; // where the scenes play: level ground
const BS = {
  plate(x, z){ let a = 9e9, b = 9e9, id = null; const S = 7; for (let i=Math.floor(x/S)-1;i<=x/S+1;i++) for (let j=Math.floor(z/S)-1;j<=z/S+1;j++){ const px = (i+.15+.7*hn(i,j,3))*S, pz = (j+.15+.7*hn(i,j,4))*S, d = Math.hypot(x-px, z-pz); if (d < a){ b = a; a = d; id = [i,j,px,pz]; } else if (d < b) b = d; }
    const [i,j,px,pz] = id; return {edge:b-a, h:(hn(i,j,5)-.35)*2.6 + (hn(i,j,6)-.5)*.42*(x-px) + (hn(i,j,7)-.5)*.42*(z-pz)}; },
  ground(X){ for (let x=-34;x<=34;x++) for (let z=-34;z<=34;z++){ const r = Math.hypot(x*.95, z); if (r > 34 - 4*hn(x>>1,z>>1,8)) continue; const flat = Math.min(...SPOTS.map(([a,b,R]) => Math.hypot(x-a, z-b)-R), Math.abs(x) < (z > 4 ? 6.5 : 3.4) && z > -3 && z < 27 ? -1 : 9), p = BS.plate(x, z), k = cl(flat/3.2), side = Math.max(0, 1-Math.abs(Math.abs(x)-13)/6)*1.2;
      if (flat > .5 && p.edge < .75) continue; const h = Math.round((p.h+side)*k), dust = SET.vein(x+40, z+7, 12, 5) > .8 || Math.hypot(x+.5,z-.5) < 2.1+hn(x,z,2) && hn(x,z,9) > .25 || Math.hypot(x-17,z-5) < 1.8+hn(x,z,2);
      for (let y=h;y>=h-3;y--) X.put(x, y, z, y === h && hn(x,z,11) > .988 && flat > 0 ? 'bone_block_x' : y === h && dust ? 'end_stone' : 'void_slate'); if (dust && flat > 1.5 && SET.vein(x+40, z+7, 12, 5) > .97 && hn(x>>1,z>>1,13) > .45) X.put(x, h+1, z, 'end_stone'); } },
  capsule(X, a, b, r0, r1){ const d = [0,1,2].map(i => b[i]-a[i]), l2 = d[0]*d[0]+d[1]*d[1]+d[2]*d[2], r = Math.max(r0, r1), m = d.map(Math.abs), ax = m[1] >= m[0] && m[1] >= m[2] ? '' : m[0] >= m[2] ? '_x' : '_z', lo = i => Math.floor(Math.min(a[i],b[i])-r), hi = i => Math.max(a[i],b[i])+r;
    for (let x=lo(0);x<=hi(0);x++) for (let y=lo(1);y<=hi(1);y++) for (let z=lo(2);z<=hi(2);z++){ const p = [x-a[0],y-a[1],z-a[2]], t = l2 < 1e-9 ? 0 : cl((p[0]*d[0]+p[1]*d[1]+p[2]*d[2])/l2), q = Math.hypot(p[0]-t*d[0], p[1]-t*d[1], p[2]-t*d[2]); if (q > r0+(r1-r0)*t) continue; if (SPOTS.some(([sx,sz,R]) => y > 0 && y < 4 && Math.hypot(x-sx,z-sz) < R-2)) continue;
      const n = hn(x*7+y, z*5-y, 21); X.put(x, y, z, n > .955 ? (n > .985 ? 'marrow_bone_lit' : 'marrow_bone')+ax : 'bone_block'+ax); X.bones.push([x,y,z]); } },
  // from the fall's own frame (u toward the head, v aside, y over the ground) to the set's
  bone(X, u0, v0, y0, u1, v1, y1, r0, r1){ const f = (u, v, y) => [v*SC8, y*SC8, Z0-u*SC8]; BS.capsule(X, f(u0,v0,y0), f(u1,v1,y1), r0*SC8, r1*SC8); },
  spine:t => 9.5 + 9.5*Math.sin(PI*Math.min(.5, t*.85)) - 3.5*Math.max(0, t-.6)/.4,
  vert(X, u, v, y, du, dv, r, spike, wing){ BS.bone(X, u-du*.9, v-dv*.9, y, u+du*.9, v+dv*.9, y, r, r); if (spike > 0) BS.bone(X, u, v, y+r*.6, u-du*1.4, v-dv*1.4, y+r+spike, r*.55, .5); if (wing > 0) for (const s of [-1,1]) BS.bone(X, u, v, y, u-dv*wing*s, v+du*wing*s, y-.4, r*.5, .5); },
  skeleton(X){ X.bones = []; const up = 3; // the trough's floor lies three under the ground it struck
    for (let u=-20;u<=36;u+=3.4){ const t = (u+20)/56; BS.vert(X, u, .8*Math.sin(u*.13), BS.spine(t)+up, 1.1, 0, 1.95, 2.2+3.2*Math.sin(PI*Math.min(1,t*1.1)), 2.6); }
    BS.bone(X, -20,0,9.5+up, 8,0,BS.spine(.5)+up, 1.1,1.1); BS.bone(X, 8,0,BS.spine(.5)+up, 36,0,BS.spine(1)+up, 1.1,1.1);
    for (let i=0;i<9;i++){ const u = -12+i*5.5, t = (u+20)/56, y0 = BS.spine(t), k = .72+.42*Math.sin(PI*(i+.8)/9.6); for (const s of [-1,1]){ const end = (s > 0 ? [2,6] : [4]).includes(i) ? 62 : 150, w = 14*k, h = (y0+3)/1.87, lean = 5+3*hn(i,s,31); let p = [u,0,y0+up];
      for (let d=1;d<=15;d++){ const a = end*d/15*PI/180, f = d/15*end/150, q = [u-lean*f*f, s*w*Math.sin(a), y0-h*(1-Math.cos(a))+up]; BS.bone(X, ...p, ...q, lerp(1.45,.95,f), lerp(1.45,.95,f)); p = q; }
      if (end < 140 && i === 2) BS.bone(X, u-2, s*(w+3), 2.4, u-9, s*(w+11), 5.2, 1.05, .8); } }
    BS.bone(X, 19,0,.2, 34,0,1.4, 1.3,1.8); // the breastbone, half sunk
    for (const s of [-1,1]){ BS.bone(X, -16,0,12.5, -23,s*7,15.5, 1.6,2.1); BS.bone(X, -23,s*7,15.5, -29,s*7.5,11.5, 2.1,1.1); }
    let p = [36,0,BS.spine(1)+up]; for (let i=1;i<=8;i++){ const t = i/8, q = [lerp(36,61,t), 6*ss(t)-5*Math.sin(PI*t), lerp(BS.spine(1),9.2,ss(t))-2.5*Math.sin(PI*t)+up], l = Math.hypot(q[0]-p[0], q[1]-p[1]); BS.vert(X, ...q, (q[0]-p[0])/l, (q[1]-p[1])/l, lerp(1.95,1.7,t), 2.6*(1-.5*t), 2.1); BS.bone(X, ...p, ...q, 1.05, 1.05); p = q; } },
  // Bone Plumes in colonies on the open faces of the bones. The near ones are blocks of their own, for they draw in
  plumes(X){ X.pl = []; const D = [['',0,1,0],['_e',1,0,0],['_w',-1,0,0],['_s',0,0,1],['_n',0,0,-1]]; for (const [x,y,z] of X.bones) if (SET.vein(x+y+60, z-y+60, 17, 3.5) > .72) D.forEach(([d,a,b,c], i) => { if (hn(x*3+a+y, z*3+c-y, 40+i) > .1 || X.has(x+a,y+b,z+c)) return; const near = SPOTS.some(([p,q]) => Math.hypot(x-p,z-q) < 11 && y < 6); if (near) BS.plume(X, x+a, y+b, z+c, d); else X.put(x+a, y+b, z+c, 'plume'+d+'_sprout'); }); },
  plume(X, x, y, z, d=''){ const o = X.blk('bone_plume'+d, x, y-.5, z), s = X.blk('bone_plume_shut'+d, x, y-.5, z); X.pl.push({o, s, p:V3(x, y-.5, z)}); },
};
const LOOK = {biome:'bone_shoals', cave:true, haze:'#5a6872', hazeK:.95, top:'#171c26', fog:[10,58], amb:.66, ambCol:'#c3cbe0', skyCol:'#aebfd4', bounce:'#4a4a58', key:.54, keyCol:'#fff1dc', keyAt:[-9,20,8], far:70, shadow:15, rim:.7, rimCol:'#a9d4e0', fill:.4, fillCol:'#d8dcf0', bloom:.6, expo:1.16, tint:'#fdf6ee', lift:'#0c0d1c', moteN:110, moteCol:'#e8e6dc', mote:'white_ash'};

// ---------- the crab ----------
const K = {
  WALK:.75, RUN:1.823, // blocks a second its clips' feet are planted at (Knucklebone.java)
  // which of the three houses it wears
  house(A, h){ if (A.ready) for (const n of ['knuckle','block','skull']) A.bone('shell_'+n).visible = n === h; },
  // a way over the ground through [t, x, z] keys, with how far along it has come (so no foot slides) and which way it goes
  way(L){ const k3 = L.map(([t,x,z]) => [t,x,0,z]), T0 = L[0][0], n = Math.ceil((L[L.length-1][0]-T0)/.04)+1, d = [0], y = []; let last = null; for (let i=1;i<=n;i++) d.push(d[i-1]+line(k3,T0+i*.04).distanceTo(line(k3,T0+(i-1)*.04)));
    for (let i=0;i<=n;i++){ const a = line(k3,T0+i*.04-.1), b = line(k3,T0+i*.04+.1); if (Math.hypot(b.x-a.x,b.z-a.z) > .02){ const q = yaw(a,b); if (last === null) for (let j=0;j<i;j++) y[j] = q; last = last === null ? q : last+ang(q-last); } y[i] = last || 0; }
    const get = (A, t) => { const u = cl((t-T0)/.04,0,n), i = Math.min(n-1,u|0); return lerp(A[i],A[i+1],u-i); }; return {p:t => line(k3,t), d:t => get(d,t), y:t => (get(y,t-.12)+get(y,t)+get(y,t+.12))/3}; },
  step:(t0, clip, w, t) => [t0, clip, 1e-9, w.d(t)/(clip === 'run' ? K.RUN : K.WALK)],
  // turned to look somewhere for a while: [from, until, which way, how fast]
  aim(y, t, L){ for (const [a,b,q,d=.4] of L){ const k = seg(t,a,a+d)*(1-seg(t,b,b+d)); y += ang(q-y)*k; } return y; },
  // each eye turns on its own stalk (anim/life/creatures/KnuckleboneLife), and it blinks
  eyes(A, p, k=1, sd=0, t=0){ if (!A.ready) return; const e = A.wpos('head'), a = cl(ang(Math.atan2(p.x-e.x,p.z-e.z)-A.g.rotation.y),-1.1,1.1), h = cl(Math.atan2(p.y-e.y,Math.hypot(p.x-e.x,p.z-e.z)),-.5,.9); for (const [n,o] of [['l',0],['r',.12]]){ const b = A.bone('stalk_'+n); b.rotation.z += (-a*.42)*k*(1-o); b.rotation.x += (-h*.34 + .1)*k; b.rotation.y += -a*.5*k; }
    for (const [n,o] of [['eye_left',0],['eye_right',.05]]){ const u = ((t+sd*1.7+o)%3.3)/.16; if (u < 1) A.bone(n).scale.y *= 1-.88*Math.sin(u*PI); } },
  set(A, h, p, y){ A.still = true; A.g.visible = true; A.hurt(0); K.house(A, h); A.at(p.clone().setY(.015), y); },
  // shut in, nothing of it moves; the stage's own weight is taken off it too
  play(A, L, t, bl=.18){ A.seq2(L, t, bl); A.stiff = /hid|move|trade/.test(A.cur); if (A.ready) A.bone('tail').visible = A.cur !== 'hidden'; },
  // a second clip over the one it stands in, as the game's action controller lays it
  over(A, clip, t, t0, k=1){ const c = A.an[clip], lt = t-t0; if (!A.ready || !c || lt < 0 || lt > c.len) return; const was = A.last, L = c.bones.map(b => b.n).filter(n => A.bone(n)), keep = L.map(n => { const b = A.bone(n); return [b.position.clone(), b.rotation.clone()]; }); k *= 1-seg(lt,c.len-.12,c.len);
    A.pose(clip, lt); const d = L.map(n => { const b = A.bone(n), r = A.M.rest[n]; return [b.position.clone().sub(r.p), b.rotation.x-r.r.x, b.rotation.y-r.r.y, b.rotation.z-r.r.z]; }); A.pose(...was); L.forEach((n,i) => { const b = A.bone(n), q = d[i]; b.position.copy(keep[i][0]).addScaledVector(q[0],k); b.rotation.copy(keep[i][1]); b.rotation.x += q[1]*k; b.rotation.y += q[2]*k; b.rotation.z += q[3]*k; }); },
  steps(w, a, b, v=.5, run){ const out = [], s = run ? .55 : .19; let n = Math.floor(w.d(a)/s)+1; for (let t=a;t<b;t+=.02) if (w.d(t) >= n*s){ n++; out.push([+t.toFixed(2), X => X.snd('knucklebone/step', v, .95+.1*hn(n,2,2))]); } return out; },
  dust(X, p, n=10, o={}){ X.emit('poof', p.clone().setY(p.y+.08), {n, r:.25, flat:true, v:[0,.25,0], sp:1.2, size:.24, life:.6, col:'#d9d3bd', add:false, op:.45, drag:2.5, ...o}); },
  // its old house goes to pieces
  burst(X, p){ X.bits('bone_block', p.clone().setY(p.y+.35), 34, {sp:2.6, up:2.0}); K.dust(X, p.clone().setY(p.y+.2), 18, {flat:false, r:.4, sp:1.6, size:.36, life:.8}); X.shake(.35); },
};
const PLY = {
  // walks along a way; stands, turned as `turn` says
  go(P, w, t, turn=[]){ const p = w.p(t), sp = (w.d(t+.1)-w.d(t-.1))/.2; P.g.rotation.order = 'YXZ'; P.g.position.copy(p); P.g.rotation.set(0, K.aim(w.y(t), t, turn), 0); P.walk(t, cl(sp/3)); P.hurt(0); P.sneak = 0; return p; },
  steps(w, a, b, v=.45){ const out = []; let n = Math.floor(w.d(a)/1.15)+1; for (let t=a;t<b;t+=.02) if (w.d(t) >= n*1.15){ n++; const q = n; out.push([+t.toFixed(2), X => X.snd('void_slate/step', v, .92+.12*hn(q,1,1))]); } return out; },
  reach(P, k, up=0){ const a = P.parts.right_arm; a.rotation.set(lerp(a.rotation.x,-1.2-up,k), lerp(a.rotation.y,-.12,k), lerp(a.rotation.z,0,k)); },
  hand(P, X, f){ const g = new TH.Group(); f(g); P.parts.right_arm.add(g); g.visible = false; g.traverse(m => { m.castShadow = true; }); return g; },
  // the skull it wears, out of its own model: in the hand, and lying about
  bare(X, parent, s){ const A = W.actor(parent, 'knucklebone', {s}); A.g.position.set(0,-.36*s,.19*s); (X.skulls = X.skulls || []).push(A); return A; },
  skull:(P, X) => PLY.hand(P, X, g => { PLY.bare(X, g, .62); g.position.set(0,-.78,.12); g.rotation.set(-1.0,0,0); }),
  block:(P, X) => PLY.hand(P, X, g => { X.blk('bone_block', 0,0,0, {g, s:.3}); g.position.set(-.02,-.72,.2); g.rotation.set(.3,.7,0); }),
};
// things lying about: small items that bob and turn, thrown out of the house and gone up to whoever takes them
const drop = (X, n, s=.03) => { const g = n.includes('/') ? new TH.Group() : W.itemModel(n, s); if (n.includes('/')) X.blk(n.slice(2), 0,0,0, {g, s:.26}); g.traverse(m => { m.castShadow = true; }); X.s.add(g); g.visible = false; return g; };
const fall = (g, a, b, t, t0, i=0, take=99, to=null) => { const u = t-t0; g.visible = u > 0 && t < take+.22; if (!g.visible) return; g.position.copy(a).lerp(b, cl(u/.5)).y = lerp(a.y, .24, cl(u/.5)*cl(u/.5))+.5*Math.sin(PI*cl(u/.5))+.05*Math.sin(t*2.4+i)*cl(u-.5); g.rotation.set(0, t*1.5+i*1.3, 0); if (to && t > take) g.position.lerp(to, seg(t,take,take+.2)); };
// a plume draws in when somebody comes within 4.5 blocks (1.4 sneaking), or brushes it
const draw = (X, brush=[]) => { const near = X.people.filter(P => P.g.visible).map(P => [P.g.position, P.sneak > .5 ? 1.4 : 4.5]).concat(brush); for (const q of X.pl){ const shut = near.some(([p,r]) => p.distanceTo(q.p) < r); q.o.visible = !shut; q.s.visible = shut; } };
const quiet = X => { for (const A of X.skulls) if (A.ready && !A.cut){ A.cut = true; A.pose('idle', 0); for (const n of ['body','shell_knuckle','shell_block','way_skull']) A.bone(n).visible = false; A.g.traverse(m => { m.castShadow = true; }); }  for (const A of X.mobs) A.g.visible = false; for (const P of X.people) P.g.visible = false; for (const g of [...X.things, X.hb, X.mw, X.sw, X.sk]) if (g) g.visible = false; X.gl.intensity = 0; X.fill.intensity = .4; };

// ---------- others ----------
const eA = K.way([[-.6,14.7,6.5],[.2,15.6,6.15],[2.0,17.2,5.5]]), eC = K.way([[-.6,21.3,3.75],[.2,20.6,4.15],[1.85,19.2,4.85]]), eC2 = K.way([[4.9,19.2,4.85],[5.4,19.35,5.1],[6.4,19.5,5.95],[7.4,19.3,6.8],[9,18.6,8.0],[13,17,11]]), eL = K.way([[4.4,13.1,3.4],[6.6,14.6,4.6],[8.6,16.0,5.72],[9.2,16.38,5.76],[9.7,16.5,5.73]]);
const MEET = {dur:13.2, uses:X => [X.A, X.C],
  set(X){ X.L = X.mob('shellless-shulker'); },
  upd(t, X){ const {A, C, L} = X, yA = yaw(V3(17.2,0,5.5),V3(19.2,0,4.85)); quiet(X); const pa = eA.p(t); K.set(A, 'knuckle', pa, K.aim(eA.y(t), t, [[1.9,99,yA,.3]])); K.play(A, [K.step(0,'walk',eA,t),[1.95,'idle',1,.5],[2.3,'greet'],[4.2,'idle'],[5.1,'idle_sift',1,.1],[9.0,'idle_look',1,.15],[12.6,'idle']], t);
    const c = t < 4.9 ? eC : eC2, pc = c.p(t); K.set(C, 'block', pc, K.aim(c.y(t), t, [[1.8,4.8,yA+PI,.3]])); K.play(C, [K.step(0,'walk',eC,t),[1.8,'idle',1,2.2],[2.95,'greet'],K.step(4.9,'walk',eC2,t)], t);
    X.a = pa.clone().add(V3(0,.32,0)); X.c = pc.clone().add(V3(0,.34,0)); X.hd = A.ready ? A.wpos('head') : X.a; X.hc = C.ready ? C.wpos('head') : X.c; K.eyes(A, t < 6.6 ? X.hc : L.g.position.clone().add(V3(0,.3,0)), t < 5.1 ? .9 : .5*seg(t,8.8,9.3), 1, t); K.eyes(C, X.hd, t < 4.9 ? .9 : 0, 2.4, t);
    L.still = true; L.g.visible = t > 4.3; const pl = eL.p(t); L.at(pl, eL.y(t)); L.seq2([[0,'idle'],[4.4,'walk',1e-9,eL.d(t)/.36],[9.6,'idle_curl',1,.3]], t, .4); if (t > 9.6) L.g.position.add(V3(.025*Math.sin(t*2.1),0,0)); X.l = pl.clone().add(V3(0,.3,0));
    draw(X, [[pc,.75],[pa,.6]]); },
  shots:film([
    [0, {at:(X,t,u) => V3(18.0,.62-u*.1,9.7-u*1.5), on:(X,t) => X.a.clone().lerp(X.c,.5).add(V3(0,.06,0)), fov:46, fov2:42, dof:.4}],
    [2.15, {at:(X,t,u) => V3(18.65,.42,6.75-u*.05), on:X => X.hd.clone().lerp(X.hc,.5).add(V3(0,.04,0)), fov:50, hand:.6, dof:.4, focus:(X,t) => X.hd.clone().lerp(X.hc, seg(t,3.3,3.6))}],
    [4.75, {at:(X,t,u) => V3(18.3,.5,8.5+u*.1), on:X => X.c.clone().lerp(V3(20,.7,6),.35), fov:46, follow:7, dof:.5}],
    [6.75, {at:(X,t,u) => V3(16.6+u*.1,.45,8.0-u*.3), on:X => X.l.clone().lerp(X.a,.55).add(V3(0,.08,0)), fov:50, follow:5, dof:.4, focus:X => X.l}],
    [9.3, {at:(X,t,u) => V3(15.7+u*.15,.42,7.3-u*.25), on:X => X.a.clone().lerp(X.l,.4).add(V3(.1,.02,0)), fov:44, hand:.7, dof:.5, focus:(X,t) => X.l.clone().lerp(X.hd, .7*seg(t,10.4,10.9))}]]),
  caps:[[.4,'Two that meet stop nose to nose'],[2.3,'and each waves a claw.'],[5.0,''],[6.8,'Now and then one has a visitor.'],[9.4,'A Shellless Shulker has no house of its own.'],[12.8,'']],
  cues:[...K.steps(eA,0,2,.45),...K.steps(eC,.05,1.9,.35),[2.35,X => X.snd('knucklebone/ambient')],[2.95,X => X.snd('knucklebone/ambient',.9,1.14)],[4.2,X => X.snd('knucklebone/fidget',.6)],...K.steps(eC2,4.9,7.0,.5),...[4.9,5.25,5.6,5.95,6.3,6.65,7.0,7.35,7.7,8.05,8.4,8.75,9.1].map((k,i) => [k, X => X.snd('shellless_shulker/step', .2+.03*Math.min(i,8))]),[7.1,X => X.snd('knucklebone/fidget',.5)],[10.2,X => X.snd('shellless_shulker/ambient',.7)],[11.4,X => X.snd('knucklebone/murmur',.6)]]};

// ---------- in company: they change houses, knock as the breath goes by, watch a dragon over, and one comes to look (boneshoals/CrabCompany) ----------
const TA = V3(16.8,0,4.7), TC = V3(19.2,0,4.7), TR0 = 2.95, BR = 9.4, OVER = 14.6, LK = 19.6; // the clip of the trade is drawn for two that stand 2.4 blocks apart
const cV = K.way([[LK-.4,19.9,3.7],[LK,19.75,3.85],[LK+3.3,18.05,5.75]]), VP = V3(16.7,0,7.0);
const BEATS = [.36,.76,1.12,1.32,1.52];
const COMPANY = {dur:27.2, uses:X => [X.A, X.C, X.P],
  set(X){ X.D = X.mob('wild-dragon', {s:.6}); X.D.way = window.TR.SV.RAG; X.D.still = true; X.D.c = V3(); X.bl = X.lamp(V3(), '#ffe9a8', 0, 5);
    // a rib sunk in the ground behind them, with marrow showing all along it: dark, and lit
    X.rib = new TH.Group(); X.s.add(X.rib); X.lit = []; for (let x=14;x<=23;x++){ if (hn(x,1,2) < .35 && x > 14 && !X.has(x,1,1)){ X.blk('bone_block_x', x, .5, 1, {g:X.rib}); continue; } if (!X.has(x,1,1)) X.blk('marrow_bone_x', x, .5, 1, {g:X.rib}); const l = X.blk('marrow_bone_lit_x', x, .5, 1, {g:X.rib, s:1.012}); X.lit.push([x, l]); } X.things.push(X.rib); },
  upd(t, X){ const {A, C, D, P} = X, b = t > LK-.3; quiet(X); X.rib.visible = !b; const E = PI/2;
    // the breath's light, along the rib and by them
    const bx = lerp(12, 26, cl((t-BR)/3)); for (const [x, l] of X.lit) l.visible = Math.abs(x-bx) < 1.6 && t > BR; X.bl.position.set(bx, 1.1, 2.1); X.bl.intensity = t > BR && t < BR+3 && !b ? 2.2 : 0; const dA = BR+1.05, dC = BR+1.65;
    K.set(A, 'knuckle', TA, E); A.g.visible = !b; K.play(A, [[0,'idle',1,.6],[.25,'greet'],[2.15,'idle'],[TR0,'trade'],[TR0+4.55,'hidden'],[TR0+4.9,'come_out',1.35],[TR0+6.1,'idle',1,.5],[dA,'drum'],[dA+2,'idle',1,.8],[OVER+.6,'look_up'],[OVER+2.4,'hide'],[OVER+2.8,'hidden']], t, .14);
    const p = b ? cV.p(t) : TC; K.set(C, 'block', p, b ? K.aim(cV.y(t), t, [[LK+3.0,99,yaw(V3(18.05,0,5.75),VP),.4]]) : -E);
    K.play(C, b ? [K.step(LK-.4,'walk',cV,t),[LK+3.3,'idle',1,.4],[LK+4.3,'greet'],[LK+6.2,'idle_look',1,.2]] : [[0,'idle',1,2],[.85,'greet'],[2.75,'idle'],[TR0,'trade'],[TR0+4.55,'hidden'],[TR0+5.1,'come_out',1.35],[TR0+6.3,'idle',1,1.5],[dC,'drum'],[dC+2,'idle',1,.2],[OVER+.75,'look_up'],[OVER+2.55,'hide'],[OVER+2.95,'hidden']], t, .14);
    X.a = TA.clone().add(V3(0,.32,0)); X.c = p.clone().add(V3(0,.34,0)); X.hd = A.ready ? A.wpos('head') : X.a; X.hc = C.ready ? C.wpos('head') : X.c;
    if (t > OVER-.6 && !b){ D.g.visible = true; window.TR.SV.fly(D, t, {id:'co', s:.6, K:[[OVER-.6,-6,19,-26],[OVER+1,12,13,-8],[OVER+2.4,22,12.5,8],[OVER+4,36,15,26],[OVER+6,50,20,44]], st:[[OVER-.6,'FLY']]}); }
    // him: down low, and still
    if (b){ P.g.visible = true; P.g.rotation.order = 'YXZ'; P.g.position.copy(VP); P.g.rotation.set(0, yaw(VP,V3(18.4,0,5.4)), 0); P.walk(t, 0); P.hurt(0); P.sneak = 1; P.look(X.c); X.ph = VP.clone().add(V3(0,1.25,0)); K.eyes(C, X.ph, .9*seg(t,LK+.6,LK+1.2), .7, t); }
    else { K.eyes(A, X.hc, t < TR0 || t > TR0+6.2 && t < dA ? .8 : 0, 1, t); K.eyes(C, X.hd, t < TR0 || t > TR0+6.4 && t < dC ? .8 : 0, 2.4, t); }
    draw(X, [[p,.75]].concat(b ? [] : [[TA,.6]])); },
  shots:film([
    [0, {at:(X,t,u) => V3(18.0-u*.1,.75-u*.12,8.2-u*.35), on:X => V3(18,.38,4.6), fov:46, fov2:43, dof:.35}],
    [TR0-.1, {at:(X,t,u) => V3(17.75+u*.45,.62+u*.25,7.25), on:X => V3(18,.3,4.65), fov:50, hand:.8, dof:.35}],
    [TR0+4.0, {at:(X,t,u) => V3(18.0,.5,7.4+u*.2), on:X => V3(18,.38,4.6), fov:46, hand:.7, dof:.4}],
    [BR-.3, {at:(X,t,u) => V3(16.2+u*.35,1.15,7.7), on:X => V3(18.0,.5,3.2), fov:52, fov2:48, dof:.25}],
    [BR+1.5, {at:(X,t,u) => V3(18.0-u*.2,.5,6.35), on:(X,t) => X.a.clone().lerp(X.c, .5+.3*seg(t,BR+2,BR+2.6)).add(V3(0,.06,0)), fov:56, fov2:52, hand:.7, dof:.4}],
    [OVER-.5, {at:(X,t,u) => V3(18.1,.3,6.1), on:(X,t) => V3(16.8,.85+.25*seg(t,OVER+.6,OVER+1.6),4.75), fov:72, fov2:76, hand:1, dof:.12}],
    [OVER+2.1, {at:(X,t,u) => V3(18.1,.55,7.2), on:X => V3(18,.4,4.6), fov:50, hand:.8, dof:.4}],
    [LK-.3, {at:(X,t,u) => V3(19.0-u*.1,.7,7.9-u*.4), on:X => X.c.clone().lerp(X.ph,.42), fov:52, follow:5, dof:.35, focus:(X,t) => X.ph.clone().lerp(X.c, seg(t,LK+.5,LK+1.1))}],
    [LK+3.5, {at:(X,t,u) => V3(16.75,.62,5.1+u*.1), on:X => X.hc.clone().add(V3(.05,.06,-.05)), fov:46, fov2:42, hand:.7, dof:.55, focus:X => X.hc}]]),
  caps:[[.4,'Two that have different houses'],[3.1,'may change over, to see how it is.'],[6.9,''],[9.4,'When the breath goes by in the marrow,'],[11.6,'each knocks on its house.'],[13.8,''],[14.7,'A dragon overhead, and they are bones again.'],[18.6,''],[19.8,'Keep low and still,'],[22.6,'and one comes to look at you.'],[26.8,'']],
  cues:[[.25,X => X.snd('knucklebone/ambient')],[.85,X => X.snd('knucklebone/ambient',.9,1.14)],[TR0,X => X.snd('knucklebone/move',.7,1.15)],...[.7,1.0,1.3,1.6,1.9,2.2,2.6,2.9,3.2].map((k,i) => [TR0+k, X => X.snd('knucklebone/step',.45,.95+.1*hn(i,3,3))]),[TR0+4.15,X => { X.snd('knucklebone/hide',.7); for (const q of [TA,TC]) K.dust(X, q, 5); }],[TR0+4.9,X => X.snd('knucklebone/out',.8)],[TR0+5.1,X => X.snd('knucklebone/out',.6,1.1)],
    [BR+.1,X => X.snd('knucklebone/murmur',.4,.8)],[BR+1.05,X => X.snd('knucklebone/clack',.7,.9)],[BR+1.65,X => X.snd('knucklebone/clack',.6,1.02)],...BEATS.map(k => [BR+1.05+k, X => { X.shake(.05); K.dust(X, TA.clone().add(V3(-.3,.1,0)), 2); }]),
    [OVER+.3,X => X.snd('wild_dragon/flap',.35,.9)],[OVER+1.5,X => X.snd('wild_dragon/flap',.45,.9)],[OVER+1.9,X => X.snd('wild_dragon/growl',.35,.9)],[OVER+2.4,X => X.snd('knucklebone/hide',.9)],[OVER+2.55,X => X.snd('knucklebone/hide',.7,1.1)],...K.steps(cV,LK,LK+3.3,.45),[LK+4.3,X => X.snd('knucklebone/ambient',.9)],[LK+6.4,X => X.snd('knucklebone/fidget',.6)]]};

// ---------- a Seam Crawler has seen that bone walk (alive/Encounters, "prod") ----------
const cw = K.way([[-.6,-13.6,1.2],[.4,-14.4,1.9],[2.7,-17.85,4.81],[3.0,-17.93,4.89],[9,-17.93,4.89]]), cw2 = K.way([[8.2,-17.93,4.89],[8.7,-16.9,4.9],[11.4,-12.6,9.6]]), G1 = 3.45, G2 = 5.75;
const PROD = {dur:10.8, uses:X => [X.A],
  set(X){ X.Z = X.mob('seam-crawler'); X.zl = X.lamp(V3(), '#a25cff', 0, 4); },
  upd(t, X){ const {A, Z} = X, q0 = V3(-18.55,0,5.45), y0 = yaw(q0, V3(-17.45,0,4.45)); quiet(X); K.set(A, 'knuckle', q0, y0); K.play(A, [[0,'idle_sift',1,.4],[1.55,'idle',1,.3],[1.95,'hide'],[2.35,'hidden']], t); X.a = q0.clone().add(V3(0,.34,0)); X.hd = A.ready ? A.wpos('head') : X.a; const off = t > 8.2, w = off ? cw2 : cw, p = w.p(t); X.z = p.clone().add(V3(0,.6,0)); K.eyes(A, X.z, t < 1.95 ? seg(t,1.2,1.5) : 0, 1, t);
    for (const g of [G1,G2]) for (const k of [.55,.8]) if (A.ready && t > g+k && t < g+k+.3) A.bone('shell').rotation.z += .05*Math.exp(-(t-g-k)*10)*Math.cos((t-g-k)*44);
    Z.g.visible = true; Z.hurt(0); Z.still = false; Z.at(p, off ? K.aim(w.y(t), t, [[8,8.25,y0+PI,.3]]) : K.aim(w.y(t), t, [[2.7,99,y0+PI,.3]])); Z.seq2([[0,'walk',.8],[2.95,'freeze'],[G1,'greet'],[G1+1.2,'freeze'],[G2,'greet'],[G2+1.2,'idle_taste',1.4],[8.2,'walk',.9]], t, .16);
    X.zl.position.copy(p).add(V3(0,.9,0)); X.zl.intensity = .25; draw(X, [[p,1.2],[q0,.6]]); },
  shots:film([
    [0, {at:(X,t,u) => V3(-20.1+u*.1,.55,5.2), on:X => X.a.clone().lerp(X.z,.3).add(V3(0,.1,0)), fov:54, fov2:50, follow:5, dof:.45, focus:(X,t) => X.z.clone().lerp(X.a, seg(t,1.4,1.8))}],
    [2.6, {at:(X,t,u) => V3(-16.5-u*.15,.85,7.2-u*.1), on:X => X.a.clone().lerp(X.z,.55).add(V3(0,.12,0)), fov:54, hand:1, dof:.4}],
    [5.3, {at:(X,t,u) => V3(-19.65,.62,3.7), on:X => X.a.clone().lerp(X.z,.5).add(V3(0,.12,0)), fov:56, fov2:50, hand:1, dof:.45}],
    [7.9, {at:(X,t,u) => V3(-19.5-u*.2,.6,6.6), on:(X,t) => X.a.clone().lerp(X.z, .45*(1-seg(t,9.0,10))).add(V3(0,.05,0)), fov:54, fov2:48, follow:5, dof:.4, focus:(X,t) => X.z.clone().lerp(X.a, seg(t,9.0,9.6))}]]),
  caps:[[.5,'A Seam Crawler has seen that bone walk.'],[3.4,'It drums on it, and listens,'],[5.7,'and drums again.'],[8.0,'Nobody home.'],[10.3,'']],
  cues:[...[.2,.7,1.2,1.7,2.2,2.6].map((k,i) => [k, X => X.snd('seam_crawler/step',.3+.04*i,1+.08*hn(i,1,1))]),[1.95,X => X.snd('knucklebone/hide',.9)],[2.1,X => K.dust(X, V3(-18.55,0,5.45), 6)],[G1,X => X.snd('seam_crawler/rear',.4,1.15)],...[G1,G2].flatMap(g => [.55,.8].map(k => [g+k, X => { X.snd('knucklebone/clack',.45,.8); X.shake(.08); K.dust(X, V3(-18.4,.5,5.3), 3, {flat:false}); }])),[7.1,X => X.snd('seam_crawler/ambient',.5)],...[8.3,8.7,9.1,9.5,9.9].map((k,i) => [k, X => X.snd('seam_crawler/step',.4-.05*i)])]};

// ---------- hurt one ----------
const HIT = 2.72, UP = 3.0, PIN = 6.75, PIN2 = 8.95, RUN = 10.0, R0 = V3(-19,0,3.0);
const rP = K.way([[-.4,-17.2,12.4],[.9,-17.9,8.0],[2.0,-18.6,4.75],[4.3,-18.6,4.75],[5.4,-18.1,6.7],[6.85,-18.1,6.7],[7.2,-17.8,7.7],[8.55,-17.8,7.7],[8.9,-18.95,7.95],[10.0,-18.95,7.95],[10.5,-18.0,9.4],[11.4,-15.6,12.4],[13.2,-13.4,19.2],[15,-12.4,26]]);
const rE = K.way([[4.75,-21.4,1.8],[5.2,-20.9,2.8],[6.15,-18.95,5.25],[6.6,-18.85,5.4],[6.82,-18.65,5.75],[7.5,-18.75,5.65],[8.4,-19.2,5.3],[9.6,-19.0,5.7],[10.3,-18.3,7.2],[11.4,-16.6,10.8],[13.4,-15.0,16.4],[15,-14,21]]);
const rC = K.way([[4.85,-16.5,1.3],[5.3,-16.5,2.2],[6.6,-16.4,4.3],[7.4,-16.6,5.3],[8.2,-17.1,6.05],[8.75,-17.2,6.15],[8.97,-17.45,6.55],[10.1,-17.4,6.6],[10.6,-16.9,7.8],[11.6,-15.6,10.9],[13.4,-14.1,16.0],[15,-13.2,21]]);
const rF = K.way([[4.9,-22.3,5.0],[5.5,-21.7,5.6],[7.0,-20.9,6.4],[8.5,-20.4,7.1],[9.8,-19.9,7.6],[10.6,-18.9,8.8],[11.6,-17.5,11.7],[13.4,-15.8,17.0],[15,-15,21]]);
const ROUSE = {dur:15.4, uses:X => [X.A, X.C, X.P], slow:[[PIN,PIN+.22,.4]],
  set(X){ X.E = X.mob('knucklebone'); X.F = X.mob('knucklebone'); },
  upd(t, X){ const {A, C, E, F, P} = X; quiet(X); const pp = PLY.go(P, rP, t, [[2.0,4.4,PI-.2,.3],[4.2,8.6,yaw(V3(-18,0,7),V3(-18.8,0,5.4)),.3],[8.55,10.0,yaw(V3(-18.95,0,7.95),V3(-17.45,0,6.55)),.2]]); P.g.visible = true; X.sw.visible = true; X.ph = pp.clone().add(V3(0,1.6,0));
    const low = [[E,rE,'knuckle',V3(-21.4,0,1.8),.75],[C,rC,'block',V3(-16.5,0,1.3),-.5],[F,rF,'knuckle',V3(-22.3,0,5.0),1.5]];
    P.swing(t, HIT-.14, 1.4); P.hurt(t > PIN+.12 && t < PIN+.42 ? 1 : 0); if (t > PIN+.12) P.g.position.y = .32*Math.sin(PI*cl((t-PIN-.12)/.34)); P.look(t < 1.4 ? V3(-19,.4,2) : t < 3.2 ? R0.clone().setY(.4) : t < 5 ? (t < 4 ? E : C).g.position.clone().add(V3(0,.4,0)) : t < 7.9 ? E.g.position.clone().add(V3(0,.4,0)) : t < 10 ? C.g.position.clone().add(V3(0,.4,0)) : V3(-10,2,34));
    // the one that is hit leaves it to them
    K.set(A, 'knuckle', R0, .25); K.play(A, [[0,'hidden'],[13.55,'come_out',1.15],[15.0,'idle',1,.5]], t); A.hurt(t > HIT && t < HIT+.3 ? 1 : 0); if (A.ready && t > HIT && t < HIT+.5) A.bone('shell').rotation.z += .12*Math.exp(-(t-HIT)*7)*Math.cos((t-HIT)*34);
    const run = (w, a) => w.d(a+.1)-w.d(a-.1) > .22;
    low.forEach(([q,w,h,p0,y0], i) => { const s = [4.75,4.85,4.9][i], go = t >= s, p = go ? w.p(t) : p0, on = pp.clone(), near = go ? K.aim(w.y(t), t, i === 0 ? [[6.2,9.5,yaw(p,on),.25]] : i === 1 ? [[7.2,PIN2,yaw(p,on),.25],[PIN2-.02,10.3,yaw(V3(-17.2,0,6.15),V3(-17.8,0,7.7)),.02]] : [[5.6,10.2,yaw(p,on),.3]]) : K.aim(i === 0 && t < 1.7 ? 2.5 : y0, t, [[UP+.7,s,yaw(p0,pp),.4]]);
      K.set(q, h, p, near); const rises = UP+.06*i, L = [[-1,'hidden'],[rises,'come_out',1.25],[rises+1.28,'idle']];
      if (i === 0){ L.unshift([-2,'idle_look',1,.5]); L[1] = [.75,'hide']; L.push(K.step(s,'run',w,t),[6.12,'pinch_windup'],[PIN,'pinch'],[PIN+.7,'idle'],K.step(7.55,'walk',w,t),K.step(10.0,'run',w,t)); }
      if (i === 1) L.push(K.step(s,'run',w,t),[8.28,'pinch_windup'],[PIN2,'pinch_miss'],[PIN2+1.1,'idle'],K.step(10.15,'run',w,t));
      if (i === 2) L.push(K.step(s,'run',w,t),K.step(7.0,'walk',w,t),K.step(10.2,'run',w,t));
      K.play(q, L.sort((a,b) => a[0]-b[0]), t, .12); if (t > rises+.6 && t < s+.1) q.stiff = false; K.over(q, 'clack', t, rises+.72+.08*i); if (i === 1) q.hurt(0);
      if (t > rises+.6) K.eyes(q, X.ph, .8, i*1.3, t); });
    X.e = E.g.position.clone().add(V3(0,.32,0)); X.c = C.g.position.clone().add(V3(0,.32,0)); X.f = F.g.position.clone().add(V3(0,.32,0)); X.he = E.ready ? E.wpos('head') : X.e; X.hc = C.ready ? C.wpos('head') : X.c; if (t > 13.55) K.eyes(A, V3(-13,1.5,18), .9*seg(t,14.4,14.8), .4, t); X.ha = A.ready ? A.wpos('head') : R0;
    draw(X); },
  shots:film([
    [0, {at:(X,t,u) => V3(-20.35,.4,.35-u*.1), on:X => V3(-20.75,.62,3), fov:58, fov2:55, follow:4, dof:.35, focus:(X,t) => X.e.clone().lerp(X.ph, .8*seg(t,.95,1.3))}],
    [1.75, {at:(X,t,u) => V3(-17.35+u*.1,.5,1.75), on:X => R0.clone().add(V3(.05,.62,.35)), fov:56, fov2:52, hand:1.2, dof:.4, focus:X => R0.clone().add(V3(0,.4,.4))}],
    [3.0, {at:(X,t,u) => V3(-20.55,.4,2.95), on:X => X.he.clone().lerp(X.e,.4).add(V3(0,.07,0)), fov:48, fov2:44, hand:.8, dof:.5, focus:X => X.he}],
    [4.15, {at:(X,t,u) => V3(-20.2+u*.2,2.1,-.9+u*.3), on:X => X.ph.clone().lerp(X.c,.45).lerp(X.e,.3), fov:60, follow:5, hand:1.4, dof:.25}],
    [5.55, {at:(X,t,u) => V3(-16.9,.55,5.25+u*.1), on:X => X.e.clone().lerp(X.ph,.36), fov:58, fov2:54, follow:8, hand:1, dof:.35, focus:X => X.he}],
    [7.45, {at:(X,t,u) => V3(-15.35-u*.1,.45,8.3), on:X => X.ph.clone().lerp(X.c,.62).add(V3(0,-.05,0)), fov:58, fov2:54, follow:7, hand:1.2, dof:.35, focus:X => X.c}],
    [10.0, {at:(X,t,u) => rP.p(t+.12).add(V3(-1.5+.3*u,.3,1.9)), on:X => X.c.clone().lerp(X.e,.4).lerp(X.ph,.4).add(V3(0,-.1,0)), fov:66, follow:9, hand:2, dof:.2}],
    [13.3, {at:(X,t,u) => V3(-17.85-u*.12,.36,4.35), on:X => R0.clone().add(V3(.05,.32,.25)), fov:42, hand:.6, dof:.55, focus:X => X.ha}]]),
  caps:[[1.0,'Hit one,'],[2.85,'and the others get up.'],[4.2,'They knock on their houses, and come for you.'],[6.9,'A pinch costs a heart and a half.'],[8.9,'Step aside, and it stumbles.'],[10.2,'They stay angry for fifteen seconds.'],[13.2,'']],
  cues:[...PLY.steps(rP,0,2,.5),[.76,X => X.snd('knucklebone/hide',.9)],[HIT-.1,X => X.snd('marrow_bone/step',.5,1.2)],[HIT,X => { X.snd('marrow_bone/break',.9); X.snd('knucklebone/hurt',.45,.85); X.bits('bone_block', V3(-18.9,.55,3.5), 9, {sp:2, up:1.4}); K.dust(X, V3(-18.9,.4,3.5), 6, {flat:false}); X.shake(.25); }],...[0,1,2].map(i => [UP+.06*i, X => X.snd('knucklebone/out',.8,1+.06*i)]),...[0,1,2].map(i => [UP+.14*i+.72, X => X.snd('knucklebone/clack',1-.15*i,1-.05*i)]),...K.steps(rE,4.8,6.2,.6,1),...K.steps(rC,4.9,7.2,.45,1),...PLY.steps(rP,4.3,5.5,.4),
    [6.12,X => X.snd('knucklebone/windup')],[PIN,X => X.snd('knucklebone/pinch')],[PIN+.14,X => { X.shake(.7); X.emit('crit', V3(-18.35,.55,6.2), {n:9, sp:2.2, v:[.4,1,.6], size:.13, life:.4, g:5, col:'#fff3d4'}); }],[8.28,X => X.snd('knucklebone/windup',1,1.06)],[PIN2,X => X.snd('knucklebone/pinch',.9,1.1)],[PIN2+.15,X => { K.dust(X, V3(-17.7,0,7.3), 8); X.C.jolt(.5); }],...PLY.steps(rP,10,13.4,.6),...K.steps(rE,10,13.3,.6,1),...K.steps(rC,10.2,13.3,.5,1),[13.6,X => X.snd('knucklebone/out',.9)],[14.8,X => X.snd('knucklebone/ambient',.7)]]};

// ---------- a skull will do ----------
const sW = K.way([[6.9,18,5],[7.5,18.35,5.5],[10,19.1,7.45],[12,19.5,9.2]]), sP = K.way([[-1,15.95,6.75],[5.0,15.95,6.75],[5.7,16.35,6.4],[12,16.35,6.4]]);
const SKULL = {dur:9.4, uses:X => [X.C, X.P],
  set(X){ X.back = drop(X, 'b/bone_block'); X.pc = [drop(X, 'pearl', .018), drop(X, 'yk-bone', .018), drop(X, 'hoard-crystal', .018)]; X.things.push(X.back, ...X.pc); },
  upd(t, X){ const {C, P} = X, M = 1.1, SW = M+1.8, y0 = yaw(V3(18,0,5),V3(16.2,0,6.6)); quiet(X); const p = t < 6.9 ? V3(18,0,5) : sW.p(t); K.set(C, t < SW ? 'block' : 'skull', p, K.aim(sW.y(t), t, [[-9,6.95,y0,.4]])); K.play(C, [[0,'idle',1,1.2],[M,'move'],[M+4,'idle_look',1.15,.25],K.step(6.95,'walk',sW,t)], t); X.c = p.clone().add(V3(0,.33,0)); X.hc = C.ready ? C.wpos('head') : X.c;
    PLY.go(P, sP, t, [[-9,99,yaw(V3(16.1,0,6.6),V3(18,0,5)),.1]]); P.g.visible = true; P.sneak = 1; X.ph = P.g.position.clone().add(V3(0,1.3,0)); P.look(X.c); X.sk.visible = t < M; PLY.reach(P, 1-seg(t,M+.1,M+.5), -.3); X.hb.visible = t > 5.9; if (t > 5.9) PLY.reach(P, .75*seg(t,5.9,6.3), -.3);
    fall(X.back, V3(18,.45,5.1), V3(17.05,.26,5.9), t, SW+.02, 0, 5.7, P.g.position.clone().add(V3(0,.8,0))); X.pc.forEach((g,i) => fall(g, V3(18.1,.45,4.8), [V3(18.75,0,5.75),V3(18.6,0,4.0),V3(17.2,0,4.35)][i], t, SW+.05+.03*i, i+1, 99));
    K.eyes(C, t < M ? X.sk.getWorldPosition(V3()) : X.ph, t < M || t > 5.0 && t < 7 ? .9 : 0, .9, t); draw(X, [[p,.7]]); },
  shots:film([
    [0, {at:(X,t,u) => V3(18.0+u*.1,.85-u*.1,8.6-u*.2), on:X => X.c.clone().lerp(X.ph,.42).add(V3(0,-.05,0)), fov:50, fov2:46, dof:.35}],
    [1.75, {at:(X,t,u) => V3(15.95+u*.1,.5,3.35), on:X => X.c.clone().add(V3(-.3,.02,.25)), fov:46, hand:.8, dof:.4}],
    [3.85, {at:(X,t,u) => V3(16.35+u*.1,.4,5.35), on:X => X.c.clone().add(V3(-.05,.02,.05)), fov:44, fov2:40, hand:.7, dof:.45, focus:X => X.hc}],
    [5.55, {at:(X,t,u) => V3(18.9,.75,7.9), on:X => X.ph.clone().lerp(X.c,.5).add(V3(0,-.15,0)), fov:50, dof:.35, focus:(X,t) => X.ph.clone().lerp(X.c, seg(t,6.7,7.1))}],
    [7.35, {at:(X,t,u) => V3(19.95-u*.1,.36,8.75+u*.2), on:X => X.c.clone().add(V3(0,.02,0)), fov:44, follow:7, hand:.8, dof:.5, focus:X => X.hc}]]),
  caps:[[.4,'A Skeleton Skull does as well.'],[3.0,'Whatever house you gave it before, you get back.'],[6.6,'']],
  cues:[[.3,X => X.snd('knucklebone/ambient',.8)],[1.1,X => X.snd('knucklebone/move')],[2.9,X => { K.burst(X, V3(18.1,0,4.85)); }],[5.2,X => X.snd('knucklebone/shift',.8)],...K.steps(sW,7,9.3,.5),[8.2,X => X.snd('knucklebone/fidget',.6)]]};

// ---------- one alone ----------
const DIE = 5.55, lC = K.way([[2.35,-19,3],[2.9,-18.8,3.7],[3.3,-18.65,4.15],[3.95,-18.6,4.2],[4.15,-18.5,4.5],[9,-18.5,4.5]]), lP = K.way([[-.6,-17.4,8.0],[.55,-18.3,4.75],[2.3,-18.3,4.75],[2.75,-18.2,5.9],[3.85,-18.2,5.9],[4.15,-17.1,5.6],[6.9,-17.1,5.6],[7.9,-15.4,7.6],[9.4,-13.4,11.6]]);
const LAST = {dur:10.6, uses:X => [X.C, X.P], slow:[[DIE,DIE+.2,.45]],
  set(X){ X.dr = [drop(X, 'yk-bone', .024), drop(X, 'yk-bone', .024)]; X.ls = new TH.Group(); PLY.bare(X, X.ls, .62); X.s.add(X.ls); X.ls.visible = false; X.things.push(...X.dr, X.ls); },
  upd(t, X){ const {C, P} = X; quiet(X); const p = t < 2.35 ? V3(-19,0,3) : lC.p(t); K.set(C, 'skull', p, K.aim(lC.y(t), t, [[-9,2.3,.45,.3],[3.0,3.95,yaw(p,lP.p(t)),.2],[3.95,99,yaw(V3(-18.6,0,4.2),V3(-18.2,0,5.9)),.05]]));
    K.play(C, [[0,'hidden'],[1.0,'come_out',1.35],[2.1,'idle'],K.step(2.38,'run',lC,t),[3.32,'pinch_windup'],[3.97,'pinch_miss'],[5.0,'idle'],[DIE,'death']], t, .12); K.over(C, 'clack', t, 1.65); K.over(C, 'hurt', t, 4.72); C.hurt(t > .82 && t < 1.05 || t > 4.72 && t < 5 || t > DIE ? 1 : 0); if (t > DIE) C.stiff = true; if (t > DIE+2) C.g.visible = false; X.c = p.clone().add(V3(0,.3,0)); X.hc = C.ready ? C.wpos('head') : X.c;
    PLY.go(P, lP, t, [[.5,2.4,yaw(V3(-18.3,0,4.75),V3(-19,0,3)),.25],[2.3,4.0,yaw(V3(-18.2,0,5.9),V3(-18.6,0,4.2)),.25],[3.9,6.9,yaw(V3(-17.1,0,5.6),V3(-18.5,0,4.5)),.2]]); P.g.visible = true; X.sw.visible = true; X.ph = P.g.position.clone().add(V3(0,1.6,0)); for (const k of [.82,4.72,DIE]) P.swing(t, k-.14, 1.4); P.look(t < 7.4 ? X.c : V3(-10,2,20));
    if (t > 1.7 && t < DIE) K.eyes(C, X.ph, .85, .3, t);
    fall(X.dr[0], X.c, V3(-19.45,.24,4.35), t, DIE+.05, 0); fall(X.dr[1], X.c, V3(-18.75,.24,3.35), t, DIE+.08, 1.5); fall(X.ls, X.c, V3(-17.75,.26,4.0), t, DIE+.1, .4); if (X.ls.visible) X.ls.rotation.y = (t-9)*.75-2.44; draw(X); },
  shots:film([
    [0, {at:(X,t,u) => V3(-20.6,.55,4.9-u*.1), on:X => X.c.clone().lerp(X.ph,.4), fov:56, follow:6, hand:1.2, dof:.35}],
    [1.2, {at:(X,t,u) => V3(-17.55,.42,3.95), on:X => X.c.clone().add(V3(.05,.06,.1)), fov:46, hand:.8, dof:.5, focus:X => X.hc}],
    [2.4, {at:(X,t,u) => V3(-20.4,.6,6.35), on:X => X.c.clone().lerp(X.ph,.4).add(V3(0,-.05,0)), fov:56, follow:8, hand:1.2, dof:.35, focus:X => X.hc}],
    [4.35, {at:(X,t,u) => V3(-19.7+u*.1,.75,6.75), on:X => X.c.clone().lerp(X.ph,.35), fov:52, follow:8, hand:1.2, dof:.35, focus:X => X.c}],
    [5.8, {at:(X,t,u) => V3(-19.55-u*.1,.55,6.5), on:X => V3(-18.4,.26,4.4), fov:46, hand:.6, dof:.5}],
    [7.75, {at:(X,t,u) => V3(-19.2-u*.35,.4+u*.35,2.3-u*.6), on:(X,t) => V3(-17.75,.26,4.0).lerp(V3(-17.0,.8,5.4),seg(t,7.8,10.4)), fov:44, fov2:52, dof:.4, focus:X => V3(-17.75,.3,4.0)}]]),
  caps:[[.5,'With no others near, it fights for itself.'],[4.2,''],[5.8,'Killed, it leaves a few bones at most'],[7.2,'and the house you gave it.'],[8.9,'What it hoarded is lost.'],[10.3,'']],
  cues:[...PLY.steps(lP,-.2,.5,.5),[.82,X => { X.snd('marrow_bone/break',.9); X.snd('knucklebone/hurt',.45,.85); X.bits('bone_block', V3(-18.8,.5,3.5), 7, {sp:2, up:1.4}); X.shake(.25); }],[1.0,X => X.snd('knucklebone/out')],[1.65,X => X.snd('knucklebone/clack')],...K.steps(lC,2.4,3.3,.6,1),[3.32,X => X.snd('knucklebone/windup')],[3.97,X => X.snd('knucklebone/pinch')],[4.12,X => { K.dust(X, V3(-18.4,0,5.3), 8); X.C.jolt(.4); }],[4.72,X => { X.snd('knucklebone/hurt'); X.shake(.3); X.C.jolt(.7); X.emit('crit', X.c, {n:7, sp:2, v:[0,1,0], size:.12, life:.4, g:5, col:'#fff3d4'}); }],[DIE,X => { X.snd('knucklebone/death'); X.shake(.5); X.C.jolt(1); X.emit('crit', X.c, {n:9, sp:2.4, v:[0,1.2,0], size:.13, life:.4, g:5, col:'#fff3d4'}); }],[DIE+2,X => X.emit('poof', X.c, {n:16, r:.4, sp:.7, v:[0,.3,0], size:.3, life:.8, col:'#e8e4d8', add:false, op:.6})],...PLY.steps(lP,6.9,10.2,.4)]};

// ---------- it finds a better house ----------
const HID = 10.0, OUT2 = 16.9, MV = 20.0, SWAP = MV+1.8;
const mA = K.way([[8.15,0,0],[9.0,.18,.5],[9.9,.45,1.2]]), mA2 = K.way([[18.45,.45,1.2],[19.0,.7,1.68],[19.6,1.0,2.2]]), mA3 = K.way([[25.5,1.0,2.2],[26.2,1.6,1.8],[27.4,1.95,.85],[29,1.8,-.6],[33,1.3,-4.4]]);
const mP = K.way([[0,2.3,15.5],[1.4,2.5,11.8],[2.7,2.6,9.0],[9.2,2.6,8.8],[10.2,2.3,6.3],[11.4,1.55,2.75],[12.7,1.55,2.75],[13.4,1.75,3.75]]), mP2 = K.way([[25.35,1.75,3.75],[26.2,1.55,3.05],[40,1.55,3.05]]);
const LOOT = [['dragon-marrow',.024,1.62,2.95],['hoard-crystal',.018,.42,3.0],['pearl',.018,.1,2.2],['bone-plume',.02,.5,1.3]];
trailer('knucklebone', {...LOOK, title:'Knucklebone', dur:31.6, still:17.9, slow:[[21.8,22.0,.5]],
  set(X){ X.things = []; BS.skeleton(X); BS.ground(X); BS.plumes(X); for (const [x,y,z,b] of [[-3,1,-2,'bone_block_z'],[-3,1,-1,'bone_block_z'],[4,1,-3,'bone_block'],[3,1,-3,'marrow_bone_x']]) X.put(x,y,z,b); BS.plume(X, -3,2,-2); BS.plume(X, -2,1,-1,'_e'); BS.plume(X, 4,2,-3); BS.plume(X, 3,1,-2,'_s');
    // by the ribs, and out on the other side of them
    for (const [x,y,z,b] of [[21,1,1,'bone_block_x'],[22,1,1,'bone_block_x'],[23,1,2,'marrow_bone'],[23,2,2,'bone_block'],[20,0,6,'bone_block_x'],[14,1,1,'bone_block_z'],[-23,1,-1,'bone_block_z'],[-23,1,0,'marrow_bone_z'],[-23,2,0,'bone_block_z'],[-15,1,-2,'bone_block_x']]) X.put(x,y,z,b); BS.plume(X, 20,1,6); BS.plume(X, 22,2,1); BS.plume(X, 23,3,2); BS.plume(X, 14,2,1); BS.plume(X, -23,3,0); BS.plume(X, -22,1,-1,'_e'); BS.plume(X, -15,2,-2);
    X.A = X.mob('knucklebone'); X.C = X.mob('knucklebone'); X.P = X.player(); X.hb = PLY.block(X.P, X); X.sw = X.P.hold('sword', .05); X.sk = PLY.skull(X.P, X); X.mw = PLY.hand(X.P, X, g => { const i = W.itemModel('dragon-marrow',.028); g.add(i); g.position.set(-.02,-.74,.2); g.rotation.set(-1.4,0,0); });
    X.loot = LOOT.map(([n,s]) => { const g = drop(X, n, s); X.things.push(g); return g; }); X.gl = X.lamp(V3(), '#ffe9a8', 0, 5); X.hd = V3(); X.a = V3(); X.ph = V3(); X.mh = V3(); },
  upd(t, X){ const {A, C, P} = X; quiet(X); X.gl.intensity = 0;
    // the crab
    const w = t < 14 ? mA : t < 25.4 ? mA2 : mA3, p = w.p(t), out = V3(1.6,.9,3.1); K.set(A, t < SWAP ? 'knuckle' : 'block', p, K.aim(w.y(t), t, [[-9,8.2,.35,.35],[19.4,25.5,.32,.4]]));
    K.play(A, [[0,'hidden'],[4.35,'come_out',1],[5.95,'idle_sift',1,.1],K.step(8.2,'walk',mA,t),[9.75,'idle',1,1],[HID,'hide'],[HID+.4,'hidden'],[OUT2,'come_out',1.1],K.step(18.5,'walk',mA2,t),[19.55,'idle',1,.4],[MV,'move'],[MV+4,'idle_look',1.1,.2],K.step(25.6,'walk',mA3,t)], t);
    X.a = p.clone().add(V3(0,.32,0)); X.hd = A.ready ? A.wpos('head') : X.a;
    // another, a long way down the nave, about its own business
    const cz = -9+t*.55; K.set(C, 'block', V3(2.9-.05*t,0,cz < -4.2 ? cz : -4.2), cz < -4.2 ? .1 : -.7); K.play(C, [[0,'walk',.73],[8.7,'idle_sift'],[12.7,'hidden']], t); C.g.visible = t < HID+.1;
    // the player
    const m = t < 24.9 ? mP : mP2; PLY.go(P, m, t, [[2.4,9.3,PI-.6,.5],[11.3,99,yaw(V3(1.7,0,3.6),V3(.7,0,1.6)),.35]]); P.g.visible = true; P.sneak = seg(t,13.35,13.7); const sn = P.sneak; X.ph = P.g.position.clone().add(V3(0,1.6-.3*sn,0));
    X.hb.visible = t > 13.9 && t < 19.95; X.mw.visible = t > 26.25; P.look(t < 9.3 ? V3(-3+2*Math.sin(t*.7),9+Math.sin(t*.9)*2,-6) : t > 26.4 && t < 28.4 ? X.mh.clone() : X.a); if (t > 11.4 && t < 13.3) P.g.rotation.x = .16*seg(t,11.4,11.9)*(1-seg(t,12.7,13.1));
    PLY.reach(P, Math.max(seg(t,13.9,14.3)*(1-seg(t,20.05,20.4))*(.8+.2*seg(t,19.55,19.9)), seg(t,26.2,26.7)*.95*(1-.5*seg(t,28.2,29))), t > 26 ? .12 : -.35); X.mh = X.mw.getWorldPosition(V3());
    K.eyes(A, t < 8.2 ? V3(1.5+1.4*Math.sin(t*1.3),.6,2) : t < 16 ? X.ph : t < 20 ? X.hb.getWorldPosition(V3()) : X.ph, t > 5.3 && t < HID || t > 17.6 && t < MV || t > 24.3 && t < 25.6 ? .9 : 0, 1, t);
    // what it had hoarded
    const o = p.clone().add(V3(-.1,.45,-.25)); LOOT.forEach(([n,s,x,z], i) => fall(X.loot[i], o, V3(x,.24,z), t, SWAP+.02+i*.03, i, 26.0+i*.09, P.g.position.clone().add(V3(0,.8,0))));
    if (t > SWAP && t < 26.2){ X.gl.position.copy(X.loot[0].position).add(V3(0,.15,0)); X.gl.intensity = .8*seg(t,SWAP,SWAP+.3); } else if (t > 26.3){ X.gl.position.copy(X.mh).add(V3(0,.2,.1)); X.gl.intensity = .7; }
    draw(X, [[p, .7]]); },
  shots:film([
    [0, {at:(X,t,u) => V3(4.0-u*.9,1.15+u*.25,19.2-u*2.6), on:(X,t) => V3(.4,4.9-1.3*ss(t/4),0), fov:64, fov2:60, dof:.15}],
    [4.1, {at:(X,t,u) => V3(1.25-u*.12,.38,1.7-u*.15), on:X => X.a.clone().add(V3(0,.02,.05)), fov:40, hand:.6, dof:.6, focus:X => X.hd}],
    [6.25, {at:(X,t,u) => V3(-.75+u*.08,.3,1.35), on:X => V3(.02,.27,.42), fov:42, hand:.6, dof:.6, focus:X => X.hd}],
    [8.25, {at:(X,t,u) => V3(-1.75,.5,-.2+u*.4), on:X => X.a.clone().lerp(X.ph,.13).add(V3(0,.1,0)), fov:50, follow:7, dof:.6}],
    [9.85, {at:(X,t,u) => V3(-.85,.33,2.55-u*.05), on:X => X.a.clone().add(V3(.12,.03,.1)), fov:48, hand:.8, dof:.55, focus:X => X.hd}],
    [11.3, {at:(X,t,u) => V3(-1.5,.55,3.4), on:X => X.ph.clone().lerp(X.a,.55), fov:60, fov2:56, follow:7, dof:.5}],
    [13.45, {at:(X,t,u) => V3(4.7-u*.4,.8,1.1+u*.1), on:X => X.a.clone().lerp(X.ph,.5).add(V3(0,-.05,0)), fov:50, follow:5, dof:.5}],
    [16.2, {at:(X,t,u) => V3(-.55-u*.1,.42,2.75), on:(X,t) => V3(.55,.36,1.3), fov:42, fov2:38, hand:.6, dof:.5, focus:X => X.hd}],
    [18.45, {at:(X,t,u) => V3(2.75,.5,1.05+u*.1), on:X => X.a.clone().lerp(X.ph,.3).add(V3(0,.02,0)), fov:46, follow:6, dof:.6, focus:X => X.hd}],
    [20.0, {at:(X,t,u) => V3(-.35+u*.1,.42,3.55), on:X => X.a.clone().add(V3(.05,.02,.2)), fov:46, hand:.7, dof:.45, focus:X => X.hd}],
    [21.7, {at:(X,t,u) => V3(3.05-u*.1,.66-u*.1,2.1), on:X => X.a.clone().add(V3(-.02,.06,.12)), fov:46, dof:.4, focus:X => X.hd}],
    [23.75, {at:(X,t,u) => V3(.75+u*.25,.42,4.05), on:X => X.a.clone().add(V3(0,.1,0)), fov:44, fov2:42, dof:.5, hand:.7, focus:X => X.hd}],
    [25.9, {at:(X,t,u) => V3(.4,.95,1.75-u*.1), on:X => X.mh.clone().lerp(X.ph,.45), fov:54, fov2:48, follow:6, dof:.7, focus:X => X.mh}],
    [28.1, {at:(X,t,u) => X.a.clone().add(V3(-1.5-u*.75,.22+u*.5,-1.0+u*1.35)), on:(X,t) => { const u = ss((t-28.1)/3.5); return X.a.clone().add(V3(.05,.08+u*.75,-.1-u*.3)); }, fov:54, fov2:60, follow:5, dof:.5}]]),
  caps:[[.6,'The Bone Shoals, where a great dragon fell.'],[4.3,'Its loose bones lie about.'],[6.3,'Some of them have legs.'],[8.4,''],[10.3,'Walk up, and it is only a bone.'],[13.6,'Sneak, or hold out a better house,'],[17.0,'and it looks out.'],[19.8,'A Bone Block will do. It moves in,'],[22.0,'and leaves all it had hoarded in the old one:'],[26.0,'more often than not, Dragon Marrow.'],[28.4,'It hoards for a day before it will move again.'],[31.3,'']],
  cues:[...PLY.steps(mP,.1,2.7,.35),[1.2,X => X.snd('knucklebone/murmur',.3)],[4.4,X => X.snd('knucklebone/out',.9)],[6.1,X => X.snd('knucklebone/fidget',.7)],[7.1,X => X.snd('knucklebone/ambient',.8)],...K.steps(mA,8.2,9.9),...PLY.steps(mP,9.2,11.3,.6),[HID+.02,X => X.snd('knucklebone/hide')],[HID+.2,X => { K.dust(X, V3(.45,0,1.2), 9); X.shake(.12); X.A.jolt(.5); }],[13.4,X => X.snd('void_slate/step',.3)],[OUT2,X => X.snd('knucklebone/out')],...K.steps(mA2,18.5,19.6),[19.5,X => X.snd('knucklebone/ambient',.7,1.1)],
    [MV,X => X.snd('knucklebone/move')],[SWAP,X => { K.burst(X, V3(.93,0,2.0)); X.flash(V3(1,.8,2.2),'#ffe9a8',1.2,.5); }],[24.5,X => X.snd('knucklebone/shift',.7)],...K.steps(mA3,25.6,31.4,.4),[27.2,X => X.emit('end_rod', X.mh, {n:7, r:.12, sp:.25, v:[0,.35,0], size:.08, life:1.1, col:'#ffe9a8'})],[29.6,X => X.snd('knucklebone/ambient',.6)]],
  more:[MEET, COMPANY, PROD, ROUSE, SKULL, LAST]
});
}
