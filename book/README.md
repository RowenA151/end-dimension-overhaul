# Design book

Source of the illustrated flip-book artifact (https://claude.ai/artifact/GmQ2YB8QHhEhuWZ9vkaGiD).
Republish it with every file in this folder, `creatures/` included.

- `index.html`, `book.js`: page layout and page turns. `content.js`: the pages. `icons.js`: pixel icons.
- `world.js`: three.js r128 scenes, plus the creature-model viewer (`SC.mob`, scene ids `mob:<id>`).
- `creatures/`: the mod's GeckoLib creature models, animations and textures, converted for the viewer.
  Regenerate with `python3 scripts/book-creatures.py <src> book/creatures`, where `<src>` has one folder per
  creature id holding its `.geo.json`, `.animation.json` and texture `.png` (from `src/main/resources/assets/endoverhaul`
  or the `assets/<creature>` branches).
