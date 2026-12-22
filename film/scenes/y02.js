// Farm animals, to check the pack's models on our stage (not in any trailer).
{
const {scene, V3, animal} = window.TR;
scene('y02a', {dur:6, look:{top:'#4f86c0', hor:'#e6cda6', low:'#7a6a50', stars:0, neb:0, hemi:.5, key:1.9, keyCol:'#ffd2a0', keyAt:[14,12,16], shadow:10, fog:[30,120], ap:.05},
  set(X){ for (let x=-12;x<=12;x++) for (let z=-12;z<=8;z++) X.put(x, 0, z, 'grass_block'); X.A = [animal(X,'sheep',{id:1}), animal(X,'sheep',{id:2}), animal(X,'chicken',{id:3})]; },
  upd(t, X){ X.A.forEach((a, i) => a.at(-1.6+i*1.6, 0, 0, .7)); X.A[1].graze = 1; X.A[0].look = V3(0,1.6,6); X.A[2].speed = .5; },
  shots:[[0, {eye:[[0,1.3,4.4]], at:[[0,.7,0]], fov:44}]]});
}
