# Design book

Source of the illustrated flip-book artifact (https://claude.ai/artifact/GmQ2YB8QHhEhuWZ9vkaGiD).
Republish it with every file in this folder, `creatures/` included.

- `index.html`, `book.js`: page layout and page turns. `content.js`: the pages. `icons.js`: pixel icons.
- `world.js`: three.js r128 scenes, plus the creature-model viewer (`SC.mob`, scene ids `mob:<id>`).
- `creatures/`: the mod's GeckoLib creature models, animations and textures, converted for the viewer.
  Regenerate with `python3 scripts/book-creatures.py <src> book/creatures`, where `<src>` has one folder per
  creature id (e.g. `threshold-keeper/`) holding its `.geo.json`, `.animation.json` and one texture `.png`. The mod keeps
  these under `geo/`, `animations/` and `textures/entity/`, so copy each creature's three files into its own folder first.
  The Tear Frog's base texture is `tear_frog_violet.png`. The 1.0.0 prey (`scutter`, `chorus-moth`, `shardmole`) came in this way.
- A scene id `mob:<id>@<v>` draws `<id>`'s model with `creatures/<id>-<v>.png` and only that variant's optional bones
  (`role_<v>_*` on the First, `var_<v>` on the Lith; a plain `mob:the-first` hides every role piece and `mob:lith` shows
  `var_grove`). The First's six role textures are copied in as `creatures/the-first-<role>.png` from
  `textures/entity/the_first_<role>.png`; copy them again when they change. The dragons' variants are copied the same way:
  `wild-dragon-young.png` (the Young Dragon, from `young_dragon.png`: it has no model of its own and is drawn on the wild
  dragon's, with the juvenile bone scales of `MOB_BONE_SCALE` in `world.js`), and the old hides `cluster-dragon-old.png`
  and `wild-dragon-old.png` from `textures/entity/dragon_age/`.
- `creatures/states.js`: hand-kept, not generated. Groups each creature's clips into the states that play them in game, in
  chain order; the viewer plays a state as a chain and drills into one clip from the row under it. Clips no state names
  show under "Other", so add a new clip here when a creature gains one. A variant key (`'wild-dragon@young'`) gives that
  variant its own states and limits it to the clips they name.
- `shots/`: in-game screenshots (JPEG, cut from the client tour's contact sheets and research/ shots), shown with the
  `shots([[file, caption], ...])` helper in `content.js`. Regenerating `creatures/` also copies the variant textures the
  pages use: `breath-grazer-rose_gold.png`, `breath-grazer-lavender.png`, `tear-frog-teal.png`, `tear-frog-pale.png`.
- The book is a living description of the mod as it plays today: no release history, version numbers, PR numbers,
  dates or "Built" labels on its pages (`st('Built')` renders nothing). When the game changes, change the page.
- `more/abyss.pages.js`: pages for the Dec 20-21 change plan, written as the game plays. A `TO` map sends each page to
  the chapter it belongs in, spliced at the front of that chapter (pages marked `nu:1`). Its design sheets are
  `shots/plan-*.jpg`, shown with its `sheet()` helper (whole image, no crop).
- `more/zz.arrange.js`: loads last of the page files. Drops the history chapters (`v1`, `state`, `build`, `open`) and
  history pages, moves the few that still describe the game, renames chapters and retitles older pages whose titles
  a newer page took. Edit its lists rather than deleting old page code.
- `zoom.js`: the zoom viewer. Tapping any picture on a page, or the magnifier in the top bar (a copy of the open pages,
  3D views left out), opens it full screen with pinch, double-tap, drag, wheel and + / − zoom. Phones need it: inside the
  artifact frame the browser's own pinch-zoom doesn't reach the page.
