"""Convert the mod's GeckoLib creature files into the design book's model data.

Usage: python3 scripts/book-creatures.py <src> book/creatures
<src> holds one folder per creature id (e.g. threshold-keeper/) with its .geo.json, .animation.json and texture .png.
Writes creatures/<id>.js (bones, cubes and keyframes in Blockbench space, which the book's viewer in world.js draws),
creatures/<id>.png and creatures/index.js (window.MOBS: animation names, lengths and counts per creature).
Geo to Blockbench: pivot and cube x are mirrored; rotations negate x and y; positions negate x; up/down UVs flip.
"""
import json,glob,os,sys
from PIL import Image
src,dst=sys.argv[1],sys.argv[2]
def r(x,n=3):
    v=round(float(x),n); return int(v) if v==int(v) else v
man={}
for d in sorted(os.listdir(src)):
    gp=glob.glob(f'{src}/{d}/*.geo.json')[0]; ap=glob.glob(f'{src}/{d}/*.animation.json')[0]; tp=glob.glob(f'{src}/{d}/*.png')[0]
    G=json.load(open(gp))['minecraft:geometry'][0]; W,H=G['description']['texture_width'],G['description']['texture_height']
    im=Image.open(tp).convert('RGBA'); px=im.load(); kx,ky=im.width/W,im.height/H
    bones=[];els=[]
    for b in G['bones']:
        p=b.get('pivot',[0,0,0]); ro=b.get('rotation',[0,0,0])
        bones.append({'n':b['name'],'p':b.get('parent'),'o':[r(-p[0]),r(p[1]),r(p[2])],'r':[r(-ro[0]),r(-ro[1]),r(ro[2])]})
        for c in b.get('cubes',[]):
            o,s=c['origin'],c['size']; f=[-(o[0]+s[0]),o[1],o[2]]; t=[f[0]+s[0],f[1]+s[1],f[2]+s[2]]
            cp=c.get('pivot'); cr=c.get('rotation',[0,0,0])
            eo=[-cp[0],cp[1],cp[2]] if cp else [(f[i]+t[i])/2 for i in range(3)]
            uv=c['uv']
            if isinstance(uv,list):
                u,v=uv; w,h,dd=[int(x+1e-7) for x in s]
                faces=[[u,v+dd,u+dd,v+dd+h],[u+dd+w,v+dd,u+2*dd+w,v+dd+h],[u+dd+w,v+dd,u+dd,v],[u+dd+2*w,v,u+dd+w,v+dd],[u+2*dd+w,v+dd,u+2*dd+2*w,v+dd+h],[u+dd,v+dd,u+dd+w,v+dd+h]]
                if c.get('mirror'):
                    faces=[faces[1],faces[0]]+faces[2:]; faces=[[q[2],q[1],q[0],q[3]] for q in faces]
            else:
                faces=[]
                for nm in ['east','west','up','down','south','north']:
                    q=uv.get(nm)
                    if not q: faces.append(None); continue
                    (a,bq),(us,vs)=q['uv'],q['uv_size']
                    faces.append([a+us,bq+vs,a,bq] if nm in('up','down') else [a,bq,a+us,bq+vs])
            tr=0
            for q in faces:
                if not q: continue
                cx=int((q[0]+q[2])/2*kx); cy=int((q[1]+q[3])/2*ky)
                if px[min(cx,im.width-1),min(cy,im.height-1)][3]<250: tr=1
            e={'b':b['name'],'f':[r(x) for x in f],'t':[r(x) for x in t],'o':[r(x) for x in eo],'u':[[r(x) for x in q] if q else None for q in faces]}
            if c.get('inflate'): e['i']=r(c['inflate'])
            if any(cr): e['r']=[r(-cr[0]),r(-cr[1]),r(cr[2])]
            if tr: e['tr']=1
            els.append(e)
    A=json.load(open(ap))['animations']; anims=[]; have={b['n'] for b in bones}
    for name,a in A.items():
        bs=[]
        for bn,b in a.get('bones',{}).items():
            if bn not in have: continue  # a part only another body of these clips has (the giant Puffwisp's ribs)
            ch={}
            for c,spec in b.items():
                sg=(lambda v:[-v[0],-v[1],v[2]]) if c=='rotation' else (lambda v:[-v[0],v[1],v[2]]) if c=='position' else (lambda v:v)
                def V(v):
                    if isinstance(v,(int,float)): v=[v,v,v]
                    return [r(x,2) for x in sg([float(x) for x in v])]  # a hundredth of a degree or pixel: a version of the book holds only 256 MiB
                if isinstance(spec,list) or isinstance(spec,(int,float)): ch[c]=[[0,V(spec),0]]
                elif 'vector' in spec: ch[c]=[[0,V(spec['vector']),0]]
                else:
                    ks=[]
                    for t,k in sorted(spec.items(),key=lambda kv:float(kv[0])):
                        if isinstance(k,dict):
                            v=k.get('post',k.get('pre',k.get('vector')))
                            if isinstance(v,dict): v=v['vector']
                            m={'catmullrom':0,'step':2}.get(k.get('lerp_mode'),1)
                        else: v=k;m=1
                        ks.append([r(t,4),V(v),m])
                    ch[c]=ks
            bs.append({'n':bn,'ch':ch})
        ln=a.get('animation_length') or max([k[0] for b in bs for c in b['ch'].values() for k in c]+[1])
        lp=a.get('loop'); lp='loop' if lp is True else 'hold' if lp=='hold_on_last_frame' else 'once'
        anims.append({'n':name.split('.')[-1],'len':r(ln,4),'loop':lp,'bones':bs})
    D={'tw':W,'th':H,'bones':bones,'els':els,'anims':anims}
    open(f'{dst}/{d}.js','w').write(f"(window.MOBD||(window.MOBD={{}}))[{json.dumps(d)}]="+json.dumps(D,separators=(',',':'))+';\n')
    im0=Image.open(tp); im0.save(f'{dst}/{d}.png')
    man[d]={'anims':[(a['n'],a['len'],a['loop']) for a in anims],'cubes':len(els),'bones':len(bones),'tex':[im.width,im.height]}
open(f'{dst}/index.js','w').write('// Generated by scripts/book-creatures.py from the mod\'s GeckoLib files.\nwindow.MOBS='+json.dumps(man,separators=(',',':'))+';\n')
