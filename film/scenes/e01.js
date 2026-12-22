// Food chain film 1, the Chorus Grove: the dragon's breath, the blooms it opens, the Grazers that eat them, the moths that
// follow the Grazers, the Crawler that stalks the moths, and what is left once the dragon dies: shut
// blooms, the First come in to hunt (they never enter a living domain), and the last Grazers.
{
const {scene, SET, TH, V3, ss, seg, cl, lerp, line, yaw, hn} = window.TR, S = window, k = Math.sin, UP = V3(0,1,0);
const BLOOMS = [[0,0],[-1,0],[-1,1],[-2,-1],[-2,1],[2,2],[3,1],[1,-2],[3,-2],[-3,3],[1,4],[-4,0]], MOSS = [[0,0],[1,0],[0,1],[1,1],[-1,0],[-1,1],[2,0],[2,1],[0,-1],[1,-1],[-2,-1],[-2,0],[-2,1],[2,2],[3,1],[3,2],[1,-2],[2,-2],[3,-2],[-3,3],[-3,2],[1,4],[1,3],[-4,0],[-3,0]];
const at = (A, dy=0) => A.g.position.clone().add(V3(0, dy, 0)), col = i => i%2 ? '#c07af0' : '#7fd8e8';
// going round and round a place
const loopAt = (o, t, c, r, w, ph, q={}) => o.fly([-1,-.5,0,.5,1].map(d => { const u = (t+d)*w + ph; return [t+d, c[0]+Math.cos(u)*r, c[1]+k((t+d)*.9+ph)*(q.bob ?? .22), c[2]+k(u)*r*(q.sq ?? .8)]; }), t, {mid:.6, min:.5, bank:1.4, ...q});
// a moth's round about a moving middle, with its flutter
const moth = (M, t, c, i, R=1.2) => { const w = [1.5,-1.25,1.05,-1.7,1.35][i%5], f = u => V3(c.x+Math.cos(u*w+i*1.9)*(R+.35*hn(i,2,1)), c.y+.25*i%.8+k(u*1.6+i*2)*.35, c.z+k(u*w+i*1.9)*(R+.35*hn(i,4,1))); M.fly([-.6,-.3,0,.3,.6].map(d => [t+d, ...f(t+d).toArray()]), t, {mid:.2, min:.8, pitch:.35, bank:1.2}); M.g.position.y += k(t*6.7+i*2)*.07; M.seq2([[0,'fly']].concat([2,5,9,14,20,26].flatMap(b => [[b+i*.4,'drift'],[b+1.3+i*.3,'fly']])), t, .25); };

// the grove without the Heart's old stones: a moss bed with Breathblooms that open and shut (X.bl), and a chorus plant that can grow (X.ch)
const grove = X => {
  S.SETS.grove.build(X); X.gr.life = 1; X.gr.heart.visible = false; X.gr.hl.visible = false; X.gr.lamps.forEach(l => l.color.set('#b79aff'));
  for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) if (Math.hypot(x,z) < 3.4){ X.put(x, 0, z, 'end_stone'); X.put(x, 1, z, null); }
  const near = X.gr.grow.filter(g => Math.hypot(g.x,g.z) < 6 || Math.hypot(g.x+5,g.z-4) < 2.4 || g.z > 4 && g.z < 10 && g.x > -5 && g.x < 4); near.forEach(g => X.s.remove(g.g)); X.gr.grow = X.gr.grow.filter(g => !near.includes(g));
  const mm = SET.loose(X, MOSS.map(([x,z]) => [x, .03, z, 'breath_moss'])); mm.children.forEach(m => { m.material = m.material.clone(); m.material.color.set('#a795b8'); }); X.moss0 = mm.children.map(m => m.material);
  X.bl = []; const bloom = (g, c, x, z) => { c.traverse(m => { if (m.isMesh){ m.material = m.material.clone(); m.material.emissiveIntensity = 0; } }); const o = new TH.Group(); X.blk('breathbloom_open', 0, .5, 0, {g:o}); g.add(o); const b = {g, x, z, p:V3(x, .8, z), set(u){ c.visible = u < .5; o.visible = u >= .5; const q = 1 + .22*k(u*Math.PI*2)*(u < .5 ? -1 : -1); (u < .5 ? c : o).scale.set(1/Math.sqrt(q), q, 1/Math.sqrt(q)); }}; b.set(0); X.bl.push(b); return b; };
  BLOOMS.forEach(([x,z]) => { const g = new TH.Group(), c = new TH.Group(); g.add(c); X.blk('breathbloom', 0, .5, 0, {g:c}); g.position.set(x, 0, z); X.s.add(g); bloom(g, c, x, z); });
  X.far0 = X.gr.grow.filter(g => g.bloom).map(q => { const c = new TH.Group(); while (q.g.children.length) c.add(q.g.children[0]); q.g.add(c); const b = bloom(q.g, c, q.x, q.z); b.p.y = q.g.position.y + .8; return b; });
  // the chorus plant: a stem of joints, a side shoot, and the flower that goes up a step
  const cell = (b, x, y, z) => { const g = new TH.Group(); X.blk(b, 0, .5, 0, {g}); if (b === 'chorus_plant') X.blk(b, 0, 1, 0, {g}); g.position.set(x, y, z); X.s.add(g); return g; };
  cell('chorus_plant',-5,-.25,4); cell('chorus_plant',-5,.75,4); X.blk('chorus_plant',-5.5,1.25,4); X.blk('chorus_plant',-6,1.25,4); cell('chorus_flower',-6,1.5,4); X.ch = {stem:cell('chorus_plant',-5,1.75,4), fl:cell('chorus_flower',-5,2,4)};
  X.ch.grow = u => { X.ch.stem.scale.set(1, Math.max(.02,u), 1); X.ch.fl.position.y = 2+u; X.ch.fl.scale.setScalar(1+.12*k(u*Math.PI)); }; X.ch.grow(0);
  for (const [x,z,b] of [[-7,3,'grove_sprout'],[-6,6,'chorus_litter'],[-3,2,'grove_sprout'],[4,3,'grove_sprout'],[-3,-3,'grove_sprout'],[4,-3,'domain_coral'],[0,3,'chorus_litter']]) if (!X.has(x, X.floor(x,z)+1, z)) X.put(x, X.floor(x,z)+1, z, b);
};
// the Eyrie, far off over the trees
const eyrie = X => { X.land(15, (x, z, d, n) => ({h:Math.round(5*(1-d/15)*(1+n)), b:'end_stone'}), {x:-6, y:12, z:-92, deep:18, seed:5}); for (let y=16;y<=36;y++) for (let a=-3;a<=3;a++) for (let b=-3;b<=3;b++) if (Math.hypot(a,b) < 3.3 - (y-16)*.035) X.put(-6+a, y, -92+b, y % 6 === 0 ? 'purpur_block' : hn(a,y,b) > .8 ? 'cracked_end_stone_bricks' : 'end_stone_bricks'); for (let a=-6;a<=6;a++) for (let b=-6;b<=6;b++) if (Math.hypot(a,b) < 6.4) X.put(-6+a, 37, -92+b, 'end_stone_bricks'); };
// the thin layer of breath drifting down
const fall = (X, rate, c=[0,0,0], R=9, H=6) => X.pour('fall', rate, n => { for (let i=0;i<n;i++) X.emit('dragon_breath', V3(c[0]+(Math.random()-.5)*2*R, c[1]+1.5+Math.random()*H, c[2]+(Math.random()-.5)*2*R), {n:1, r:0, v:[.12,-.42,.05], sp:.12, drag:.1, life:3.4, size:.42, col:Math.random() > .4 ? '#b07ae8' : '#7fcfe0', op:.4}); });
const sip = (X, hd, to, rate=20) => X.pour('sip', rate, n => { for (let i=0;i<n;i++){ const o = to.clone().add(V3((Math.random()-.5)*1.2, Math.random()*.6, (Math.random()-.5)*1.2)); X.emit('dragon_breath', o, {n:1, r:0, v:hd.clone().sub(o).multiplyScalar(1.6).toArray(), sp:.1, drag:.4, life:.6, size:.22, col:'#c07af0', op:.5}); } });
const look = () => Object.assign({}, S.SETS.grove.look, {far:130, fog:[24,150]});

scene('e01a', {dur:35, biome:'chorus_grove', flat:.06, get look(){ return look(); },
  set(X){ grove(X); eyrie(X); X.D = X.mob('cluster-dragon', {s:1.25}); X.G = X.mob('breath-grazer', {s:1.15}); X.o = [X.mob('breath-grazer@rose_gold', {s:1.05}), X.mob('breath-grazer@lavender', {s:1}), X.mob('breath-grazer', {s:.52})]; X.gl = X.lamp(V3(), '#c58cff', 0, 8); X.bed = X.lamp(V3(0,2,1.6), '#b98cff', 0, 8); },
  upd(t, X){
    const G = X.G, [R,L,C] = X.o, D = X.D; D.g.visible = t < 9;
    D.fly([[-2,-10,24,-62],[0,-6,22,-42],[2,-2.5,20,-22],[3.8,.2,18.6,-5],[5.2,3.5,18.6,9],[7,9,20,30],[9,18,24,52]], t, {mid:1.5, bank:1.1, min:4}); D.seq2([[0,'glide'],[1.6,'fly',1.1],[5,'glide']], t, .6);
    // the blooms wake outward from the middle of the bed
    X.bl.forEach((b, i) => { const near = i < BLOOMS.length, on = near ? 7.2 + Math.hypot(b.x-1, b.z-2)*.62 : 6.6 + Math.hypot(b.x,b.z)*.2, shut = i === 0 ? seg(t,24.5,24.95) : i === 2 ? seg(t,30.5,30.9) : 0; b.set(seg(t,on,on+.5)*(1-shut)); });
    [G,R,L,C].forEach(m => { m.g.visible = t > 12; });
    G.fly([[12,-5.5,13,-15],[14.5,-3.4,9,-9],[17,-1.4,4.6,-5.6],[18.6,-.4,1.5,-3],[19.6,0,.45,-1.75],[25.6,0,.36,-1.75],[27.2,.5,1.5,-.9],[29.4,2.2,3.4,1.2],[32,1.4,4.8,3.6],[36,-3,6.4,4.4]], t, {mid:.6, min:1.4, pitch:.7, bank:1.6, yaw:t > 19.2 && t < 26.2 ? .1*k(t) : undefined}); G.seq2([[12,'drift'],[16.6,'swoop'],[19.4,'graze'],[24.6,'exhale',1.4],[26.3,'rise'],[29,'cruise'],[32,'drift']], t, .35); if (t > 19.4 && t < 26) G.g.rotation.x = .16*seg(t,19.4,20)*(1-seg(t,24.4,25));
    C.fly([[12,-7,14.4,-16],[15,-5,9.6,-10],[17.5,-3.4,5,-6],[20,-3,2.4,-3.4],[21.6,-1.55,.7,-.5],[25.8,-1.45,.6,-.3],[27.6,-.8,1.9,.4],[29.4,1,3.2,.2],[32,.4,4.4,2.8],[36,-4,5.8,3.4]], t, {mid:.3, min:1, bank:1.8, yaw:t > 21.2 && t < 26 ? 1.2 : undefined}); C.seq2([[12,'cruise'],[20,'swoop'],[21.4,'feed'],[24.7,'orb_flinch'],[25.3,'feed'],[26,'rise'],[29,'cruise']], t, .3);
    if (t < 20) R.fly([[12,3,15,-17],[15,4.4,9.6,-11],[18,4,4.6,-5.6],[20,3.3,1.5,-3.8]], t, {mid:.6, min:1.2, bank:1.5}); else R.fly([[20,3.3,1.5,-3.8],[21,3.1,.5,-3.7],[30,3.1,.45,-3.7],[33,5,3,-3],[36,6,5,-1]], t, {mid:.6, min:1.4, yaw:t < 30.4 ? .1*k(t*.8) : undefined}); R.seq2([[12,'drift'],[17,'swoop'],[20.8,'graze'],[30,'rise']], t+.2, .4);
    L.fly([[12,8,14,-20],[15,8.4,10,-13],[18.5,7,6,-6],[22,4.4,4.6,-6.6],[27,-1,4.8,-8.4],[31,-5,4.2,-4],[36,-4,3.6,2]], t, {mid:.6, min:1.2, bank:1.5}); L.seq2([[12,'cruise'],[16,'drift'],[24,'cruise'],[29,'drift']], t, .5);
    X.hd = G.ready ? G.wpos('mouth') : at(G); X.g = at(G,.75); X.d = at(D,1); X.gl.position.copy(X.g).y += .5; X.gl.intensity = 9*.16*seg(t,16,19); X.bed.intensity = 9*.17*seg(t,7,10);
    if (t < 26) fall(X, lerp(9,30,seg(t,2.6,5))*(1-.6*seg(t,12,16)), t > 11.8 ? [-1,2,-4] : [0,0,0]);
    if (t > 20 && t < 24.4) sip(X, X.hd, V3(0,.75,-.2), 24); if (t > 21.8 && t < 29) X.pour('s2', 9, n => { const h = R.ready ? R.wpos('mouth') : at(R); X.emit('dragon_breath', V3(3,.8,-2), {n, r:.5, v:h.sub(V3(3,.8,-2)).multiplyScalar(1.2).toArray(), sp:.2, life:.6, size:.2, col:'#c07af0', op:.45}); });
    if (t > 25.1 && t < 25.8) X.pour('ex', 24, n => X.emit('dragon_breath', X.hd, {n, r:.15, v:[-.7,.7,1], sp:.5, drag:1.2, life:1.5, size:.26, grow:.8, col:'#a868e0', op:.2}));
    S.SETS.grove.tick(t, X);
  },
  shots:[
    [0, {eye:[[2.6,.55,9.6],[1.8,.7,8.2]], at:[(X,t) => V3(-1.2,7.6,-10).lerp(X.d, .8*seg(t,1.8,3.6)*(1-seg(t,4.6,6.2))), (X,t) => V3(.4,7,-8).lerp(X.d, .8*seg(t,1.8,3.6)*(1-seg(t,4.6,6.2)))], fov:62, ap:.1, fi:1.6, foc:X => X.d}],
    [6.4, {eye:[[3.4,1.35,5.9],[.9,1.7,5.2]], at:[[.4,.55,1.2],[-.6,.5,.4]], fov:44, ap:.45, foc:X => V3(-.4,.7,1.4)}],
    [12.2, {eye:[[2.4,1,4.6],[1.8,1.2,3.8]], at:[X => X.g.clone().add(V3(1.6,0,0)), X => X.g.clone().add(V3(.7,0,0))], fov:54, ap:.18, foc:X => X.g}],
    [18.9, {eye:[[3.1,.95,2.9],[1.75,1.1,1.25]], at:[X => V3(-.15,.85,-.9), X => V3(-.1,.8,-.75)], fov:42, ap:.5, foc:X => X.hd}],
    [26, {eye:[[3.6,1.1,7.4],[5.4,3,9.4]], at:[X => X.g.clone().add(V3(-.4,-.3,0)), X => X.g.clone().add(V3(-.6,.2,0))], fov:46, ap:.25, foc:X => X.g}]],
  cues:[[.4,X => X.snd('cluster_dragon/growl',.5,.8)],[2.6,X => X.snd('cluster_dragon/flap',.9)],[3.7,X => { X.snd('cluster_dragon/flap',1); X.shake(.35); }],[4.8,X => X.snd('cluster_dragon/flap',.7)],...[7.3,7.9,8.5,9.1,9.8,10.6].map((c, i) => [c, X => { X.snd('chorus_moth/ambient',.16,.7+i*.06); const b = X.bl[(i*5)%12]; X.emit('dragon_breath', b.p, {n:6, r:.2, v:[0,.7,0], sp:.3, life:1.1, size:.22, col:'#c79af5', op:.5}); }]),
    [13.4,X => X.snd('breath_grazer/ambient',.6)],[16,X => X.snd('breath_grazer/ambient',.7,1.1)],[18.8,X => X.snd('breath_grazer/ambient',.4,1.5)],[22,X => X.snd('breath_grazer/ambient',.45,.9)],[24.6,X => X.emit('dragon_breath', V3(0,.8,0), {n:10, r:.3, v:[0,.4,0], sp:.6, life:.8, size:.22, col:'#c07af0', op:.5})],[25.1,X => X.snd('breath_grazer/exhale',.9)],[27.4,X => X.snd('breath_grazer/ambient',.7,1.45)],[30,X => X.snd('breath_grazer/ambient',.7,.95)]]});

scene('e01b', {dur:32, biome:'chorus_grove', flat:.06, get look(){ return look(); },
  set(X){ grove(X); X.G = X.mob('breath-grazer', {s:1.15}); X.o = [X.mob('breath-grazer@rose_gold', {s:1.05}), X.mob('breath-grazer', {s:.52})]; X.M = X.mob('chorus-moth', {s:1}); X.m = [.9,.8,.95,.85].map(s => X.mob('chorus-moth', {s})); X.K = X.mob('chorus-crawler', {s:1.15}); X.gl = X.lamp(V3(), '#c58cff', 0, 8); X.fl = X.lamp(V3(-3.8,4,5.6), '#e6a8ff', .16, 6); },
  upd(t, X){
    const G = X.G, M = X.M, K = X.K, [R,C] = X.o; X.bl.forEach((b, i) => b.set(i === 0 || i === 2 ? 0 : 1));
    G.fly([[-1,3.6,2.6,3.2],[2.4,1,2.9,2.4],[5,-1,3,1.2],[7.6,-2.4,3.4,-1],[12,-1,4.4,-5],[20,5,5,-6],[32,3,5.4,-9]], t, {mid:.6, min:1, bank:1.4}); G.seq2([[0,'drift'],[3,'cruise'],[6.6,'drift']], t, .5); loopAt(R, t, [2,4.4,-7], 2.2, .4, 1); R.seq2([[0,'drift'],[14,'idle_preen']], t, .5); C.fly([[-1,5,3.4,2.4],[3,2.4,3.6,1.2],[6,.4,3.9,-.4],[12,.6,5,-5.6],[32,4,6,-9]], t, {mid:.3, min:1}); C.seq2([[0,'cruise'],[4,'drift']], t, .4);
    X.g = at(G,.8); X.gl.position.copy(X.g).y += .4; X.gl.intensity = 9*.2;
    // the moths go round the orbs; one breaks away to the flower
    const gr = seg(t,14.3,14.9), top = V3(-5, 3.02+gr, 4); X.ch.grow(gr); X.m.forEach((m, i) => moth(m, t+i, X.g.clone().add(V3(0,.1,0)), i, 1.15+.12*i));
    if (t < 6.2) moth(M, t, X.g.clone().add(V3(0,.35,0)), 1, 1.2); else if (t < 26.05){ const a = V3(-1.6,3.6,2.2); if (t < 9.7) M.fly([[6.2,-.4,3.5,2.2],[7.2,-2,3.7,2.9],[8.4,-3.9,3.9,4.7],[9.2,-4.8,3.5,4.3],[9.7,...top.toArray()]], t, {mid:.2, min:.8, pitch:.35, bank:1.3}); else { M.inner.position.y = 0; M.at(top.clone().add(V3(0, .35*k(seg(t,14.2,15.1)*Math.PI), 0)), .95); } if (t < 9.2) M.g.position.y += k(t*7.3)*.07; M.seq2([[6,'fly'],[8.6,'hover'],[9.45,'land'],[10.4,'rest_sip',1.6],[13.2,'dust_puff'],[14.15,'hover'],[14.8,'land'],[15.7,'rest_fan',1.3],[19.8,'rest_groom',1.3],[24,'rest_sniff',2],[25.4,'startle',1.5]], t, .18); }
    else { M.fly([[26,...top.toArray()],[26.3,-5.1,4.9,4.3],[26.9,-5,5.8,3.4],[28,-3,6,1.4],[30,1,6,0],[33,3,6.6,-4]], t, {mid:.2, min:.8, pitch:.4, bank:1.4}); M.seq2([[25.4,'startle',1.5],[26,'take_off',1.4],[26.4,'fly',1.2]], t, .1); }
    // the Crawler: a few steps, then stock still, each time a little nearer
    const KK = [[0,2.6,0,8.4],[16.4,2.6,0,8.4],[17.4,.9,0,7.7],[18.7,.9,0,7.7],[19.5,-.6,0,6.9],[21.2,-.6,0,6.9],[21.9,-1.8,0,6.1],[23.6,-1.8,0,6.1],[24.2,-2.9,0,5.4],[25.5,-2.9,0,5.4],[25.95,-3.6,0,4.9],[32,-3.6,0,4.9]], p = S.TR.kf(KK, t), v = S.TR.kf(KK, t+.05).sub(S.TR.kf(KK, t-.05)); p.y = Math.max(0, X.floor(p.x,p.z)); X.ky = X.ky === undefined || !X.dt ? p.y : lerp(X.ky, p.y, 1-Math.exp(-X.dt*9)); p.y = X.ky; K.at(p, yaw(p, V3(-5,0,4)) + .1*k(t*.7)*(v.length() < .02 ? 1 : 0));
    K.seq2([[0,'idle_scan'],[16.4,'walk',1.5],[17.4,'perk'],[18.7,'walk',1.4],[19.5,'idle_settle'],[21.2,'walk',1.3],[21.9,'perk'],[23.6,'walk',1.2],[24.2,'idle_settle'],[25.5,'hop',1.3],[26.1,'perk'],[26.8,'look_up'],[29.4,'idle_scan']], t, .16);
    X.mt = at(M,.22); X.mh = M.ready ? M.wpos('head') : X.mt; X.kh = at(K,.45);
    if (t > 10.5 && t < 25) X.pour('d', 4, n => X.emit('end_rod', X.mt, {n, r:.35, v:[0,-.3,0], sp:.1, size:.055, life:1.3, col:'#ffe0f6'})); fall(X, 4, [0,2,0]); S.SETS.grove.tick(t, X);
  },
  shots:[
    [0, {eye:[X => X.g.clone().add(V3(2.6,.3,4.2)), X => X.g.clone().add(V3(.2,.55,4.4))], at:[X => X.g, X => X.g.clone().add(V3(-.3,.1,0))], fov:46, ap:.35, foc:X => X.g}],
    [6.8, {eye:[X => V3(-1.7,3.9,6.9), X => V3(-3.1,4,6.1)], at:[X => X.mt.clone().lerp(V3(-5,3,4),.5), X => X.mt.clone().add(V3(0,-.2,0))], fov:42, ap:.45, foc:X => X.mt}],
    [16.2, {eye:[[-1.8,.7,6.3],[-2.9,.55,5.9]], at:[X => V3(1.4,.6,7.8), X => V3(.6,.7,7.4)], fov:40, ap:.4, foc:X => X.kh}],
    [20.6, {eye:[[2.2,1.15,8.6],[.6,1,7.7]], at:[X => V3(-4,2,4.6), X => V3(-4.2,2.3,4.5)], fov:46, ap:.2, foc:X => X.kh}],
    [26.6, {eye:[[-1.7,1.3,7.6],[-1.5,1.5,8]], at:[X => X.kh.clone().add(V3(-.3,.6,0)), X => X.kh.clone().add(V3(-.3,.9,0))], fov:46, ap:.3, foc:X => X.kh}]],
  cues:[[.8,X => X.snd('chorus_moth/ambient',.7)],[2.2,X => X.snd('breath_grazer/ambient',.6)],[4.4,X => X.snd('chorus_moth/ambient',.7,1.15)],[8.2,X => X.snd('chorus_moth/ambient',.7,1.05)],[13.45,X => { X.snd('chorus_moth/ambient',.6,.9); X.emit('end_rod', X.mt, {n:34, r:.3, sp:.8, v:[0,-.15,0], drag:1.6, g:.5, size:.075, life:1.5, col:'#ffc8f2'}); }],[14.35,X => { X.snd('chorus_moth/ambient',.8,1.2); X.emit('spore_blossom_air', V3(-5,3.2,4), {n:14, r:.6, shell:true, sp:.7, v:[0,.4,0], size:.09, life:1, col:'#e6b0ff'}); }],
    [16.5,X => X.snd('chorus_crawler/step',.8)],[18.8,X => X.snd('chorus_crawler/step',.8,1.05)],[21.3,X => X.snd('chorus_crawler/step',.9)],[23.7,X => X.snd('chorus_crawler/step',.9,1.05)],[25.45,X => X.snd('chorus_moth/hurt',.45)],[26.05,X => { X.snd('chorus_moth/ambient',1,1.25); X.emit('end_rod', X.mt, {n:18, r:.3, sp:1, v:[0,.4,0], drag:2, size:.07, life:.9, col:'#ffd8f2'}); }],[27.4,X => X.snd('chorus_crawler/ambient',.8)],[29.8,X => X.snd('chorus_moth/ambient',.4,1.1)]]});

scene('e01c', {dur:24, biome:'chorus_grove', flat:.06, get look(){ return look(); },
  set(X){ grove(X); X.F = X.mob('the-first@gatherer'); X.F2 = X.mob('the-first'); X.G = X.mob('breath-grazer@lavender', {s:1.1}); X.o = [X.mob('breath-grazer@rose_gold', {s:1.05}), X.mob('breath-grazer', {s:1.15}), X.mob('breath-grazer', {s:.52})]; X.gl = X.lamp(V3(), '#c58cff', 0, 8); X.el = X.lamp(V3(), '#c9a8ff', 0, 7); },
  upd(t, X){
    const {F, F2, G} = X, [R,L,C] = X.o, Y = (x, z) => Math.max(0, X.floor(Math.round(x), Math.round(z))); X.gr.life = .42; X.bl.forEach(b => b.set(0)); X.moss0.forEach(m => m.color.set('#a795b8').lerp(new TH.Color('#5e5a68'), .58));
    // the hunters: long steps, a stop, long steps
    const walk = (A, KK, face) => { const p = S.TR.kf(KK, t), v = S.TR.kf(KK, t+.06).sub(S.TR.kf(KK, t-.06)); const y = Y(p.x,p.z); A.y0 = A.y0 === undefined || !X.dt ? y : lerp(A.y0, y, 1-Math.exp(-X.dt*5)); p.y = A.y0; const want = v.length() > .02 ? Math.atan2(v.x, v.z) : yaw(p, face); A.hd = A.hd === undefined || !X.dt ? want : A.hd + Math.atan2(k(want-A.hd), Math.cos(want-A.hd))*(1-Math.exp(-X.dt*4)); A.at(p, A.hd); };
    walk(F, [[0,-9,0,-15],[4.6,-6.2,0,-9.4],[7,-6.2,0,-9.4],[11,-2.35,0,-3.9],[24,-2.35,0,-3.9]], at(G)); F.seq2([[0,'stalk',1.1],[4.6,'idle_glance'],[7,'stalk',1.1],[11,'attack'],[12.4,'consider'],[17,'idle_gatherer_forage']], t, .35);
    walk(F2, [[0,10,0,-13],[6,6.6,0,-8.6],[8,6.6,0,-8.6],[13,3.8,0,-4.8],[24,3.8,0,-4.8]], at(G)); F2.seq2([[0,'stalk'],[6,'idle_glance'],[8,'stalk'],[13,'idle_shift'],[18,'idle_glance']], t, .4);
    const hit = 11.62; if (t < hit) G.at(V3(-1,.36+.05*k(t*1.4),-1.75), .1*k(t)); else { const u = seg(t,hit,hit+.5); G.at(V3(-1+.1*u, .4+.5*k(u*Math.PI)-.12*seg(t,hit+.6,hit+2.2), -1.75+.9*u), .1+.5*u); } G.g.rotation.x = t < hit ? .16 : 0; G.seq2([[0,'rest_drift'],[3.4,'idle_peek'],[6.4,'rest_drift'],[hit,'hurt'],[hit+.45,'death']], t, .15); G.hurt(t > hit && t < hit+.35 ? 1 : 0); G.fade(1-seg(t,16.2,17.2)); G.g.visible = t < 17.2;
    // the rest are up and away the moment the first one steps out
    R.fly([[0,3.1,.45,-3.7],[7.4,3.1,.5,-3.7],[8.4,3.8,2.4,-2],[10,4.6,6,1.4],[12.6,3,10,5],[24,-4,16,14]], t, {mid:.6, min:1.2, bank:1.6, yaw:t < 7.6 ? .1*k(t) : undefined}); R.seq2([[0,'rest_drift'],[7.2,'startled'],[7.8,'flee'],[12,'cruise']], t, .2);
    L.fly([[0,-3,2.6,2],[6,-1,2.9,3],[8,0,3.4,3],[10,2,6.6,4],[13,4,10,7],[24,2,17,16]], t, {mid:.6, min:1.2, bank:1.6}); L.seq2([[0,'drift'],[7.5,'startled'],[8.1,'flee'],[13,'cruise']], t, .2); C.fly([[0,1.4,1.4,1.2],[7.4,1.2,1.5,1],[8.4,1.8,3.4,2],[10,3.4,6.8,3],[13,3.4,10.6,6],[24,1,17,15]], t, {mid:.3, min:1, bank:1.8}); C.seq2([[0,'rest_drift'],[7.4,'startled'],[7.9,'flee',1.2]], t, .15);
    X.f = F.ready ? F.wpos('head') : at(F,3.4); X.g = at(G,.75); X.gl.position.copy(X.g).y += .5; X.gl.intensity = 9*.18*(1-seg(t,12,16)); X.hd = G.ready ? G.wpos('mouth') : at(G); X.el.position.copy(X.f).add(V3(1.2,.2,1.6)); X.el.intensity = 9*.2; X.look.fog = [24,150]; S.SETS.grove.tick(t, X);
  },
  shots:[
    [0, {eye:[[4.4,1.3,5.4],[3.2,1.4,4.6]], at:[[-1.6,1.7,-4],[-2,1.8,-4]], fov:50, ap:.35, foc:(X, t) => X.g.clone().lerp(X.f, seg(t,2,3.4))}],
    [5.4, {eye:[X => X.f.clone().add(V3(-.2,.6,-3.6)), X => X.f.clone().add(V3(.1,.5,-3.6))], at:[[-2.2,1.4,-2],[-1.8,1.5,-2]], fov:44, ap:.35, foc:X => X.g}],
    [9.6, {eye:[[2.9,1.5,1.6],[2.7,1.5,1.2]], at:[X => X.f.clone().lerp(X.g,.55), X => X.f.clone().lerp(X.g,.6)], fov:54, ap:.25, foc:X => X.g}],
    [13.6, {eye:[[2.7,1.5,3.1],[2.3,1.5,2.9]], at:[X => X.g.clone().lerp(X.f,.35), X => X.g.clone().lerp(X.f,.5)], fov:48, ap:.3, foc:X => X.g.clone().lerp(X.f,.5)}],
    [18, {eye:[[3.2,1.3,7],[4.4,.9,9.4]], at:[[-.6,3.4,-2],[-.4,7.6,0]], fov:54, ap:.1, foc:X => X.f}]],
  cues:[[.5,X => X.snd('the_first/step',.5)],[1.8,X => X.snd('the_first/step',.6)],[3.1,X => X.snd('the_first/step',.7)],[4.3,X => X.snd('the_first/step',.7)],[2.4,X => X.snd('breath_grazer/ambient',.5)],[7.2,X => X.snd('the_first/step',.8)],[7.45,X => X.snd('breath_grazer/hurt',.6,1.3)],[8.5,X => X.snd('the_first/step',.8)],[9.8,X => X.snd('the_first/step',.9)],[10.8,X => X.snd('the_first/step',.9)],[11.2,X => X.snd('the_first/strike',.8)],[11.62,X => { X.snd('breath_grazer/hurt',1); X.shake(.4); X.emit('dragon_breath', X.g, {n:22, r:.3, sp:2.4, v:[.8,.5,1], drag:2.2, size:.36, life:1, col:'#a860e8', op:.45}); }],[12.3,X => X.snd('breath_grazer/death',.9)],[16.2,X => X.emit('dragon_breath', X.g, {n:18, r:.5, sp:.5, v:[0,.6,0], size:.34, life:1.6, col:'#b07ae8', op:.4})],[19.6,X => X.snd('breath_grazer/ambient',.35,.9)]]});

scene('e01d', {dur:33, biome:'chorus_grove', flat:.06, get look(){ return look(); },
  set(X){ grove(X); eyrie(X); X.D = X.mob('cluster-dragon', {s:1.6}); X.dl = X.lamp(V3(-6,46,-84), '#8fe8ff', .7, 44); X.G = X.mob('breath-grazer', {s:1.15}); X.C = X.mob('breath-grazer', {s:.52}); X.o = [X.mob('breath-grazer@rose_gold', {s:1.05})]; X.gl = X.lamp(V3(), '#c58cff', 0, 8); },
  upd(t, X){
    const D = X.D, G = X.G, C = X.C, R = X.o[0], life = 1-seg(t,8.6,19); X.gr.life = lerp(.0, 1, life);
    D.at(V3(-6, 43+1.2*k(t*.8)-3.5*seg(t,1.4,11), -90), .5+.05*t); D.seq2([[0,'hover'],[1.4,'death']], t, .4); D.fade(1-seg(t,10.6,11.4)); D.g.visible = t < 11.4; X.dl.intensity = 9*(.35+1.3*seg(t,3,7))*(1-seg(t,8,11));
    X.bl.forEach((b, i) => { const on = 9.6 + (i < 12 ? (6-Math.hypot(b.x,b.z))*.45 : 0); b.set(1-seg(t,on,on+.5)); }); X.moss0.forEach(m => m.color.set('#a795b8').lerp(new TH.Color('#5e5a68'), 1-life));
    // a Grazer over the shut blooms with nothing left to eat
    G.fly([[7,-3,3,-4],[10,-1.6,2.6,-2.4],[14,-.2,1.9,-1.2],[17,.4,1.5,-.4],[19.6,.6,1,.2],[21,.6,.55,.3],[33,.6,.5,.3]], t, {mid:.6, min:1.2, pitch:.4, yaw:t > 18.6 ? .9 : undefined}); G.seq2([[7,'drift'],[11,'idle_peek'],[14,'rest_drift'],[19.4,'death',.75]], t, .6); G.g.visible = t > 7;
    C.fly([[7,-4,3.6,-4],[11,-2.6,3,-2],[16,-1,2.2,-.4],[20,-.5,1.3,.9],[25,-.45,1.05,1],[26.6,-.45,.45,1],[33,-.45,.4,1]], t, {mid:.3, min:1, yaw:t > 19 ? 1.9 : undefined}); C.seq2([[7,'drift'],[20,'idle_peek'],[22.4,'rest_drift'],[25.2,'death',.7]], t, .5); C.g.visible = t > 7; R.fly([[7,5,4,-6],[16,3,2.6,-5],[20,3.2,.7,-4],[33,3.2,.4,-4]], t, {mid:.6, min:1.2, yaw:t > 18 ? -.6 : undefined}); R.seq2([[7,'rest_drift'],[19,'death',.7]], t, .6); R.g.visible = t > 7;
    X.g = at(G,.7); X.gl.position.copy(X.g).y += .5; X.gl.intensity = 9*(.2-.09*seg(t,17,23)); if (t < 12) fall(X, 7*(1-seg(t,8,11)), [0,2,0]); if (t > 20) X.pour('ash', 3, n => X.emit('dragon_breath', V3((Math.random()-.5)*12, 5, (Math.random()-.5)*12), {n, r:1, v:[.1,-.5,0], sp:.1, life:4, size:.09, col:'#5d6470', op:.5, add:false}));
    X.look.fog = [24, t < 8 ? 260 : 150]; S.SETS.grove.tick(t, X);
  },
  shots:[
    [0, {eye:[[-6,25,14],[-6,26,6]], at:[[-6,44,-90],[-6,45,-90]], fov:25, fov2:21, ap:.04, fi:1.2, foc:X => V3(-6,42,-90)}],
    [8, {eye:[[6,4.6,12.4],[4.6,3.6,10.4]], at:[[0,2.6,-3],[-.2,2,-3]], fov:56, ap:.08, foc:X => X.g}],
    [14.6, {eye:[[3.5,1.9,3.9],[3,1.8,3.4]], at:[X => X.g.clone().add(V3(-.3,-.15,0)), X => X.g.clone().add(V3(-.3,-.1,0))], fov:44, ap:.35, foc:X => X.g}],
    [24.4, {eye:[[3.4,1.5,5.4],[5.6,5.6,12.6]], at:[[0,.8,0],[0,2.4,-4]], fov:50, ap:.12, fo:2.2, foc:X => X.g}]],
  cues:[[1.4,X => X.snd('cluster_dragon/death',1)],[7.2,X => { X.flash(V3(-6,44,-84), '#dff4ff', 9, 1.2); X.snd('cluster_dragon/growl',.5,.6); }],[12.6,X => X.snd('breath_grazer/ambient',.5,.8)],[17,X => X.snd('breath_grazer/ambient',.4,.7)],[19.7,X => X.snd('breath_grazer/death',.7,.9)],[23.4,X => X.snd('breath_grazer/ambient',.55,1.45)],[25.3,X => X.snd('breath_grazer/death',.45,1.35)]]});
}
