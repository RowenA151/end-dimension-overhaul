// The First's well in the Margin, as scene 3 of the traveler film has it: a ring of brick round the one light they keep, broken pillars,
// chorus beyond. X.st.pulse 0..1 brightens the well. Needs kit.js.
window.SETS = window.SETS || {};
{
const {SET, V3, hn} = window.TR;
SETS.well = {
  look:{top:'#030818', hor:'#1d5a74', low:'#02050a', glow:'#58b4c8', hemi:.2, hemiSky:'#7fb0e0', hemiGnd:'#54408a', key:1.0, keyCol:'#9fd0f0', keyAt:[-14,17,-20], rim:.8, rimCol:'#8f86ff', rimAt:[12,7,-12], shadow:22, far:80, fog:[22,170], shaft:'#5fa8c8', shLen:40, ex:1.12, bloom:.19, motes:260, moteR:15, moteH:8, moteSize:.05, moteCol:'#cdb6ff', ap:.5},
  build(X){
    SET.isle(X, 36, {hill:2.6, flat:17, deep:16, seed:14, top:n => n < .15 ? 'worn_end_stone' : n > .97 ? 'ashen_moss' : 'end_stone'});
    for (let a=-3;a<=3;a++) for (let b=-3;b<=3;b++){ const d = Math.hypot(a,b); if (d < 3.6) X.put(a, 0, b, hn(a,b,4) > .7 ? 'cracked_end_stone_bricks' : hn(a,b,5) > .8 ? 'worn_end_stone' : 'end_stone_bricks'); if (d > 1.1 && d < 1.9) X.put(a, 1, b, hn(a,b,8) > .6 ? 'mossy_end_stone_bricks' : 'end_stone_bricks'); } X.put(0, 1, 0, 'well_heart');
    for (const [a,b,h] of [[-4,-4,5],[4,-4,4],[-4,4,2],[4,3,1]]) for (let k=1;k<=h;k++) X.put(a, k, b, k === h && h > 2 ? 'chiseled_end_stone_bricks' : 'purpur_pillar');
    for (const [x,z,h] of [[-11,-8,4],[-12,-7,2],[9,9,2],[2,-14,3]]) SET.spike(X, x, X.floor(x,z)+1, z, h, 'end_stone', true); for (const [x,z,k] of [[-16,-12,1.3],[-19,6,1.1],[14,-17,1.2],[21,7,1]]) SET.chorus(X, x, z, k);
    SET.strew(X, [['chorus_litter',8],['spore_puff',6]], 26, {clear:(x,z) => Math.hypot(x,z) < 6 || Math.abs(x+1) < 5 && z > 0}); SET.far(X, [[-60,-8,-54,15],[-20,10,-110,18],[-84,4,-14,16],[80,-14,-40,15]]); SET.eyrieFar(X, 34, 10, -120);
    const l = X.lamp(V3(0,2.6,0), '#b48cff', .55, 15); X.st = {l, pulse:0};
    return {well:[0,1,0], spots:{wellkeeper:[-2.7,.2], mender:[-4.6,6.6], gatherer:[3.6,7.2], mourner:[-5.4,-2.6], elder:[.4,-3.4]}};
  },
  tick(t, X){ const p = X.st.pulse; X.st.l.intensity = 9*(.3 + .3*p)*(1 + .08*Math.sin(t*2.1)); X.pour('well', 7 + 14*p, n => X.emit('portal', V3(0,1.7,0), {n, r:.75, flat:true, v:[0,.6+p,0], sp:.25, size:.13, life:1.4, col:'#c9a4ff'})); }
};
}
