// The stories' chapter: one page a story, with a player on top and its scenes below. The scenes are in stories.js.
{
const row = (s, i) => s.f ? `<li><button type="button" data-film="${s.f}" aria-pressed="false"><b>${i + 1}. ${s.n}</b><i>${s.t}</i></button></li>` : `<li class="soon"><span><b>${i + 1}. ${s.n}</b><i>In the making</i></span></li>`;
window.TALES.stories = window.STORIES.map(S => { const first = S.scenes.find(s => s.f);
  return {title:S.title, html:`<h2>${S.title}</h2><p class="lede">${S.lede}</p>${first ? `<div class="story"><video playsinline preload="none" poster="films/${first.f}.jpg" aria-label="${S.title}"></video><button type="button" class="big" aria-label="Play">\u25B6</button><p class="wait" role="status"></p></div>` : ''}
<ol class="scenes">${S.scenes.map(row).join('')}</ol>${first ? '<p class="small">Scenes play on one after another. Players and animals move with Fresh Moves by IthanMendoza and Fresh Animations by FreshLX.</p>' : ''}`}; });
}
