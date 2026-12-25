# 25. Bosses you call

Rowen, 2026-12-25: bosses that have to be summoned on purpose, like the Wither, one for each layer of the End. They "CANNOT be the same vibe between ecosphere layers and their drops need to genuinely be useful and not some specific niche thing". Three are planned: the Great Crab on the surface, the Gathered in the deep, the True Wyrm in the sky. The Great Crab is built.

## What they share (`boss/SummonedBoss`)

- **Optional.** Nothing waits behind them, nothing tells you to call one, and none spawns by itself. Calling one again gives another reward.
- **Its bar and music** are for those who have fought it. Its health grows by half for each player after the first (`healthPerFighter`). With nobody fighting it for 20 seconds its wounds close.
- **Nothing is lost to the void.** Pushed off its island, it digs itself out where it last stood. What it drops never despawns and can't be destroyed.
- **Warnings are the creature itself:** its pose, its sound, the ground shaking under the blow to come. Nothing is drawn on the ground.
- **What it leaves is one block, useful to anybody.** It works wherever it is set down, in any dimension, for every player near, and does more on top of a beacon with all four layers (`boss/BossBlock.crowned`). The beam passes through it.
- Every number is in the config under `summonedBosses` (`config/BossConfig`).

## The Great Crab (surface)

A Knucklebone grown past all sense, proud of its house and none too bright: a heavy, funny brawl.

**Calling it.** A doorway of seven Bone Blocks, two at each side and three across the top, and a Dragon Head on the middle one, placed last. It needs about five blocks of room each way and ground to stand on, and does not come on Peaceful. Both refusals are said above the hotbar, and nothing is used up.

**Fighting it.** 400 health. Its house takes three quarters of a blow from behind, so it is fought before its claws.

| It does | Damage | What to do |
| --- | --- | --- |
| The great claw comes down | 18 | Get aside. The claw sticks for two and a half seconds, and every blow then counts half as much again |
| The small claw sweeps | 10 | Stand back |
| It snaps somebody up, looks at them and throws them over its house | 6, and the fall | Keep off its right side as it reaches out |
| It throws a lump of the ground | 12 | Only at whoever it can't get at for two seconds |
| From two thirds of its health: shut in, it spins from wall to wall | 14 | Blows do next to nothing. After three to five rushes it is dizzy for five seconds: hit it |
| From two thirds: it knocks on its house | | Up to three Knucklebones come up |

A piece of the house breaks off at each sixth of its health. In the end the house falls apart, and it is off into the ground with nothing on.

**What it leaves: the Great Shell.** Every damaged thing a player within 32 blocks carries or wears mends by itself, two durability every two seconds, with no experience and no Mending. On a full beacon: 96 blocks, eight at a time.

- Code: `boss/GreatCrab` (acts), `boss/CrabRules` (pure maths), `boss/BossCalls` (the house), `boss/GreatShellBlock`.
- Model, clips: `scripts/models/great_crab.py`, `great_crab_anims.py` (parts in `bosskit.py`). The block: `scripts/boss-blocks.py`. Music: `boss_great_crab` in `scripts/music/tracks.py`; a boss's own piece plays when `music.json` has a mood of its entity's name.
- Tests: `CrabRulesTest`, `GreatCrabGameTests`. A bot fights it with real keys: `scripts/play.sh combat_crab`. On film: `film/ingame/films/great_crab.py`.
