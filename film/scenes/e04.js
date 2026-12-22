// Food chain film 4, the open sky: Skyrays, Moonfish and Skylances, the Wyrm that only plays at hunting them, and the
// Veilwing that does not: one stoop on the school, a catch in its jaws, eaten on the wing, and the V that closes up again.
{
const {scene, TH, V3, ss, seg, cl, lerp, line, hn} = window.TR, S = window, k = Math.sin, sm = (t, a, b) => ss(seg(t, a, b));
const rail = (K, t, w=.25) => { const p = line(K, t), v = line(K, t+w).sub(line(K, t-w)), y = Math.atan2(v.x, v.z); return {p, y, f:V3(k(y),0,Math.cos(y)), r:V3(-Math.cos(y),0,k(y))}; };
const off = (R, r, u, f) => R.p.clone().addScaledVector(R.r, r).addScaledVector(R.f, f).add(V3(0, u, 0));
const wrap = a => Math.atan2(k(a), Math.cos(a));
// a school along a line K: slot(i, e) gives [aside, up, seconds behind]; add(e, i) throws one off its place
const school = (fish, K, t, slot, add) => fish.forEach((f, i) => { const at = e => { const [a, u, lag] = slot(i, e); return off(rail(K, e-lag), a, u, 0).add(add ? add(e, i) : V3()); }, p = at(t), v = at(t+.07).sub(at(t-.07)).divideScalar(.14), lag = slot(i, t)[2], b = wrap(rail(K, t-lag+.25).y - rail(K, t-lag-.2).y);
  f.inner.position.y = -.2; f.g.position.copy(p); f.g.rotation.set(-Math.atan2(v.y, Math.max(.01, Math.hypot(v.x, v.z)))*.85, Math.atan2(v.x, v.z), cl(-b*1.9 + k(t*1.7+i*2.1)*.08, -1.1, 1.1), 'YXZ'); f.v = v; });
// the V: the first in front, the rest down its two arms, each a beat behind the one ahead
const vee = (gap=1.55) => (i, e) => { const row = Math.ceil(i/2), sd = i ? (i%2 ? 1 : -1) : 0; return [sd*row*gap + k(e*.9+i*2.1)*.16, k(e*1.3+i*1.7)*.2 - row*.07, row*.17]; };
const swim = (F, t, o=[]) => F.forEach((f, i) => f.seq2([[0,'swim',1.1,i*.31],[2.6+i*.09,'glide',1,i*.2],[5.4+i*.08,'swim',1.15,i*.2],[9+i*.1,'glide'],[12+i*.09,'swim',1.1,i*.3],[17+i*.1,'glide'],[21+i*.1,'swim',1.1,i*.2]].filter(q => !o.length || q[0] < o[0][0]-.4).concat(o.map(q => [q[0]+i*(q[3] || 0), q[1], q[2] || 1])), t, .25));
const rays = (X, n) => Array.from({length:n}, (_, i) => X.mob('skyray', {s:1.05+.3*hn(i,1,1)}));
const moons = (X, n) => Array.from({length:n}, (_, i) => X.mob('moonfish', {s:.8+.45*hn(i,1,1)}));
const glint = (X, F, rate=9) => X.pour('tips', rate, n => { for (let i=0;i<n;i++) X.emit('end_rod', F[Math.random()*F.length|0].g.position, {n:1, r:.6, sp:.1, size:.09, life:.8, col:'#9ff0ff', op:.7}); });
const bubbles = (X, F, rate=7) => X.pour('bub', rate, n => { for (let i=0;i<n;i++) X.emit('end_rod', F[Math.random()*F.length|0].g.position, {n:1, r:.5, v:[0,.9,0], sp:.15, size:.13, life:1.6, drag:.3, col:'#dfeeff', op:.6}); });
const PLAY = [[[0,'swim',1.1],[13.4,'blow'],[18.6,'swim']],[[0,'glide'],[12.6,'lap'],[16.4,'glide'],[19,'puff']],[[0,'swim'],[14.2,'tumble'],[18.2,'swim']],[[0,'swim',1.2],[12.2,'dizzy'],[16.2,'glide']],[[0,'glide'],[13,'puff'],[15,'swim']]];
// the pale hide takes this light hard: its own shine is held down
const dusk = D => { if (D.ready && !D.dim){ D.dim = 1; D.mats.forEach(m => { m.emissiveIntensity *= .55; m.color.setScalar(.72); }); } };
// a clip laid over a flight clip, as the game does it (DragonMotion): climb and spit alone leave the wings still; the top one starts at `from`
const laid = (D, name, under, over, from=0) => { const a = D.an[under], b = D.an[over]; if (!a || !b || D.an[name]) return; const late = ch => Object.fromEntries(Object.entries(ch).map(([c, K]) => [c, K.map(q => [q[0]+from, ...q.slice(1)])]));
  D.an[name] = {...a, n:name, bones:a.bones.concat(b.bones.map(q => ({...q, ch:late(q.ch)})))}; };
const base = X => { X.m = S.SETS.sky.build(X); };

scene('e04a', {dur:27, flat:.06, air:true, get look(){ return S.SETS.sky.look; },
  set(X){ base(X); X.F = rays(X, 13); X.M = moons(X, 9); X.L = Array.from({length:10}, (_, i) => X.mob('skylance', {s:1+.25*hn(i,2,1)})); },
  upd(t, X){
    const K = X.K = [[-4,16,3,122],[0,12,5,88],[4,5,9,52],[8,4,14,14],[12,8,17,-24],[16,2,20,-60],[20,-16,23,-84],[24,-42,26,-72],[29,-56,27,-34]];
    school(X.F, K, t, vee()); swim(X.F, t); X.k = rail(K, t); glint(X, X.F);
    // the Moonfish, round a middle that drifts by the small crag
    X.c = V3(19+k(t*.2)*1.4, 17+k(t*.33)*.7, -7-t*.12); X.M.forEach((f, i) => { const g = e => { const a = e*(.32+.05*hn(i,3,1))*(1)+i*2.4, r = 1.6+hn(i,4,2)*2; return [X.c.x+Math.cos(a)*r*1.3, X.c.y+k(e*.6+i*2)*.6+(hn(i,5,3)-.5)*3, X.c.z+k(a)*r]; }; f.fly([-1,-.5,0,.5,1].map(d => [t+d, ...g(t+d)]), t, {mid:.4, min:.6, bank:.8}); f.seq2(PLAY[i%5].map(q => [q[0]+(i > 4 ? .7 : 0), ...q.slice(1)]), t, .3); f.g.visible = t > 10; }); if (t > 10) bubbles(X, X.M);
    // Skylances high over the Roost, in ranks; a roll runs down them
    const Q = X.Q = [[17,30,41,34],[20,14,44,14],[23,-3,46.5,-8],[26,-22,48,-30],[30,-46,49,-58]]; school(X.L, Q, t, (i, e) => { const f = ((i%5+1)/2|0)*(i%5&1 ? -1 : 1), row = i/5|0; return [f*1.7+k(e*.9+i)*.2, row*1.5+k(i*1.7)*.4, Math.abs(f)*.17+row*.3]; }); X.L.forEach((f, i) => { const r = 22.4+i*.12; f.seq2([[0,'swim',1.1,i*.3],[20.4+i*.05,'glide'],[r,'roll'],[r+1.6,'swim',1.2]], t, .15); f.g.visible = t > 16.6; }); X.q = rail(Q, t);
    S.SETS.sky.tick(t, X);
  },
  shots:[
    [0, {eye:[[17,1.5,63],[14,3,60]], at:[X => off(X.k,0,.6,-3), X => off(X.k,0,.6,-3)], fov:58, ap:.05, foc:X => X.k.p, fi:1.6, follow:9}],
    [6.2, {eye:[X => off(X.k,.7,2,-7.5), X => off(X.k,-1.4,1.7,-6.4)], at:[X => off(X.k,0,.1,5), X => off(X.k,0,.1,5)], fov:66, ap:.05, foc:X => X.k.p, follow:14}],
    [12, {eye:[[12.6,16.4,.4],[13.6,17.4,-.6]], at:[X => X.c.clone().add(V3(0,.4,0)), X => X.c.clone().add(V3(0,.5,0))], fov:40, ap:.14, foc:X => X.c.clone().add(V3(-1.5,0,1.5))}],
    [19.6, {eye:[X => off(X.q,4.6,-.9,4.4), X => off(X.q,3.4,-.6,1.6)], at:[X => off(X.q,0,.5,-1.2), X => off(X.q,0,.5,-1.2)], fov:44, ap:.1, foc:X => X.q.p, follow:14}]],
  cues:[[1,X => X.snd('skyray/ambient',.8)],[3.2,X => X.snd('skyray/ambient',1,.92)],[6.8,X => X.snd('skyray/ambient',.9,1.1)],[9.6,X => X.snd('skyray/ambient',.7)],[12.6,X => X.snd('moonfish/ambient',.9)],[14.4,X => X.snd('moonfish/ambient',.8,1.12)],[16.8,X => X.snd('moonfish/ambient',.9,.95)],[20,X => X.snd('skylance/ambient',.9)],[22.5,X => X.snd('skylance/ambient',1,1.12)],[24.8,X => X.snd('skylance/ambient',.7,.95)]]});

scene('e04b', {dur:19, flat:.06, air:true, get look(){ return S.SETS.sky.look; },
  set(X){ base(X); X.M = moons(X, 9); X.W = X.mob('wyrm', {s:1.15}); X.wl = X.lamp(V3(), '#bfeaff', .1, 9); },
  upd(t, X){
    const H = [[-1,11,18,0],[0,11,18,0],[4.4,12,18.4,-2],[5.4,15,19.6,-6],[6.4,19,18,-12],[7.4,17,15.4,-19],[8.4,10,16.8,-21],[9.4,5,20,-16],[10.4,6,22,-9],[11.4,11,20.4,-5],[12.4,17,22.4,-6],[14,20,25,-9],[16,16,24,-7],[20,12,20,-3]];
    X.c = V3(12+t*.1, 18.4, -3.4); X.h = X.M[0];
    X.M.forEach((f, i) => { if (!i){ f.fly(H, t, {mid:.4, min:1, bank:1.4}); f.seq2([[0,'swim'],[1.4,'puff'],[3.4,'swim'],[4.3,'dart',1.2],[12.8,'glide'],[14.4,'puff'],[16.3,'swim']], t, .15); return; }
      const a0 = i*2.4, u = sm(t, 3.05+.03*i, 4+.03*i)*(1-sm(t, 11.5+i*.12, 14.6+i*.12)), g = e => { const a = e*.33+a0, r = 2.4+hn(i,4,2)*2.4+u*(5+hn(i,6,2)*5); return [X.c.x+Math.cos(a)*r*1.2, X.c.y+k(e*.6+i*2)*.6+(hn(i,5,3)-.5)*(3+u*9), X.c.z+k(a)*r]; }; f.fly([-1,-.5,0,.5,1].map(d => [t+d, ...g(t+d)]), t, {mid:.4, min:.6}); f.seq2([[0,'swim',1,i*.3],[1+i*.1,'puff'],[2.8,'swim'],[3.05+.03*i,'dart',1.2],[4.6+.1*i,'swim',1.4],[12+i*.2,'glide'],[15+i*.2,'puff']], t, .15); });
    // the Wyrm comes up from under them, and goes where the one fish goes, a beat late, until it has had enough
    const lag = 1.02, J = [[-1,-14,6,22],[0,-10,7,19],[1.6,-4,9.6,14],[3.2,3,13.6,7],[4.4,9.4,17,1]].concat([[5.4,0],[6.4,0],[7.4,0],[8.4,0],[9.4,0],[10.4,0]].map(([q]) => { const p = line(H, q-lag+.55); return [q, p.x, p.y, p.z]; })).concat([[11.5,8,20.6,-8],[13,11.4,18.6,-3.6],[14.6,12.4,18,-1.4],[16.4,9,17.4,4],[19.4,-2,15,16]]), W = X.W;
    W.fly(J, t, {mid:.5, bank:1.3, min:1.6}); W.seq2([[0,'swim'],[3.2,'burst'],[4.5,'hunt'],[7,'burst'],[8.3,'hunt'],[10.6,'swim'],[12.6,'look_around'],[15.4,'shake'],[16.8,'swim']], t, .3);
    X.w = W.ready ? W.wpos('head') : W.g.position.clone(); X.hp = X.h.g.position.clone(); X.wl.position.copy(X.w).add(V3(0,1.6,1.6)); X.wl.intensity = 9*.09; bubbles(X, X.M); if (t > 4.3 && t < 12) X.pour('hb', 24, n => X.emit('end_rod', X.hp, {n, r:.3, sp:.4, v:[0,.6,0], size:.13, life:1, col:'#dfeeff', op:.7})); S.SETS.sky.tick(t, X);
  },
  shots:[
    [0, {eye:[[16.2,20,-9],[15.6,20.2,-8.4]], at:[X => X.c.clone().add(V3(-1.4,-1,2)), X => X.c.clone().lerp(X.w,.3)], fov:58, ap:.08, foc:(X,t) => X.c.clone().lerp(X.w, seg(t,1.4,2.6))}],
    [5, {eye:[X => X.hp.clone().addScaledVector(X.h.v.clone().normalize(),3.2).add(V3(.8,.7,.6)), X => X.hp.clone().addScaledVector(X.h.v.clone().normalize(),2.8).add(V3(-.8,.5,.8))], at:[X => X.hp.clone().lerp(X.w,.4), X => X.hp.clone().lerp(X.w,.4)], fov:52, ap:.1, foc:X => X.hp, follow:14}],
    [8.6, {eye:[[13,21.4,-7],[13.4,22.4,-1.4]], at:[X => X.hp.clone().lerp(X.w,.5), X => X.hp.clone().lerp(X.w,.5)], fov:54, ap:.05, foc:X => X.w, follow:8}],
    [12.5, {eye:[[14.8,18.6,1.4],[15.4,19,2.6]], at:[X => X.w.clone().add(V3(.4,.3,0)), X => X.w.clone().lerp(X.c,.4)], fov:52, ap:.12, foc:X => X.w, follow:6}]],
  cues:[[.8,X => X.snd('moonfish/ambient',.8)],[2.2,X => X.snd('wyrm/ambient',.7)],[4.3,X => { X.snd('moonfish/hurt',.5,1.1); X.snd('wyrm/ambient',.9,1.15); }],[6.6,X => X.snd('moonfish/ambient',.8,1.25)],[7.4,X => X.snd('wyrm/ambient',.8,1.1)],[9.8,X => X.snd('moonfish/ambient',.9,1.2)],[13.2,X => X.snd('wyrm/ambient',.8,.9)],[15.6,X => X.snd('moonfish/ambient',.8)]]});

// the hunt: HIT is when the jaws close; the taken ray hangs across them from then on
const HIT = 14.6, KC = [[-4,34,14,96],[0,28,15,74],[5,18,17,46],[10,8,19,18],[14,2,20,-4],[18,-4,21,-26],[23,-2,22,-54],[28,8,23,-80],[34,24,24,-100]], TAKEN = 5, at0 = i => { const [a, u, lag] = vee()(i, HIT); return off(rail(KC, HIT-lag), a, u, 0); };
const inJaws = (X, D, f, t) => { const b = D.bone('jaw'), q = new TH.Quaternion(), h = D.wpos('jaw'); b.getWorldQuaternion(q); const w = V3(0,0,1).applyQuaternion(q); if (w.dot(D.v) < 0) w.negate(); const e = 1.25*D.g.scale.x, y = Math.atan2(w.x, w.z), up = V3(0,1,0).applyQuaternion(q), p = h.clone().addScaledVector(w, e).addScaledVector(up, -.12);
  f.inner.position.y = -.1; f.g.position.copy(p); f.g.rotation.set(.12*k(t*5), y+Math.PI/2+.24*k(t*9), .1*k(t*7), 'YXZ'); return p; }; // crosswise between the teeth, struggling (CatchLayer)
const scat = (e, i) => { const u = sm(e, HIT-.95-hn(i,2,2)*.2, HIT+.1)*(1-sm(e, HIT+3.2+hn(i,5,1)*1.2, HIT+5.6+hn(i,5,1)*1.2)), a = i*2.4; return V3(Math.cos(a)*(5+hn(i,1,4)*6), k(a*1.7)*5+1, k(a)*(5+hn(i,2,4)*6)).multiplyScalar(u); };

scene('e04c', {dur:22, flat:.06, air:true, get look(){ return S.SETS.sky.look; },
  set(X){ base(X); X.F = rays(X, 13); X.D = X.mob('sky-dragon', {s:.95}); X.dl = X.lamp(V3(), '#dff4ff', .1, 16); },
  upd(t, X){
    const F = X.F, D = X.D, H = X.H || (X.H = at0(TAKEN)); school(F, KC, t, vee(), (e, i) => i === TAKEN ? V3() : scat(e, i)); swim(F, t, [[HIT-.9,'dart',1.3,.012],[HIT+1.6,'swim',1.4,.03],[HIT+5,'glide',1,.08]]);
    const mo = 3.2; D.fly([[-2,-34,62,34],[1,-30,60,8],[4,-12,58,-10],[7,10,57,-4],[9.4,20,55,14],[11,19,50,25],[12.4,13,40,26],[13.6,6.6,27,15],[HIT,H.x,H.y-.2,H.z+mo],[15.6,-3,17,-14],[17,-12,22,-28],[19,-20,34,-40],[22.5,-10,48,-60]], t, {mid:1.6, bank:1.3, pitch:1, min:4}); laid(D, 'bite', 'fly', 'spit'); laid(D, 'rise', 'fly', 'climb'); D.seq2([[0,'glide'],[10.2,'dive'],[HIT-.2,'bite',1.4],[HIT+.6,'rise',1,1.12],[19,'fly',.9,.92]], t, .28);
    X.d = D.ready ? D.wpos('head') : D.g.position.clone(); X.dv = D.v.clone().normalize(); X.k = rail(KC, t); X.dl.position.copy(X.d).add(V3(0,3,3)); X.dl.intensity = 9*.03; dusk(D);
    const f = F[TAKEN]; f.hurt(t > HIT && t < HIT+.4 ? 1 : 0); if (t > HIT && D.ready){ X.jp = inJaws(X, D, f, t); f.seq2([[HIT,'hurt'],[HIT+.4,'swim',.5]], t, .1); } if (t < HIT) glint(X, F); S.SETS.sky.tick(t, X);
  },
  shots:[
    [0, {eye:[X => off(X.k,6,-2.4,6.5), X => off(X.k,4,-2.8,6)], at:[X => off(X.k,0,.8,-2.4), X => off(X.k,0,1.8,-2.4)], fov:60, ap:.05, foc:X => X.k.p, follow:10}],
    [4.6, {eye:[X => X.d.clone().addScaledVector(X.dv,7).add(V3(2.6,.4,2.6)), X => X.d.clone().addScaledVector(X.dv,6).add(V3(3,.6,2))], at:[X => X.d, X => X.d], fov:42, ap:.08, foc:X => X.d, follow:12}],
    [8.6, {eye:[X => X.d.clone().addScaledVector(X.dv,-15).add(V3(0,6.5,0)), X => X.d.clone().addScaledVector(X.dv,-15).add(V3(0,7,0))], at:[X => X.d.clone().addScaledVector(X.dv,5).lerp(X.k.p,.4), X => X.d.clone().addScaledVector(X.dv,4).lerp(X.k.p,.4)], fov:56, fov2:64, ap:.03, foc:X => X.k.p, follow:14}],
    [12.7, {eye:[X => X.H.clone().add(V3(7.6,-2,-7)), X => X.H.clone().add(V3(7,-2,-9.4))], at:[X => X.H.clone().lerp(X.d,.4).add(V3(0,.6,0)), X => X.H.clone().lerp(X.d,.7)], fov:62, ap:.03, foc:X => X.d, follow:12, hand:2}],
    [16, {eye:[X => X.d.clone().addScaledVector(X.dv,6.4).add(V3(3.4,.6,1.6)), X => X.d.clone().addScaledVector(X.dv,6.8).add(V3(3.8,1.2,0))], at:[X => X.d.clone().addScaledVector(X.dv,.6), X => X.d.clone().addScaledVector(X.dv,-.4)], fov:52, ap:.08, foc:X => X.d, follow:12}]],
  cues:[[.8,X => X.snd('skyray/ambient',.8)],[3,X => X.snd('skyray/ambient',.8,1.1)],[4.9,X => X.snd('sky_dragon/growl',.7)],[7.4,X => X.snd('sky_dragon/flap',.7)],[10.3,X => X.snd('sky_dragon/flap',1)],[12.9,X => X.snd('skyray/ambient',1,1.2)],[HIT-.1,X => X.snd('sky_dragon/flap',1,1.1)],[HIT,X => { X.snd('skyray/hurt',1); X.snd('young_dragon/eat',1,.6); X.shake(.7); X.emit('cloud', X.H, {n:16, r:.6, sp:3, size:.5, life:.9, col:'#e6f6ff', add:false, op:.4}); }],[HIT+.25,X => X.snd('skyray/hurt',.6,1.15)],[16.2,X => X.snd('sky_dragon/flap',.9)],[17.6,X => X.snd('sky_dragon/flap',.8,.95)],[19.4,X => X.snd('sky_dragon/flap',.7)]]});

scene('e04d', {dur:25, flat:.06, air:true, get look(){ return S.SETS.sky.look; },
  set(X){ base(X); X.F = rays(X, 12); X.D = X.mob('sky-dragon', {s:.95}); X.C = X.mob('skyray', {s:1.2}); X.dl = X.lamp(V3(), '#dff4ff', .1, 16); },
  upd(t, X){
    const F = X.F, D = X.D, K = X.K = [[-4,34,14,90],[0,26,15,66],[5,15,17,36],[10,4,19,6],[15,0,21,-22],[20,3,22.6,-44],[26,6,24,-70]];
    // one place in the V is empty; the ones behind it move up
    const full = vee(), slot = (i, e) => { const j = i < TAKEN ? i : i+1, u = sm(e, 3.4+.25*i, 5.4+.25*i), to = i >= TAKEN && i%2 === 0 ? j-2 : j, a = full(j, e), b = full(i >= TAKEN && j%2 ? j-2 : j, e); return a.map((q, n) => lerp(q, b[n], u)); };
    school(F, K, t, slot); swim(F, t); X.k = rail(K, t); glint(X, F);
    D.fly([[-2,-26,30,30],[0,-22,31,16],[4,-10,33,-4],[8,8,36,-16],[12,22,40,-8],[14,28,37,-26],[17,22,34,-58],[21,0,33,-80],[25.5,-34,37,-92]], t, {mid:1.6, bank:1.3, min:4}); laid(D, 'swallow', 'glide', 'spit', 5.2); D.seq2([[0,'fly',.9],[6.2,'glide'],[11.4,'swallow',1,5.2],[12.6,'fly',.9],[16.4,'glide']], t, .4);
    X.d = D.ready ? D.wpos('head') : D.g.position.clone(); X.dv = D.v.clone().normalize(); X.dl.position.copy(X.d).add(V3(0,3,3)); X.dl.intensity = 9*.03; dusk(D); X.C.g.visible = t < 11.9; if (D.ready) X.jp = inJaws(X, D, X.C, t*.5); X.C.seq2([[0,'glide',.6]], t); S.SETS.sky.tick(t, X);
  },
  shots:[
    [0, {eye:[X => off(X.k,.6,4.6,-8), X => off(X.k,0,5,-6.6)], at:[X => off(X.k,0,0,-1.6), X => off(X.k,0,0,-1.4)], fov:56, ap:.05, foc:X => X.k.p, follow:12}],
    [7.4, {eye:[X => X.d.clone().addScaledVector(X.dv,6.4).add(V3(2.6,.5,3)), X => X.d.clone().addScaledVector(X.dv,5.6).add(V3(3,.7,2.6))], at:[X => X.d.clone().addScaledVector(X.dv,.6), X => X.d], fov:48, ap:.1, foc:X => X.d, follow:12}],
    [14, {eye:[X => off(X.k,1,2.6,-9), X => off(X.k,0,4.4,-17)], at:[X => off(X.k,0,1.6,4), X => off(X.k,0,3,6)], fov:58, ap:.02, fo:2.2, foc:X => X.k.p, follow:14}]],
  cues:[[.8,X => X.snd('skyray/ambient',.8,.92)],[4,X => X.snd('skyray/ambient',.9)],[7.7,X => X.snd('sky_dragon/flap',.7)],[11.8,X => { X.snd('young_dragon/eat',1,.7); X.emit('cloud', X.jp, {n:12, r:.5, sp:.8, size:.5, life:1.2, col:'#eef6ff', add:false, op:.4}); }],[12.8,X => X.snd('sky_dragon/flap',.8)],[15.4,X => X.snd('skyray/ambient',.8)],[17.6,X => X.snd('sky_dragon/growl',.4,.9)],[20.4,X => X.snd('skyray/ambient',.6,.9)]]});
}
