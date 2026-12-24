# The void, death and respawn

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

## Void tears

The void below the End's islands is not instant death. It is a liquid, void tears, an ocean everywhere whose surface lies low (Y −40, over a floor just below it) and is shaded near-black from above, so from the islands it reads as the vanilla void (Rowen, 2026-12-17), with pools on island undersides, in crevices and as surface features. Falling into it transports the player to the Overworld at scaled coordinates (End ÷ 8), arriving at the surface or the nearest open spot. Riding a large Void Drifter across it does not trigger transport. The scaled landing, often tens of thousands of blocks from home, is the cost of the fall.

Void tears are bottleable with a glass bottle while in the End and cannot be placed outside it. Drinking a bottle returns the player to their spawn point, a panic escape. Void tears are the ingredient that makes the Potion of Dimensional Phase, so that potion is never a first-entry route; strongholds are the only way in the first time.

Where the void gathers tells the End's history: rare and small in deep First territory, more common near domain borders as First Liquid degrades, large and frequent inside abandoned domains.

## Death

Dying in the End triggers void-tear return: the player goes to spawn and items drop at the death location. Beds still explode in the End.

## The End Respawn Anchor

First-origin infrastructure, found by some First wells, mineable from First structures with a diamond pickaxe, obtainable as a rare offering response, and found uncharged in rare End structures. It is also craftable, at a price meant to be felt: a Recovery Compass in the centre (the part that remembers where you died; the Creaking Heart is not in 1.21.1), four Echo Shards and four Crying Obsidian. Fuel is sculk blocks, raw XP, or Bottled Void Motes at low efficiency, which gives First wells ongoing utility.

When a player dies with a charged anchor as their active respawn point, all carried items are returned to the anchor's location and one charge is spent (`anchor.chargesPerDeath`), so a full anchor covers four deaths; dying with nothing on you costs none. An uncharged anchor protects nothing. Keeping it charged is an active resource decision. A Sealed First Liquid used on an anchor charges it fully at once and is spent (audit 2026-12-17). The anchor does not reset sleep timers.

## Living here

Rowen, 2026-12-23, asked for blocks that make a player want to stay and build in the End. They are made of End materials, work only in the End (config `home`) and have no screen. With the End Respawn Anchor above and Pinstone ([docs/19](19-maybes-reworked.md)), which keeps Endermen from teleporting in, they cover what makes a home here hard: the edge, the creatures and the bare rock.

- **Void Anchor** (`void_anchor`): holds four Ender Pearls (use one on it; a lit pin for each). A player who has fallen `anchorMinFall` (20) blocks, is `anchorMinBelow` (8) below a charged one and within `anchorRadius` (48) of it is set down beside it for one pearl, without fall damage. Sneaking, gliding, riding, Slow Falling, Levitation and water mean the fall was meant, and players in Creative are left alone. It catches anyone, needs an open spot to stand beside it, gives its pearls back when broken and drives a comparator. It is a pull, not a teleport: a Pinstone field doesn't stop it. With no charged anchor near, the fall ends in the void tears as before (`home/VoidCatch`).
- **Ward Lantern** (`ward_lantern`): while lit, no hostile creature spawns by itself within `wardRadius` (24) blocks, whatever the light, also through walls. The mod's own spawners ask the same position check as vanilla's, so they obey too (`home/Wards`). Spawners, sacs, trials, dragons and Wyrms, peaceful creatures and whatever walks in are not its business. A redstone signal puts it out. The Amendments mod hangs it on walls as a block of its own; that one wards too (`Wards.ON_WALL`).
- **Living Loam** (`living_loam`): a soil a player sets down. By random ticks it turns bare End Stone beside it, `loamReach` (6) steps at most with a ragged edge, and never under a wall, a floor or a pool; bone meal hurries it. It is dirt to plants, and in the End crops grow on it as on wet farmland without hoe or water. World gen never places it and Endermen don't carry it off, so End Stone stays the ground everywhere a player hasn't planted (docs/THEME.md). A fed Scutter finds in it what it finds in dirt.
