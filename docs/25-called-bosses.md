# 25. Bosses you call

Rowen, 2026-12-25: bosses that have to be summoned on purpose, like the Wither, one for each layer of the End. They "CANNOT be the same vibe between ecosphere layers and their drops need to genuinely be useful and not some specific niche thing". They are the Great Crab on the surface, The Gathered in the deep and the True Wyrm in the sky.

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

## The Gathered (deep)

Seven of the First who faded in one ring and set into one another: horror, in the dark, and it hunts by sound.

**Calling it.** At a sunk ring of the Hushed Shoals (`under/SunkRing`), on the Sculk Catalyst in its dry well: an Echo Shard for each of the seven places (they hang over the heads and one over the empty place; sneaking with an empty hand takes one back), then a bottle of First Liquid. Not on Peaceful.

**What it knows.** Nothing it does looks at where anybody is. It goes for the last thing a Sculk Sensor would have heard (`TheGathered.hear`): steps, blows, a landing arrow, a broken block. Sneaking and standing still are silent. A thrown thing sends it elsewhere. Creatures make no noise it cares for.

**Fighting it.** 420 health. A face goes out at each seventh, and it rests less after each.

| It does | Damage | What to do |
| --- | --- | --- |
| One arm goes out 9.5 blocks and closes | 14 | Be off the line to your last noise |
| It gropes: a flat hand, the other, then both together | 11, 11, 16 | Sneak away while it slaps at where you were |
| Somebody right under it: it heaves up and drops its ribs on them | 15 | Get out from under as it rises |
| The hush: it draws in its breath and listens for two and a half seconds | | Do not move or strike. If all is still, its ribs hang open and blows count double |
| Heard in the hush, or with somebody right under it: it screams | 8, and thrown back | Hands come up under whoever made the noise, three times (10 each): keep moving |
| From its second lost face: down into the ground and up under a noise | 17 | The ground shakes there for a second first |

A Goat Horn or an explosion within 14 blocks opens it as well, at most once every 30 seconds. If it can't get at a noise it sends hands there, or goes under.

**What it leaves: the Gathered Heart.** Whoever sets it down leaves nothing behind when they die, in any dimension: all their drops go into the heart, with half their experience, all of it on a full beacon. Using it gives everything back and puts on again what was worn. Of several, the last set down or used counts; when it goes, the one before it does again. Its owner hands it on by sneaking and using it empty. It comes before a charged End Respawn Anchor, which is then not charged for it; it also comes before a grave mod, Quark's Totem of Holding among them, which then has nothing to keep (so does a charged anchor).

- Code: `boss/TheGathered` (acts), `boss/GatheredHand`, `boss/GatheredRules` (pure maths), `boss/BossCalls` (the ring), `boss/GatheredHeartBlock`, `boss/HeartKeep` (who dies with one).
- Model, clips: `scripts/models/the_gathered.py`, `the_gathered_anims.py`. Music: `boss_the_gathered`.
- Tests: `GatheredRulesTest`, `TheGatheredGameTests`. A bot fights it: `scripts/play.sh combat_gathered`.

## The True Wyrm (sky)

Eighty blocks of the sky's oldest creature, with ground and chorus grown on its back and three stars burning in it. It never lands, so the fight is had in the air: from an island as it goes by, on wings beside it, or on its back.

**Calling it.** In the jaws of a Great Skin at a Moult (`terrain/SkyMoult`): put an End Crystal on a block of Obsidian there and blow a Breath Horn for two and a half seconds. It comes up out of the dark round the island and swallows the crystal. Not on Peaceful, and not while another is there.

**It swims where its head goes** (`boss/WyrmTrail`): its body follows the very way its head took, so whoever sees the head sees what is coming. Its links bank as it turns.

**Its back can be stood on** (`boss/WyrmBack`). It carries along and turns whoever stands there, walks there or jumps there; whoever walks at its side goes up it. Nobody sneaking steps off its edge.

**Fighting it.** 600 health. Its scales take most of a blow. Its three stars take 110 damage each: a blade does half as much again to them, an arrow about its own damage, and it writhes when one goes out. With all three out its scales no longer help it, and it is faster.

| It does | Damage | What to do |
| --- | --- | --- |
| It gets into line, roars and comes straight at somebody | 14 | Go sideways. Its back goes by right after |
| It goes slowly by, its back level with your feet | | Get on |
| It draws in its breath, then breathes as it goes over | 4 every ten ticks | Get off the line, or under something |
| It winds round and round the island | | Get on, or shoot at a star |
| It climbs out of sight above and comes down | 17 | Be away from where you stood |
| Somebody is on it for some seconds: its scales stand up, then it rolls all the way over, link after link | 4 | Sneak to hold on. Whoever does not is thrown off |

Whoever falls off the place is borne up again by the wind of it and set down where they last stood, also from its back as it dies. Whoever sneaks as they fall is left alone.

**What it leaves: the Wyrm Star.** Every player within 48 blocks of it can fly as in Creative; on a full beacon within 128. Whoever flies out of its reach comes down slowly, all the way to the ground, from however high. The dragons' chains hold a flier by a star as they hold wings: near a Chain Post of a living domain, and in a sky still shut to them. It lies where whoever fought it last stood on the ground, never in the void.

- Code: `boss/TrueWyrm` (acts), `boss/WyrmRules` (measures, pure maths), `boss/WyrmTrail` (the way its body goes, pure), `boss/WyrmBack` (standing on it: each client carries its own player), `boss/WyrmStarBlock`, `client/TrueWyrmRenderer` (lays its links along the trail).
- Model, clips: `scripts/models/true_wyrm.py`, `true_wyrm_anims.py`: the clips move only its head. Music: `boss_true_wyrm`.
- Tests: `WyrmTrailTest`, `TrueWyrmGameTests`; the Moult's smoke check looks for room in the jaws. A bot fights it: `scripts/play.sh combat_wyrm`.
