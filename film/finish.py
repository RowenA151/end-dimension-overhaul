#!/usr/bin/env python3
"""Join a scene's clips, mix its sound, set captions and titles: python3 finish.py s01 [out.mp4]"""
import json, os, re, subprocess, sys
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.environ.get('OUT', '/tmp/film'); s = sys.argv[1]; o = sys.argv[2] if len(sys.argv) > 2 else f'{OUT}/{s}.final.mp4'
M = json.load(open(f'{HERE}/mixes/{s}.json')); T = lambda t: f'{int(t//3600)}:{int(t%3600//60):02d}:{t%60:05.2f}'
ass = '''[Script Info]
PlayResX: 1280
PlayResY: 576
ScaledBorderAndShadow: yes
[V4+ Styles]
Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding
Style: C,Cormorant Garamond,29,&H00F4F2EA,&H0,&H90201408,&H80100A04,-1,-1,0,0,100,100,.4,0,1,1.8,1.4,2,120,120,26,1
Style: F,Cormorant Garamond,29,&H00F4F2EA,&H0,&H90201408,&H80100A04,-1,0,0,0,100,100,.4,0,1,1.8,1.4,2,120,120,26,1
Style: K,Cormorant Garamond,17,&H20F0F2E8,&H0,&H90201408,&H80100A04,-1,0,0,0,100,100,.3,0,1,1.2,.8,8,40,40,14,1
Style: T,Cormorant Garamond,66,&H00FFFFFF,&H0,&HA0403018,&H60201408,-1,0,0,0,100,100,20,0,1,0,2,5,40,40,40,1
Style: S,Cormorant Garamond,27,&H00F0F2E8,&H0,&HA0403018,&H60201408,0,-1,0,0,100,100,3,0,1,0,1.5,5,40,40,40,1
[Events]
Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
'''
VL = json.load(open(f'{HERE}/audio/vo/lines.json'))
# lines the friends say in the scene itself (friends.js)
FL = f'{HERE}/audio/friends/lines.json'; FL = json.load(open(FL)) if os.path.exists(FL) else {}
said = sorted([c['at'] + t - c.get('from', 0), FL[n[3:]]] for c in M['clips'] for t, n, *_ in json.load(open(f"{OUT}/{c['id']}.json")) if n.startswith('vo/') and c.get('from', 0) <= t < c.get('from', 0) + c['len'])
# a long line is shown in two halves, cut after a sentence or a comma near its middle
def halves(a, l):
    t, d = l['text'], l['dur']; q = [m.end() for m in re.finditer(r'[.,?!]+ ', t)] if len(t) > 62 else []
    if not q: return [(a, d, t)]
    k = min(q, key=lambda v: abs(v - len(t)/2)); f = d*k/len(t); return [(a, f - .25, t[:k].strip()), (a + f, d - f, t[k:])]
said = [h for a, l in said for h in halves(a, l)]
for i, (a, d, t) in enumerate(said): b = a + d + .25; b = min(b, max(said[i+1][0] - .02, a + d)) if i+1 < len(said) else b; ass += f"Dialogue: 0,{T(a)},{T(b)},F,,0,0,0,,{{\\fad(80,120)}}{t}\n"
# a person's words stand upright (a line kept as {"human": [...]}, see audio/say.py); the First's and the creatures' are translated, in italics
def lines(n): v = VL[n]; return [(*l, 'F') for l in v['human']] if isinstance(v, dict) else [(*l, 'C') for l in v]
for a, b, t, k in [(*c, 'C') for c in M.get('caps') or []] or [(at+a, at+b, t, k) for n, at, *_ in M.get('vo', []) for a, b, t, k in lines(n)]: ass += f'Dialogue: 0,{T(a+(.25 if k == "C" else 0))},{T(b+.4)},{k},,0,0,0,,{{\\fad({180 if k == "C" else 80},260)}}{t}\n'
for a, b, t, *u in M.get('titles', []):
    ass += f'Dialogue: 1,{T(a)},{T(b)},T,,0,0,0,,{{\\pos(640,250)\\fad(1100,900)}}{t}\n'
    if u: ass += f'Dialogue: 1,{T(a+.9)},{T(b)},S,,0,0,0,,{{\\pos(640,312)\\fad(1000,900)}}{u[0]}\n'
    if len(u) > 1: ass += f'Dialogue: 1,{T(a+1.6)},{T(b)},S,,0,0,0,,{{\\pos(640,548)\\fs19\\fsp1\\bord2\\3c&H201408&\\fad(900,900)}}{u[1]}\n'  # credits
if M.get('credit'): a, b, t = M['credit']; ass += f'Dialogue: 1,{T(a)},{T(b)},K,,0,0,0,,{{\\fad(400,500)}}{t}\n'
open(f'{OUT}/{s}.ass', 'w').write(ass)
clips = [a for c in M['clips'] for a in ('-ss', str(c.get('from', 0)), '-t', str(c['len']), '-i', f"{OUT}/{c['id']}.mp4")]; n = len(M['clips'])
subprocess.run([sys.executable, f'{HERE}/' + ('talk.py' if any('room' in c for c in M['clips']) else 'mix.py'), f'{HERE}/mixes/{s}.json', f'{OUT}/{s}.wav'], check=True)
subprocess.run(['ffmpeg', '-v', 'error', '-y', *clips, '-i', f'{OUT}/{s}.wav', '-filter_complex', ''.join(f'[{i}:v]' for i in range(n)) + f"concat=n={n}:v=1,setpts=N/24/TB,fps=24,ass={OUT}/{s}.ass:fontsdir={HERE}/fonts[v]", '-map', '[v]', '-map', f'{n}:a', '-c:v', 'libx264', '-preset', 'medium', '-crf', os.environ.get('CRF', '19'), '-pix_fmt', 'yuv420p', '-c:a', 'aac', '-b:a', '192k', '-movflags', '+faststart', '-t', str(M['dur']), o], check=True)
print(o, os.path.getsize(o)//1024, 'KB')
