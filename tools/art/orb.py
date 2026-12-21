"""Health and mana bars whose liquid flows into a big round window, behind a bigger heart or drop."""
import onepiece
from onepiece import *
from cracks import shards,grow
from lo import *
TAU_=2*math.pi
import vitals36 as V6
TH=list(THEMES)
def frame26(name):
    q=pal(name); w,h=54,26; y,x=np.mgrid[0:h,0:w]; cx,cy=40,13; c=np.hypot(x+.5-cx,y+.5-cy)
    outer=poly_(w,h,[(1,13),(7,4),(cx,4),(cx,22),(7,22)])|(c<=13.05); bar=(x>=8)&(x<=cx)&(y>=8)&(y<18); win=c<=9.6
    m=[(X,Y,X%2) for X in(20,21) for Y in(6,19)]+[(40,2,1),(39,2,0),(40,23,1),(39,23,0),(51,13,1),(51,12,0),(48,5,1),(48,20,0),(32,5,1),(32,20,0)]
    P_=rail(q,outer,bar|win,m); P_.art(GEM,q,3,11); return P_.up()
def orb(i,mask):
    f=fills()[i].a; o=P(20,20)
    for y in range(20):
        for x in range(20):
            r=math.hypot(x-9.5,y-9.5)
            if r>9.9: continue
            yy=y-5; row=min(9,max(0,yy)); c=f[row if 0<=yy<10 else (1 if yy<0 else 9),(x+34)%64,:3].copy() if 0<=yy<10 else (f[2,(x+34)%64,:3] if yy<0 else f[9,(x+34)%64,:3])
            base=f[3,60,:3]; k=(y-9.5)/10
            c=mix(ramp(base)[3],base,.35) if y<4 else base if y<9 else ramp(base)[1]*.5+base*.5 if y<14 else ramp(base)[1] if y<17 else ramp(base)[1]*.75
            if i==5: hue=['ff8fd2','ffc4ee','c8f0ff','62ecea','62b0ff','7c7cff','a878ff','e07cf0'][int(((math.atan2(y-9.5,x-9.5)/TAU_)+.5+1/16)*8)%8]; c=mix(H(hue),H('3a1c8c'),.10 if y<8 else .30 if y<14 else .5)
            if r>8.8 and x>6: c=mix(c,K,.35)
            d=min((math.hypot(x-a,y-b) for a,b in mask),default=9)
            if d<=1.5: c=mix(c,SH,.72)
            elif d<=2.3: c=mix(c,SH,.38)
            o.p(x,y,c)
    if i!=5:
        for x,y in((4,4),(5,3),(3,6)): o.p(x,y,mix(o.a[y,x,:3],W,.6))
    return o
def heart_cracks(cells):
    A=C(280,640)
    for i,src in enumerate(cells+[None]):
        if src is not None: a=src.a[::2,::2]; op=a[...,3]>0
        else: yy,xx=np.mgrid[0:20,0:20]; op=np.hypot(xx-9.5,yy-9.5)<=9.9
        inner=op.copy()
        for y in range(20):
            for x in range(20):
                if op[y,x] and any(not(0<=x+p<20 and 0<=y+q<20) or not op[y+q,x+p] for p,q in((1,0),(-1,0),(0,1),(0,-1))): inner[y,x]=False
        rng=random.Random(5+(src is None)); pts=[(6,6),(13.5,5),(8.5,9.5),(15,9.5),(4,10),(11.5,13),(8,15),(15,14)] if src is not None else [(3,4),(9,2),(16,5),(18,11),(14,17),(7,18),(2,12),(9,9)]; c=shards(20,20,pts); seam,t=grow(c,inner,[(10,4,1),(15,8,7),(5,10,9)],rng); f=t[np.isfinite(t)]; t=t/(f.max() if len(f) else 1)*.66; ct=dict(zip((3,0,7,5,4,2,6,1),(.42,.55,.62,.70,.80,.88,.94,.98)))
        D=[H(z) for z in('7c3040','5a1c2a','451322','300c18')]
        for s in range(16):
            k=(s+1)/16; o=P(20,20)
            for y in range(20):
                for x in range(20):
                    if not op[y,x]: continue
                    if src is None:
                        if ct[int(c[y,x])]<=k: o.p(x,y,D[0] if y<3 else D[1] if y<9 else D[2] if y<15 else D[3])
                        if seam[y,x] and t[y,x]<=k: o.p(x,y,H('12050b'))
                        continue
                    L=a[y,x,:3].mean()/255
                    if inner[y,x]:
                        if ct[int(c[y,x])]<=k: o.p(x,y,np.round((H('2a0a16')*(1-L)+H('b0485a')*L)/10)*10)
                        if seam[y,x] and t[y,x]<=k: o.p(x,y,H('14060c'))
                    elif s>=11 and L>.25: o.p(x,y,H('2a0c16'))
            A.paste(o.up(),i*40,s*40)
    return A
if __name__=='__main__':
    F=C(256,512)
    for i,n in enumerate(TH): F.paste(frame26(n),i%2*108,i//2*52)
    F.img().save('out/barframes.png')
    hs=[]
    for L in(V6.HEARTS,V6.DROPS):
        for f in L: o=f(); c=C(40,40); c.a[:min(40,o.h),:min(40,o.w)]=o.a[:40,:40]; hs.append(c)
    A=C(256,160)
    for i,c in enumerate(hs):
        A.paste(c,i%6*40,i//6*40); lo_=c.a[::2,::2,3]>0; dy=(4-3) if i<6 else 0; pts=[(x,y+dy) for y,x in zip(*np.nonzero(lo_))]; A.paste(orb(i,pts).up(),i%6*40,80+i//6*40)
    A.img().save('out/orbs.png'); heart_cracks(hs[:6]).img().save('out/orbcracks.png')
    Fr=Image.open('out/barframes.png'); O=Image.open('out/orbs.png'); L_=Image.open('out/liquids.png'); Hc=Image.open('out/orbcracks.png'); Cr=Image.open('out/cracks.png'); S=Image.new('RGB',(3*300,5*56),'#7c97bd')
    def bar_(n,i,part=1,st=-1):
        k=TH.index(n); fx,fy=k%2*108,k//2*52; full=180; t=Image.new('RGBA',(300,56)); t.paste((20,14,26,255),(16,16,16+full,36)); z=int(full/2*(1-part))*2; t.alpha_composite(L_.crop((0,i*20,full-z+8,i*20+20)),(16+z,16))
        if st>=0: t.alpha_composite(Cr.crop((420-(full-z),st*20,420,st*20+20)),(16+z,16))
        ox=16+full; t.alpha_composite(O.crop((i%6*40,80+i//6*40,i%6*40+40,120+i//6*40)),(ox,6)); 
        if st>=0: t.alpha_composite(Hc.crop((240,st*40,280,st*40+40)),(ox,6))
        b=Fr.crop((fx,fy,fx+108,fy+52)); t.alpha_composite(b.crop((0,0,40,52)),(0,0)); [t.alpha_composite(b.crop((40,0,40+min(16,12+full-q_),52)),(q_,0)) for q_ in range(40,12+full,16)]; t.alpha_composite(b.crop((56,0,108,52)),(12+full,0)); t.alpha_composite(O.crop((i%6*40,i//6*40,i%6*40+40,i//6*40+40)),(ox,8 if i<6 else 6))
        if st>=0: t.alpha_composite(Hc.crop((i*40,st*40,i*40+40,st*40+40)),(ox,8))
        return t
    for j,a in enumerate([('blossom',0),('blossom',6),('gold',1),('gold',7),('crystal',2),('crystal',8),('night',3),('night',9),('dragon',4),('dragon',10),('superior',5),('superior',11),('blossom',0,.55,5),('blossom',0,.35,10),('blossom',0,.1,15)]): t=bar_(*a); S.paste(t,(j%3*300+4,j//3*56+2),t)
    S.resize((1800,560),0).save('/home/claude/n14.png'); S.crop((0,0,300,56)).resize((1800,336),0).save('/home/claude/n15.png')
