# The dragon

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

Every cluster has its own dragon and its own fight. Vanilla's dragon fight is a singleton hard-wired to the End's origin, so the fight controller is rewritten per cluster from the start: pillars, crystals, a boss bar scoped to players inside the domain, the perch, the kill, the resummon. The dragon entity itself is vanilla. The fight is vanilla-style with the domain and crystal mechanics layered on, and it is never required to use the Eyrie as a hub; keys do that one link at a time. The dragon is not static: it patrols and perches on a cycle, its flyovers thicken the breath along its routes, and (proposed) it replants broken Chain Posts.

The design goal is that a server argues about whether to kill it. The living dragon gives services; the kill gives objects. Neither is the wrong answer.

## What a living dragon gives

| Service | How | Status |
| --- | --- | --- |
| Falling XP | While flying inside the Roost the dragon trails XP orbs. Standing in the most dangerous part of the domain is paid for | Accepted |
| Dragon Scales | Shed one per perch cycle (every 5–8 minutes). 30–60 minutes of farming matches a kill's drop | Accepted |
| The Roost | Sphere 3 at full density, the storm, breath thick enough to bottle by walking | Accepted |
| Crystal tempering | A cradle on each pillar top. Place an item, hurt the dragon; when it heals from that crystal the beam runs through the item and raises one enchantment a level above max. The crystal shatters with its vanilla explosion and damages the dragon. One temper per item; crystals are craftable so it repeats | Proposed |
| Heal-spill XP | Each crystal heal spills XP around the pillar | Proposed |
| Farms | Breath Grazers, Wyrm scales, Domain Coral, intact Domain End Cities | Accepted |

## What the kill gives

| Object | What it does | Status |
| --- | --- | --- |
| Dragon Heart | One per kill. Required to resummon and not consumed by it. A spare heart placed anywhere projects a \~48-block mini-domain: breath, Grazer survival, coral, stabilised chorus, and it restores Destabilised creatures that reach it | Accepted |
| Dragon Head | Guaranteed drop; the Enderman pacification item becomes a boss reward rather than a lucky ship find | Accepted |
| Dragon Wings | Two wing membranes. Combined with an elytra: the Dragonwing Elytra, which Chain Posts ignore but which burns durability several times faster inside an active domain and is repaired only by wing membrane or scales | Accepted |
| The Eyrie Vault | Under the perch; the dragon sits on its hoard. Vanilla vault rules: opens once per player, ejects items, no screen. Opens only after that cluster's dragon dies; resummon does not reset it. Loot: Void Enchantments, a smithing template, a Drifting Ender Eye, a loose portal pair | Accepted |
| Dragon Scales | 4–8 per kill | Accepted |
| The breath storm | The Roost's storm and atmosphere collapse inward. For minutes the Eyrie is thick with bottleable clouds; older domains collapse harder | Proposed |
| XP | Vanilla's pattern: a large sum for a cluster's first kill, a small one on repeats | Accepted |
| Every link lit | All Eyrie portals unlock in sequence as the chains snap | Accepted |

## The kill's visible cost: Destabilised

When the domain clears, the registry applies one status effect, Destabilised, to every Sphere 3 creature outside an active domain or a Heart's zone. The look is a strider out of lava: shivering, slowed, texture gone cold and grey, breath particles turned to ash. The timing is a piglin in the Overworld: a timer that ends in something permanent.

| Creature | Grace | Then |
| --- | --- | --- |
| Breath Grazers | Minutes | Die |
| Wyrms | Hours | Fall, scattering their last membranes |
| Shulkers | Days | Shed their shell and become Shellless; this is how a Domain City becomes a Decaying City |
| Domain Coral | Hours | Bleaches outward from the Eyrie |
| Chain Posts | Immediate | Go inert and crumble |
| The dome and the storm | Immediate | Gone |

Like a strider walking back into lava, anything still alive recovers if the domain returns or the creature reaches a placed Heart's zone, so a leashed herd can be walked to a hearth and saved and a quick resummon undoes almost everything. What has already converted stays converted. Domain End Cities decay into Decaying End Cities over the following days; ships rot and the elytra window closes. Resummon halts further decay but does not rebuild.

## Resummoning

Place the Dragon Heart on the perch pedestal and End Crystals on the obsidian pillars. The heart stays on the pedestal. The dragon is reborn, the domain re-enables, the storm returns, un-travelled links re-chain (links travelled in both directions never shut off), Destabilised creatures recover, and any First who colonised the former domain convert to Aberrant Endermen. A cluster whose heart lies on the pedestal is a cluster anyone can revive; a cluster whose heart someone pocketed is one person's decision. Hearts are farmable through the kill-and-resummon loop at the price of four crystals, the fight, and another round of decay per heart.

The dragon egg is a trophy and a tool rather than a key: crafted with an Eye of Ender it becomes the Draconic Compass pointing at the nearest living dragon, and held in the offhand it pulses faster as you approach one. A dragon pet is out of scope.
