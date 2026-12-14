# Ecology

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

The End has three biospheres, oldest to newest, that push against each other, and the boundaries are readable. Sphere 1, the Origin: the First, who predate everything, whose biology is dimensional and whose residue is sculk. Sphere 2, the Corruption: things that arrived and were warped, or grew from the void directly; Endermen are corrupted First, Endermites are scavengers, shulkers evolved once space had a reliable inside. Sphere 3, the Dragon Domain: dragons stabilised reality in their territories and an ecology grew for that stability, which degrades without it. Sphere 1 retreats from Sphere 3, Sphere 2 lives in both, and when a domain clears Sphere 3 collapses, Sphere 2 fills in, and over days Sphere 1 approaches the former boundary.

The ethereal rule: no ambient End creature persists. Density is computed from the registry at spawn time (domain age, active state, distance to the dragon's routes), creatures fade in when observed and out when not, and nothing is saved. This sidesteps the loaded-chunk problem that would otherwise make density-as-age meaningless, and it suits the tone. The exceptions are what players deliberately keep: leashed Grazers, tamed Drifters, Brewers, and the First.

Full entries with plates, behaviours, interaction tables and drops are in the [Bestiary of the End](../bestiary/README.md). The roster and its build status:

| Entity | Sphere | Role in one line | Status |
| --- | --- | --- | --- |
| The First | 1 | Source of First Liquid; the only sculk growers; the well is the exchange | Core |
| Void Mote | 1 | Drifting lights that mark First territory; bottleable | Deferred |
| The Hollow | 1 | A fading First; save it with Motes and a well, or witness it for an Echo Shard | Deferred |
| End Brewer | 1 (domesticated) | A living brewing stand the First tend; leashable | Deferred |
| Chorus Crawler | 2 | Cut (too whimsical for the End; large chorus trees are worldgen-only) | Cut |
| Void Drifter | 2 | The End's fish; the large one is the grounded player's boat | Core |
| The Peeled | 2 | An Enderman unwinding toward First; brought to a well it supercharges it | Deferred |
| Aberrant Enderman | 2 | A converted First; hunted by its kin | Committed |
| Endermite | 2 | Drawn to portal use; 2–5% Eye of Ender drop closes the pearl loop | Core |
| Breath Grazer | 3 | Filter feeder; net-positive breath; needs an active domain or a Heart | Core |
| Wyrm | 3 | Wingless lesser draconic; sheds Phantom Membrane | Core |
| Wyrm-shadow Phantom | 3 | Weaker End phantom; spawns near Wyrms, never from insomnia; cats suppress | Committed |
| Shellless Shulker | 3 | What Destabilised shulkers become; cracked shells | Committed |
| Ender Dragon (per cluster) | 3 | Patrols, perches, trails XP, sheds scales, replants posts; see The dragon | Core |
| Threshold Keeper | Overworld | Satellite miniboss construct; drops the Trial Key | Core |
| Chain Post | Feature | The grounding object; breakable; replanted by the dragon | Core |
| Dimensional Tear | Feature | Vertical slash; a village within \~2,000 blocks; pocket portal if framed | Committed |
| Well Heart | Feature | Refills the well over a day; unmineable; retaliates | Committed |
| Domain Coral | Flora | Bioluminescent domain health indicator; bleaches on clearance | Committed |
| Stabilised Chorus | Flora | Directed teleport fruit; Anchoring ingredient; not heritable | Committed |

Vanilla synergies worth keeping: frogs eat small Void Drifters for a Void Froglight; Chorus Fruit on a Stick steers a ridden Drifter like a strider; Brewers lead-link like llamas; tamed cats suppress Wyrm-shadows; an Echo Shard near a Warden causes a moment of hesitation with no mechanical exploit. The Void Shard is cut along with its prismarine conversion: Drifters drop nothing, and nothing in the End needs another loose material. Large amethyst-cored chorus trees are seeded by worldgen in Chorus Groves and harvest like a geode.
