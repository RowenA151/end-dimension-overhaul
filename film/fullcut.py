#!/usr/bin/env python3
"""The end credits, then every finished scene in one film: python3 fullcut.py [out.mp4]   Needs s01..s10.final.mp4 in $OUT"""
import os, subprocess, sys
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.environ.get('OUT', '/tmp/film'); MUSIC = os.environ.get('MUSIC', '/mnt/project-files/end-music-2026-12-22/film/'); o = sys.argv[1] if len(sys.argv) > 1 and sys.argv[1][0] != '-' else f'{OUT}/film.mp4'
CARDS = [('THE SAME DOOR', 'a film from the End', 5), ('End Dimension Overhaul', 'the mod whose creatures, blocks and places these are', 5),
    ('Movement', 'Fresh Moves by IthanMendoza (CC BY-NC-SA 4.0)\\NFresh Animations by FreshLX', 6),
    ('The First', 'speak from recordings of throat singing (Hjaarlmarch), a singing bowl (the_very_Real_Horst),\\Na gong (benjaminharveydesign), a foghorn (mlppeace) and low instruments (Versilian Studios), all CC0', 7),
    ('Music and sound', 'played on the CC0 instruments of Versilian Studios and FreePats\\Ncreatures from CC0 recordings on freesound.org, other effects made with ElevenLabs', 7),
    ('', 'Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.', 5)]
def credits(f):
    t = 1.; T = lambda s: f'0:{int(s//60):02d}:{s%60:05.2f}'; a = open(f'{HERE}/finish.py').read().split("ass = '''")[1].split("'''")[0].replace('Garamond,66,', 'Garamond,46,').replace('100,100,20,0', '100,100,5,0')
    for h, s, d in CARDS:
        if h: a += f'Dialogue: 1,{T(t)},{T(t+d)},T,,0,0,0,,{{\\pos(640,240)\\fad(900,700)}}{h}\n'
        a += f'Dialogue: 1,{T(t+.3)},{T(t+d)},S,,0,0,0,,{{\\pos(640,{325 if h else 288})\\fad(900,700)\\fsp1}}{s}\n'; t += d + .4
    open(f'{OUT}/credits.ass', 'w').write(a); L = t + 1
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'lavfi', '-i', f'color=c=0x050a10:s=1280x576:r=24:d={L}', '-i', MUSIC + 'sky_loose_stars.flac', '-vf', f'ass={OUT}/credits.ass:fontsdir={HERE}/fonts', '-af', f'loudnorm=I=-22:TP=-2,afade=t=in:d=2,afade=t=out:st={L-4}:d=4,aresample=44100', '-ac', '2', '-c:v', 'libx264', '-preset', 'medium', '-crf', '19', '-pix_fmt', 'yuv420p', '-c:a', 'aac', '-b:a', '192k', '-t', str(L), f], check=True)
credits(f'{OUT}/credits.mp4'); open(f'{OUT}/film.list', 'w').write(''.join(f"file '{OUT}/{s}'\n" for s in [f's{i:02d}.final.mp4' for i in range(1, 11)] + ['credits.mp4']))
if '--credits' not in sys.argv: subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'concat', '-safe', '0', '-i', f'{OUT}/film.list', '-c', 'copy', '-movflags', '+faststart', o], check=True); print(o, os.path.getsize(o)//1024, 'KB')
