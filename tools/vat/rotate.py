# Turns the holder of the vat by 45 degrees around the glass (clockwise on screen), so its horn points up to the health bar.
# The outline is made afresh from the turned shape, so it stays one clean line; the rings of the glass are drawn afresh too.
import numpy as np, json, math
from PIL import Image
from collections import Counter
V=json.load(open('vat.json')); rows=V['rows']; W=V['w']; H=V['h']; CX=V['cx']; CY=V['cy']; RIN=V['rin']
ANGLE=float(__import__('sys').argv[1]) if len(__import__('sys').argv)>1 else 45.0
def ring(x,y,cx,cy):
    r=((x-cx)**2+(y-cy)**2)**.5
    if 12.6<r<=13.55: return '#'
    if 13.55<r<=14.55:
        a=math.degrees(math.atan2(-(y-cy),x-cx))
        if 28<=a<=52: return 'W'
        if -60<=a<28 or 52<a<=75: return 'L'
        if 75<a<=150: return 'M'
        return 'D'
    if 14.55<r<=15.5: return '#'
    return None
# 1. the holder alone: everything of the frame that is not the plain ring
hold=[['.']*W for _ in range(H)]
for y in range(H):
    for x in range(W):
        k=rows[y][x]
        if k=='.': continue
        r=((x-CX)**2+(y-CY)**2)**.5
        if r<=12.6: continue
        if r<=15.5 and x>=19: continue                 # plain ring there
        if r<=15.5 and ring(x,y,CX,CY)==k and x>=15: continue
        hold[y][x]='d' if k=='s' else k
# 2. turn it on a canvas with room, eight times enlarged, and take the most common color of each cell
PAD=8; S=8; N=W+2*PAD; cx,cy=CX+PAD,CY+PAD
keys='.#DMLWdgGhH'; idx={k:i for i,k in enumerate(keys)}
a=np.zeros((N,N),dtype=np.uint8)
for y in range(H):
    for x in range(W): a[y+PAD,x+PAD]=idx[hold[y][x]]
big=np.kron(a,np.ones((S,S),dtype=np.uint8))
im=Image.fromarray(big,mode='L')
# PIL turns counter-clockwise for positive angles; the middle of the glass is the pivot
rot=im.rotate(-ANGLE,resample=Image.NEAREST,center=((cx+.5)*S,(cy+.5)*S))
r=np.asarray(rot)
out=[['.']*N for _ in range(N)]
solid=np.zeros((N,N),bool)
for y in range(N):
    for x in range(N):
        cell=r[y*S:(y+1)*S,x*S:(x+1)*S].ravel(); c=Counter(cell.tolist())
        filled=sum(v for k,v in c.items() if k!=0)
        if filled>=S*S*0.5:
            solid[y,x]=True
            inner=Counter({k:v for k,v in c.items() if k not in (0,1)})        # not empty, not line
            out[y][x]=keys[inner.most_common(1)[0][0]] if inner and sum(inner.values())>=filled*0.45 else '#'
# 3. outline: every solid pixel that touches the outside becomes line; thin inner lines stay where they were strong
for y in range(N):
    for x in range(N):
        if not solid[y,x]: continue
        if any(not(0<=x+p<N and 0<=y+q<N) or not solid[y+q,x+p] for p,q in((1,0),(-1,0),(0,1),(0,-1))): out[y][x]='#'
# 4. the rings of the glass, afresh; the holder lies over them where it is
for y in range(N):
    for x in range(N):
        rr=((x-cx)**2+(y-cy)**2)**.5
        if rr<=12.6: out[y][x]='.'                       # nothing of the holder inside the glass
        k=ring(x,y,cx,cy)
        if k and out[y][x]=='.': out[y][x]=k
rows2=[''.join(r) for r in out]
ys=[y for y in range(N) if rows2[y].strip('.')]; xs=[x for x in range(N) if any(rows2[y][x]!='.' for y in range(N))]
y0,y1,x0,x1=min(ys),max(ys),min(xs),max(xs)
rows2=[r[x0:x1+1] for r in rows2[y0:y1+1]]
V2=dict(V); V2.update(rows=rows2,cx=cx-x0,cy=cy-y0,w=x1-x0+1,h=y1-y0+1)
V2['pal']=dict(V['pal'])
json.dump(V2,open('vat45.json','w'),indent=0)
print(V2['w'],V2['h'],'centre',V2['cx'],V2['cy'])
for i,r_ in enumerate(rows2): print('%2d %s'%(i,r_))
