#!/usr/bin/env python3
"""python3 cut.py s2 .16-5.7 6.54-12.1 ...  cuts vo/s2.mp3 into s2a.mp3, s2b.mp3, ..."""
import os, subprocess, sys
d = os.path.dirname(os.path.abspath(__file__)) + '/vo/'; n = sys.argv[1]
for k, r in enumerate(sys.argv[2:]):
    a, b = map(float, r.split('-')); a = max(0, a-.08); L = b+.22-a
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-ss', str(a), '-t', str(L), '-i', f'{d}{n}.mp3', '-af', f'afade=t=in:d=0.04,afade=t=out:st={L-.15}:d=0.15', '-b:a', '160k', f'{d}{n}{"abcdefghijklmnop"[k]}.mp3'], check=True); print(n+"abcdefghijklmnop"[k], round(L, 2))
