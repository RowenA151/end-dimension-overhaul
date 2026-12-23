#!/usr/bin/env python3
"""Makes the book's films about equally loud (SOUND_LEVEL in book/more/places.js, used by book/more/trailers.js).

  node scripts/book-loudness.js /tmp/log.json && python3 scripts/book-loudness.py /tmp/log.json

Every film is mixed the way the page mixes it and measured (EBU R 128). Its own sounds are then raised or lowered until the
film comes out at TARGET, by a factor between LOW and HIGH; the air of the place is as loud in every film. Needs numpy, ffmpeg.
"""
import base64, json, pathlib, re, subprocess, sys
import numpy as np

BOOK = pathlib.Path(__file__).resolve().parent.parent / 'book'
RATE, TARGET, LOW, HIGH = 44100, -23, .45, 2.8
CUE, AIR = .8, 1.6  # as in play() and breathe()


def pcm(data):
    out = subprocess.run(['ffmpeg', '-v', 'error', '-i', '-', '-f', 'f32le', '-ac', '1', '-ar', str(RATE), '-'],
                         input=base64.b64decode(data), capture_output=True, check=True).stdout
    return np.frombuffer(out, np.float32)


def loudness(x):
    err = subprocess.run(['ffmpeg', '-hide_banner', '-f', 'f32le', '-ac', '1', '-ar', str(RATE), '-i', '-', '-af',
                          'ebur128=framelog=quiet', '-f', 'null', '-'], input=x.tobytes(), capture_output=True).stderr.decode()
    return float(re.findall(r'I:\s+(-?[\d.]+) LUFS', err)[-1])


def main(path):
    sounds = json.loads((BOOK / 'sounds.json').read_text()) | json.loads((BOOK / 'voices.json').read_text())
    beds, bank, levels = json.loads((BOOK / 'beds.json').read_text()), {}, {}
    for film, o in sorted(json.loads(pathlib.Path(path).read_text()).items()):
        n = int(o['D']*RATE)
        air, cues = np.zeros(n, np.float32), np.zeros(n, np.float32)
        spans = o['air'] + [[o['D'], None]]
        for (t, bed), (end, _) in zip(spans, spans[1:]):
            if bed not in bank:
                bank[bed] = pcm(beds[bed]['d'])
            i, j = int(t*RATE), min(n, int(end*RATE))
            air[i:j] = np.resize(bank[bed], j - i)*AIR
        for t, name, vol, rate in o['log']:
            if name not in sounds:
                print(film, 'has no sound', name)
                continue
            if name not in bank:
                bank[name] = pcm(sounds[name])
            y, i = bank[name], int(t*RATE)
            if rate != 1:
                y = np.interp(np.arange(0, len(y) - 1, rate), np.arange(len(y)), y)
            y = y[:max(0, n - i)]
            cues[i:i + len(y)] += (y*vol*CUE).astype(np.float32)
        low, high = LOW, HIGH
        if loudness(air + cues*high) < TARGET:
            low = high
        elif loudness(air + cues*low) > TARGET:
            high = low
        for _ in range(5):
            mid = (low*high)**.5
            low, high = (mid, high) if loudness(air + cues*mid) < TARGET else (low, mid)
        levels[film] = round((low*high)**.5, 2)
        print(f'{film:20} was {loudness(air/AIR*.8 + cues):6.1f}  now {loudness(air + cues*levels[film]):6.1f}  x{levels[film]}  peak {np.abs(air + cues*levels[film]).max():.2f}')
    s = (BOOK / 'more/places.js').read_text()
    old = re.search(r'window\.SOUND_LEVEL = (\{.*?\});', s)
    kept = {a or b: float(v) for a, b, v in re.findall(r"(?:'([^']+)'|(\w+)):([\d.]+)", old[1])}
    text = ', '.join(f"'{k}':{v:g}" for k, v in sorted((kept | levels).items()))
    (BOOK / 'more/places.js').write_text(s[:old.start(1)] + '{' + text + '}' + s[old.end(1):])


main(sys.argv[1])
