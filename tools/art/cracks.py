"""16 steps of breaking: cracks grow along the seams between shards, then shard by shard goes dark. No fading, every step is hard pixels."""
from lo import *
import heapq
N_=16
def shards(w,h,pts,sx=1.0):
    y,x=np.mgrid[0:h,0:w]; D=np.array([np.hypot((x-a)*sx,(y-b)) for a,b in pts]); return D.argmin(0)
def grow(cell,mask,seeds,rng):
    """time at which each seam pixel breaks: spreads from the seeds along the seams"""
    h,w=cell.shape; seam=np.zeros((h,w),bool)
    for y in range(h):
        for x in range(w):
            if mask[y,x]: seam[y,x]=any(0<=x+i<w and 0<=y+j<h and mask[y+j,x+i] and cell[y+j,x+i]>cell[y,x] for i,j in((1,0),(0,1)))
    t=np.full((h,w),np.inf); q=[]; ys,xs=np.nonzero(seam)
    if not len(xs): return seam,t
    for a,b,s in seeds: k=((xs-a)**2+(ys-b)**2).argmin(); heapq.heappush(q,(s,int(ys[k]),int(xs[k])))
    while q:
        s,y,x=heapq.heappop(q)
        if t[y,x]<=s: continue
        t[y,x]=s
        for j in(-1,0,1):
            for i in(-1,0,1):
                if (i or j) and 0<=x+i<w and 0<=y+j<h and seam[y+j,x+i] and t[y+j,x+i]==np.inf: heapq.heappush(q,(s+rng.uniform(.6,1.6),y+j,x+i))
    return seam,t
def bar():
    W_,h=210,10; rng=random.Random(12); pts=[]; x=1
    while x<W_: pts.append((x+rng.uniform(-1.5,1.5),rng.choice((1.5,5,8.5))+rng.uniform(-1,1))); x+=rng.uniform(3.2,6)
    c=shards(W_,h,pts,.9); m=np.ones((h,W_),bool)
    seeds=[(W_-1-d,rng.choice((0,9)),3+i*5.5) for i,d in enumerate((3,26,60,14,96,44,132,80,170,115,200,150))]; seam,t=grow(c,m,seeds,rng); lim=np.percentile(t[np.isfinite(t)],96); t=t/lim*.72
    ct={k:.34+.60*rng.random()**.8 for k in range(len(pts))}; 
    for k in ct: ct[k]=max(ct[k],float(np.nanmedian(np.where(np.isfinite(t[c==k]),t[c==k],np.nan))) if np.isfinite(t[c==k]).any() else 0)
    D=[H(z) for z in('7c3040','5a1c2a','451322','300c18')]; A=C(512,N_*20)
    for s in range(N_):
        k=(s+1)/N_; o=P(W_,h)
        for y in range(h):
            for x in range(W_):
                dead=ct[c[y,x]]<=k or s==N_-1
                if dead: o.p(x,y,D[0] if y==1 else D[1] if y<5 else D[2] if y<8 else D[3])
                if seam[y,x] and t[y,x]<=k or (seam[y,x] and s==N_-1): o.p(x,y,H('12050b'))
                elif y>0 and seam[y-1,x] and t[y-1,x]<=k and not dead: o.p(x,y,H('ffd0c8'),110)     # light on the broken edge
        A.paste(o.up(),0,s*20)
    return A
def hearts():
    V_=Image.open('out/vitals.png').convert('RGBA'); A=C(192,N_*32)
    for i in range(6):
        a=np.array(V_.crop((128+i*32,0,160+i*32,32)))[::2,::2].astype(float); op=a[...,3]>0; inner=op.copy()
        for y in range(16):
            for x in range(16):
                if op[y,x] and any(not(0<=x+p<16 and 0<=y+q<16) or not op[y+q,x+p] for p,q in((1,0),(-1,0),(0,1),(0,-1))): inner[y,x]=False
        rng=random.Random(5); pts=[(5,4),(10.5,4),(7,7.5),(12,8),(3.5,8),(9.5,10.5),(7,12),(12,4.5)]; c=shards(16,16,pts); seam,t=grow(c,inner,[(8,3,1),(12,6,7),(4,8,9)],rng); f=t[np.isfinite(t)]; t=t/(f.max() if len(f) else 1)*.66
        ct={3:.42,0:.55,7:.62,5:.70,4:.80,2:.88,6:.94,1:.98}
        for s in range(N_):
            k=(s+1)/N_; o=P(16,16)
            for y in range(16):
                for x in range(16):
                    if not op[y,x]: continue
                    col=a[y,x,:3]; L=col.mean()/255
                    if inner[y,x]:
                        if ct[int(c[y,x])]<=k: o.p(x,y,np.round((H('2a0a16')*(1-L)+H('b0485a')*L)/10)*10)
                        if seam[y,x] and t[y,x]<=k: o.p(x,y,H('14060c'))
                    elif s>=11 and L>.25: o.p(x,y,H('2a0c16'))
            A.paste(o.up(),i*32,s*32)
    return A
if __name__=='__main__':
    b=bar(); h=hearts(); b.img().save('out/cracks.png'); h.img().save('out/heartcracks.png')
    B=b.img(); Hc=h.img(); V_=Image.open('out/vitals.png'); L_=Image.open('out/liquids.png'); F=Image.open('out/blossom.png'); S=Image.new('RGB',(2*300,8*44),'#7c97bd'); full=210
    for n in range(8):
        for col,tier in enumerate((0,3)):
            s=n*2+1; part=.75*(1-.85*(s+1)/16); fw=full//1; t=Image.new('RGBA',(290,40)); W2=200
            t.paste((20,14,26,255),(16,10,16+W2,30)); fx=int(W2/2*(1-part))*2; t.alpha_composite(L_.crop((0,tier*20,W2-fx,tier*20+20)),(16+fx,10)); t.alpha_composite(B.crop((420-(W2-fx),s*20,420,s*20+20)),(16+fx,10)); t.paste((255,255,255,255),(16+fx,10,18+fx,30))
            b_=F.crop((0,96,108,136)); t.alpha_composite(b_.crop((0,0,40,40)),(0,0)); [t.alpha_composite(b_.crop((40,0,40+min(16,12+W2-z),40)),(z,0)) for z in range(40,12+W2,16)]; t.alpha_composite(b_.crop((56,0,108,40)),(12+W2,0)); t.alpha_composite(V_.crop((128+tier*32,0,160+tier*32,32)),(22+W2,6)); t.alpha_composite(Hc.crop((tier*32,s*32,tier*32+32,s*32+32)),(22+W2,6)); S.paste(t,(5+col*300,n*44+2),t)
    S.resize((1800,1056),0).save('/home/claude/n13.png')
