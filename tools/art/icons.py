"""Icons for Mod Menu, one per mod, in the look of the logo (logo2.py): 40 x 40 grid, light from the top left, five tones that shift in hue.
Own drawings. Three looks were drawn; look B is in the mods as 128 x 128 (the grid x 3 with a margin of 4)."""
import sys; sys.path.insert(0,'.')
from logo2 import *
from scipy import ndimage as nd
T=PAL['Twilight']; X,Y=grid(G,G); X=np.asarray(X,float); Y=np.asarray(Y,float)
def poly(pts,s=8):
    i=Image.new('L',(G*s,G*s)); __import__('PIL.ImageDraw',fromlist=['x']).Draw(i).polygon([(x*s,y*s) for x,y in pts],fill=255)
    return np.asarray(i.resize((G,G),Image.BOX))>127
def disc(cx,cy,r): return np.hypot(X-cx,Y-cy)<=r
def cap(x0,y0,x1,y1,r):
    dx,dy=x1-x0,y1-y0; t=np.clip(((X-x0)*dx+(Y-y0)*dy)/(dx*dx+dy*dy),0,1); return np.hypot(X-x0-t*dx,Y-y0-t*dy)<=r
RAMP={k:h(v) for k,v in dict(
    red='ffd0c8 ff7a78 ee3a55 b21f4e 6c1547', gold='fff6c0 ffdc62 f5ae35 c4742a 7a3f2c', steel='ffffff d6dcf0 a4acd2 6f73a8 454276',
    wood='f3c088 d08f55 a5623c 74403a 472a38', green='e4ffb0 a4e66a 5cb858 34845c 23525a', violet='f2dcff c99bff 9660ea 6438b4 3c2278',
    blue='dcf8ff 8fdcff 48a6ee 2c68c0 263c86', paper='ffffff fff1e0 f0d2c4 c89cae 8a6590').items()}
def shade(o,m,ramp,deep=3.2,base=.5):
    """A rounded body: the farther from the edge the higher, lit from the top left."""
    if not m.any(): return
    big=nd.zoom(np.pad(m,2).astype(float),1,order=0); hgt=np.minimum(nd.distance_transform_edt(big),deep); hgt=nd.gaussian_filter(hgt,.8)
    gy,gx=np.gradient(hgt); lit=(gx*.62+gy*.78)[2:-2,2:-2]
    for y,x in zip(*np.nonzero(m)):
        v=lit[y,x]; k=0 if v>.66 else 1 if v>.2 else 2 if v>-.42 else 3
        o.p(x,y,ramp[k])
def edge(o,*ms,col=None):
    m=np.zeros((G,G),bool)
    for q in ms: m|=q
    r=nd.binary_dilation(m)&~m
    for y,x in zip(*np.nonzero(r)): o.p(x,y,col or T['line'])
def px(o,pts,c):
    for x,y in pts: o.p(x,y,c)
# ---- the pictures, each about 20 x 20 in the middle ----
def heart(o):
    m=disc(15.4,16.6,5.1)|disc(24.6,16.6,5.1)|poly([(10.6,18.6),(29.4,18.6),(20,29.6)])|poly([(13,17),(27,17),(20,24)])
    edge(o,m); shade(o,m,RAMP['red']); px(o,[(13,14),(14,14),(13,15),(12,15),(12,16)],RAMP['red'][0]); px(o,[(13,13),(14,13)],h('ffffff')[0])
def chart(o):
    line=[cap(20,14,13,26,1.05),cap(20,14,27,26,1.05)]; n=[disc(20,13,4.2),disc(12.6,26,3.7),disc(27.4,26,3.7)]
    edge(o,*line,*n)
    for l in line: px(o,[(x,y) for y,x in zip(*np.nonzero(l))],h('f7dfe8')[0])
    for q,c in zip(n,('gold','green','violet')): edge(o,q); shade(o,q,RAMP[c],2.4)
    px(o,[(11,26),(12,27),(13,26),(14,25)],h('ffffff')[0]); px(o,[(18,11),(19,11),(18,12)],h('ffffff')[0])
def chest(o):
    lid=poly([(10.5,19),(10.5,15.5),(12.5,12.5),(15,11.5),(25,11.5),(27.5,12.5),(29.5,15.5),(29.5,19)]); box=np.zeros((G,G),bool); box[20:29,10:30]=True
    edge(o,lid,box)
    for m in (lid,box): shade(o,m,RAMP['wood'],3)
    for y in range(12,29):                                                       # planks, then the metal bands
        for x in range(10,30):
            if (lid[y,x] or box[y,x]) and y in (15,23,26): o.p(x,y,RAMP['wood'][3])
    for x0 in (10,28):
        w=2
        for y in range(11,29):
            for k in range(w):
                x=x0+k
                if lid[y,x] or box[y,x]: o.p(x,y,RAMP['gold'][(1 if k==0 else 2) if x0==10 and y<27 else 2 if k==0 and y<27 else 3])
    for x in range(10,30): o.p(x,19,T['line']); o.p(x,20,RAMP['gold'][2 if x<22 else 3])
    lock=[(x,y) for y in range(17,24) for x in range(18,22)]
    px(o,[(x,y) for x in range(17,23) for y in range(16,25)],T['line']); px(o,lock,RAMP['gold'][1]); px(o,[(21,y) for y in range(17,24)],RAMP['gold'][2]); px(o,[(18,17),(19,17),(18,18)],RAMP['gold'][0]); px(o,[(19,20),(20,20),(19,21),(20,21),(19,22),(20,22)],T['line'])
def wrench(o):
    m=cap(16.5,23.5,24,16,2.1)|disc(26,14,5.1)|disc(14.2,25.8,4.1)
    m&=~poly([(25.6,14.4),(28,9),(32,8),(31,12),(27.6,15)])&~poly([(24.6,13.2),(29.2,6.5),(33.5,10.8),(27,15.6)])
    m&=~disc(14.2,25.8,1.6)
    edge(o,m); shade(o,m,RAMP['steel'],2.6)
def bolt(o):
    m=poly([(22.5,8.4),(11.4,21.4),(18.2,21.4),(15.6,31.4),(28.6,17.2),(21.6,17.2),(26.2,8.4)])
    edge(o,m); shade(o,m,RAMP['gold'],2.6); px(o,[(21,10),(20,11),(19,12),(18,13)],h('ffffff')[0])
def voice(o):
    m=(disc(16,18,6.4)|disc(24,18,6.4)|poly([(16,11.6),(24,11.6),(24,24.4),(16,24.4)])|poly([(14,22),(20,23.5),(12.5,29.6)]))
    edge(o,m); shade(o,m,RAMP['paper'],2.6)
    for x,a in ((14,1),(17,3),(20,4),(23,2),(26,1)):
        for y in range(18-a,18+a+1): o.p(x,y,RAMP['violet'][3]); o.p(x+1,y,RAMP['violet'][2])
MODS=[('tracker','Skyblock Progression',None,'262052 5a3d84 b85c92 f59a7c'),('gui','GUI',heart,'3a1440 7a2458 c24a6a f08a7a'),('chart','Chart',chart,'1a2a58 2c4c8c 4a7cb4 8cc0d0'),
      ('secrets','Secrets',chest,'10303a 1c5658 34847a 7cc09a'),('qol','QOL',wrench,'3a2030 7a4038 bc7040 f0b060'),('opt','Optimizations',bolt,'221850 43309a 7450d0 b48cf0'),('dub','Voices',voice,'14324a 246078 3c98a4 90d4c4')]
def frame(sky,own=False,ring=T['ring'],part=360):
    p=dict(T); p['sky']=h(sky) if own else T['sky']; p['ring']=ring
    o=P(G,G)
    for y in range(G):
        for x in range(G):
            u,v=x+.5-20,y+.5-20; q=math.hypot(u,v); lit=(-u*.6-v*.8)/max(q,.1)
            if q>19.8: continue
            if q>18.7 or 15.4<q<=16.4: c=p['line']
            elif q>16.4 and math.degrees(math.atan2(u,-v))%360>part: c=p['track']
            elif q>16.4: c=p['ring'][0] if q>17.6 and lit>.1 else p['ring'][2] if q<17.4 and lit>.1 or lit<-.55 else p['ring'][1]
            else: c=p['sky'][min(3,int((y-4)/32*4))]
            o.p(x,y,c)
    return o
def look(k,m):
    key,name,pic,sky=m
    if pic is None: return draw(T)
    if k=='A': o=frame(sky); pic(o); return o                                    # the logo's sky and ring for all
    if k=='B': o=frame(sky,True); pic(o); return o                               # the same ring, a sky of its own
    o=frame(sky,True,part=284); pic(o); return o                                 # its own sky, and the open progress ring of the logo
def img(o): return o if isinstance(o,Image.Image) else im(o)
if __name__=='__main__':
    from PIL import ImageFont as F, ImageDraw
    B=F.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',24); f=F.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',16)
    W=1240; out=Image.new('RGB',(W,3*330),(30,26,38)); d=ImageDraw.Draw(out)
    for r,(k,t) in enumerate((('A','A: same sky and ring for all, own picture'),('B','B: same ring, own color for each mod'),('C','C: own color, and the open progress ring from your logo'))):
        y=r*330; d.text((20,y+14),t,font=B,fill=(250,240,250))
        for n,m in enumerate(MODS):
            i=img(look(k,m)); x=20+n*174; b=i.resize((160,160),0); out.paste(b,(x,y+54),b); d.text((x+80,y+226),m[1],font=f,fill=(214,204,224),anchor='mt')
            for s,xx in ((64,x+18),(32,x+100)): j=i.resize((s,s),Image.LANCZOS); out.paste(j,(xx,y+250+(64-s)//2),j)
    out.save('/home/claude/redo/icons.png'); print(out.size)
