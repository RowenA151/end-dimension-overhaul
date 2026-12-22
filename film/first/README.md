# How the First speak, in every video

Rowen, 2026-12-22: the First "need to speak in some audio language of notes that are eerie and get translated captions. Also their
text far less human. They are not men." This folder is that language. All the series use it, so they sound like one people.

## The sound
Rowen picked it by ear on 2026-12-22, after turning down a flute-like voice ("cutting down the high notes") and four animal ones ("lower tones in
the background they are ancient"): "I like 4 add a few slightly higher tones there".
- **Many throats.** One First sounds like several low throats singing one slow line, and a deep bowl is struck under some of the words. The notes lie between about 45 and 135 Hz.
- Only the one to six words that carry a line are sounded. The same word has the same notes every time, in every video (`LEXICON` in `speak.py`); a word that is not in the list gets its notes from its own letters.
- **No two lines alike** (Rowen: "make sure there are a ton of that variation"). For every line `WAYS` draws how it is said (all together, as a round, one throat answered by the rest, climbing, sinking, long and shuddering, muttered), never the way of the line before, along with which throats lead, how many words are sounded, the pace, the bowl, and where and how the higher tones rise. `--seed 2` draws again.
- **Each of the First has its own sound**: number of throats, size, what else stands in them (cello, bassoon, tuba, horn), and the ways it falls into most.
- **A few higher tones** (about 130 to 270 Hz), on one to three words of a line: they rise out of the low throats late and sink back. `HIGH` is how loud they are. Keep them few; the low throats stay in front.
- **Lower tones behind**, always: a bowed bass, a horn and the wash of a great gong, an octave under the voice. All of it stands in a great stone room.
- A statement comes to rest on the lowest note. A question is left hanging.
- It is made from CC0 recordings (`tone/`): throat singing (Hjaarlmarch, freesound 220058), a singing bowl (the_very_Real_Horst, 240934), a gong (benjaminharveydesign, 316642), a foghorn (mlppeace, 371290), and cello, tuba, trombone and bassoon (Versilian Studios, VSCO 2 CE). It costs nothing to make.
- In a mix, keep music and effects clearly audible under it: Rowen heard an early scene as "only the first singing". `LEVELS=1 python3 mix.py ...` prints the layers.

`python3 speak.py out.wav "We count what comes through the door." --who wellkeeper` writes one line. `--dur 3.2` fits it to a length, `--seed 2` gives another reading of it. Several texts make several lines; the caption times are printed. `--script script.json --out DIR` does a whole script and writes the times to `DIR/lines.json`.
Speakers (`SPEAKERS`): `wellkeeper`, `mourner`, `gatherer`, `keeper`, `young`. Add one by copying a line; the comment over them says what each number does.

## The captions
Set in italics, one line at a time, starting a moment after the sound. They are a translation, so they stay plain and a little wrong for a person:
1. Present tense only. Nothing is over for them, so there is no "was" and no "will".
2. "We", even for one alone. Never "I". Each of the First is "it", never he or she.
3. They rise from wells. A parent is "the one we are poured from", a sibling "the one poured after us". No mothers, no childhood, no age, no human body (knees, a heart, sleep).
4. They count where a person would say how they feel.
5. Looking at something is how they ask its name.
6. Islands are "stones". A visitor is a number, small and quick.
7. Short plain sentences. No contractions, idioms, jokes, sayings, politeness or "please". They say what is there, or give a bare order ("Stand behind stone.").
8. Not mystical either. No prophecy, no "ancient", no riddles. The strangeness is in what they notice.

And for a scene (Rowen, 2026-12-22, on the first captions: make them better):
- **They talk to each other, not to the viewer.** Two or three of them watch and get things slightly wrong, or answer beside the question. No narrator. In `script.json` a line is `["young", "It gives them a hand."]`, so each speaks in its own voice; `speak.py` takes the same.
- Two to six words. Nothing that sums up, teaches, or closes a scene neatly. If the picture shows it, leave it out.
- `mix.py` holds every line at least 5 dB over the rest between 140 and 1500 Hz (`vo_over`) and gives every scene the same gain. Rowen heard the voices vanish in a fight where they were 5 dB quieter than elsewhere and under the wind.
- Leave stretches without a word, but not much over 25 seconds: longer, and it sounds as if the voices broke. Speech goes where something is about to happen, not over the blow.

Rules 3, 5 and 6 come from the lore series' mourner. Its hands arriving before it does is that series' own; use it freely.
