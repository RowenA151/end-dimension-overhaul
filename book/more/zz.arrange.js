// The book is a living description of the mod as it plays today: no release history, no "built" labels.
// This runs after every page file: it drops the history chapters and pages, moves the few pages from them that
// still describe the game, and renames chapters whose names were about versions.
{
const {pages, chapters} = window.BOOK;
const DROP_CH = ['v1', 'state', 'build', 'open'];
const MOVE = {'What replaced vanilla':'lore', 'The timers after a kill':'dragon'};
const DROP = {
  maybes: ['Rowen’s verdicts', 'Ideas to expand on', 'Every maybe, built'],
  naming: ['Naming', 'Every name was something else', 'Why these names', 'Names since 1.0.0', 'Names'],
  models: ['The animation overhaul'],
  biomes: ['Biomes', 'A biome map', 'Flying out from the Eyrie'],
  lore: ['The ladder and the empty slot'],
};
const RENAME = {maybes:'Odd things of the End', naming:'Compatibility', vaults:'Dungeons, vaults and keys'};
// Older pages whose title a current page now uses get a title of their own.
const RETITLE = {biomes: {'The Inverted Shelf':'The hanging range', 'Chorus Grove':'Chorus Grove, close up', 'First Margin':'First Margin, close up',
  'End Wastes':'End Wastes, close up', 'Crystal Shelf':'Crystal Shelf, close up', 'Void Kelp Forest':'Void Kelp Forest, close up', 'The Breath Fen':'Breath Fen, close up'}};

const moved = {};
for (let i = pages.length - 1; i >= 0; i--){
  const p = pages[i];
  if (DROP_CH.includes(p.ch)){ if (MOVE[p.title]) (moved[MOVE[p.title]] = moved[MOVE[p.title]] || []).unshift(Object.assign({}, p, {ch:MOVE[p.title]})); pages.splice(i, 1); continue; }
  if (!p.nu && (DROP[p.ch] || []).includes(p.title)){ pages.splice(i, 1); continue; }
  if (!p.nu && RETITLE[p.ch] && RETITLE[p.ch][p.title]) p.title = RETITLE[p.ch][p.title];
}
for (const [ch, ps] of Object.entries(moved)){ let at = -1; pages.forEach((p, k) => { if (p.ch === ch) at = k; }); pages.splice(at + 1, 0, ...ps); }
for (let i = chapters.length - 1; i >= 0; i--){ const c = chapters[i]; if (DROP_CH.includes(c[0])) chapters.splice(i, 1); else if (RENAME[c[0]]) c[1] = RENAME[c[0]]; }
}
