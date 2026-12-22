"""Reads a gzipped NBT file (a structure template) into plain dicts and lists."""
import gzip, struct
def load(p):
    d=gzip.open(p).read(); o=[0]
    def rd(f):
        s=struct.calcsize('>'+f); v=struct.unpack_from('>'+f,d,o[0])[0]; o[0]+=s; return v
    def st(): n=rd('H'); s=d[o[0]:o[0]+n]; o[0]+=n; return s.decode('utf8','replace')
    def pl(t):
        if t==1:return rd('b')
        if t==2:return rd('h')
        if t==3:return rd('i')
        if t==4:return rd('q')
        if t==5:return rd('f')
        if t==6:return rd('d')
        if t==7: n=rd('i'); o[0]+=n; return None
        if t==8:return st()
        if t==9: q=rd('b'); return [pl(q) for _ in range(rd('i'))]
        if t==10:
            r={}
            while True:
                q=rd('b')
                if q==0:return r
                k=st(); r[k]=pl(q)
        if t==11: return [rd('i') for _ in range(rd('i'))]
        if t==12: return [rd('q') for _ in range(rd('i'))]
    rd('b'); st(); return pl(10)
