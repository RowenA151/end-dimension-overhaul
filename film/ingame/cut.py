"""Joins the director's pictures of "The Fall" and gives them the film's sound: OUT=dir python3 film/ingame/cut.py PICTURES FPS OUT.mp4
Every picture is used in order (the shots overlap a little in scene time, so the cut runs 27.1 s), but for the first third of a second, where a trunk fills the picture."""
import glob, json, os, subprocess, sys

pics, fps, out = sys.argv[1], sys.argv[2], sys.argv[3]
here = os.path.dirname(os.path.abspath(__file__))
work = os.environ.setdefault('OUT', '/tmp/film')
os.makedirs(work, exist_ok=True)
files = sorted(glob.glob(f'{pics}/s*.jpg'))[round(float(fps) / 3):]
with open(f'{work}/g05.txt', 'w') as f:
    for p in files: f.write(f"file '{os.path.abspath(p)}'\nduration {1 / float(fps):.6f}\n")
# the run on the shaded rim (shot 0) and the lake's inside (shot 5) are lifted: shader packs keep both near black
def lift(shot, how):
    t = [i / float(fps) for i, p in enumerate(files) if f'/s{shot:02d}_' in p]
    return f"eq={how}:enable='between(t,{t[0] - .001:.3f},{t[-1] + .001:.3f})'," if t else ''
# cropped to the film's own shape (1280x576), so it can stand beside the other scenes
subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'concat', '-safe', '0', '-i', f'{work}/g05.txt', '-vf', lift(0, 'gamma=1.3:saturation=1.05') + lift(5, 'gamma=1.35:contrast=1.06:saturation=1.1') + 'crop=iw:trunc(iw*0.45/2)*2,scale=1920:864:flags=lanczos,fps=24,format=yuv420p',
                '-c:v', 'libx264', '-crf', '12', '-preset', 'veryfast', f'{work}/g05.mp4'], check=True)
# what is heard, in the cut's own time
cues = [[.12 + i * .285, 'fx/step', .5, 1] for i in range(7)]
cues += [[2.0, 'fx/whoosh', .6, 1], [8.32, 'fx/plunge', 1, 1], [12.3, 'void_drifter/splash', .8, 1], [13.2, 'void_drifter/leap', .9, 1], [13.45, 'fx/land', .35, 1],
         [16.1, 'void_drifter/ambient', .8, 1], [19.9, 'void_drifter/splash', .5, .9], [22.9, 'void_drifter/ambient', .7, .94], [25, 'void_drifter/breath', .7, 1]]
cues = [[max(0, t - .33), *c] for t, *c in cues]
json.dump(cues, open(f'{work}/g05.json', 'w'))
subprocess.run([sys.executable, f'{here}/../finish.py', 'g05', out], check=True)
