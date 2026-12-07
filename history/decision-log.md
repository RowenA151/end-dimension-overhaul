# End Overhaul — design review summary and decision log (2026-09-27, updated 2026-09-30)

Full review: [design-review-2026-09-27-full.md](design-review-2026-09-27-full.md) (archived copy). Consolidated design: [docs/](../docs/).
Bestiary: [bestiary/](../bestiary/).

## Settled by Rowen (foundations)
- End scale is 8× the Overworld (64× the Nether). Non-negotiable; everything derives from it.
- Dragon islands ~4,000 Overworld blocks apart = ~32,000 End blocks (Rowen unsure if this is too dense in the Overworld; 6,000 / 48,000 proposed as alternative).
- A vault key lights one Eyrie portal; the dragon kill lights all of them.
- The End speeds up travel only through the portal network (one-time setup) or the Lattice + Spatial Anchoring potion (one-time fast trip).

## Decisions from the review pass (Rowen's answers)
Entry and clusters
- Custom StructurePlacement for stronghold clusters. Eyes of Ender lead to the nearest satellite.
- Safe entry room = a room with no immediate mobs. Stronghold End frames are two-way like Nether portals.
- All End biomes can take the domain effect via a runtime flag (domain registry), not biome tags.

Dragons and domains
- Per-cluster dragon fight controller required.
- A grounded player traverses the domain with an End mob or another non-elytra method.
- Chain-drag comes from placed objects (sculk-sensor-like) with a real animation; players can destroy them all to remove the grounding effect.
- Domain boundary = a cloud-based breath effect over the whole region; reaching the cloud is the boundary test.
- Dragon head pacification at standard range. Dual hitbox cut. Enderman behavior rework: undecided.
- Dragon egg: trophy / Draconic Compass / egg pulse. No longer the resummon key (see Heart).
- Vanilla end gateways retired.

Portals
- Homing Tether (Anchor / Tether / recall) accepted.
- Portals craftable but very, very expensive. Single block, dyeable, not multi-block.
- Animals and mobs pass through portals; anything leashed passes at one pearl each. Pearls renewable via Endermen.
- Tuning as designed; retuning overwrites. Degradation + XP Altar ship together.
- Sky: server-wide network everyone built; raw graph sent per player, rendered client-side, updated about once a minute. Projection and rendering as reviewed.

The First and the Lattice
- Lattice: player moves extremely rapidly; the fixed-position/virtual-travel approach accepted; view can be reworked; no need to render other players.
- First Hub portals CAN be destroyed — deliberate player agency.
- The Taking to be rethought — possibly the player throws items into the Void Well instead of inventory pull.
- Void Well refills in one day, from an unmineable block that aggros/kills if attacked. Player can empty it.
- Resummoning a dragon over First colonists converts them.
- Dead First Space is End-tier. Player-tuned portal to it creates a new private void pocket.
- Ancient City frame placement: to be worked out.
- End Respawn Anchor: craftable but really expensive.

Potions
- Charge modifiers: sugar / glowstone / amethyst.
- Splash and lingering dimensional potions allowed; effect should appear on both sides of the teleport if possible.
- Void tears gating (Phase never a first-entry route) is intended. Arrival rules: surface.

Cities, loot, storage
- No-GUI: no naturally spawning block has a GUI; End City chests removed too.
- Void Enchantments and altars: apply via mixin or direct right-click on the held item. Smithing templates TBD.
- Elytra can be distributed a bit more widely than ships only.
- Communal domain relay pool caps at 27. Ender Bundle "security" line removed.

Ecology
- Void tear ocean goes everywhere; riding a Drifter does not trigger transport.
- Void Shard ↔ Prismarine TBD (integrate what fits).
- Breath Grazers require an active domain or die/decay.
- End phantoms are a weaker variant and do not depend on insomnia.
- Sculk: only the First carry/grow it. Endermite Eye drop 2–5%.
- Ecology should be somewhat ethereal: ambient life appears and changes rapidly on the spot rather than persisting (loaded-chunk problem with density-as-age).

## Dragon: live-or-kill design (2026-09-30)
Problem stated by Rowen: dragons are too static and the kill is the obvious choice; the kill must still be rewarded (no vanilla "only the living mob gives things").

Living dragon gives services:
- Crystal tempering (proposed): cradle on each pillar top; item in cradle, hurt the dragon, its heal beam through the crystal raises one enchant +1 above max, crystal shatters (vanilla explosion damages dragon). One temper per item. Crystals craftable → repeatable.
- Passive XP: the dragon drops XP orbs while flying inside the Roost (accepted). Heal events also spill XP (proposed).
- Dragon Scales shed on perch, ~1 per perch cycle; 30–60 min of farming ≈ a kill's worth (accepted).
- The Roost (accepted): the inner zone around the dragon's perch/vault projects a very strong Sphere 3 — dense Grazers, Wyrms, coral, stabilised chorus, thick breath — plus an End storm with lightning in the sky (visual-only lightning entities, intensifies as crystals fall).
- Farms: Grazers, Wyrms, coral; cities stay intact.

Kill gives objects:
- Dragon Heart (accepted, revised): 1 per kill. REQUIRED to resummon (heart on the pedestal + 4 crystals) and NOT consumed by it — hearts are farmable through the kill/resummon loop; cost per heart = 4 crystals + the fight + the decay clock. Spare hearts placed elsewhere project a ~48-block mini-domain (breath, Grazer survival, coral, stabilised chorus) and restore Destabilised creatures that reach them.
- Dragon Head guaranteed drop (accepted).
- Dragon Wings (accepted with caveat): 2 wing membranes → Dragonwing Elytra, ignores Chain Posts, but burns durability much faster inside an active domain (~4×); repairable only with wing membrane or scales.
- Eyrie Vault (accepted): vanilla 1.21 vault semantics (per-player once, ejects items, no GUI), the dragon's perch is its lid — the dragon sits on its hoard. Opens only after that cluster's dragon dies; resummon does not reset it. Loot: Void Enchantments, template, Drifting Eye, a loose portal pair.
- Dragon Scales in bulk: 4–8 per kill (accepted).
- Breath storm (proposed): the Roost's storm/atmosphere collapses inward on death; minutes of bottleable clouds at the Eyrie; bigger for older domains.
- XP: vanilla pattern — big first-kill XP per cluster, small on repeats.

Kill's visible cost — Destabilised (accepted in principle, 2026-09-30):
- One status effect applied by the domain registry to every Sphere 3 creature outside an active domain or Heart zone. Visual model: strider out of lava (shiver, slow, cold/desaturated texture, grey breath particles). Conversion model: piglin in the Overworld (timer → permanent change).
- Grazers: minutes, then die. Wyrms: hours, then fall (final membranes). Shulkers: days, then shed → Shellless (permanent, part of city decay). Coral bleaches outward from the Eyrie over hours. Chain Posts crumble, dome and storm go.
- Reversible for anything still alive if the domain returns (resummon) or the creature reaches a placed Heart's zone — like a strider walking back into lava. Conversions are not reversible.
- Domain End Cities decay into Decaying End Cities over the following days (ships rot, elytra window closes). Resummon halts further decay but does not rebuild.

Explicitly out: dragon pet; anything the kill would gate that the design promised never to gate (cross-dim tuning, First access).

## Key recommendations still standing from the review
- One seeded cluster lattice is the source of truth for both dimensions; satellites 250–750 Overworld blocks from the main stronghold.
- Satellites 2,000–6,000 End blocks out; domain radius ~8,000; ~16,000 of Wastes between domains.
- Per-cluster dragon fight is the riskiest engineering item; build early.
- Lore addition: the First, mid-corruption inside newly stabilised domains, built the End Cities before becoming Endermen.
- Build order: 37 increments in 7 milestones (M0–M6); M0–M2 are playable with no dragon.
