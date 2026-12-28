# Sound and music

_Part of the [End Dimension Overhaul design](../README.md). Added 2026-12-14._

Sound is where the End's tone lives, because the design allows almost no words. The rules: every zone has a sound you can recognise with your eyes closed, silence is a resource, and every creature has a voice of its own: nothing the mod adds may borrow a vanilla creature's sound (Rowen, 2026-12-22). Biomes and weather have their own too. Blocks and signature moments may still start from a vanilla sound. Every sound has a subtitle, as vanilla does.

## Zones

| Zone | Ambient bed | Music |
| --- | --- | --- |
| Active domain | Low breath wind, distant wingbeats, chain creak near posts; denser toward the Eyrie | The domain's own pieces (low strings, horns), mixed two to one into the biome's |
| The Roost | Storm rumble, lightning cracks on the pillars, crystal hum | As any living domain until you strike the dragon; then the fight's own two pieces, and one more when it dies |
| Cleared domain | The bed thins over days as the ecology dies; wind without breath | The biome's pieces alone. A withered Grove has its own, rare; a dead Breath Fen none |
| The Wastes | Near silence; an occasional far First call; void-tear lapping near the ocean | Sparse piano, bowed glass, long gaps |
| The sky biomes | Thin high wind; wings at the Roost, ringing at a Halo, Wyrms at the Cradle, hung skins filling and falling slack at the Moult, sighing air over the Shoals | Each sky biome its own, over a shared one of high strings and far cries |
| First well | Low resonance from the Well Heart, First voices nearby | The Margin's own, very rare |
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
| The First | Speech forward: the source of the Enderman's reversed voice. Limbs arriving before the body have their own soft whoosh | Made from code: one throat, two voices a fifth apart |
| Well Heart shriek | A muffled warden-like pulse | Sculk shrieker |
| Offering accepted / refused | A deep swallow / a soft surfacing splash | Bubble column, water |
| Goat horn in End air | Each variant plays longer and lower, with a void echo | Goat horns |
| Void-tear fall | A sudden muffle, then Overworld air rushing in | Underwater, wind |
| The End Poem | Not shown (Claude, 2026-12-24): it speaks to a player who has finished, and here a kill finishes nothing | Vanilla |

## Rules for mixing

- Nothing loud outside the Roost and the fight. The End should make players turn their volume up, not down.
- Ambient creatures fade in with their sounds and fade out the same way, in keeping with the ethereal rule.
- The Eye above the Lattice has no sound.
- A new sound sits beside vanilla's: its loudest tenth of a second matches the same kind of vanilla sound (`db` in `scripts/mob-sounds.py`).

## Built (2026-12-15 polish pass)

- Every creature has its own sound events and subtitles (`endoverhaul:entity.<mob>.*`; the sounds themselves were replaced on 2026-12-22, below): Tear Frog, Tear Cube (and its merge), the Lith (drift, dock, cast off, crack, crumble), Breath Grazer, Wyrm (shed, spit), Wyrm-shadow, The First (voice, arrival), Hollow, Peeled, Aberrant, Threshold Keeper, Void Mote (a faint chime), Shellless Shulker, End Brewer, Void Drifter (call, leap, splash), Chorus Crawler (chitter, phase hop), Seam Crawler (click, step, the drop onto prey).
- Rift Gate place, Tether recall (reel-in snap) and a Tether going dull have their own events.
- Goat horns in End air echo twice through the void, lower and quieter (`sound.hornEcho`).
- Chorus wood uses bamboo's hollow knock.
- Music: replaced on 2026-12-22, see "The End's music" below.
- Music disc "Lattice" (audit F, 2026-12-18): `endoverhaul:music_disc_lattice`, a rare disc playing the jukebox song `endoverhaul:lattice` ("End Overhaul - Lattice", 157 s, comparator 12). Synthesized (`scripts/music-synth.py <dir> lattice`: cold E-minor string pad, glass chimes, a low breath pulse), written mono so the jukebox places it in the world (`assets/endoverhaul/sounds/records/lattice.ogg`). Found in the Keeper dungeon vault (8%) and the Eyrie Vault (12%); in `#c:music_discs`. Texture: vanilla disc 13 recoloured (`scripts/audit-f-music-disc-texture.py`).

## Built (2026-12-16, T19)

- The overnight build's blocks have sound types of their own (`ModSounds.blockSet`, five events each; re-recorded on 2026-12-22, below): Void Slate (deepslate, lower), Chorus Loam, Scorched End Stone, Breath Gel Block, Lift Pad, Pith Joint, Driftvine, Mote Light, Brewer's Cage, Scale Pile, chorus litter, unstable chorus. The Ingestor has its own voice; the Chorus Crawler its own step.
- Each zone has a mood sound and a few ambient particles (the beds were replaced on 2026-12-22, below). The Enhanced Grove adds far dragon sounds and a crystal hum, played by the server (`sound/EyrieAmbience`).
- Weather: a storm bed with far rumbles, the Hush's muffled onset, Ember Fall's crackle, a Mote Swarm's chimes (`client/WeatherSounds`, `sound.weatherSounds`). Rock within 24 blocks overhead shuts out the embers and motes and leaves a fifth of a storm and of the wind's howl (`roofReach`, `stormUnderRoof`); deep in a closed cave the wind is silent. A Starfall's stars sing lower and lower as they fall, thud and ring where they land, ring softly every few seconds while they lie (that is how to find one) and chime when taken (`weather.starfall.*`).
- The creatures of the overnight build have their own events and subtitles too: the Vaulter (ambient, step, leap, land, eat, refuse, and a rising chime as each spine nub lights), the Puffwisp (a sigh, a pulse, a pop), the Ingestor and the Chorus Crawler's step; the T22a sweep checks every registered sound has a subtitle and every subtitle a lang line.

## Built (2026-12-22): every creature has its own sounds

Rowen: "Everything needs custom effects." Until now every creature event was a re-pitched vanilla sound. All of them are now the mod's own, with no vanilla audio in them.

Rowen marked 28 of the first, fully synthesized set to redo ("do better"): the voices, the wet sounds and the glass sounded electronic. Those, and then (same day) all the others, are now built the way vanilla's are, from real recordings that are layered, re-pitched, bent and reversed. The recordings are public domain (CC0) and listed in `scripts/sound-sources/CREDITS.md`.

- `scripts/mob-sounds.py` holds one short recipe per event (length, takes, loudness, subtitle); `scripts/sound_samples.py` cuts and re-pitches the recordings and `scripts/sound_synth.py` mixes and filters them. `python3 scripts/mob-sounds.py [creature ...]` renders `assets/endoverhaul/sounds/entity/<creature>/<event><take>.ogg` and writes sounds.json and the subtitles. To change a sound, edit its recipe and rerun; never edit the ogg.
- Two to six takes per event, mono so they place in the world.
- **In time with the picture** ("making sure sounds and effects make sense", Rowen, 2026-12-22):
  - A blow's sound hits in its first hundredths of a second and is played on the tick the damage lands. Hurt sounds answer at once.
  - A charge-up (Keeper sweep, chain, raise and Glare, Shellward Glare, Seam Crawler and Chainbound wind-ups, Chime hum, Chorus swell) lands at a set time, and `sound/ChargeSounds.pitch` plays it faster or slower so that it lands with the blow whatever the wind-up is set to.
  - Each of the dragon's scripted attacks but the Grounding Chain (a rattle of chain) has its own call: a voice at the start that says which one comes, then a build-up that is fullest as it goes off (`ChargeSounds`). A new phase has a bigger roar, and five rising notes count down to the Last Breath.
  - A dragon's weight has its own two sounds (2026-12-23): a slam when a tail, foot or belly comes down, and a gouge for claws dragged through the ground, in place of vanilla's explosion and anvil.
  - Footsteps of the Keeper, Custodian, Peeled, First, Shellward and Ingestor, and the wingbeats of dragons and Wyrm-shadows, follow the model: `sound/MotionSounds` reads the legs and wings as drawn and sounds each as it comes down, in any clip at any speed; a glide is silent. For one behind you they go by ground covered and by the clock.
- What each family is made of:

| Family | Heard as |
| --- | --- |
| Crawlers | Dry chitin ticks and rasps. Chorus: woody and hollow, spores puffing. Seam: stone clicks, near silent before the pounce. Chime: thin glass. Chainbound: a rattling iron chain |
| The First, Hollow, Peeled, Aberrant | One throat, at four stages: soft backward vowels; breath with no voice; a raw mutter and scream; two voices out of step |
| Dragons and Wyrms | Deep chest growls. The Eyrie Sovereign is the largest, the Ragwing the same throat torn (higher, quicker, a rasp over all of it; `sound/DragonVoice` picks it), the Veilwing higher with storm wind in it, the Eyas a chirring small one, the Wyrm mostly hiss, the Elder Wyrm a slow rumble, the Wyrm-shadow only air |
| The Stilled | A slow, worn-out throat under iron and stone: breath let out, never drawn in until it is roused. Freed, the same throat starts on a tune |
| The Wick | A dove's throat over a small flame, with glass that sings when it is glad. It warns of an edge by striking its lamp twice like a bell |
| The Knucklebone | Dry legs ticking inside a hollow bone. Shut in, nothing; the others wake to its claw knocking twice on its own house |
| The Yoked | A cow's chest a storey deep, breathing through iron; bone creaks and baskets knock with every step. Freed, it lows with its mouth open for the first time |
| Threshold Keeper, Shellward, Custodian, Lith | Stone on stone. Chain for the Keeper, shell plates for the Shellward, a cracked bell for the Custodian |
| Tear Frog, Tear Cube, Void Drifter, Shellless Shulker | Wet: croaks, squish, long low calls, whimpers |
| End Brewer, Ingestor | Glass, bubbles and a cauldron's gulp |
| Skyray, Moonfish | Quick soft wingbeats; bubbles in glass |
| Rasp | Its tongue: a dry, quick scrape. Between, a gecko's chirps and clicks, and the snap of its fans opening |
| Skylance, Gloamfish | Wind singing over a taut sail; a slow gulp and a glassy hum that goes out |
| Tideray, Bellfish, Deepwisp, Reedlance | Ripples in a basin and sliding silt; slow burbles, one long gulp and a rush of bubbles; a stretching bell over a glass rim; creaking wood, a rush and a gulp |
| Breath Grazer, Puffwisp, Void Mote, Onlooker, Vaulter, prey | Hums, sighs, faint chimes, and small clicks, flutters and snuffles |

- Sounds that vanilla's own code plays through a creature built on a vanilla mob (Enderman teleport and stare, dragon flap, growl and fireball, phantom flap and bite, frog jump and tongue, golem damage) are swapped by small mixins (`mixin/*VoiceMixin`) and `sound/TearFrogVoice`. A vanilla Enderman, dragon, phantom or frog keeps its own.
- Still vanilla on purpose: blocks a creature handles (chains, cages, anvils), buckets and bottles, saddles and shears, the dragon's fireball blast, a tethered mob's recall (the ender pearl's sound), and the splashes and falls every vanilla mob shares.
- `SoundAssetsTest` fails if a creature event names a vanilla sound; `CreatureVoiceGameTests` listens as every creature calls, takes a blow and is killed, and checks the swapped sounds.

## Built (2026-12-22): creatures sound alive between their calls

Rowen: the calls are not bad, "they are just so dead between". So every creature now makes small sounds of its own as well, quieter than its calls and only heard close by (8 to 40 blocks, by its size).

| Kind | What it is | When |
| --- | --- | --- |
| `breath` | A breath out | As the drawn chest falls; quicker and louder after a run or a blow |
| `sleep` | The same asleep, a snore where it has the nose for it | In place of `breath` while it sleeps |
| `fidget` | An antenna, fang, frill, finger or fin stirs | With that twitch on the model, at that bone |
| `shift` | Coils, plates, feet or folded wings settle | As it comes to rest or turns about, and now and then |
| `murmur` | Its voice under its breath | Now and then; not in a fight, asleep, alert or just after a call |
| `greet` | A few notes of welcome | As its greeting clip lifts the head. The newest nine have one; the others greet with a murmur, or a small movement if they have no voice |

A creature's one-off moments are heard too: greeting, play, yawns, sniffs, a look up, grooming, a shake, a stretch and the
variants of its idle. `sound/ClipTable` picks the sound by the words in the clip's name, and `sound/ClipPeaks` finds the
clip's own strongest movements to time it by, so an animator who changes a clip has nothing to retime (`client/ClipSounds`).
A yawn goes by the jaw or lips. A quiet look about stays quiet, and so does a creature behind you: these sounds go with the picture. The dragons' and Wyrms' own habits come from `anim/motion` (`BodyMotion.begun`). Poses that go round
and attacks are left out. `PLAY_AUDIO=1 scripts/play.sh moments_<creature>` plays some of them one after the other; idle
variants come round by themselves.

- `sound/SmallTable` has a row per creature: which kinds it has, how often, how far they carry, and the bone that is its mouth. The Keeper, Custodian and Lith have no lungs or voice: only their stone moves. An alert creature holds still, so a herd that goes quiet has heard something.
- `client/SmallSounds` plays them, on the client only. The life layer says when a breath turns or a twitch starts; one behind you, with no picture to go by, keeps its own time.
- A herd is a few animals near you, never a wall of noise: only the seven nearest creatures make small sounds, three of a kind, each softer than the one before, and creatures of a kind call at least 8 ticks apart (one waits its turn, no call is lost). All of it is in the client config, `look.smallSounds`.
- Calls come from the mouth, not from between the feet, and the same take never plays twice running. Each creature's call has three to five more takes than before.
- Recipes are in `scripts/small_sounds.py` (`mob-sounds.py` renders them with the rest). `SoundAssetsTest` fails for a creature without them. They show no subtitle: they would fill the list and hide the calls that matter.
- To hear one in the game: `PLAY_AUDIO=1 scripts/play.sh mob_wyrm herd_scutter` stands beside it for half a minute and logs each sound.

## Built (2026-12-25): a pack of Chime Crawlers is a chord

Rowen: in a large group the Chime Crawlers sound "like clanging"; "maybe they should like harmonize a bit more". Their glass rang at any pitch, half of it above 4 kHz, and every blow set off another alarm.

- Whatever rings on them now rings a note of one scale of five notes (A, B, C sharp, E, F sharp), in which any two sound well together: `bell()` and `key()` in `scripts/sound_samples.py`. What only ticks (feet, legs) is short and dull.
- The game never plays them at a random pitch, only as recorded or moved by a step of that scale (`sound/Tuned`); so young ones sound as grown ones do. A new sound of theirs must keep to both.
- Struck, one rings and up to three of its pack answer with the other notes of a chord; then the pack doesn't ring again for `crawlerCombat.chime.callRest` (80) ticks. All of them still turn on the attacker at every blow. Coming on a player, they ring up the scale one after another. The burst is a chord too.
- The note that breaks is the one thing left out of tune, on purpose: you broke it.

## Built (2026-12-23): a long sound under the short ones

Rowen: "longer ambient sounds that get layered over others for some of these creatures". Until now only biomes, storms and the wind had sounds that go on; a creature was a string of short ones with silence between. 34 creatures now have a long one of their own (`entity.<creature>.bed`, 12 to 20 seconds, looped without a seam, two takes, stored at 22 kHz because the game keeps them whole in memory; a creature keeps its take and its pitch for life):

- **Dragons and Wyrms:** the furnace in a dragon's chest, the storm in a Veilwing's, the scales and the hum of a Wyrm. The Void Drifter's hollow hull and its water.
- **Stone, iron and crystal:** Threshold Keeper, Custodian, Lith, Chime Crawler, Onlooker, Void Mote, Storm Shardmole.
- **Pots, bellies and jelly:** Ingestor, End Brewer, Breath Grazer, Tear Cube.
- **Fliers and swimmers:** Skyray, Tideray, Moonfish, Bellfish, Puffwisp, Deepwisp, Chorus Moth. Theirs swells with their speed; a moth that sits is nearly silent.
- **Those that were people, or carry something:** the First, Hollow, both Peeled, Aberrant, Stilled, Wick, Yoked.

Small dry animals (Scutters, most Crawlers, Knucklebones, the Shardmole, the frog) have none on purpose: the quiet between their steps is what they sound like.

- **How it sits:** by the ear's own measure (A-weighted) a bed is at -36 to -55 dB, 5 to 12 dB under the same creature's small sounds. It swells as the creature gets going (only the First's murmur sinks when they walk), halves while it listens, gives way while it calls, and is softer asleep. It fades in and out over two seconds.
- **How many:** the five nearest creatures, two of a kind, the second softer. One that sounds already is preferred, so a herd doesn't swap about.
- **Where:** `sound/LongTable` (who, how far, how it follows their moving), `client/LongSounds` (plays it, client only), `scripts/long_sounds.py` (how each is made: grains of the recordings woven together, with a few small things now and then). Settings: `look.longSounds`.

## Built (2026-12-22): the deep layer's own sounds

`scripts/deep-sounds.py` makes them all (same tools as the creatures'), into `sounds/ambient/deep/`. Beds are 24 s and close on themselves.

- `ambient.deep.*`: a slow hollow breath and one low beating note; far off, a shoal settles, a drop falls, a pebble ticks down a keel.
- `ambient.hushed.*`: the same dark with a slow double pulse in the sculk; dry clicks run through it.
- `ambient.waters.*`: laps and bubbles; now and then the lake turns over.
- `ambient.bones.*` (Bone Shoals): wind over the open ends of hollow bones, breathy notes that come and go; a rib knocks on its neighbour. As the
  light passes, `creak`; then the skull's `inhale` and `breath`, heard far across the biome (`boneshoals/BoneBreath`).
- `block.bone_plume.shut` and `.open`, `block.marrow_bone.scoop` and `.fill`, `item.dragon_marrow.fed`.
- `block.tearspout.rush`, `block.tearspout.catch` and `block.hanging_waters.pour` are heard where they stand (`client/DeepSounds`, `deepWaterSoundReach`).

## Built (2026-12-22): every block has its own sounds

Every block the mod adds now breaks, steps, places, hits and falls with sounds made for it: 45 families, 4 breaks and 5 steps each, layered from public-domain recordings. No block plays a vanilla block's any more, and vanilla's own End Stone, End Stone Bricks and chorus plants have sets too, so the whole ground of the End sounds like one place.

| Family | Heard as |
| --- | --- |
| End Stone, its bricks | A dry, chalky knock and a little grit; the bricks tighter |
| Void Slate and its cuts | Heavier and colder; tiles the tightest |
| Scorched End Stone, Pinstone, crumbled purpur | Clinker; pins ticking; broken ceramic |
| Loam, Fen Silt, Fen Ash, mosses | Roots and earth; sucking mud; powder; damp and quiet |
| Shelf, gravity and Hoard Crystal, Stormglass, lattice glass | Ice and glass that ring in different keys; a hum; a heavy pane |
| Chorus wood, pith, litter, fronds, unstable chorus | Hollow, light, close to bamboo; dry leaves; wood holding itself together badly |
| Duskcap, Heartvein, Breathbloom, corals, gel, silk | Cork; flesh; a wet sigh; wet clicks living and dry ones bleached; slime; torn cloth |
| Chains, vaults, Rift Gate, Lift Pad, altars, well sculk | Iron; iron on stone; stone that rings when it moves; something damp that whispers |

- `scripts/block-sounds.py` makes them, one line a family. `registry/BlockSounds` says which block has which. Shelf Crystal buds play the crystal's, higher the younger they are.
- A block has one set of sounds wherever it stands, so End Stone and chorus built into an Overworld base sound like this too.
- The game test `everyBlockSoundsLikeTheEnd` fails for a block with a vanilla block's sounds; `SoundAssetsTest` checks the files. Loudness matches the vanilla block each stands closest to.

## Built (2026-12-22): gates, wells, altars, vaults and items have their own sounds

About 75 events for what things do, from the same recordings (`scripts/world-sounds.py`). They replace some 150 places that played an amethyst chime, a beacon, a sculk catalyst or a chorus teleport, so that a sound now means one thing:

| Heard | Means |
| --- | --- |
| Air drawn in backwards and a snap of cloth (`void.slip`) | Something slipped through the void: chorus fruit, tears, Void Phase, Blink, a hive's Crawlers, a tethered mount |
| Singing bowls | The First's work: Rift Gates, relays, the Respawn Anchor, thresholds. Low is waking, high is done |
| A bowl, a whisper and something wet | A well answers; without the bowl, it only stirs |
| A whisper drawn in, then a weight set down | The void binds to an item: Void and XP Altars, Void Enchantments |
| One clear glass note | A star answers: Star Lock, First-sight |
| A note that rises while stone ticks faster (`block.hazard.arm`) | A dungeon trap is about to go off. The same shape every time, so it can be learned, and pitched to end as the hit lands (`ModSounds.armPitch`) |
| Two low thuds and a growl (`block.trial_core.arrivals`) | A wave is on its way. Kept apart from the trap's warning |
| A heavy fall and a bowl that sinks (`block.trial_core.lead_down`) | The wave's leader is down, and the rest lose heart |
| Iron | Chains: they rattle, they snap, an anchor fires |

- Vanilla's sounds stay for vanilla's own acts: bottles, buckets, books, saddles, shears, eating, picking things up, and the End Furnace's fire (it is vanilla's furnace in End Stone).
- `SoundAssetsTest.nothingBorrowsAVanillaSound` fails if any event of the mod points at a vanilla sound.

## Built (2026-12-22): every biome has its own sound

Before this most biomes borrowed a re-pitched Nether loop or another zone's, and the caves were silent. Now each has a bed of its own (a 32 s stereo loop), its own far-off sounds, and a mood for standing too long in the dark (shared by neighbours: the caves have one, the sky one, the bare ground one). All of it, and the weather, is built from public-domain recordings of wind, water, ice, wood, stone, bowls and glass, slowed and layered: `scripts/world-sounds.py`, one short recipe an event.

| Biome | Bed | Far-off sounds |
| --- | --- | --- |
| End Wastes | Almost nothing: dry air | A few stones let go, sand moves, wind over a hole; a far First |
| Obsidian Wastes | Colder and lower, the glass humming | Black glass cracking as it cools |
| Ribbons | Wind with nothing in its way | It moans through the arches |
| First Margin | The well, felt more than heard | Voices under the stone, a ring that rises |
| Crystal Shelf | Crystal rubbed by the wind | Single notes |
| Chorus Grove | Something very large breathing, far off; fades with the life there | Limbs creak, stems knock, chains, wings |
| Void Kelp Forest | A slow swell, as if under water | Slow bubbles, fronds sliding |
| Duskcap Forest | Close, damp, still; fades with the life there | Spores puff, stalks lean, a drip |
| Breath Fen | Thick wet air, only while alive (`client/FenAmbience`) | Pools bubble where there is a pool |
| Inverted Shelf | Wind that runs backwards | Stones fall upward |
| Weeping Grotto | Water finding its way through rock | Drips, a trickle |
| Crystal Hollow | A closed room ringing on | A chime |
| Lantern Hollow | Small wings everywhere | A flutter close by, a glass note |
| Heart Hollow | Low and alive, under the Heart's beat | The hollow settles |
| Deep Breach | The draught out of the deep | It breathes; stones go down |
| High Roost, Halo, Wyrm Cradle, Moult, Starward Shoals | Hard high wind; still air ringing; wind softened by nests; wind over hung skins; air rolling in like slow surf | Thunder and gusts; bells; twigs and feathers; a sheet filling, the draught down the hollow hide; sighs |

- **The music comes first.** While music plays, a bed drops to `sound.bedUnderMusic` of its volume over `sound.bedEaseSeconds`, and comes back after it (`client/AmbientBeds`). The Hush shuts beds off, as before.
- Levels: a bed carries about as far as a Nether biome's (-54 to -57 dB, A-weighted; the Wastes -60, a storm -47).
- `SoundAssetsTest` fails if an ambient or weather event names a vanilla sound, if two biomes share a bed, or if a biome has none.

## Built (2026-12-22): the End's music

Rowen: "make a ton of ambient and biome dependent end music or maybe item/mob dependent with some looseness to it", and then: "in some cases a bit more end a bit more alone". 37 pieces of about three minutes and 21 short phrases.

- **One idea in all of it**: five notes, the First's call (1 5 4 2 1). Slow piano in the Wastes, upside down on the Inverted Shelf, on glass over the Crystal Shelf, horns where a dragon lives.
- **Some are nearly empty.** The `alone_*` and `hushed_*` pieces are a few notes, a great deal of hall and long waits. The barren biomes (Wastes, Ribbons, Obsidian Wastes, Margin, the deep) draw on them; living ones rarely do.
- **Loose, not fixed.** Every biome has a mood, every mood a weighted list of pieces, several shared with its neighbours. Chance picks, never one of the last three while another is left (`noRepeat`), and never the same piece twice running. A living domain blends its own pieces in (`domainShare`). Leave a biome and its piece plays on for 45 s, then fades. The Margin, the withered Grove and the Hushed Shoals wait longer between pieces.
- **Fights.** Two pieces for the dragon and one for the Threshold Keeper, wherever its hall is; as the boss bar, only for players who struck it. When the dragon dies its fight fades and After the Fall begins (`afterDelay`): one cello finishing the call.
- **Phrases.** Now and then a creature within 32 blocks, or what you hold or glide on, brings in a phrase of about 15 s. Phrases are written on the white notes, and the game shifts each one into the key of the piece that is playing, which steps back under it.
- Silent on purpose: the Lattice, the Dead Lattice, the Hush, a dead Breath Fen. `sound.endMusic` off gives vanilla's End music. Numbers: `sound.music` in the config.
- **Code**: `client/EndMusic` (when), `sound/MusicPicker` (which, pure), `client/EndTrack` (fades), `assets/endoverhaul/music.json` (moods, keys, phrases). A resource pack can replace any `sounds/music/*.ogg`, or music.json itself.
- **To change or add a piece**: edit `scripts/music/tracks.py`, run it with the piece's name, then with `--catalogue`, which rewrites music.json and the `music.end.*` entries of sounds.json. Never edit those by hand. `MusicTest` and the game test `theMusicBookNamesRealThings` check them. `scripts/tour.sh music` walks through it in game.
- **Instruments** are recordings, all CC0 (public domain): VSCO 2 Community Edition by Versilian Studios, and Glass and Kalimba from the FreePats project. `scripts/music/fetch.py` downloads them.
