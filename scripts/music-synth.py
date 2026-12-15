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

out=sys.argv[1]
which=sys.argv[2:]
for w in which:
    x={'domain':domain,'wastes':wastes,'fight':fight}[w]()
    write(f'{out}/{w}.ogg',x)
    print(w, len(x)/SR)
