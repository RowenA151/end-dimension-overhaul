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

def domain():
    # Low strings, D minor, slow chords; a cello line over them. ~110 s.
    chords=[[38,45,50,53],[34,46,50,53],[31,43,46,50],[33,45,49,52],[38,45,50,53],[29,41,45,48],[31,43,46,50],[33,45,49,52],[38,45,50,57]]
    D=12.0; total=D*len(chords)+6
    buf=np.zeros((int(total*SR),2))
    for i,c in enumerate(chords):
        for j,nn in enumerate(c):
            s=strings(midi(nn), D+3.5, a=3.0, r=3.5, bright=6 if j==0 else 8)*(0.9 if j==0 else 0.55)
            place(buf,s,i*D)
    mel=[(14,62,5),(20,60,4),(26,58,6),(38,57,5),(44,58,3),(48,60,6),(62,62,5),(68,65,4),(73,64,7),(86,62,5),(92,60,4),(97,62,9)]
    for at,nn,du in mel:
        place(buf,strings(midi(nn),du+2,a=1.2,r=2.0,bright=9,vib=0.006)*0.45,at)
    # sub drone, very quiet
    t=np.arange(len(buf))/SR
    drone=0.25*np.sin(2*np.pi*midi(26)*t)*env(len(buf),6,8)
    buf+=drone[:,None]
    return reverb(buf,4.0,0.4)

def piano_note(f, dur=6.0, vel=1.0):
    n=int(dur*SR); t=np.arange(n)/SR; B=0.0004
    s=np.zeros(n)
    for k in range(1,14):
        fk=f*k*np.sqrt(1+B*k*k)
        if fk>9000: break
        dec=np.exp(-t*(0.6+0.35*k)*(f/260)**0.3)
        s+=np.sin(2*np.pi*fk*t+rng.uniform(0,6))*dec*(1/k**1.3)
    att=np.minimum(1,t/0.004)
    hammer=lp(rng.standard_normal(n),24)*np.exp(-t*90)*0.03
    s=(s*att+hammer)*vel
    rel=int(0.3*SR); s[-rel:]*=np.linspace(1,0,rel)
    return np.stack([s*(0.9+0.1*np.sign(f-300)),s*(1.0-0.1*np.sign(f-300))],1)

def wastes():
    # Very sparse piano, D minor pentatonic, long silences. ~95 s.
    scale=[50,53,55,57,60,62,65,67,69,72,74]
    total=95; buf=np.zeros((int(total*SR),2))
    at=1.0; prev=5
    while at<total-10:
        step=int(rng.integers(-2,3)); prev=int(np.clip(prev+step,0,len(scale)-1))
        place(buf,piano_note(midi(scale[prev]),7,0.5+0.3*rng.random()),at)
        if rng.random()<0.3: place(buf,piano_note(midi(scale[prev]-12),8,0.35),at)
        if rng.random()<0.25:
            at+=0.45; place(buf,piano_note(midi(scale[min(prev+2,len(scale)-1)]),6,0.4),at)
        at+=float(rng.choice([2.2,3.1,4.4,5.5,7.0],p=[0.2,0.3,0.25,0.15,0.1]))
    return reverb(buf,5.0,0.55)

def drum(f0=70, dur=1.2, vel=1.0):
    n=int(dur*SR); t=np.arange(n)/SR
    f=f0*(1+1.5*np.exp(-t*30)); ph=2*np.pi*np.cumsum(f)/SR
    s=np.sin(ph)*np.exp(-t*5)+lp(rng.standard_normal(n),12)*np.exp(-t*40)*0.12
    return np.stack([s,s],1)*vel

def fight():
    # 6/8 at 132 bpm (eighths): low string ostinato on D, drums, brass-like stabs. ~70 s.
    e=60/132/2*2  # one eighth = 0.227 s
    e=60/132/2
    bars=40; total=bars*6*e+5; buf=np.zeros((int(total*SR),2))
    roots=[38,38,34,36]*10
    pat=[1,0,1,1,0,1]
    for b in range(bars):
        r=roots[b]
        for i,on in enumerate(pat):
            at=(b*6+i)*e
            if on: place(buf,strings(midi(r),e*1.4,a=0.01,r=0.12,bright=12,vib=0.0)*0.6,at)
            if on: place(buf,strings(midi(r+12),e*1.4,a=0.01,r=0.12,bright=10,vib=0.0)*0.3,at)
        if b>=4:
            place(buf,drum(55,1.2,1.0),b*6*e)
            place(buf,drum(80,0.8,0.6),(b*6+3)*e)
            if b%2: place(buf,drum(95,0.6,0.4),(b*6+5)*e)
        if b>=8 and b%4==0:
            ch=[r+24,r+31,r+27 if r==38 else r+28]
            for nn in ch: place(buf,strings(midi(nn),6*e*3,a=0.25,r=1.0,bright=14,vib=0.005)*0.35,b*6*e)
        if b>=20 and b%2==0:
            place(buf,strings(midi(r+36),6*e*2,a=0.6,r=0.8,bright=8,vib=0.007)*0.3,b*6*e)
    return reverb(buf,2.2,0.25)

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

def call(f0, dur, vel):
    # a far cry: a soft horn sliding up, then down past where it began, with wind in it
    n=int(dur*SR); t=np.arange(n)/SR; u=t/dur
    f=f0*2**((np.interp(u,[0,0.25,0.6,1],[-2,3,2,-5]))/12)
    ph=2*np.pi*np.cumsum(f)/SR
    s=sum(np.sin(k*ph)*a for k,a in ((1,1),(2,0.45),(3,0.2),(4,0.08)))+lp(rng.standard_normal(n),20)*0.5
    s*=np.sin(np.pi*u)**1.6*vel
    pan=rng.uniform(0.25,0.75)
    return np.stack([s*(1-pan),s*pan],1)*1.6

def sky():
    # The sky biomes (~130 s): high, wide strings in D lydian that rarely settle, thin air under them, a few glass notes,
    # and far cries answering one another: the dragons'.
    chords=[[50,62,69,76],[52,64,68,74],[50,61,66,73],[47,62,66,73],[43,62,66,74],[45,61,64,71],[50,62,68,76],[43,59,66,73],[50,62,69,78]]
    D=13.5; total=D*len(chords)+9
    buf=np.zeros((int(total*SR),2))
    for i,c in enumerate(chords):
        for j,nn in enumerate(c):
            place(buf,strings(midi(nn),D+5,a=4.5,r=5.0,bright=7 if j==0 else 5,vib=0.003,det=0.004)*(0.6 if j==0 else 0.4),i*D)
    for at,nn,du in ((20,81,5),(27,80,4),(33,78,8),(61,83,4),(67,81,5),(74,76,9),(101,81,4),(107,85,5),(113,81,9)):
        place(buf,strings(midi(nn),du+3,a=1.8,r=3.0,bright=4,vib=0.005)*0.3,at)
    for at,nn in ((9,86),(14.5,81),(41,88),(46,85),(54,81),(83,90),(88,86),(95.5,81),(118,86)):
        place(buf,bell(midi(nn),8,0.2),at)
    for at,f,v in ((48,196,0.5),(52.5,165,0.35),(90,220,0.4),(94,147,0.5)):
        place(buf,call(f,3.6,v),at)
    n=len(buf); t=np.arange(n)/SR
    air=np.stack([lp(lp(rng.standard_normal(n),48),24),lp(lp(rng.standard_normal(n),48),24)],1) # soft: no hiss
    print('strings', np.sqrt((buf**2).mean()), 'air', 0.35*np.sqrt((air**2).mean()))
    buf+=air*(0.35+0.3*np.sin(2*np.pi*t/17.0))[:,None]*env(n,8,10)[:,None]
    return reverb(buf,6.0,0.5)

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
    x={'domain':domain,'wastes':wastes,'fight':fight,'lattice':lattice,'sky':sky}[w]()
    (write_mono if w in MONO else write)(f'{out}/{w}.ogg',x)
    print(w, len(x)/SR)
