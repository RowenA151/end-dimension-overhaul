# Whose eyes: "The Same Door"

Rowen, 2026-12-23: the First's voice was meant for the one video a First narrates. Scenes with just the player get the
player's own human voice, and the point of view moves between the player, the First, the End itself and small creatures
that chitter, with text. Proposal, waiting for Rowen (only scene 5 is made this way so far):

| Scene | Seen by | What we hear |
|---|---|---|
| 1 The Same Door | the traveler | human voice, muttered; the last human sounds before the End |
| 2 Far Shore | the small ones who follow | chitters with captions; the traveler answers now and then |
| 3 The Well | the First | the First's voice with captions, the one scene they tell |
| 4 Below | the traveler | human voice, whispering, afraid of the noise |
| 5 The Fall | the traveler | human voice, telling it years later at a kitchen table; the young ones only make sounds |
| 6 The Grove | the moths | chitters with captions over a sleeping traveler |
| 7 The Keeper | the traveler | human voice, short of breath; the Keeper has only its own sounds |
| 8 The Eyrie | the dragon | no words: breath, wings and heartbeat, the traveler small and far below |
| 9 The Chain Breaks | the End itself | no words: stone, chain and storm, and one line of text when the chain lets go |
| 10 The Sky | the traveler | human voice; the First only at the end, "Still here." |

## Scene 5, version 3: on hold

Rowen, 2026-12-23: the voices, the dialogue and the framing of version 2 are "not good"; then every film but the mob trailers waits until
version 1 of the mod is stable. The scene, the lines and the mix here are version 3, set up but never rendered or heard.

What was wrong, and what version 3 does:
- **Dialogue:** muttered quips about what we can already see. Now one person tells it later, plainly, in under 50 words, with nothing said where the picture is enough.
- **Voice:** one soft voice reading jokes. Now a warm northern English one (Philip); takes by Taylor and John North, with their cuts, are in the
  project files under `film-the-fall-remake-2026-12-23/version-3-unfinished/`, so Rowen can choose by ear.
- **Framing:** the traveler tiny or on the bottom edge, half frames of flat black, a camera locked to the body so nothing seemed to move, four
  near-identical side views of the flight, the Drifter's face never seen. Now each shot has its own angle and reason: up the hole, over the
  head to the lake, the face, the splash, out of the lake's underside, the light coming up from below, on its back from above, its eye, over the shoulder, and away.

Checked on stills: no rock in the way, and a first-time viewer followed the story. Their three weakest shots (opening, leaving the lake, the
fly-past) were set again after that. To pick it up: bake the world (`film/edits/fall.json`), look at the first four seconds once more (the traveler is
still small there), `python3 film/render.py r05a`, `python3 film/finish.py r05`, then watch it moving.
