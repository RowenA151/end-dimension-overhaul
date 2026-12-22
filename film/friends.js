// The friends from Nettlecombe: who they are, and how a scene has them talk.
//   F = TR.friends(X, [[t, line, to], ...])   line: a key of audio/friends/lines.json; to: a friend's name or a point
//   F.add('hob')                              the actor (hero.js); move it with P.go in upd, then call F.upd(t) last
// F.upd turns heads to whoever is speaking, opens the speaker's mouth on the recording, moves their hands, and logs the line for the mix.
// P.sit(k) sits; P.eyesOn = point or null overrides where someone looks; P.busy = true keeps the hands still; P.mood = 'down' lowers the head.
{
const {TH, V3, cl, lerp, ss, hero, seg} = window.TR;
// Tuck wears his sister's cast-offs: her clothes in other colours
const recolour = f => im => { const c = document.createElement('canvas'); c.width = c.height = 64; const x = c.getContext('2d'); x.drawImage(im, 0, 0); const d = x.getImageData(0,0,64,64), a = d.data; for (let i=0;i<a.length;i+=4){ if (!a[i+3]) continue; const px = (i/4)%64, py = (i/4)/64|0, o = f(a[i], a[i+1], a[i+2], px, py); if (o){ a[i] = o[0]; a[i+1] = o[1]; a[i+2] = o[2]; } } x.putImageData(d, 0, 0); return c; };
const tone = (l, c) => c.map(v => Math.min(255, v*l/120));
// mud up to the knees: fresh from running about in a field at night
const MUD = [104,74,46], mud = recolour((r, g, b, x, y) => { const leg = x < 16 && y >= 26 && y < 32 || x < 16 && y >= 42 && y < 48 || x >= 16 && x < 32 && y >= 58 || x < 16 && y >= 58, sole = (y === 26 || y === 42 || y === 58) && (x*7 + y*3) % 5 < 3; return leg && !sole ? tone(86 + (x*37 + y*91) % 60, MUD) : null; });
const WHO = {
  corrie:{skin:'slim/ari', id:11}, hob:{skin:'wide/zuri', id:23, size:1.06}, bett:{skin:'slim/sunny', id:37, size:.98},
  tuck:{skin:'slim/sunny', id:52, size:.8, paint:recolour((r, g, b, x, y) => { const l = (r+g+b)/3; if (y < 16) return Math.max(r,g,b) - Math.min(r,g,b) < 24 ? tone(l*1.25, [92,66,44]) : null; if (b > r*1.25) return tone(l, [150,112,70]); if (g > r*1.12 && g > b*1.3) return tone(l*1.25, [206,196,168]); })},
  mother:{skin:'slim/makena', id:64}, wren:{skin:'slim/efe', id:4, scarf:true},
};
window.TR.mud = mud;
window.TR.friends = (X, SAY=[]) => { const C = {}, L = window.LINES || {}, F = {C};
  F.add = (n, o={}) => { const w = Object.assign({scarf:false, step:'fx/step_grass'}, WHO[n], o), P = C[n] = hero(X, w), pt = P.parts; P.name = n; P.size = w.size || 1; P.g.scale.setScalar(P.size); P.seed = w.id; P.k = 0;
    // the mouth: a dark gap that opens down from the skin's own mouth line
    const m = P.mouth = new TH.Mesh(new TH.PlaneGeometry(1, 1), new TH.MeshBasicMaterial({color:'#2a0f10'})); m.castShadow = null; m.position.set(0, .1, .2535); m.visible = false; pt.head.add(m);
    P.eyeP = () => P.g.position.clone().add(V3(0, 1.55*P.size, 0)); P.chest = () => P.g.position.clone().add(V3(0, 1.2*P.size, 0));
    P.sit = (k=1) => { P.sitK = k; const e = ss(k); P.g.position.y -= .56*e*P.size; P.env.is_riding = k > .5; pt.right_leg.rotation.set(lerp(pt.right_leg.rotation.x, -1.42, e), .1*e, .02*e); pt.left_leg.rotation.set(lerp(pt.left_leg.rotation.x, -1.42, e), -.1*e, -.02*e); pt.right_arm.rotation.x = lerp(pt.right_arm.rotation.x, -.55, e); pt.left_arm.rotation.x = lerp(pt.left_arm.rotation.x, -.55, e); };
    // kneel(k): down on both knees, leaning over what's on the floor
    P.kneel = (k=1, lean=.4) => { const e = ss(k); P.g.position.y -= .47*e*P.size; P.g.rotation.x += lean*e; pt.right_leg.rotation.set(lerp(pt.right_leg.rotation.x, 1.35 - lean*.6, e), 0, .04*e); pt.left_leg.rotation.set(lerp(pt.left_leg.rotation.x, 1.35 - lean*.6, e), 0, -.04*e); };
    // reach(p, k, side): the arm points at p
    P.reach = (p, k=1, side='right') => { const a = pt[side + '_arm'], g = P.g; g.updateMatrixWorld(true); const q = pt[side + '_arm'].parent.worldToLocal(p.clone()).sub(a.position), yaw = Math.atan2(q.x, q.z), pit = Math.atan2(q.y, Math.hypot(q.x, q.z)), e = ss(cl(k)); a.rotation.order = 'YXZ'; a.rotation.set(lerp(a.rotation.x, -Math.PI/2 - pit, e), lerp(a.rotation.y, yaw, e), lerp(a.rotation.z, 0, e)); P.busy = k > .2; };
    return P; };
  const point = to => !to ? null : to.isVector3 ? to : C[to] ? C[to].eyeP() : null;
  X.o_say = SAY; const said = new Set();
  F.at = t => { let cur = null; for (const s of SAY){ const l = L[s[1]]; if (l && t >= s[0] - .15 && t < s[0] + l.dur + .5) cur = s; } return cur; };
  // people talk over each other: each speaker has their own line; everyone else looks at whoever spoke up last
  const own = (n, t) => { let c = null; for (const s of SAY){ const l = L[s[1]]; if (l && l.who === n && t >= s[0] - .15 && t < s[0] + l.dur + .5) c = s; } return c; };
  F.upd = t => { const last = F.at(t), dt = X.dt > .3 || X.dt === 0 ? 9 : X.dt;
    for (const q of SAY){ if (q[0] > t - X.dt && q[0] <= t && X.dt > 0 && X.dt < .3){ const P = C[L[q[1]].who]; X.snd('vo/' + q[1], q[3] ?? 1, 1 + (P && X.pan ? cl(X.pan(P), -.3, .3) : 0)); } }
    for (const n in C){ const P = C[n], pt = P.parts, mine = own(n, t), me = !!mine, s = mine || last, who = s && L[s[1]].who, l = me && L[s[1]], i = me ? Math.floor((t - s[0])*24) : -1, e = i >= 0 && i < l.mouth.length ? l.mouth[i] : 0;
      P.k += ((me && t < s[0] + l.dur ? 1 : 0) - P.k)*(1 - Math.exp(-dt*7)); P.e = P.e === undefined || dt > 1 ? e : P.e + (e - P.e)*(1 - Math.exp(-dt*22));
      P.mouth.visible = P.g.visible && P.e > .07; P.mouth.scale.set(.115, .02 + .062*P.e, 1); P.mouth.position.y = .1 - (.02 + .062*P.e)/2 + .012;
      const to = P.eyesOn || (me ? point(s[2]) : who && C[who] ? C[who].eyeP() : P.idle || null), wait = me ? 1 : cl((t - (s ? s[0] : 0) - .1 - (P.seed % 5)*.06)*5);
      if (to && (wait > 0 || !s)) P.aim = to.clone(); if (P.aim) P.gaze(P.aim, P.gazeK ?? .92); const h = pt.head.rotation; h.x += P.k*(.05*Math.sin(t*5.1 + P.seed) - .07*P.e) + (P.mood === 'down' ? .28 : 0); h.y += P.k*.05*Math.sin(t*3.3 + P.seed*2); h.z += .05*Math.sin(t*.7 + P.seed) + P.k*.04*Math.sin(t*2.7 + P.seed); pt.hat.rotation.copy(h);
      if (!P.busy && P.k > .02){ const a = P.k*(.35 + .5*P.e), w = Math.sin(t*4.2 + P.seed), v = Math.sin(t*3.1 + P.seed*3); pt.right_arm.rotation.x -= a*(.55 + .3*w); pt.right_arm.rotation.z -= a*.16*(1 + v); pt.left_arm.rotation.x -= a*(.25 + .25*v); } P.busy = false; } };
  return F; };
// place(set, f, scene): puts a scene in one of the sets, looked up when the scene starts (sets load after the scene files).
//   tune: changes to the set's look; lit [x, z, r]: puts out the lamps further away than that (every lamp costs time on every pixel)
window.TR.place = (n, f, o) => { Object.defineProperty(o, 'look', {get:() => Object.assign({}, window.SETS[n].look, o.tune), enumerable:true}); return Object.assign(o, {set(X){ X.m = window.SETS[n].build(X); X.V = X.vl || X.st; X.town = window.SETS[n]; f(X); X.s.traverse(l => { if (l.isPointLight) l.visible = !(o.lit && l.position.lengthSq() > 1 && Math.hypot(l.position.x - o.lit[0], l.position.z - o.lit[1]) > o.lit[2]); }); }}); };
// walk(X, points, t0, speed): keys for P.go over real ground, easing in and out. Points [x, z] take the ground's height, [x, y, z] keep theirs
window.TR.walk = (X, pts, t0, speed, hold=60) => { const {lerp} = window.TR, P = [], g = X.floorOf || (() => 0), h = (x, z) => { let s = 0; for (const [a, b] of [[0,0],[.5,0],[-.5,0],[0,.5],[0,-.5]]) s += g(Math.round(x+a), Math.round(z+b)); return s/5; }, q = pts.map(p => p.length > 2 ? p : [p[0], h(p[0], p[1]), p[1], 1]);
  for (let i=0;i<q.length;i++){ const a = q[i], b = q[i+1] || a, n = i+1 < q.length ? Math.max(1, Math.round(Math.hypot(b[0]-a[0], b[2]-a[2])/.5)) : 1; for (let k=0;k<n;k++){ const x = lerp(a[0], b[0], k/n), z = lerp(a[2], b[2], k/n); P.push([x, a[3] ? h(x, z) : lerp(a[1], b[1], k/n), z]); } }
  let t = t0; const K = [[t0-hold, ...P[0]]]; P.forEach((p, i) => { if (i) t += Math.hypot(p[0]-P[i-1][0], p[1]-P[i-1][1], p[2]-P[i-1][2])/(speed*(i < 2 || i > P.length-3 ? .6 : 1)); K.push([t, ...p]); }); K.push([t+hold, ...P[P.length-1]]); K.start = t0; K.end = t; return K; };
// an Eye of Ender as a thing in the world, about a third of a block across
window.TR.eyeOf = X => { const g = new TH.Group(), box = (w, h, d, c, o={}) => { const m = new TH.Mesh(new TH.BoxGeometry(w, h, d), o.b ? new TH.MeshBasicMaterial({color:new TH.Color(c)}) : new TH.MeshLambertMaterial({color:c, roughness:.22})); m.position.set(0, 0, o.z || 0); g.add(m); return m; };
  box(.26,.26,.2,'#1d6a56'); box(.2,.3,.18,'#2c9275'); box(.3,.2,.18,'#23785f'); box(.2,.2,.26,'#46bd97'); g.iris = box(.13,.17,.28,'#8dffd9',{b:1}); box(.045,.13,.3,'#04231c',{b:1}); X.s.add(g); return g; };
}
