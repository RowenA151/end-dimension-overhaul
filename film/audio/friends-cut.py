#!/usr/bin/env python3
"""Cut the friends' takes into lines: python3 audio/friends-cut.py takes/dir. TAKES says what is said when in each take (seconds).
Writes friends/<line>.mp3 and friends/lines.json: who, words, length and how open the mouth is, 24 times a second."""
import json, os, subprocess, sys
import numpy as np
D = os.path.dirname(os.path.abspath(__file__)) + '/friends/'; SRC = sys.argv[1]; SR = 24000
TAKES = {
 'b1': [('bett', 'b_sheep', 'You owe me a sheep.', .2, 1.62), ('bett', 'b_bet', 'It was a whole bet, Hob.', 2.86, 4.66), ('bett', 'b_boat', "Where's the boat money, Corrie?", 5.6, 7.26), ('bett', 'b_doing', "What's it doing that for?", 8.12, 9.47), ('bett', 'b_there', "So what's over there, then?", 10.28, 11.58), ('bett', 'b_nothere', "You're not even here, Tuck.", 12.36, 14.0), ('bett', 'b_gohome', 'Go home, Tuck!', 14.6, 16.16), ('bett', 'b_sandwich', 'What kind of sandwiches?', 16.8, 19.12)],
 'h1': [('hob', 'h_half', 'I owe you half a sheep.', .05, 1.7), ('hob', 'h_map', "Oh no. She's got the map out.", 2.2, 4.83), ('hob', 'h_thatsit', "That's it? That's the boat?", 5.66, 7.76), ('hob', 'h_look', "I don't like how it's looking at me.", 8.68, 10.8), ('hob', 'h_two', "Two days, Mum. Three if Corrie's reading the map.", 11.58, 14.5), ('hob', 'h_tell', "I'll tell them on the way.", 15.24, 16.77), ('hob', 'h_come', 'He can come.', 17.4, 18.38), ('hob', 'h_listen', "Corrie, listen. There's something I ought to have said.", 19.1, 22.53), ('hob', 'h_keep', "It'll keep.", 23.32, 24.16)],
 'c1': [('corrie', 'c_diff', "It's a different map.", .05, 1.52), ('corrie', 'c_trader', 'So, there was this trader.', 2.24, 5.3), ('corrie', 'c_watch', 'Just watch it a minute.', 5.76, 7.08), ('corrie', 'c_same', "It always goes the same way. I've tried it in every room in the house.", 7.6, 12.26), ('corrie', 'c_stops', "I don't know. The map stops before that.", 12.76, 15.76), ('corrie', 'c_dip', 'There! Did you see it dip? Come on!', 16.28, 19.04)],
 't1': [('tuck', 't_well', "I'm coming as well.", 0, 1.3), ('tuck', 't_brought', "I've brought sandwiches!", 2.86, 4.5), ('tuck', 't_cheese', "Cheese. And one that's just butter.", 5.44, 8.12), ('tuck', 't_wait', 'Wait for me!', 9.28, 10.32)],
 'm1': [('mother', 'm_long', 'How long, this time?', .05, 1.76), ('mother', 'm_wren', 'Our Wren said three days.', 2.68, 4.72), ('mother', 'm_told', 'And have you told them? About the forge?', 5.5, 7.92), ('mother', 'm_hammer', 'Take the good hammer. And bring it back.', 8.7, 11.12)],
 'b2': [('bett', 'b_lambs', 'Corrie. That was two years of lambs.', .05, 3.32), ('bett', 'b_loads', "You told us you'd been up here loads of times.", 4.06, 6.88)],
 'c2': [('corrie', 'c_iknow', 'I know it was.', .05, 1.6), ('corrie', 'c_never', "I've never seen it from up here.", 2.32, 4.62), ('corrie', 'c_told', 'I know what I told you.', 5.48, 7.44)],
}
os.makedirs(D, exist_ok=True); P = D + 'lines.json'; L = json.load(open(P)) if os.path.exists(P) else {}
for take, lines in TAKES.items():
    f = f'{SRC}/{take}.mp3'
    if not os.path.exists(f): continue
    for who, k, text, a, b in lines:
        n = b - a; pitch = ',rubberband=pitch=1.09:formant=shifted' if who == 'tuck' else ''
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-ss', str(a), '-t', str(n), '-i', f, '-af', f'highpass=f=70{pitch},loudnorm=I=-19:TP=-2:LRA=11,afade=t=in:d=0.03,afade=t=out:st={n-.12}:d=0.12', '-ar', '44100', '-b:a', '160k', f'{D}{k}.mp3'], check=True)
        x = np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{D}{k}.mp3', '-ac', '1', '-ar', str(SR), '-f', 'f32le', '-'], capture_output=True, check=True).stdout, 'f4'); w = SR//24
        e = np.array([np.sqrt((x[i*w:(i+1)*w]**2).mean()) for i in range(len(x)//w)]); e = np.clip((e/np.percentile(e, 92) - .12)/.88, 0, 1)
        L[k] = {'who': who, 'text': text, 'dur': round(len(x)/SR, 2), 'mouth': [round(float(v), 2) for v in e]}; print(k, L[k]['dur'], 'peak rms', round(float(np.abs(x).max()), 2))
json.dump(L, open(P, 'w'), separators=(',', ':'))
