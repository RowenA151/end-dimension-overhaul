"""The music disc "Lattice", made from maths: python3 scripts/music-synth.py <dir> lattice. The End's own music is in scripts/music/."""
import numpy as np, sys, subprocess
SR=32000
rng=np.random.default_rng(1214)
def midi(n): return 440.0*2**((n-69)/12)
def env(n, a, r):
    e=np.ones(n); a=int(a*SR); r=int(r*SR)
    if a: e[:a]=np.linspace(0,1,a)**1.5
    if r: e[-r:]*=np.linspace(1,0,r)**1.5
    return e
def strings(f, dur, a=2.5, r=3.0, bright=10, vib=0.004, det=0.003):
    n=int(dur*SR); t=np.arange(n)/SR
    out=np.zeros((n,2))
    for ch,dd in ((0,-det),(1,det)):
        ph_v=rng.uniform(0,6.28)
        fm=f*(1+dd)*(1+vib*np.sin(2*np.pi*5.1*t+ph_v))
        phase=2*np.pi*np.cumsum(fm)/SR
        s=np.zeros(n)
        for k in range(1,40):
            if f*k>4500: break
            s+=np.sin(k*phase)/k*np.exp(-k/bright)
        out[:,ch]=s
    return out*env(n,a,r)[:,None]
def reverb(x, secs=3.5, wet=0.35):
    n=int(secs*SR); t=np.arange(n)/SR
    ir=np.stack([rng.standard_normal(n),rng.standard_normal(n)],1)*np.exp(-t*6.9/secs)[:,None]
    # darken IR: simple moving average
    k=8; ir=np.cumsum(ir,0); ir[k:]=ir[k:]-ir[:-k]; ir/=k
    ir/=np.sqrt((ir**2).sum(0))
    L=len(x)+n; N=1<<(L-1).bit_length()
    y=np.stack([np.fft.irfft(np.fft.rfft(x[:,c],N)*np.fft.rfft(ir[:,c],N),N)[:L] for c in (0,1)],1)
    xx=np.vstack([x,np.zeros((n,2))])
    return xx*(1-wet)+y*wet*3
def lp(x,k):
    c=np.cumsum(x); y=c.copy(); y[k:]=c[k:]-c[:-k]; return y/k
def place(buf, sig, at):
    i=int(at*SR); j=min(len(buf),i+len(sig)); buf[i:j]+=sig[:j-i]
def norm(x, peak=0.7):
    return x/np.max(np.abs(x))*peak
def write(name, x):
    x=norm(x)
    # fade the tail
    f=int(2*SR); x[-f:]*=np.linspace(1,0,f)[:,None]
    pcm=(x*32767).astype(np.int16).tobytes()
    subprocess.run(['ffmpeg','-y','-loglevel','error','-f','s16le','-ar',str(SR),'-ac','2','-i','-','-c:a','libvorbis','-q:a','2',name],input=pcm,check=True)

def bell(f, dur=7.0, vel=1.0):
    # A glassy, inharmonic chime (amethyst struck in the void): a few partials, long ring, slow shimmer.
    n=int(dur*SR); t=np.arange(n)/SR
    s=np.zeros(n)
    for ratio,amp,dec in ((1.0,1.0,0.5),(2.01,0.45,0.9),(2.76,0.3,1.3),(4.07,0.15,2.0),(5.43,0.07,2.8)):
        s+=amp*np.sin(2*np.pi*f*ratio*t+rng.uniform(0,6))*np.exp(-t*dec)
    s*=np.minimum(1,t/0.006)*(1+0.08*np.sin(2*np.pi*0.7*t))
    rel=int(0.4*SR); s[-rel:]*=np.linspace(1,0,rel)
    pan=rng.uniform(0.35,0.65)
    return np.stack([s*(1-pan),s*pan],1)*vel*1.6

def lattice():
    # Music disc "Lattice" (~150 s): a cold pad drifting between E minor colours, glass chimes falling through it like
    # stars along the lattice's links, a low pulse of breath under all. Same voices as the domain theme, sparser.
    chords=[[40,47,52,55],[36,48,52,55],[38,45,50,57],[35,47,50,54],[40,47,52,59],[33,45,48,52],[36,43,48,55],[35,42,47,54],
            [40,47,52,55],[36,48,55,60],[38,50,53,57],[40,47,52,56]]
    D=12.0; total=D*len(chords)+8
    buf=np.zeros((int(total*SR),2))
    for i,c in enumerate(chords):
        for j,nn in enumerate(c):
            place(buf,strings(midi(nn),D+4,a=3.5,r=4.0,bright=5 if j==0 else 7,vib=0.003)*(0.8 if j==0 else 0.42),i*D)
    scale=[64,66,67,71,72,74,76,79,83,84]
    at=6.0; prev=4
    while at<total-14:
        prev=int(np.clip(prev+int(rng.integers(-3,4)),0,len(scale)-1))
        place(buf,bell(midi(scale[prev]),8,0.25+0.15*rng.random()),at)
        if rng.random()<0.35:  # a falling pair, like a link lighting
            place(buf,bell(midi(scale[max(prev-2,0)]),8,0.2),at+0.6)
        at+=float(rng.choice([1.8,2.7,3.6,5.0,6.5],p=[0.15,0.3,0.3,0.15,0.1]))
    # the cello answers twice, in the middle and near the end
    for at,nn,du in ((50,59,6),(57,57,5),(63,55,8),(110,59,5),(116,62,4),(121,64,10)):
        place(buf,strings(midi(nn),du+2,a=1.4,r=2.2,bright=9,vib=0.006)*0.4,at)
    t=np.arange(len(buf))/SR
    breath=0.22*np.sin(2*np.pi*midi(28)*t)*(0.6+0.4*np.sin(2*np.pi*t/9.0))*env(len(buf),8,10)
    buf+=breath[:,None]
    return reverb(buf,5.0,0.5)

# Music discs play from a jukebox, positioned in the world: they must be mono.
MONO={'lattice'}

def write_mono(name, x):
    x=norm(x.mean(1,keepdims=True)*np.ones((1,2)))[:,0]
    f=int(3*SR); x[-f:]*=np.linspace(1,0,f)
    pcm=(x*32767).astype(np.int16).tobytes()
    subprocess.run(['ffmpeg','-y','-loglevel','error','-f','s16le','-ar',str(SR),'-ac','1','-i','-','-c:a','libvorbis','-q:a','2',name],input=pcm,check=True)

out=sys.argv[1]
which=sys.argv[2:]
for w in which:
    x={'lattice':lattice}[w]()
    (write_mono if w in MONO else write)(f'{out}/{w}.ogg',x)
    print(w, len(x)/SR)
