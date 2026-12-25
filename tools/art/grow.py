"""Corner pieces and crests that grow THINGS OF THE THEME, more of them the harder the theme is to get (SakiraBlossom's pick; no feathers, no second ring).
Leaves (Meadow), waves (Ocean), ice shards (Frost), gem clusters (Amethyst), honeycomb and drips (Honey), flames (Ember), a blossom branch (Night),
horns (Dragon), rays (Starlight); the five starters get one small extra each. Shapes after pixel references (technique only).
Everything is a mask that is lit afterwards, so the light always comes from the upper left, also on the mirrored corners."""
import sys, math; sys.path.insert(0,'.')
from grand import *
import grand as GR
N=54; PAD=17; E=PAD+1.0; CW,CH=71,36; CY=14             # corner canvas; crest canvas with the border's middle line at row CY
R=lambda s:[H(c) for c in s.split()]                     # outline, shadow, base, light, highlight
LEAF=R('17301c 2f6b2c 57a83a 8fd650 d8f59a'); WAVE=R('102a5c 1d5fa8 2f93d6 6fcdf0 f2ffff'); ICE=R('24406e 5a9bd8 9ad4f5 d2f2ff ffffff'); FOAM=R('24406e 8fc4e8 d6f2ff f4ffff ffffff')
AME=R('2a0f4a 6a2fb0 9d55e6 cf97ff f8e6ff'); CRY=R('14405a 2f9fb4 62dbe2 b0f7f2 ffffff'); HON=R('4a200e b8620f f2a11c ffcf4a fff3b0'); WAX=R('4a200e 9a5312 d98a1e f7b83a ffe48a')
FL1=R('4a0f18 a81f1c dc3a1e f2602a ff8a3c'); FL2=R('dc3a1e f2701c ff9a26 ffb63a ffd860'); FL3=R('ff9a26 ffc53a ffe26a fff2a8 ffffe0')
TWIG=R('1c1230 4a3350 765272 a07c94 cfaebc'); PINK=R('5a1f58 c9559a ff8cc4 ffc0de fff0f8'); HORN=R('1e0616 6e5040 b89a72 e8d3a4 fffbe0'); SCL=R('1e0616 73112b b32338 e0525c ffb0a0')
RAY=R('5a3a1c d08c2a ffd24e fff0a0 ffffff'); RAYW=R('5a4a4a c8b48a f6ebc8 fffdf0 ffffff')
class Cv:
    def __init__(s,w,h): s.o=P(w,h); s.w,s.h=w,h; s.X,s.Y=grid(w,h)
    def blob(s,pts):                                     # discs (x, y, radius) joined to one shape
        m=np.zeros((s.h,s.w),bool)
        for x,y,r in pts: m|=np.hypot(s.X-x,s.Y-y)<=r
        return m
    def paint(s,m,ramp,facet=None,detail=None,outline=True):
        if not m.any(): return
        pad=np.pad(m,1); ln=(pad[:-2,1:-1]|pad[2:,1:-1]|pad[1:-1,:-2]|pad[1:-1,2:])&~m; f=gf(np.pad(m.astype(float),4),1.2)[4:-4,4:-4]; gy,gx=np.gradient(f); L=(gx*.6+gy*.8)/(np.hypot(gx,gy)+1e-6); ed=edt(np.pad(m,1))[1:-1,1:-1]
        if facet:                                        # a cut stone: one bright and one dark side along its axis
            ax,ay,bx,by=facet; nx,ny=-(by-ay),(bx-ax); k=math.hypot(nx,ny); nx,ny=nx/k,ny/k; sg=-1 if nx*-.6+ny*-.8<0 else 1; side=((s.X-ax)*nx+(s.Y-ay)*ny)*sg
        for y,x in zip(*np.nonzero(m|(ln if outline else m))):
            if not m[y,x]: s.o.p(x,y,ramp[0]); continue
            if facet: v=side[y,x]; c=ramp[4] if v>.5 and ed[y,x]<=1.01 else ramp[3] if v>-.25 else ramp[2] if ed[y,x]>1.01 else ramp[1]
            else: l=L[y,x]; c=ramp[4] if (l>.6 and ed[y,x]<=1.01) else ramp[3] if l>.2 else ramp[2] if l>-.5 else ramp[1]
            if detail is not None and detail[y,x]: c=ramp[1]
            s.o.p(x,y,c)
class Arm:
    """a runs along the border away from the corner (or the crest's middle), b points out of the panel; k = scale"""
    def __init__(s,cv,f,k=1.,up=0): s.cv,s.f,s.k,s.up=cv,f,k,up
    def bez(s,p,r,n=40):                                 # a tapered curve through control points
        o=[]
        for i in range(n+1):
            t=i/n; q=[tuple(map(float,v)) for v in p]
            while len(q)>1: q=[(u[0]*(1-t)+v[0]*t,u[1]*(1-t)+v[1]*t) for u,v in zip(q,q[1:])]
            j=t*(len(r)-1); a=min(int(j),len(r)-2); o.append((q[0][0],q[0][1],r[a]+(r[a+1]-r[a])*(j-a)))
        return o
    def m(s,pts):
        return s.cv.blob([(*s.f(a*(1 if s.k==1 else 1),b*s.k),max(.5,r*(s.k**.5))) for a,b,r in pts])
    def stroke(s,p,r,ramp,**k): s.cv.paint(s.m(s.bez(p,r)),ramp,**k)
    def shard(s,a0,b0,a1,b1,r,ramp):
        x0,y0=s.f(a0,b0*s.k); x1,y1=s.f(a1,b1*s.k); s.cv.paint(s.m(s.bez([(a0,b0),(a1,b1)],[r,r*1.1,r*.95,.5])),ramp,facet=(x0,y0,x1,y1))
    def ray(s,a0,b0,a1,b1,r,ramp):
        x0,y0=s.f(a0,b0*s.k); x1,y1=s.f(a1,b1*s.k); s.cv.paint(s.m(s.bez([(a0,b0),(a1,b1)],[r,.5])),ramp,facet=(x0,y0,x1,y1))
    def leaf(s,a0,b0,a1,b1,r,ramp=LEAF):
        s.cv.paint(s.m(s.bez([(a0,b0),(a1,b1)],[.6,r,r*.9,.5])),ramp,detail=s.m([(a,b,.45) for a,b,_ in s.bez([(a0,b0),(a0+(a1-a0)*.7,b0+(b1-b0)*.7)],[1,1])]))
    def flower(s,a,b,r=1.5):
        x,y=s.f(a,b*s.k); s.cv.paint(s.cv.blob([(x+math.cos(t*math.tau/5-math.pi/2)*r*1.15,y+math.sin(t*math.tau/5-math.pi/2)*r*1.15,r) for t in range(5)]),PINK); s.cv.o.p(int(x),int(y),H('ffe27a'))
    def star(s,a,b,c1='ffffff',c2='fff0a0',big=1):
        x,y=map(int,s.f(a,b*s.k))
        for i in range(1,big+1):
            for dx,dy in ((i,0),(-i,0),(0,i),(0,-i)): s.cv.o.p(x+dx,y+dy,H(c2))
        s.cv.o.p(x,y,H(c1))
def arm(name,A,crest=False):
    """what grows along one arm: few and small things (the user found the first, bigger set too much)"""
    if name=='wood': A.leaf(11.5,-.5,16,3.4,1.6)
    elif name=='blossom': A.stroke([(10,0),(12.5,1.6),(14,1.6)],[.7,.5],TWIG); A.flower(15,1.9,1.05)
    elif name=='gold': A.stroke([(13,0),(13,1)],[1.5,1.5],RAY)
    elif name=='crystal': A.shard(12,-1,14,4,1.5,CRY)
    elif name=='storybook': A.stroke([(10,0),(14,4),(17.5,2),(15,1)],[1.1,1.,.6],RAY)
    elif name=='meadow': A.leaf(16.5,-.5,21.5,3,1.6); A.leaf(11,0,13.6,5.2,1.8)
    elif name=='ocean':                                  # one breaking wave: a full body, a lip that curls over a hollow, foam along the lip
        a,k=10,.72; body=[(a-.5,0,3.*k),(a+.3*k,3*k,3.3*k),(a+1.8*k,5.6*k,3.*k),(a+4*k,7.4*k,2.4*k),(a+6.4*k,7.8*k,1.9*k),(a+8.4*k,6.7*k,1.4*k),(a+9.4*k,5.*k,.9)]+[(a+t*k,-.6,1.5*k) for t in range(12)]
        b=A.m(body); foam=b&~A.m([(x-.2*k,y-1.6*k,r) for x,y,r in body])&~A.m([(a+t*k,-1,2.*k) for t in range(12)]); A.cv.paint(b,WAVE); A.cv.paint(foam,FOAM,outline=False)
    elif name=='frost': A.shard(16.5,-1,18,3,1.3,ICE); A.shard(11.5,-1,12.8,5.5,1.6,ICE)
    elif name=='amethyst': A.shard(17,-1,19,4,1.5,AME); A.shard(11.5,-1,12.6,7,1.9,AME)
    elif name=='honey':
        COMB=["..OOOOO..",".OLLLLLO.","OLhhffflO","OLhffffslO"[:9],"OLffffslO","OLfffsslO",".OlllllO.","..OOOOO.."]; COL=dict(O=H('4a200e'),L=H('fff0a0'),l=H('ffcf4a'),h=H('ffb52e'),f=H('e8860f'),s=H('b85c0c'))
        for a,b in ((17.5,.5),(11.5,3.5)):               # two cells with light walls and honey inside, sharing a wall
            x,y=A.f(a,b); x0,y0=int(round(x-4.5)),int(round(y-4))
            for r,row in enumerate(COMB):
                for c,ch in enumerate(row):
                    if ch!='.' and 0<=x0+c<A.cv.w and 0<=y0+r<A.cv.h: A.cv.o.p(x0+c,y0+r,COL[ch])
    elif name=='ember':
        for a,h,k in ((17,5.5,.75),(10.5,8.5,.95)):
            A.stroke([(a,-1),(a-3*k,h*.35),(a+3.5*k,h*.6),(a+.5,h)],[2.6*k,2.5*k,1.4*k,.5],FL1)
        for a,h,k in ((17,2.8,.7),(10.5,5,.9)):
            A.stroke([(a,-1),(a-1.6*k,h*.4),(a+1.4*k,h)],[1.8*k,1.4*k,.5],FL2,outline=False); A.stroke([(a,-1),(a,h*.45)],[1.*k,.5],FL3,outline=False)
    elif name=='night':
        A.stroke([(8,0),(12.5,5.5),(17,2.5),(23,4.5)],[1.3,1.1,.8,.5],TWIG); A.flower(23.5,4.4,1.1); A.flower(12.3,4.6,1.35); A.star(18,7.5,'ffffff','c4c8ee')
    elif name=='dragon':
        A.stroke([(21,-1),(22.2,3)],[1.5,.5],SCL)
        b=A.bez([(10,-1),(11.5,6.5),(20.5,5.5),(19,11)],[2.6,2.4,1.7,.5]); rid=np.zeros((A.cv.h,A.cv.w),bool)
        for i in (9,17,25):
            (a0,b0,r0),(a1,b1,_)=b[i],b[i+1]; dx,dy=a1-a0,b1-b0; k=math.hypot(dx,dy); rid|=A.m([(a0-dy/k*t,b0+dx/k*t,.5) for t in np.linspace(-r0,r0*.3,8)])
        A.cv.paint(A.m(b),HORN,detail=rid)
    elif name=='superior':
        for a0,a1,b1,r in ((17.5,19,4.5,1.6),(11,12.3,8,1.9)): A.ray(a0,-1.5,a1,b1,r,RAY)      # a short and a long ray, like a sun
        A.star(18.5,8.5,big=1)
def diag(name,A):
    """what grows out of the corner itself (a = -b is the diagonal)"""
    D=lambda d:(-d,d)
    if name=='crystal': A.shard(3,-3,*D(2.8),1.8,CRY)
    elif name=='frost': A.shard(3,-3,*D(4),2.,ICE)
    elif name=='amethyst': A.shard(3,-3,*D(5.2),2.4,AME)
    elif name=='dragon': A.stroke([(3,-3),D(5.5)],[2.7,.5],SCL)
    elif name=='superior': A.ray(3,-3,*D(8.5),3.,RAY)
def corner(name,k):
    q=pal(name); fx,fy=k%2==1,k>=2; lv=LEVEL[name]; cv=Cv(N,N)
    X=lambda v:N-v if fx else v
    Yv=lambda v:N-v if fy else v
    top=Arm(cv,lambda a,b:(X(E+a),Yv(E-b)),up=-1 if fy else 1); side=Arm(cv,lambda a,b:(X(E-b),Yv(E+a)))
    if name=='ember':                                    # fire always rises: above the top border, and up along the outside of the lower corners
        s2=lambda a0,h,k_:[Arm(cv,lambda a,b:(X(E-b),(N-E if fy else E+14)-a)).stroke([(a0,-1),(a0+h*.3,2.8*k_),(a0+h*.65,.8*k_),(a0+h,3.6*k_)],[2.4*k_,2.4*k_,1.3*k_,.5],r,outline=o) for r,o,k_,h in ((FL1,True,k_,h),(FL2,False,k_*.68,h*.65),(FL3,False,k_*.4,h*.4))]
        if fy: s2(0,11,.95)
        else: s2(-1,8,.75); arm(name,top)
    else: arm(name,side); arm(name,top); diag(name,top)
    if name=='honey':                                    # honey runs down: from the top border into the panel, below the bottom border outside
        b0=N-E if fy else E+7
        for a,l in ((15,6),(18.5,4)) if fy else ((17.5,4),(20.5,2.5)):
            cv.paint(cv.blob([(X(E+a),b0+t*l/8,1.15 if t<6 else 1.6) for t in range(9)]),HON)
    c=PAD+4.; m=np.zeros((N,N),bool); far=PAD+(19 if lv<7 else 23); e=PAD+5.; both=lambda a:a|a.T    # the parts the user liked: beads, long leaves, the point on the corner
    if lv==1: m|=both(disc(N,N,PAD+17.2,c,1.9))
    if lv>=2: m|=both(seg(N,N,PAD+11,c,far,c,3.1,.8))|both(disc(N,N,far+1.4,c,1.8))
    if lv in(5,7): m|=seg(N,N,e,e,e-6,e-6,2.7,.6)
    gems=[(PAD+14,PAD+2),(PAD+2,PAD+14)] if lv>=5 else []; gems+=[(PAD+19,PAD+2),(PAD+2,PAD+19)] if lv>=8 else []
    m=(m[:,::-1] if fx else m)[::(-1 if fy else 1)]; me=shade(m,q,[((N-4-g_[0]) if fx else g_[0],(N-4-g_[1]) if fy else g_[1]) for g_ in gems]).a if (m.any() or gems) else None
    if me is not None: s=me[...,3]>0; cv.o.a[s]=me[s]
    core=C2.repaint(name,C2.BOXES[k])[0].a; oy,ox=(N-16-PAD if fy else PAD),(N-16-PAD if fx else PAD); s=core[...,3]>0; cv.o.a[oy:oy+16,ox:ox+16][s]=core[s]
    return cv.o
def crest(name):
    q=pal(name); lv=LEVEL[name]; cx=CW/2; cv=Cv(CW,CH); up=name=='ember'; b0=CY-3 if up else CY+3.5
    for sg in (1,-1):
        A=Arm(cv,(lambda a,b,sg=sg:(cx+sg*(a-3),b0-b)) if up else (lambda a,b,sg=sg:(cx+sg*(a-3),b0+b)),.62 if up else .78); arm(name,A,True)
        if name=='honey':
            for a,l in ((9,5),(12.5,3)): cv.paint(cv.blob([(cx+sg*a,b0+3+t*l/8,1.15 if t<6 else 1.6) for t in range(9)]),HON)
    if name=='superior': Arm(cv,lambda a,b:(cx+a,b0+b)).ray(0,0,0,9.5,2.6,RAY)
    if name=='dragon': Arm(cv,lambda a,b:(cx+a,b0+b)).shard(0,0,0,7.5,2.1,SCL)
    if name in('frost','amethyst'): Arm(cv,lambda a,b:(cx+a,b0+b)).shard(0,0,0,6 if lv<4 else 7.5,2.,ICE if lv<4 else AME)
    ln=(8,8,11,11,11,11,11,14,14,17)[lv]; m=seg(CW,CH,cx+3,CY,cx+5+ln,CY,2.9,.8)
    if lv>=1: m|=disc(CW,CH,cx+6.4+ln,CY,1.8)
    gems=([(cx+8,CY-2)] if lv>=5 else [])+([(cx+14,CY-2)] if lv>=9 else []); m|=m[:,::-1]; gems+=[(CW-4-g_[0],g_[1]) for g_ in gems]
    me=shade(m,q,gems).a; s=me[...,3]>0; cv.o.a[s]=me[s]
    core=C2.repaint(name,C2.BOXES[4])[0].a[:,11:22]; s=core[...,3]>0; cv.o.a[CY-6:CY+6,CW//2-5:CW//2+6][s]=core[s]
    return cv.o
def mock(name,w,h,pad=20):
    import panel2 as P2
    t=Image.open(C2.T+name+'.png').convert('RGBA').crop((0,0,96,96)); o=Image.new('RGBA',((w+2*pad)*2,(h+2*pad)*2)); X=Y=pad*2; o.alpha_composite(P2.nine(t,w,h),(X,Y)); P2.gems(o,name,X,Y,w,h)
    for k,(dx,dy) in enumerate(((-1-PAD,-1-PAD),(w+1+PAD-N,-1-PAD),(-1-PAD,h+1+PAD-N),(w+1+PAD-N,h+1+PAD-N))): o.alpha_composite(img(corner(name,k)),(X+dx*2,Y+dy*2))
    c=img(crest(name)); k=CW//2; y0=Y+(h-3-CY)*2; c=c.crop((0,0,c.width,min(c.height,o.height-y0)))
    if w%2: o.alpha_composite(c,(X+((w-CW)//2)*2,y0))
    else: o.alpha_composite(c.crop((0,0,(k+1)*2,c.height)),(X+(w//2-k-1)*2,y0)); o.alpha_composite(c.crop((k*2,0,CW*2,c.height)),(X+(w//2)*2,y0))
    return o
if __name__=='__main__':
    from PIL import ImageDraw, ImageFont
    F=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',20); S=2; names=list(LEVEL); w,h=131,68; cw=(w+40)*2*S+8; ch=(h+40)*2*S+26
    S=2; out=Image.new('RGBA',(2*cw+8,7*ch+8),(143,170,230,255)); d=ImageDraw.Draw(out)
    for i,name in enumerate(names):
        x=6+(i%2)*cw; y=4+(i//2)*ch; lv=LEVEL[name]; d.text((x+8,y),'%s: %s'%({'night':'Blossom Night','superior':'Starlight'}.get(name,name.capitalize()),'rank %d'%lv if lv else 'from the start'),font=F,fill=(30,30,50))
        m=mock(name,w-(i%2),h); out.alpha_composite(m.resize((m.width*S,m.height*S),Image.NEAREST),(x,y+24))
    out.convert('RGB').save('/home/claude/final6/menu-corners-by-rank.png'); print(out.size)
    ext=[max(max(PAD+1-xs.min(),PAD+1-ys.min()) for ys,xs in [np.nonzero(corner(n,0).a[...,3]>0)]) for n in names]; low=[int(np.nonzero(crest(n).a[...,3]>0)[0].max())-CY-2 for n in names]; hi=[CY-int(np.nonzero(crest(n).a[...,3]>0)[0].min()) for n in names]; far=[int(np.nonzero(corner(n,0).a[...,3]>0)[1].max())-PAD for n in names]
    print('reach outside',dict(zip(names,map(int,ext))),'| crest below border',low,'| above',hi,'| along',far)
    o2=out.convert('RGB'); H2=ch*4+4; o2.crop((0,0,out.width,H2)).save('/tmp/g1.png'); o2.crop((0,H2,out.width,out.height)).save('/tmp/g2.png')
    if len(sys.argv)>1 and sys.argv[1]=='write':
        for n in LEVEL:
            t=Image.new('RGBA',(512,256))
            for k in range(4): t.paste(img(corner(n,k)),(k*N*2,0))
            t.paste(img(crest(n)),(0,N*2)); q=pal(n); ch,ca=P(5,28),P(4,20)      # and for the pause screen: a chain (links from the front and from the side in turn) and the metal end of a sign
            for y in range(28):
                for i_,c_ in enumerate(('.OOO.','OWMMO','OMOkO','OmOkO','OmkkO','.OMO.','.OkO.')[y%7]):
                    if c_!='.': ch.p(i_,y,q[c_])
            for y in range(20):
                for i_ in range(4): ca.p(i_,y,q['O'] if y in(0,19) or i_ in(0,3) else q['W'] if y==1 else q['M'] if i_==1 and y<10 else q['m'] if y<14 else q['k'])
            t.paste(img(ch),(160,N*2)); t.paste(img(ca),(180,N*2)); t.save(C2.T+'grow_%s.png'%n)
        print('written')
