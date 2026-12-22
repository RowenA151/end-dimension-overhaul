# Sound and music

_Part of the [End Dimension Overhaul design](../README.md). Added 2026-12-14._

Sound is where the End's tone lives, because the design allows almost no words. The rules: every zone has a sound you can recognise with your eyes closed, silence is a resource, and every new sound starts from a vanilla one so it feels like it belongs. Every sound has a subtitle, as vanilla does.

## Zones

| Zone | Ambient bed | Music |
| --- | --- | --- |
| Active domain | Low breath wind, distant wingbeats, chain creak near posts; denser toward the Eyrie | The domain theme, rare, low strings over the vanilla End drone |
| The Roost | Storm rumble, lightning cracks on the pillars, crystal hum | None while the dragon lives; the boss fight uses its own track |
| Cleared domain | The bed thins over days as the ecology dies; wind without breath | None |
| The Wastes | Near silence; an occasional far First call; void-tear lapping near the ocean | Very rare, sparse piano |
| The sky biomes | Thin high wind; wings at the Roost, ringing at a Halo, Wyrms at the Cradle, sighing air over the Shoals | High strings and far cries, now and then |
| First well | Low resonance from the Well Heart, First voices nearby | None |
| The Lattice | Nothing at all. No ambient, no music, no footsteps | None |
| The Dead Lattice | A single cold tone, barely there | None |
| Ancient City side frame | The Deep Dark's own ambience, untouched | Vanilla |

## Signature sounds

| Event | Sound | Built from |
| --- | --- | --- |
| Chain Post drag | Chains whip out, a falling drag, the dragon's roar far off | Chain, anvil, dragon growl |
| Eyrie links lighting after a kill | Chains snapping one by one in sequence across the island | Chain break, amethyst chime |
| Rift Gate travel | A pearl throw pulled into a low thrum | Ender pearl, beacon, portal |
| Tether recall | A sharp reel-in snap at the Anchor; a dull click on the Severed Tether | Fishing reel, lodestone |
| Rift Gate cracking | Anvil-like stress at each crack stage | Anvil |
| Breath tide | The domain wind rises with the moon | Wind, breath |
| Destabilised creature | A shiver and a thin, cold exhale | Strider, glass |
| The First | Speech forward: the source of the Enderman's reversed voice. Limbs arriving before the body have their own soft whoosh | Enderman sounds reversed and re-pitched |
| Well Heart shriek | A muffled warden-like pulse | Sculk shrieker |
| Offering accepted / refused | A deep swallow / a soft surfacing splash | Bubble column, water |
| Goat horn in End air | Each variant plays longer and lower, with a void echo | Goat horns |
| Void-tear fall | A sudden muffle, then Overworld air rushing in | Underwater, wind |
| The End Poem | Plays on a player's first passage through an Eyrie link after a kill | Vanilla |

## Rules for mixing

- Nothing loud outside the Roost and the fight. The End should make players turn their volume up, not down.
- Ambient creatures fade in with their sounds and fade out the same way, in keeping with the ethereal rule.
- The Eye above the Lattice has no sound.
- Until M3 every sound is a layered, re-pitched vanilla sound; original recordings and the music tracks come with each later milestone.

## Built (2026-12-15 polish pass)

- Every creature has its own sound events and subtitles (`endoverhaul:entity.<mob>.*`), each a re-pitched vanilla sound (one sound per event, so a pack can replace it; mobs with their own voice pitch keep it unchanged): Tear Frog, Tear Cube (and its merge), the Lith (drift, dock, cast off, crack, crumble), Breath Grazer, Wyrm (shed, spit), Wyrm-shadow, The First (voice, arrival), Hollow, Peeled, Aberrant, Threshold Keeper, Void Mote (a faint chime), Shellless Shulker, End Brewer, Void Drifter (call, leap, splash), Chorus Crawler (chitter, phase hop), Seam Crawler (click, step, the drop onto prey).
- Rift Gate place, Tether recall (reel-in snap) and a Tether going dull have their own events.
- Goat horns in End air echo twice through the void, lower and quieter (`sound.hornEcho`).
- Chorus wood uses bamboo's hollow knock.
- Music: the domain theme (low strings), the Wastes piano, the sky's high strings and the fight track are first-pass tracks synthesized from code (`scripts/music-synth.py`), not recordings. They play by zone through `client/EndMusic`; a cleared domain and the First's margin are silent (the music timer keeps running there, so leaving doesn't start a track at once), and a domain or Wastes track plays out when you leave its zone; `sound.endMusic` off gives vanilla's End music. Replace the four files in `assets/endoverhaul/sounds/music/` (or ship a resource pack) when real tracks exist.
- Music disc "Lattice" (audit F, 2026-12-18): `endoverhaul:music_disc_lattice`, a rare disc playing the jukebox song `endoverhaul:lattice` ("End Overhaul - Lattice", 157 s, comparator 12). Synthesized like the zone tracks (`scripts/music-synth.py <dir> lattice`: cold E-minor string pad, glass chimes, a low breath pulse), written mono so the jukebox places it in the world (`assets/endoverhaul/sounds/records/lattice.ogg`). Found in the Keeper dungeon vault (8%) and the Eyrie Vault (12%); in `#c:music_discs`. Texture: vanilla disc 13 recoloured (`scripts/audit-f-music-disc-texture.py`).

## Built (2026-12-16, T19)

- The overnight build's blocks have sound types of their own (`ModSounds.blockSet`, five events each, re-pitched vanilla): Void Slate (deepslate, lower), Chorus Loam, Scorched End Stone, Breath Gel Block, Lift Pad, Pith Joint, Driftvine, Mote Light, Brewer's Cage, Scale Pile, chorus litter, unstable chorus. The Ingestor has its own voice; the Chorus Crawler its own step.
- Each zone has its own mood sound, the Margin, Shelf and Kelp Forest a low bed, richer additions and a few ambient particles; the Wastes stay near silent. The Enhanced Grove adds far dragon sounds and a crystal hum, played by the server (`sound/EyrieAmbience`).
- Weather: a storm bed with far rumbles, the Hush's muffled onset, Ember Fall's crackle, a Mote Swarm's chimes (`client/WeatherSounds`, `sound.weatherSounds`).
- `scripts/t19-sounds.py` writes these into sounds.json and lang, checking every vanilla event it names.
- The creatures of the overnight build have their own events and subtitles too: the Vaulter (ambient, step, leap, land, eat, refuse, and a rising chime as each spine nub lights), the Puffwisp (breeze air, a pulse, a puffer-fish pop), the Ingestor and the Chorus Crawler's step; the T22a sweep checks every registered sound has a subtitle and every subtitle a lang line.
