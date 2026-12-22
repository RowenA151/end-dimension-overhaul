# How the First speak, in every video

Rowen, 2026-12-22: the First "need to speak in some audio language of notes that are eerie and get translated captions. Also their
text far less human. They are not men." This folder is that language. All the series use it, so they sound like one people.

## The sound
A First has two throats and uses both at once.
- The **high throat** says the words. Each word is a small figure of notes, and the same word has the same notes every time, in every video (`LEXICON` in `speak.py`). A word that is not in the list gets its notes from its own letters. Shared words worth hearing again belong in the list.
- The **low throat** holds one note for each clause: what the sentence is about. It comes in late and lets go last.
- The notes sit on our scale except the third and the seventh, which are a quarter tone off. "First" is the five notes that run through the End's music (1 5 4 2 1). A clause ends on a held note that sinks a quarter tone; a question lifts instead.
- It is made from CC0 recordings (`tone/`): a flute and a bowed contrabass (VSCO 2 CE), a struck glass (FreePats), whispers (geoneo0, freesound 193812). Two moving resonances go over them, as a mouth does over a vowel. No human voice says a line, and it costs no credits.

`python3 speak.py out.wav "We count what comes through the door." --who wellkeeper` writes one line. `--dur 3.2` fits it to a length, `--seed 2` gives another reading of it. Several texts make several lines; the caption times are printed. `--script script.json --out DIR` does a whole script and writes the times to `DIR/lines.json`.
Speakers (`SPEAKERS`): `wellkeeper`, `mourner`, `gatherer`, `keeper`, `young`. Add one by copying a line; `hz`, `body`, `breath`, `pace` and `glass` change it most.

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

Rules 3, 5 and 6 come from the lore series' mourner. Its hands arriving before it does is that series' own; use it freely.
