# Rebuilds the user's mana vat design (from their picture) as clean pixel art: a fixed frame (holder, rim, glass) and a liquid that is drawn by level.
import numpy as np, colorsys, json, sys
from PIL import Image
spr=np.load('/tmp/vat-native.npy').astype(int)
H,W,_=spr.shape
BG=np.array([42,52,74])
CX,CY,R_IN=26,22,12.6          # the round inside of the glass
PAL={'#':(1,4,12),'s':(34,32,56),'D':(72,79,92),'M':(117,119,125),'L':(145,177,174),'W':(239,247,248),'d':(67,81,106),
     'g':(26,87,134),'G':(65,132,190),'h':(51,147,192),'H':(205,233,240)}
def near(c,keys):
    return min(keys,key=lambda k: sum((a-b)**2 for a,b in zip(PAL[k],c)))
frame=[['.']*W for _ in range(H)]
for y in range(H):
    for x in range(W):
        c=spr[y,x]; r=((x-CX)**2+(y-CY)**2)**.5
        if r<=R_IN: continue                                   # inside the glass: drawn by level
        if np.abs(c-BG).sum()<30: continue                      # the picture's background
        h,s,v=colorsys.rgb_to_hsv(*(c/255))
        if 7<=x<=10 and 14<=y<=17 and s>0.3 and v>0.3: frame[y][x]=near(c,'gGhH'); continue    # the gem in the holder
        if s>0.45 and v>0.25 and r<=15.6: frame[y][x]=near(c,'#dDM'); continue                    # liquid seen through the rim: plain rim there
        frame[y][x]=near(c,'#sDMLWd')
# the two rings of the glass are drawn afresh, so they are clean: black line, silver rim, dark line outside
def ring(x,y):
    r=((x-CX)**2+(y-CY)**2)**.5
    if 12.6<r<=13.55: return '#'
    if 13.55<r<=14.55:
        import math
        a=math.degrees(math.atan2(-(y-CY),x-CX))            # 0 = right, 90 = up
        if 28<=a<=52: return 'W'
        if -60<=a<28 or 52<a<=75: return 'L'
        if 75<a<=150: return 'M'
        return 'D'
    if 14.55<r<=15.5: return '#' if y>CY+2 or x<CX else 's'
    return None
for y in range(H):
    for x in range(W):
        k=ring(x,y)
        if k and x>=19: frame[y][x]=k                         # left of that the holder covers the rim: the picture's own pixels stay
        elif k and frame[y][x]=='.': frame[y][x]=k
rows=[''.join(r) for r in frame]
# crop to what is used
ys=[y for y in range(H) if rows[y].strip('.')]; xs=[x for x in range(W) if any(rows[y][x]!='.' for y in range(H))]
y0,y1,x0,x1=min(ys),max(ys),min(xs),max(xs)
rows=[r[x0:x1+1] for r in rows[y0:y1+1]]
out={'rows':rows,'pal':{k:'%02X%02X%02X'%v for k,v in PAL.items()},'cx':CX-x0,'cy':CY-y0,'rin':R_IN,'w':x1-x0+1,'h':y1-y0+1}
json.dump(out,open('vat.json','w'),indent=0)
print(out['w'],out['h'],'centre',out['cx'],out['cy'])
for i,r in enumerate(rows): print('%2d %s'%(i,r))
