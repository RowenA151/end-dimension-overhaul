// Farm animals and pillagers moved by Fresh Animations (packs from fresh-fetch.sh, never committed).
//   const S = TR.animal(X, 'sheep', {id})   S.at(x, y, z, yaw)   S.speed 0..1 (walking)   S.graze 0..1 (head down to eat)   S.look = point or null
{
const {TH, V3, cl} = window.TR;
// where the game puts each part before the pack takes over: [tx, ty, tz, rx]
const HOME = {sheep:{head:[0,6,-8,0], body:[0,5,2,Math.PI/2], leg1:[-3,12,7,0], leg2:[3,12,7,0], leg3:[-3,12,-5,0], leg4:[3,12,-5,0]},
  pillager:{head:[0,0,0,0], nose:[0,-2,0,0], body:[0,0,0,0], right_arm:[-5,2,0,0], left_arm:[5,2,0,0], right_leg:[-2,12,0,0], left_leg:[2,12,0,0]},
  creeper:{head:[0,6,0,0], body:[0,6,0,0], leg1:[-2,18,4,0], leg2:[2,18,4,0], leg3:[-2,18,-4,0], leg4:[2,18,-4,0]},
  chicken:{head:[0,15,-4,0], body:[0,16,0,Math.PI/2], right_leg:[-2,19,1,0], left_leg:[1,19,1,0], right_wing:[-4,13,0,0], left_wing:[4,13,0,0], bill:[0,15,-4,0], chin:[0,15,-4,0]}};
const tex = d => { const t = new TH.Texture(), i = new Image(); i.onload = () => { t.image = i; t.needsUpdate = true; }; i.src = d; t.magFilter = t.minFilter = TH.NearestFilter; t.generateMipmaps = false; return t; };
window.TR.animal = (X, kind, o={}) => { const g = new TH.Group(), H = HOME[kind], L = (window.FRESHMOB[kind] || []).map(([jem, d]) => { const F = window.FRESHRIG(jem, new TH.MeshLambertMaterial({map:tex(d), alphaTest:.1, roughness:.95, side:TH.DoubleSide})), h = {}; for (const n in F.parts){ h[n] = new TH.Group(); h[n].rotation.order = 'ZYX'; h[n].add(F.parts[n]); g.add(h[n]); } return {F, h}; }), A = {g, speed:0, graze:0, look:null, ls:0, hy:0, hp:0};
  g.traverse(m => { if (m.isMesh) m.castShadow = true; }); X.s.add(g); A.at = (x, y, z, yaw) => { g.position.set(x, y, z); if (yaw !== undefined) g.rotation.y = yaw; };
  (X.ticks = X.ticks || []).push((t, dt) => { A.ls += A.speed*dt*20; const ph = A.ls*.6662, w = Math.cos(ph)*1.4*A.speed; let y = 0, p = 0; if (A.look){ const d = A.look.clone().sub(g.position), a = Math.atan2(d.x, d.z) - g.rotation.y; y = cl(Math.atan2(Math.sin(a), Math.cos(a)), -1, 1); p = cl(-Math.atan2(d.y - (kind === 'pillager' ? 1.6 : .9), Math.hypot(d.x, d.z)), -.7, .7); } const k = dt > .3 || dt === 0 ? 1 : 1 - Math.exp(-dt*4); A.hy += (y - A.hy)*k; A.hp += (p - A.hp)*k;
    for (const {F, h} of L){ const pose = {}; for (const n in F.parts){ const q = H[n] || [0,0,0,0]; pose[n] = {tx:q[0], ty:q[1], tz:q[2], rx:q[3], ry:0, rz:0}; } if (pose.leg1 && pose.root){ pose.leg1.rx = pose.leg4.rx = w; pose.leg2.rx = pose.leg3.rx = -w; pose.head.rx = A.hp; } else if (pose.leg1){ pose.leg1.rx = pose.leg4.rx = w; pose.leg2.rx = pose.leg3.rx = -w; pose.head.ty += 9*A.graze; pose.head.rx = A.hp*(1-A.graze) + A.graze*(.63 + .22*Math.sin(t*9)); } else if (kind === 'pillager'){ pose.right_leg.rx = w; pose.left_leg.rx = -w; pose.right_arm.rx = -w*.7 - .3*(A.carry ?? 1); pose.left_arm.rx = w*.7 - .7*(A.carry ?? 1); pose.head.rx = A.hp; } else { pose.right_leg.rx = w; pose.left_leg.rx = -w; pose.head.rx = A.hp + A.graze*.9; } pose.head.ry = -A.hy*(1-A.graze);
      F.run({limb_swing:A.ls, limb_speed:A.speed, age:t*20 + 900 + (o.id || 1)*77, id:o.id || 1, head_yaw:-A.hy*57.3, head_pitch:pose.head.rx*57.3, is_on_ground:true, is_alive:true, time:t*20, frame_time:Math.min(dt, .1), frame_counter:Math.round(t*24), health:8, max_health:8}, pose);
      for (const n in h){ const v = pose[n]; h[n].position.set(v.tx/16, 1.5 - v.ty/16, -v.tz/16); h[n].rotation.set(v.rx, -v.ry, -v.rz); } } });
  return A; };
}
