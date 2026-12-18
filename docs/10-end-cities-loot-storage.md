# End Cities, loot and storage

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

## The No-GUI rule

Nothing that generates in the End opens a screen, and nothing the mod adds opens one anywhere. No chests, including End City chests, no brewing stands, no ender chests, no crafting tables in any generated structure. Chests become vaults (key-locked or opened by structure completion), the brewing stand becomes the End Brewer, the ender chest becomes the Ender Relay. Players may place whatever they like; the rule is about worldgen. The End is a travel and exploration space, not a crafting space. Each vault has its own look (`scripts/vault-visuals.py`); 2026-12-18 the Guarded Vault went to a dark shulker-shell body with dark posts and a magenta seam, and the Top Vault gained a tall gold spire, so the two never read alike at 25 blocks in a purpur city; the Cracked Vault's front keeps one crack and two lost louvres instead of a web of cracks.

## Two city states

Crumbled purpur (block, stairs, slab, pillar) crafted with a Popped Chorus Fruit is restored to its purpur counterpart (audit 2026-12-17).

Domain End Cities generate inside or at the edge of active domains, vanilla in layout and function: shulkers present and hostile, ships with elytra, full loot in vaults. The domain's atmosphere preserves them. Decaying End Cities generate in the Wastes and are what a Domain City becomes once its dragon dies and the days pass: towers truncated, bridges broken, purpur degraded into a crumbled variant, shulkers absent or shellless, ships crashed and mostly stripped, void-tear pools seeping up through the lower levels, First architecture growing on the purpur. Both are one structure set with two processors; the registry picks the state at generation and the Destabilised timers carry a city from one to the other at runtime.

Elytra remain tied to ships, with the distribution widened slightly: Domain City ships at normal rates, and damaged elytra on crashed Decaying City ships, so the kill is the clean route to flight rather than the only one. The Dragonwing Elytra sits above both.

## Loot

Diamond armour and weapons, iron and other basic materials are removed; players reaching End Cities already have that gear. Loot shifts to enhancement and resources: Void Enchantments, smithing templates, energy-dense materials (nether stars rarely, XP bottles, glowstone, redstone, wither skulls, mob heads, breath), End materials (chorus, shulker shells), and First-adjacent materials (sealed First Liquid, architectural fragments). Decaying City loot is in damaged vaults and in fragment blocks on the ground that break into drops, never item entities, and skews toward energy-dense materials and First Liquid.

A Void Enchantment is a physical item for a specific enchantment at a specific level. Right-click it on a held item and that enchantment goes one level above max; the book step is gone because vanilla anvils clamp above-max levels. An allow-list keeps it to enchantments where +1 means something (Sharpness, Efficiency, the Protection family, Unbreaking, Power, Looting, Fortune, Depth Strider, Piercing) and excludes binary ones (Mending, Silk Touch, Infinity, Channeling). Both city types hold a one-time enchanting altar on the same code path: in a Domain City the altar's rune and crystal colour say which enchantment it applies, in a Decaying City the effect is randomised from a weighted pool. One use each. The ceiling is always one above vanilla max, or one above a modded ceiling if a mod raises it, so the altar is always the top option. The repeatable source of power past max is Overcharge at a spent Void Altar; crystal tempering, the earlier answer, was cut on 2026-12-15.

Void enchantments (2026-12-16, T18) are the End's own enchantments: the rare three (Voidstep, boots: a fall into the open void blinks you back to the last ground; Starsight, spyglasses only (2026-12-18: no longer helmets): through it the sky's lights are named and read with their distance, the only way to name one; Voidbane, swords and axes: extra damage to End creatures) plus Homing and Pinning. They come only as enchanted books from End vaults (the Eyrie Vault most often), never the table or a villager, and any Void Altar, spent or not, binds one onto the item in the other hand for a few levels without spending the altar. Anvils take them too.

Smithing templates: End trim templates ship. The End upgrade is Anchored (built, 37r), applied with a Dragon Scale and the Anchored template on any tool, weapon or armour piece. An Anchored item cannot be lost to the End: dropped into void tears or the void it floats at the surface instead of vanishing, and it never despawns in the End. It adds no combat stats, so the kill's reward stays an object rather than a power spike.

## Ender Relay and Ender Bundle

The Ender Relay is a naturally generated structure in the Wastes and at village edges. Found Relays are unbreakable; players also craft their own (seven Obsidian round an Eye of Ender under a First architectural fragment), a separate block that a diamond pickaxe mines back, so drills and quarries can never take out a generated one (2026-12-18). A crafted Relay joins whatever pool its spot uses. Crouch + right-click deposits the held stack; right-click retrieves the most recently deposited kind (up to a stack); no screen at the Relay itself. A Relay holds items, not stacks: each kind is one line with a count, the newest on top. Inside an active domain every Relay shares one communal store capped at `relay.communalItems` (1728) items (refusals are visible), so a server coordinates; outside, a Relay draws on the player's personal store (`relay.personalItems`, 1728). Communal scoping is a config, on by default for private servers. A domain's clearance turns its Relays personal.

The personal store is its own storage, apart from the ender chest. An ender chest a player places opens its usual grid with a Relay panel on the right (Rowen's 2026-12-15 call, the one deliberate exception to the no-screen rule): click a kind to take a stack to the cursor, shift-click to send it to the inventory, click with an item held to store it.

The Ender Bundle is a craftable complement: the vanilla Bundle recipe plus an Echo Shard and a First architectural fragment, drawing on the same personal store as out-of-domain Relays, with limited capacity and no access to a domain's communal pool. The First used similar resonant containers between their wells. Built in step 37 (crafted rabbit hide and string around the Echo Shard and fragment, since the vanilla Bundle is feature-flagged in 1.21.1; it holds up to `relay.bundleItems` (1152) items of the store).

## Built (2026-12-16, overnight build)

- Overcharge (T16): an overcharged item has its own violet and gold shimmer, a few sparks in the hand and a thin charge bar. Spent Void Altars stand in points of interest: End City rooms beside a vault, First village courts, Threshold Stronghold storerooms and the Eyrie Spire forecourt. A Golden Chorus Fruit (eight gold ingots round a chorus fruit) lets a spent altar overcharge a food or a potion once; eaten, it blinks you a few blocks forward.
- The Eyrie Vault stands in the Eyrie Spire's vault pod (T13); the Spire also holds a cache, a Cracked Vault rolling `chests/eyrie_spire` (Round 3: no chests, barrels or other Overworld furniture in End structures; no Shulker Boxes either, T22c).
- Advancements for the new content (T22a): The Spire's Hoard (open the Eyrie Vault), From the Void (find a rare Void book), A Patient Rider (tame a Vaulter) and Lighter than Air (lead a Puffwisp).
