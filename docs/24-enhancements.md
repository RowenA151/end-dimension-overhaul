# 24. Enhancements

Rowen, 2026-12-23, after ten mocked-up weapons and armor sets: no new sets, nothing above vanilla's best, no item with one tiny use. What the End gives gear instead is an **enhancement**: something new it can do. It goes on any weapon, tool, bow, shield, armor or Elytra, other mods' too. It is not a tier; netherite stays the one that is. It took the place of the Anchored Upgrade, the Chain Crossbow, the Shell Shield and the End's enchanted books (Voidstep, Voidbane, Homing, Pinning, Rebound), all gone.

Enchantments make gear better at what it does. Enhancements change what it does. First-sight, the First's gift on a spyglass, is the one enchantment the End has left; the Void Altar and the Void Enchantment only take vanilla's past their limit.

## How it works

1. **A creature charges the material.** One material, handed to one creature, comes back charged (`enhance/Charging`). It glints and can't be set down or strewn by mistake. Nothing charged is found.
2. **The smithing table** takes the gear and one charged material, with the template slot empty: a template makes a new item, this keeps the one it was given. Enchantments, trim, wear and name stay, and the enhancements stay when the item becomes netherite (`enhance/EnhanceRecipe`).
3. **Slots.** Weapons, tools and shields hold three (`slots.held`), one piece of armor or an Elytra holds one (`slots.worn`). The same one again is that one at II, then III. On armor the same one on several pieces adds up, III at most. A full item takes a new one in place of its oldest; one that would change nothing is refused, so no material is wasted.

Only the list of enhancements is stored on the item (`endoverhaul:enhancements`), never an attribute: BetterTrims rebuilds a trimmed armor item's attributes from its defaults and would lose it.

## The seven

| Enhancement | Material, creature and what it does with it | Weapon or tool | Bow, crossbow, trident, slingshot | Shield | Armor |
| --- | --- | --- | --- | --- | --- |
| Anchored | Dragon Scale; a freed Stilled works it in its hands | Drops of what it breaks and kills go to the inventory; the experience too from II | Arrows that missed come back | Keeps the arrows it blocks; from II draws in loose items while raised | Falling into the void, back to the last ground stood on, or lifted with Slow Falling where there is none. Costs 20 durability, rests 3, 2 or 1 minutes |
| Drift | Drift Crystal; a Moonfish takes it into its bubble, the others swim round it | A full swing leaves the target hanging for 1, 1.5 or 2 seconds | Arrows fly straight for 4 seconds; shot while crouching they hang (5, 7, 9 at once) and the next shot sends them all where you look, and every one of them hurts | A blocked attacker hangs | Hold jump to fall slowly |
| Upfall | Upfall Shard; a Storm Shardmole calls lightning down on it | A full swing throws the target up: 3 blocks, an axe 6, a mace 10; more with each level | A full draw throws it up 6 | A blocked attacker is thrown up | One, two or three jumps in the air |
| Chained | Chain; a Chainbound Crawler bites the chain held out to it and not you | A full swing chains the target to the ground for 3 to 5 seconds | Reels in what it hits, up to 20 blocks | A blocked attacker is chained | Knockback is 40, 70 or 100 percent less; at III nothing lifts or drags the wearer |
| Pinned | Pinstone; a calm Enderman tries three times to teleport with it | What it hits can't teleport for 4 to 8 seconds | The same, and an Enderman can't dodge it | A blocked attacker can't teleport | No creature within 4, 6 or 8 blocks teleports |
| Rebound | Shulker Shell; a Knucklebone tries it for a house and knocks from inside | A shot met by a rested swing flies back | Shots bounce off 1 to 3 walls | A shot met by a shield just raised flies back | While crouching, a shot glances off every 2 to 1 seconds |
| Hushed | Moth Dust; a Hushed Scutter rolls in it | The first blow on something that is after nobody does 1.5 to 2 times the damage | Silent, and the target doesn't learn who shot | A blocked attacker loses sight of you | Noticed from 50, 35 or 20 percent of the distance; steps make no sound |

A weapon, tool or shield with Anchored III stays with its owner through death. Anything with Anchored on it is never lost to the End: it doesn't despawn there, and comes up out of the void and the tears.

The great creatures (`#endoverhaul:shrugs_off_chains`, bosses) can be Pinned but not thrown, hung or chained. Knockback resistance takes its share off a throw. A target can be thrown again after 3 seconds. Every number is in the startup config under `enhancements` (`config/EnhanceConfig`), the chain's under `gear.shotChain`.

A creature at work stops what it was doing, looks at whoever gave the thing, and throws it back to them. One that dies halfway drops what it was given, uncharged.

## How it looks

Rowen, 2026-12-24, on the first try (one small lump per slot): "extremely lazy". Every kind of gear needs its own picture, made for flat items.

**On items.** There is a picture for each enhancement on each kind of gear: sword, pickaxe, axe, shovel, hoe, bow (also drawn), crossbow, trident, mace, slingshots, shield, helmet, chestplate, leggings, boots and Elytra. They read in the bag at 16 pixels, and in the hand their pixels stand off the item by a depth of their own. The first slot changes the blade or head, the second the guard or binding, the third the grip: level III covers the whole thing, and three different ones each have their place. Part of the head always stays bare, so diamond still looks like diamond.

| | |
|---|---|
| Anchored | black dragon scales with violet rims, bone claws, a lit eye |
| Drift | gold crystal set in teal, chips hovering beside it |
| Upfall | pearl shards that all grow up, whichever way the item lies |
| Chained | chain wound round it, loose ends hanging |
| Pinned | bands of Pinstone with white nails driven through |
| Rebound | shulker shell with the pale seam showing |
| Hushed | moth fluff with the eyes of a moth's wing |

**On other mods' gear.** The picture goes by what the item is and only if its outline is close enough to the one the picture was drawn for. Any other shape gets its edge lined in the enhancement's colours, in the same three places. A solid model of unknown shape gets the binding and the grip.

**On worn armor.** The metal stays most of what is seen (Rowen, 2026-12-24, on armor painted all over with crowns, horns and wings: "a bit overdone"). Every piece has one band of the material itself, in the colours the material has in the hand and with its grain: lapped scales, gold crystals set in teal, shards that grow up, links, Pinstone's stripes and studs, shell plates, fluff with a moth's eyes. A helmet and a chestplate also have a crest and something on the breast and back, and a small part or two that stand off them: a horn, a chip of crystal, a tuft of shards, a loose end of chain, a nail, a lip of shell, two feelers. Babies wear only the paint, and so does anyone more than 40 blocks away; armor that another mod draws with a model of its own gets only the parts. `EnhanceArtTest` fails if more than two fifths of a sheet are painted.

**With a trim.** The trim takes the place of the crest and the breast; the band stays, on the body and in the bag, and so do the small parts on the body, so that the enhancement can always be told (Rowen, 2026-12-24: with the whole look hidden it was "very unclear what the type is"). Weapons always show theirs.

`client/EnhanceLook` draws it (`mixin/ItemRendererEnhanceMixin`, `HumanoidArmorEnhanceMixin`, `ElytraLayerEnhanceMixin`), `client/EnhanceArt` reads the pictures. They are written as text in `scripts/enhancement/`; `scripts/enhancements.py` makes the textures and `enhancement/gear.json` from them.

## The Breath Horn

The one new item: a Goat Horn, a Breath Gel and a Breath Bone at a smithing table. Held, it breathes a dragon's breath in a cone 5 blocks long, 3 damage twice a second through armor, and pushes back what it meets. It is loud: heard for 64 blocks, and by sculk. A bottle of Dragon's Breath from the inventory fills it for 12 breaths and comes back empty.

## To check it

`runGameTestServer -PgameTestOnly=enhance_,charge_` (every effect, every creature), `scripts/tour.sh enh` (each look, each creature at work, the smithing table).
