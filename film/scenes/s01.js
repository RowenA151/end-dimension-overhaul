// Scene 1, The Same Door: down into a buried stronghold, through its small frame, out onto the First's shore.
{
const {scene, SET, TH, V3, ss, seg, cl, lerp, kf, line, yaw, arc, hn, hero, rad} = window.TR, W = window.WK;
// the portal's surface: a dark pane with layers of drifting stars behind it, brighter than paper white
const pane = window.TR.pane = (w, h) => { const m = new TH.Mesh(new TH.PlaneGeometry(w, h), new TH.ShaderMaterial({uniforms:{t:{value:0}, k:{value:0}}, transparent:true, vertexShader:'varying vec3 p; varying vec3 v; void main(){ p = position; vec4 q = modelMatrix*vec4(position,1.); v = q.xyz-cameraPosition; gl_Position = projectionMatrix*viewMatrix*q; }',
  fragmentShader:`varying vec3 p, v; uniform float t, k; float h(vec2 q){ return fract(sin(dot(q, vec2(127.1,311.7)))*43758.5453); }
  void main(){ vec3 c = vec3(.004,.02,.03); vec2 q = p.xy; for (int i=1;i<9;i++){ float d = float(i)*.32; vec2 u = (q + v.xz/max(abs(v.y),.3)*d*.35)*(3.+float(i)*.9)+vec2(t*.13*float(i%3-1), t*.1)+float(i)*7.3; vec2 g = floor(u*1.6); float r = h(g); float s = step(.72, r)*smoothstep(.5,.1,length(fract(u*1.6)-.5)); c += s*mix(vec3(.1,.9,.85), vec3(.55,.3,1.), h(g+3.))*(1.3/float(i)+.15)*(.6+.4*sin(t*3.+r*40.)); }
  float e = smoothstep(.0,.35,k); gl_FragColor = vec4(c*2.6*k + vec3(.15,1.2,1.3)*pow(max(1.-abs(k-.5)*2.,0.),2.)*2., e); }`})); return m; };
const STONE = (x, y, z, n=SET.vein(x*1.3+z*2, y*1.2+z, 7, 2.2)) => n < .13 ? 'cracked_stone_bricks' : n > .8 ? 'mossy_stone_bricks' : 'stone_bricks';

scene('s01a', {dur:35.5, cave:true, biome:'deep_shelf', flat:.06,
  look:{top:'#020508', hor:'#061016', low:'#010203', glow:'#0c2a30', stars:0, neb:0, hemi:.24, hemiSky:'#7fb4d8', hemiGnd:'#3a3048', key:5.2, keyCol:'#bfe6ff', keyAt:[7,24,-9], rim:.12, rimCol:'#5f8fff', shadow:14, far:60, fog:[10,60], shaft:'#7fd0ee', shLen:18, ex:1.1, bloom:.13, motes:260, moteR:9, moteH:8, moteCol:'#cfe8f2', moteK:1.1, moteSize:.035, ap:.6},
  set(X){
    const HX = 8, ZB = -11, ZF = 12, H = 8, hole = (x, z) => Math.hypot((x-1)*.8, z+4.6) + hn(x, z, 5)*1.3 < 2.7;
    for (let x=-HX;x<=HX;x++) for (let z=ZB;z<=ZF;z++){ X.put(x, 0, z, SET.vein(x, z, 3, 2) < .1 ? 'cobblestone' : STONE(x, 0, z)); X.put(x, -1, z, 'stone'); if (!hole(x, z)) for (let y=H;y<=H+3;y++) X.put(x, y, z, STONE(x, y, z)); }
    for (let y=1;y<H;y++){ for (let x=-HX;x<=HX;x++){ X.put(x, y, ZB, y === 4 && Math.abs(x) % 4 === 2 ? 'chiseled_stone_bricks' : STONE(x, y, ZB)); X.put(x, y, ZF, STONE(x, y, ZF)); } for (let z=ZB;z<=ZF;z++) for (const x of [-HX, HX]) X.put(x, y, z, STONE(x, y, z)); }
    for (const [x, z] of [[-5,-7],[5,-7],[-5,-1],[5,-1],[-5,5],[5,5]]){ for (let y=1;y<H;y++) X.put(x, y, z, y === 1 || y === H-1 ? 'chiseled_stone_bricks' : STONE(x, y, z)); for (const [a, b] of [[1,0],[-1,0],[0,1],[0,-1]]) X.put(x+a, H-1, z+b, 'stone_brick_slab'); }
    // the stair the traveller comes down, on the left, and the door in the wall above it
    for (let k=0;k<6;k++) for (let z=8;z<=10;z++) for (let y=1;y<=k+1;y++) X.put(-1+k+2, y, z, y === k+1 ? 'stone_bricks' : STONE(k, y, z)); for (let z=8;z<=10;z++) for (let y=7;y<=7;y++) X.put(8, y, z, null);
    // the dais and the small frame: two by two, each side two frames
    for (let x=-2;x<=3;x++) for (let z=-7;z<=-2;z++) X.put(x, 1, z, (x === -2 || x === 3 || z === -7 || z === -2) ? STONE(x, 1, z) : null); for (let x=-1;x<=2;x++) X.put(x, 1, -1, 'stone_brick_slab');
    for (let x=-1;x<=2;x++) for (let z=-6;z<=-3;z++){ const e = x === -1 || x === 2, f = z === -6 || z === -3; if (e && f) X.put(x, 1, z, 'chiseled_stone_bricks'); else if (e || f) X.put(x, 2, z, 'threshold_frame'); if (e !== f) X.put(x, 1, z, 'stone_bricks'); if (!e && !f){ X.put(x, 0, z, null); X.put(x, -1, z, 'black_concrete'); } }
    // rubble under the hole, moss, webs, books
    for (const [x, y, z, b] of [[4,1,-8,'cobblestone'],[3,1,-9,'mossy_cobblestone'],[4,1,-9,'cobblestone'],[4,2,-9,'mossy_cobblestone'],[-3,1,-9,'cobblestone'],[6,1,-4,'mossy_cobblestone'],[-7,1,-4,'cobblestone']]) X.put(x, y, z, b);
    for (const z of [2,3,4]) for (let y=1;y<=3;y++) X.put(-7, y, z, y === 3 && z === 3 ? 'cobweb' : 'bookshelf'); for (const [x, y, z] of [[7,7,-10],[-7,7,-10],[-7,7,7],[4,6,-7],[-6,6,-1]]) X.put(x, y, z, 'cobweb');
    for (const [x, z] of [[-3,-4],[4,-3],[-2,1],[3,2],[6,-9],[-6,-9],[2,-9]]) X.put(x, 1, z, hn(x,z,2) > .5 ? 'moss_carpet' : 'moss_carpet'); for (const [x, z, n] of [[-3,-6,4],[4,-6,3],[-3,3,5],[2,6,2]]) for (let k=0;k<n;k++) X.put(x, H-1-k, z, 'chain'); for (const [x,y,z] of [[2,7,-6],[0,7,-7],[3,7,-5]]) { X.put(x,y,z,'vine'); }
    // the chart on the back wall of the side bay
    const cv = document.createElement('canvas'); cv.width = 128; cv.height = 96; const c = cv.getContext('2d'); c.fillStyle = '#c9b88a'; c.fillRect(0,0,128,96); for (let i=0;i<900;i++){ c.fillStyle = `rgba(90,66,30,${hn(i,1,2)*.16})`; c.fillRect(hn(i,2,3)*128|0, hn(i,3,4)*96|0, 2, 2); } c.strokeStyle = '#6b5430'; c.lineWidth = 3; c.strokeRect(3.5,3.5,121,89); const isle = (x, y, r) => { c.fillStyle = '#8f8a5a'; for (let a=-r;a<=r;a++) for (let b=-r;b<=r;b++) if (Math.hypot(a,b*1.4) < r - hn(a+x,b+y,3)*1.6) c.fillRect(x+a, y+b, 1, 1); };
    const sat = [[24,24],[100,20],[18,62],[106,66],[50,80],[84,84]]; c.strokeStyle = 'rgba(74,46,92,.75)'; c.lineWidth = 1; c.setLineDash([3,2]); for (const [x, y] of sat){ c.beginPath(); c.moveTo(64,46); c.lineTo(x,y); c.stroke(); } c.setLineDash([]); sat.forEach(([x, y]) => isle(x, y, 7)); isle(64, 50, 17);
    c.fillStyle = '#1d1226'; const D = ['..#.............#..','.###...........###.','#####...#.#...#####','.######.###.######.','..###############..','....###########....','......#######......','.......#####.......','........###........','........##.........','.......##..........','......##...........']; D.forEach((r, y) => [...r].forEach((q, x) => { if (q === '#') c.fillRect(45+x*2, 32+y*2, 2, 2); })); c.fillStyle = '#9b52c9'; c.fillRect(62,38,1.5,1.5); c.fillRect(65,38,1.5,1.5);
    const tx = new TH.CanvasTexture(cv); tx.magFilter = TH.NearestFilter; const ch = new TH.Mesh(new TH.PlaneGeometry(3.2,2.4), new TH.MeshLambertMaterial({map:tx, side:TH.DoubleSide})); ch.position.set(-7.46,2.3,-3.5); ch.rotation.y = Math.PI/2; X.s.add(ch); 
    X.port = pane(2,2); X.port.rotation.x = -Math.PI/2; X.port.position.set(.5,1.6,-4.5); X.s.add(X.port); X.pl = X.lamp(V3(.5,2.3,-4.5), '#5ff0ea', 0, 16); X.pl.castShadow = true; X.pl.shadow.mapSize.set(512,512); X.pl.shadow.bias = -.004;
    // two torches still burning by the stair, one by the shelves
    X.to = [[-5,3,6.0],[5,3,6.0],[-7,4.2,3]].map(([x,y,z]) => { W.blk(X.s, 'torch', x, y, z, {s:.9}); return X.lamp(V3(x, y+.5, z+.15), '#ff9f45', .26, 8); });
    X.eyes = [[0,-6],[1,-6],[-1,-5],[-1,-4],[2,-5],[2,-4],[0,-3]].map(([x, z]) => eye(X, x, z)); X.last = eye(X, 1, -3); X.last.visible = false; X.heldEye = eye(X, 0, 0); X.P = hero(X, {step:'fx/step_hall', wind:() => V3(.12,0,.1)}); X.lt = X.P.lantern('lantern', '#ffb870', .36, 11);
  },
  upd(t, X){
    const P = X.P, K = [[0,6.6,6,9],[1.2,6.4,6,9],[5.8,.3,0,9],[7.4,-.8,0,7.2],[11.6,-3.2,0,.2],[14,-5.0,0,-3.1],[14.4,-5.1,0,-3.3],[20.2,-5.1,0,-3.3],[23.6,-1.4,0,.4],[25,.9,0,-.4],[25.6,1,.5,-1.05],[26.2,1,1,-1.75],[30.4,1,1,-1.75],[31.2,.95,1,-1.9]];
    if (t < 32){ P.go(K, t, {yaw:t > 13.8 && t < 20.4 ? -Math.PI/2 : t > 25.6 ? Math.PI : undefined, turn:5, dust:false}); }
    // the step in: up onto the frame, one breath, then down through it
    else { const u = t-32; P.go([[32,.95,1,-1.9],[32.6,.7,1.82,-3],[33.2,.6,1.82,-3.3],[33.5,.55,2,-3.9],[34.2,.5,-3,-4.5],[36,.5,-20,-4.5]], t, {yaw:Math.PI, quiet:t > 33.2}); }
    const chart = V3(-7.4,2.4,-3.5), port = V3(.5,2,-4.5); if (t > 12.6 && t < 21) P.gaze(chart); else if (t > 24.5) P.gaze(t > 30.6 && t < 32 ? V3(.5,3.4,-5) : port); else if (t < 6) P.gaze(V3(-3,2.2,0), .8);
    // the lantern lifts to the chart; the right hand sets the eye
    const up = seg(t,14.6,16)-seg(t,20,21); P.parts.left_arm.rotation.x += -1.35*ss(up); const set = seg(t,26.6,27.6)-seg(t,28.3,29); P.parts.right_arm.rotation.x = lerp(P.parts.right_arm.rotation.x, -1.05, ss(set)); if (set > 0) P.g.rotation.x += .22*ss(set);
    X.heldEye.visible = t > 25.8 && t < 27.9; P.g.updateMatrixWorld(true); X.heldEye.position.copy(P.parts.right_arm.localToWorld(V3(0,-.72,.06))); X.heldEye.rotation.y = t*.4; X.last.visible = t >= 27.9;
    const k = seg(t,28.3,29.8); X.port.material.uniforms.k.value = k < 1 ? ss(k) : 1; X.port.material.uniforms.t.value = t; X.pl.intensity = (Math.sin(Math.min(k,1)*Math.PI)*5 + ss(k)*2.6)*(1+.06*Math.sin(t*7)) ;
    X.key.intensity = X.look.key*(1-.45*k); X.eyes.concat(X.last).forEach((e, i) => { e.ir.material.color.setRGB(.2,1.1+.5*Math.sin(t*2+i),.8).multiplyScalar(.6 + 1.8*k); });
    if (k > .2) X.pour('p', 34*k, n => X.emit('reverse_portal', V3(.5,1.65,-4.5), {n, r:1, flat:true, v:[0,1.3,0], sp:.25, size:.09, life:1.7, col:'#8ff4ee'})); if (t < 29) X.pour('d', 3, n => X.emit('ash', V3(1,7,-4.6), {n, r:2.2, v:[0,-.5,0], sp:.2, size:.05, life:5, col:'#cfd8dc', add:false, op:.7}));
    X.to.forEach((l, i) => { l.intensity = 9*.26*(1+.14*Math.sin(t*9+i*2)+.09*Math.sin(t*23+i)); }); X.white = seg(t,34.2,35)*.0; X.dark = seg(t,34.7,35.3);
  },
  shots:[
    [0, {eye:[[-2.2,2.6,-9.8],[-1.7,2.2,-8.2]], at:[[2.4,2.5,2],[1.2,2.0,2]], fov:52, fi:3.4, foc:X => X.P.chest(), ap:.25}],
    [6.6, {eye:[[-.4,.3,3.4],[-2.9,.35,-1.6]], at:[[-.5,1.25,9],[-3.0,1.1,3]], fov:44, foc:X => X.P.chest()}],
    [11.2, {eye:[[-1.2,1.9,3.2],[-2.4,2.0,-.3]], at:[[-3.2,1.35,-.4],[-5.4,1.7,-3.2]], fov:44, foc:X => X.P.chest()}],
    [15.4, {eye:[[-4.2,2.2,-1.6],[-5.5,2.3,-2.6]], at:[[-7.4,2.3,-3.3],[-7.4,2.4,-3.45]], fov:42, fov2:34}],
    [20.4, {eye:[[.2,6.2,-9.7],[.5,5,-9.2]], at:[[-1.4,1.2,-.6],[.3,1.6,-2.4]], fov:52, ap:.25}],
    [25.7, {eye:[[.1,2.2,-5.9],[-.1,2.35,-5.7]], at:[[1,2.0,-2.6],[1,2.25,-2.3]], fov:44, foc:() => V3(1,1.9,-3)}],
    [28.25, {eye:[[4.3,2.9,.4],[3.5,2.5,1]], at:[[.5,1.6,-4],[.6,1.9,-3.4]], fov:46, foc:X => X.P.chest(), ap:.35}],
    [30.6, {eye:[[.2,1.75,-5.3],[.3,1.8,-5]], at:[[.9,2.45,-2],[.85,2.75,-2.2]], fov:46}],
    [32.6, {eye:[[.5,8.4,-4.1],[.5,6.3,-4.4]], at:[[.5,2,-4.3],[.5,1,-4.5]], fov:44, ap:.2, lin:1}]],
  cues:[[27.9, X => { X.snd('fx/eye_set', 1); X.emit('portal', V3(1,2.1,-3), {n:16, r:.15, sp:.7, v:[0,.5,0], size:.12, life:.7}); }], [28.2, X => X.snd('fx/portal', 1.1)], [28.9, X => { X.shake(.5); X.emit('reverse_portal', V3(.5,1.65,-4.5), {n:50, r:.9, flat:true, v:[0,3.4,0], sp:1.4, size:.11, life:1.5, col:'#8ff4ee'}); }], [33.45, X => X.snd('fx/fall', 1)]]});
function eye(X, x, z){ const g = new TH.Group(), m = (w, h, d, c, y, o={}) => { const q = new TH.Mesh(new TH.BoxGeometry(w,h,d), o.b ? new TH.MeshBasicMaterial({color:c}) : new TH.MeshLambertMaterial({color:c, roughness:.25})); q.position.y = y; g.add(q); return q; }; m(.36,.2,.36,'#1f6b58',.08); m(.28,.27,.28,'#2f9c7c',.085); g.ir = m(.2,.02,.2,'#7fffd8',.225,{b:1}); m(.06,.025,.2,'#06231c',.23,{b:1}); g.position.set(x, 1.8, z); X.s.add(g); return g; }

// The far side: a worn court of the First on an island's lip, and everything beyond it
scene('s01b', {dur:36, biome:'end_wastes',
  look:{top:'#050d1c', hor:'#2b7f96', low:'#03070c', glow:'#7fe0ea', hemi:.36, hemiSky:'#8fd0e8', hemiGnd:'#6a5090', key:2.5, keyCol:'#ffe6bd', keyAt:[-22,17,-34], rim:.9, rimCol:'#9a86ff', rimAt:[14,8,10], shadow:20, far:110, fog:[30,190], shaft:'#7fc4d4', shLen:60, ex:.88, bloom:.15, motes:240, moteR:18, moteH:12, moteSize:.05, ap:.35},
  set(X){
    SET.isle(X, 25, {hill:3.2, flat:8, deep:14, seed:5, top:n => n < .14 ? 'worn_end_stone' : n > .965 ? 'ashen_moss' : 'end_stone'});
    // the court: fallen frame, standing stones
    for (let x=-5;x<=5;x++) for (let z=-4;z<=5;z++){ const d = Math.hypot(x, z-.5); if (d < 5.4 && hn(x,z,6) > .16+d*.07) X.put(x, 0, z, hn(x,z,8) > .75 ? 'cracked_end_stone_bricks' : hn(x,z,9) > .86 ? 'mossy_end_stone_bricks' : 'end_stone_bricks'); }
    for (const [x, z, h] of [[-6,-2,5],[-4,-5,3],[6,-1,4],[5,-5,6],[-6,4,2],[7,4,2]]) for (let k=1;k<=h;k++) X.put(x, k, z, k === h ? 'chiseled_end_stone_bricks' : k === 1 ? 'mossy_end_stone_bricks' : hn(x,k,z) > .7 ? 'cracked_end_stone_bricks' : 'end_stone_bricks');
    for (const [x, z] of [[-2,3],[-1,3],[0,4],[2,3],[3,4]]) X.put(x, 1, z, hn(x,z,4) > .5 ? 'end_stone_brick_slab' : 'end_cobblestone'); SET.strew(X, [['chorus_litter',8],['spore_puff',5],['end_cobblestone',5]], 22, {clear:(x,z) => Math.hypot(x,z) < 7});
    SET.chorus(X, -11, -7, 1.1); SET.chorus(X, -13, -2, .9); SET.chorus(X, 12, -8, 1.2); SET.chorus(X, 15, 0, 1);
    // the view: broad islands with real undersides, two with chorus, the Eyrie far off with its towers and chains
    const big = (x, y, z, R, sd) => X.land(R, (a, b, d, n) => { const v = SET.vein(a+sd*9, b, sd, 6); return {h:(1-d/R)*R*.16 + v*R*.16, b:'end_stone'}; }, {x, y, z, seed:sd, deep:R*.95});
    big(-44,-9,-46,17,31); big(40,-3,-62,15,32); big(-14,-20,-88,19,33); big(74,4,-104,19,35); big(-86,2,-92,21,36); big(18,12,-150,24,37); [[-44,-46],[-38,-50],[40,-62],[46,-58],[34,-66],[-84,-92],[72,-100]].forEach(([x,z], i) => { const y = X.floor(x,z); if (y > -30) W.chorusPlant(X.s, x, y, z, 1.6+i%3*.3); else for (let q=24;q>-24;q--) if (X.has(x,q,z)){ W.chorusPlant(X.s, x, q, z, 1.6+i%3*.3); break; } });
    const top = y => { for (let q=50;q>-24;q--) if (X.has(y[0],q,y[1])) return q; return 12; }; [[10,-148,34],[28,-154,40],[22,-138,28],[6,-160,30],[34,-142,24]].forEach(([x,z,h]) => { const y = top([x,z]); for (let k=0;k<h;k++) for (let a=-2;a<=2;a++) for (let b=-2;b<=2;b++) if (Math.hypot(a,b) < 2.5) X.put(x+a, y+k, z+b, 'obsidian'); const l = new TH.Mesh(new TH.SphereGeometry(1.1,10,8), new TH.MeshBasicMaterial({color:new TH.Color('#ff9af0').multiplyScalar(5)})); l.position.set(x, y+h+1.4, z); X.s.add(l); });
    X.D = X.mob('cluster-dragon', {s:1.5}); X.R = [0,1,2,3].map(i => X.mob('skyray', {s:1.1})); X.P = hero(X, {wind:t => V3(-.75-.3*Math.sin(t*.7), .1, .8)}); X.P.lantern('lantern', '#ffb870', .3, 9); X.sw = X.P.hold('sword', .045);
  },
  upd(t, X){
    const P = X.P, K = [[0,.5,0,1.5],[6.2,.5,0,1.5],[12.5,.3,0,-6.5],[13.2,.3,0,-7],[36,.3,0,-7]]; const y0 = Math.max(0, 1-t/.42); K.forEach(k => { k[2] = X.floor(k[1],k[3]); });
    P.go(K, t, {yaw:t < 6.3 || t > 12.4 ? Math.PI : undefined, turn:4}); P.g.position.y += y0*y0*5; P.g.visible = t > .15;
    const cr = t < .42 ? 0 : (1-ss(seg(t,3.2,5)))*(t < .7 ? seg(t,.42,.55) : 1); P.crouch(cr*1.5); if (cr > 0) P.g.position.y -= .22*cr; P.parts.right_arm.rotation.x += -.5*cr; P.parts.left_arm.rotation.x += -.3*cr;
    const d = V3(18,40,-140), dr = X.D.g.position; P.gaze(t < 3.4 ? V3(.5,.2,-3) : t > 16 && t < 25 ? dr : d, cl((t-1.5)/2));
    X.D.fly([[0,-90,46,-170],[14,-90,46,-170],[17.5,-42,40,-128],[21,0,34,-96],[23.6,34,36,-84],[27,72,44,-110],[31,60,52,-160],[36,10,56,-180]], t, {mid:3, bank:1.3}); X.D.seq2([[0,'soar'],[17,'glide'],[19.6,'fly'],[22.4,'glide'],[25,'fly'],[29,'soar']], t, .6);
    X.R.forEach((r, i) => { const q = 8+i*1.7; r.fly([[0,-16-i*2,9+i,-14-i*3],[q,-6+i*2,10+i*.8,-20-i*2],[q+8,16+i,8+i,-16-i*4],[q+17,34,12,-34],[60,60,14,-60]], t, {mid:.3, bank:1.3}); r.seq2([[0,'glide'],[5+i,'swim'],[12+i,'glide'],[19,'swim']], t+i*.7); });
    X.d = dr.clone(); X.vista = V3(0,8,-70);
  },
  shots:[
    [0, {eye:[[2.3,.85,-1.6],[2,.95,-1.3]], at:[[.4,1,1.5],[.4,1.25,1.5]], fov:44, fi:.12, ap:.7}],
    [5.6, {eye:[[1.9,1.5,4.6],[1.4,2.5,-1.4]], at:[[.2,2.3,-8],[.1,3.4,-20]], fov:44, foc:X => X.P.chest(), ap:.4}],
    [11.6, {eye:[[2.4,2.3,-3.2],[1.2,7.6,9]], at:[[1,3.2,-20],[2,4.5,-34]], fov:56, fov2:50, ap:.06, foc:() => V3(0,2,-30)}],
    [18.6, {on:X => X.d, a:[4,-12,34], b:[-26,-6,30], fov:46, follow:9, ap:.08, under:1}],
    [22.6, {eye:[[2.2,1.75,-9.4],[1.6,1.7,-8.9]], at:[[.45,1.5,-7],[.4,1.55,-7]], fov:38, ap:.8}],
    [26.4, {eye:[[3,3.2,1.5],[7,13,20]], at:[[0,4.4,-24],[0,8,-40]], fov:50, ap:.05, foc:() => V3(0,2,-30), fo:1.6, ease:1}]],
  cues:[[.42, X => { X.snd('fx/land', 1); X.shake(1.1); X.emit('poof', V3(.5,.1,1.5), {n:26, flat:true, v:[0,.4,0], sp:3.4, r:.4, size:.42, life:1, col:'#d8dcb4', add:false, op:.6}); X.bits('end_stone', V3(.5,.2,1.5), 8, {sp:2.6}); X.emit('reverse_portal', V3(.5,1.1,1.5), {n:30, r:.5, sp:1.6, v:[0,.6,0], size:.16, life:1.2, col:'#8ff4ee'}); }],
    [18.9, X => X.snd('cluster_dragon/flap', .7, .82)], [20.4, X => X.snd('cluster_dragon/roar', 1, .82)], [20.9, X => X.shake(.35)], [21.3, X => X.snd('cluster_dragon/flap', .8, .8)], [9.5, X => X.snd('skyray/ambient', .4)], [14, X => X.snd('skyray/ambient', .3, 1.1)]]});
}
