"""Ornaments that grow out of frames. 17 styles, 3 sizes. One 512 x 512 picture per style.
   corners 96x96 (frame corner sits at 40,40): sizes in rows, TL TR BL BR in columns; crowns 160x72 (frame edge at y 52); feet 160x48 (edge at y 14); sprigs"""
import sys; sys.path.insert(0,'/home/claude/art2')
from relief import *
from vitals import lerpc,quant,mixh,forge
import vitals as V
TAU=2*math.pi
class Art:
    def __init__(s,w,h,fx=False,fy=False): s.w,s.h,s.fx,s.fy=w,h,fx,fy; s.o=C(w,h); y,x=np.mgrid[0:h,0:w].astype(float); s.X,s.Y=x+.5,y+.5; s.sh=[]
    def T(s,p): return [((s.w-x) if s.fx else x,(s.h-y) if s.fy else y) for x,y in p]
    def ras(s,polys,k=6):
        im=Image.new('L',(s.w*k,s.h*k),0); d=ImageDraw.Draw(im)
        for p in polys: d.polygon([(x*k,y*k) for x,y in s.T(p)],fill=255)
        return np.array(im.resize((s.w,s.h),Image.BOX))>120
    def put(s,m,cols,R=4,grad=None,rough=0,extra=.3,gloss=1,sc=1.0,add=None,cold=False):
        """cols: list of colors along grad (0..1 field) or one color"""
        if not m.any(): return
        ys,xs=np.nonzero(m); y0,y1,x0,x1=max(0,ys.min()-1),min(s.h,ys.max()+2),max(0,xs.min()-1),min(s.w,xs.max()+2); q=m[y0:y1,x0:x1]
        c=np.broadcast_to(H(cols),q.shape+(3,)).copy() if isinstance(cols,str) else lerpc(list(zip(np.linspace(0,1,len(cols)),cols)),(grad if grad is not None else (s.X+s.Y)/(s.w+s.h))[y0:y1,x0:x1])
        d=edt(np.pad(q,1))[1:-1,1:-1]; ht=R*np.sqrt(np.clip(1-(1-np.clip(d/R,0,1))**2,0,1))
        if add is not None: ht=ht+add[y0:y1,x0:x1]
        s.o.paste(forge(q,c,ht,s=sc,extra=extra,gloss=gloss,cold=cold),x0-1,y0-1)
    def along(s,x,y,a,L):                              # 0..1 from base to tip
        (bx,by),(tx,ty)=s.T([(x,y),(x+math.cos(a)*L,y+math.sin(a)*L)]); vx,vy=tx-bx,ty-by; return np.clip(((s.X-bx)*vx+(s.Y-by)*vy)/(vx*vx+vy*vy),0,1)
    def ribbon(s,pts,w0,w1,cols,R=3,grad=None,mid=None,**k):
        n=len(pts); A,B=[],[]
        for i,(x,y) in enumerate(pts):
            a,b=pts[max(0,i-1)],pts[min(n-1,i+1)]; dx,dy=b[0]-a[0],b[1]-a[1]; l=math.hypot(dx,dy) or 1; t=i/(n-1); w=(w0+(w1-w0)*t)/2 if mid is None else (w0*(1-t)+w1*t+mid*math.sin(math.pi*t))/2; A.append((x-dy/l*w,y+dx/l*w)); B.append((x+dy/l*w,y-dx/l*w))
        qs=[[A[i],A[i+1],B[i+1],B[i]] for i in range(n-1)]; m=s.ras(qs); s.put(m,cols,R,grad,**k); return m
    def ball(s,x,y,r,cols,**k): 
        (cx,cy),=s.T([(x,y)]); m=(s.X-cx)**2+(s.Y-cy)**2<=r*r; s.put(m,cols,r*1.1,np.hypot(s.X-cx+r*.4,s.Y-cy+r*.4)/(r*1.7),**k)
    def dot(s,x,y,c):
        (cx,cy),=s.T([(x,y)]); s.o.px(cx,cy,H(c))
    def spark(s,x,y,c='ffffff',r=2):
        (cx,cy),=s.T([(x,y)])
        for i in range(-r,r+1): s.o.px(cx+i,cy,mix(W,H(c),abs(i)/r)); s.o.px(cx,cy+i,mix(W,H(c),abs(i)/r))
def curve(x,y,a,L,bend=0,n=14):
    p=[(x,y)]
    for i in range(n): a+=bend/n; x+=math.cos(a)*L/n; y+=math.sin(a)*L/n; p.append((x,y))
    return p
def leaf(A,x,y,a,L,w,cols): p=curve(x,y,a,L,.35); A.ribbon(p,.6,.4,cols,2.2,A.along(x,y,a,L),mid=w,extra=.2)
def blossom(A,x,y,r,c=('ffe0ee','ff8fc0','d8427f'),mid='ffd84a'):
    for i in range(5): a=i*TAU/5-math.pi/2+.2; A.ball(x+math.cos(a)*r*.62,y+math.sin(a)*r*.62,r*.52,list(c),extra=.1)
    A.ball(x,y,max(1.2,r*.30),mid)
def shard(A,x,y,a,L,w,cols):                           # crystal with a light and a dark side
    c,s_=math.cos(a),math.sin(a); P=lambda u,v:(x+c*u-s_*v,y+s_*u+c*v); tip=P(L,0); l,r=[P(0,-w*.35),P(L*.72,-w*.5),tip,P(L*.62,w*.06),P(0,w*.06)],[P(0,w*.40),P(L*.66,w*.5),tip,P(L*.62,w*.06),P(0,w*.06)]
    if (math.sin(a)*.5+math.cos(a)*.5)*(-1 if A.fx!=A.fy else 1)>0: l,r=r,l
    g=A.along(x,y,a,L); both=A.ras([l,r]); A.put(both,cols[1:],2,g,extra=.2,cold=True); mm=A.ras([l]); (tx,ty),=A.T([tip])
    for yy,xx in zip(*np.nonzero(mm&both)): A.o.px(xx,yy,mix(A.o.a[yy,xx,:3],H(cols[0]),.55))
def flame_(A,x,y,a,L,w,b=.8):
    for k,cs,q in((1,['7e1420','c42a18','f2641c'],1),(.72,['f2641c','ffa024','ffd24a'],.66),(.42,['ffd24a','fff2a8','ffffff'],.36)): A.ribbon(curve(x,y,a,L*k,b),w*.55*q,.3,cs,3,A.along(x,y,a,L*k),mid=w*.8*q,extra=.1,gloss=.5)
def horn(A,x,y,a,L,w,b,cols=('4a1220','8a2a3a','d8c8a8','fff6e0')):
    p=curve(x,y,a,L,b,18); n=len(p); (bx,by),=A.T([(x,y)]); r=np.hypot(A.X-bx,A.Y-by); A.ribbon(p,w,.4,list(cols),w*.6,A.along(x,y,a+b*.45,L*.92),add=.8*np.sin(r*1.7)*(r<L*.7),extra=.3)
def feather(A,x,y,a,L,w,cols):
    p=curve(x,y,a,L,.25); A.ribbon(p,w*.45,.8,list(cols),2.4,A.along(x,y,a,L),mid=w*.6,extra=.2); 
    for q in p[2:-3]: A.dot(q[0],q[1],mixh(cols[0],cols[-1],.35))
def bone(A,x,y,a,L,w,cols=('a89878','e8dcc0','fffaf0')):
    p=curve(x,y,a,L,.25); A.ribbon(p,w*.62,w*.5,list(cols),w*.5,None,extra=.3); (ex,ey)=p[-1]
    for s_ in(-1,1): A.ball(ex+math.cos(a+.25+s_*1.35)*w*.42,ey+math.sin(a+.25+s_*1.35)*w*.42,w*.42,[cols[2],cols[1],cols[0]])
def curl(A,x,y,a,L,w,cols,s_=1):                        # metal scroll that rolls in at the end
    p=curve(x,y,a,L*.55,-.5*s_,9); X_,Y_=p[-1]; aa=a-.5*s_; st=L*.075; tt=.32*s_
    for i in range(17): aa+=tt; tt*=1.055; st*=.95; X_+=math.cos(aa)*st; Y_+=math.sin(aa)*st; p.append((X_,Y_))
    A.ribbon(p,w,max(1.1,w*.45),list(cols),w*.6,A.along(x,y,a,L),extra=.3); A.ball(X_,Y_,max(1.4,w*.42),[cols[-1],cols[1]])
def wheat(A,x,y,a,L,b=.5):
    p=curve(x,y,a,L,b,12); A.ribbon(p,1.8,1,['8a6420','c89a34'],1.2,extra=0)
    for i in range(4,13):
        q=p[i]; aa=a+b*i/12
        for s_ in(-1,1): leaf(A,q[0],q[1],aa+s_*.65,L*.19,3.2,['b8781c','f0c040','fff0a0'])
    leaf(A,p[-1][0],p[-1][1],a+b,L*.2,3,['f0c040','fff0a0'])
def coral(A,x,y,a,L,w,cols,rng,dep=0):
    p=curve(x,y,a,L*.55,rng.uniform(-.35,.35),7); A.ribbon(p,w,w*.7,cols,w*.6,A.along(x,y,a,L),extra=.3)
    if dep<2:
        for s_ in(-1,1): coral(A,p[-1][0],p[-1][1],a+s_*rng.uniform(.4,.65),L*.58,w*.74,cols,rng,dep+1)
    else: A.ball(p[-1][0],p[-1][1],w*.6,[cols[-1],cols[1]])
def legs(A,x,y,a,L,w,s_=1): p=curve(x,y,a-.55*s_,L*.55,0,5)+curve(*curve(x,y,a-.55*s_,L*.55,0,5)[-1],a+.75*s_,L*.6,.2*s_,6)[1:]; A.ribbon(p,w,.6,['7a5a78','4a3450','2a1c30'],w*.6,A.along(x,y,a,L),extra=.5); q=p[5]; A.ball(q[0],q[1],w*.62,['a884a8','4a3450'])
def tent(A,x,y,a,L,w,s_=1):
    p=curve(x,y,a,L*.6,.5*s_,9); X_,Y_=p[-1]; aa=a+.5*s_
    for i in range(12): aa-=.42*s_; X_+=math.cos(aa)*L*.055; Y_+=math.sin(aa)*L*.055; p.append((X_,Y_))
    A.ribbon(p,w,1,['2a1048','6a2fb0','c070ff'],w*.6,A.along(x,y,a,L),extra=.45)
    for q in p[2:9:2]: A.dot(q[0],q[1],'f0b0ff')
def drip(A,x,y,L,w): A.ribbon([(x,y),(x,y+L*.6),(x,y+L)],w,w*.5,['ffe27a','f8b024','c8740f'],w*.6,extra=.4,gloss=1.5); A.ball(x,y+L,w*.55,['fff2b0','f8b024','c8740f'],gloss=1.5)
def eye(A,x,y,r,iris,k='140818'): A.ball(x,y,r,[mixh(iris[1],'000000',.45),mixh(iris[1],'000000',.7)]); A.ball(x,y,r*.74,list(iris)); m=[(x,y-r*.62),(x+r*.24,y),(x,y+r*.62),(x-r*.24,y)]; q=A.ras([m]); [A.o.px(b,a,H(k)) for a,b in zip(*np.nonzero(q))]; A.dot(x-r*.32,y-r*.32,'ffffff')
def jewel(A,x,y,r,cols,met=('fff2b0','e8b040','8a5a18')):
    A.ball(x,y,r,list(met)); m=[(x+math.cos(i*TAU/8+.39)*r*.72,y+math.sin(i*TAU/8+.39)*r*.72) for i in range(8)]; A.put(A.ras([m]),list(cols),r*.55,A.along(x-r*.7,y-r*.7,math.pi/4,r*2),extra=.6,gloss=1.4,cold=True)
def skull_(A,x,y,r,cols=('fffaf0','e4d8bc','a08c70'),e='ff6a4a'):
    A.put(A.ras([[(x-r*.55,y+r*.3),(x+r*.55,y+r*.3),(x+r*.45,y+r*1.15),(x-r*.45,y+r*1.15)]]),list(cols),2); A.ball(x,y,r,list(cols))
    for s_ in(-1,1): A.ball(x+s_*r*.42,y+r*.12,r*.30,'1c1018',gloss=0,extra=0); A.dot(x+s_*r*.42,y+r*.12,e); A.dot(x+s_*r*.42+(-1 if A.fx else 1),y+r*.12,e)
    for i in(-1,0,1): A.dot(x+i*r*.3,y+r*.95,'2a1a1c'); A.dot(x+i*r*.3,y+r*.8,'2a1a1c')
    A.dot(x,y+r*.55,'2a1a1c')
def star4(A,x,y,r,cols=('ffffff','ffe9a0','e8a830')): A.put(A.ras([[(x+math.cos(i*TAU/8-math.pi/2)*(r if i%2==0 else r*.34),y+math.sin(i*TAU/8-math.pi/2)*(r if i%2==0 else r*.34)) for i in range(8)]]),list(cols),r*.4,np.hypot(A.X-A.T([(x,y)])[0][0],A.Y-A.T([(x,y)])[0][1])/r,extra=.2)
GOLD=('6a4010','c88a24','ffe08a'); SILV=('4a4c60','a0a6be','ffffff')
# every style: sprig(A,x,y,angle,length,rng,side) and heart(A,x,y,r)
def s_flower(A,x,y,a,L,r,s): p=curve(x,y,a,L,.5*s,10); A.ribbon(p,3,1.2,['5a3428','9a6446'],2); leaf(A,*p[4],a+.9,L*.32,4,['3f8a4a','a2e07c']); leaf(A,*p[6],a-.7,L*.30,4,['4f9a4a','b4ec84']); blossom(A,*p[-1],max(3,L*.20))
def s_gold(A,x,y,a,L,r,s): leaf(A,x,y,a-.5*s,L*.5,5,list(GOLD)); curl(A,x,y,a,L,max(2.4,L*.12),GOLD,s)
def s_gem(A,x,y,a,L,r,s): shard(A,x,y,a,L,max(4,L*.30),['ffffff','1f7f8f','5fd8d8','d8fffa'])
def s_book(A,x,y,a,L,r,s): leaf(A,x,y,a+.45*s,L*.7,6,['7a2430','c8453f','ff9a78']); leaf(A,x,y,a-.35*s,L*.6,5,['2f6a68','5ab8b0']); curl(A,x,y,a,L*.95,max(2.2,L*.10),GOLD,s)
def s_leaf(A,x,y,a,L,r,s):
    p=curve(x,y,a,L,.9*s,12); A.ribbon(p,3,1,['3a5a24','7ab84a'],2)
    for i in(3,5,7,9): leaf(A,*p[i],a+.9*s*i/12+(.95 if i%4==1 else -.95),L*.36,5.5,['2f7a34','5fbf48','d0f59a'])
    leaf(A,*p[-1],a+.9*s,L*.34,5,['5fbf48','d0f59a'])
def s_sea(A,x,y,a,L,r,s): coral(A,x,y,a,L*.95,max(2.6,L*.11),r.choice((['b8404a','f0706a','ffc4a8'],['c8587a','ff8fae','ffe0e4'],['c86a2a','ffa050','ffe0a8'])),r)
def s_ice(A,x,y,a,L,r,s): shard(A,x,y,a,L,max(3.4,L*.20),['ffffff','4a94cc','9fd8f6','f6fdff'])
def s_rift(A,x,y,a,L,r,s): shard(A,x,y,a,L,max(4,L*.28),['ffd8ff','4a1a98','9a4cf0','f0a8ff']); 
def s_farm(A,x,y,a,L,r,s): wheat(A,x,y,a,L*.92,.5*s)
def s_flame(A,x,y,a,L,r,s): flame_(A,x,y,a,L,max(5,L*.34),.7*s)
def s_night(A,x,y,a,L,r,s):
    p=curve(x,y,a,L,-.6*s,10); A.ribbon(p,3,1.2,['2a2648','6a68a8'],2); blossom(A,*p[-1],max(3,L*.17),('ffe8f8','ff9edb','b04ca0'),'fff0b0'); blossom(A,*p[6],max(2.4,L*.12),('fff0fa','f0a8e8','8a4cb0'),'fff0b0'); A.spark(p[8][0]+4,p[8][1]-5,'c9d0ff',1)
def s_dragon(A,x,y,a,L,r,s): horn(A,x,y,a,L,max(4.5,L*.24),.75*s)
def s_wing(A,x,y,a,L,r,s): feather(A,x,y,a,L,max(5,L*.28),('d8b050','fff4d0','ffffff'))
def s_wither(A,x,y,a,L,r,s): horn(A,x,y,a,L,max(4,L*.20),-.8*s,('14161e','3a4050','6a7488','b8c8dc')); 
def s_ender(A,x,y,a,L,r,s): tent(A,x,y,a,L,max(3.6,L*.17),s)
def s_spider(A,x,y,a,L,r,s): legs(A,x,y,a,L*1.05,max(3,L*.13),s)
def s_undead(A,x,y,a,L,r,s): bone(A,x,y,a,L*.92,max(4.4,L*.20))
def h_moon(A,x,y,r):
    (cx,cy),=A.T([(x,y)]); q=1.0; m=((A.X-cx)**2+(A.Y-cy)**2<=r*r)&~((A.X-cx-r*.5)**2+(A.Y-cy+r*.35)**2<=(r*.78)**2); A.put(m,['fffbe0','f4dc98','c89a58'],r*.5,np.hypot(A.X-cx+r*.6,A.Y-cy)/(r*1.6),extra=.3); star4(A,x+(r*.42 if not A.fx else -r*.42),y-r*.32 if not A.fy else y+r*.32,r*.55,('ffffff','ffc0ec','e060b8'))
def h_shell(A,x,y,r):
    P_=[(x+math.cos(t)*r*1.12,y+r*.6+math.sin(t)*r*1.55) for t in np.linspace(math.pi*1.02,math.pi*1.98,12)]+[(x+r*.35,y+r*.95),(x-r*.35,y+r*.95)]; (cx,cy),=A.T([(x,y+r*.9)]); an=np.arctan2(A.Y-cy,A.X-cx); A.put(A.ras([P_]),['fff0e0','ffb89a','e06a68'],r*.6,np.hypot(A.X-cx,A.Y-cy)/(r*2)*-1+1,add=1.3*np.cos(an*13),extra=.3); A.ball(x,y+r*.55,r*.34,['ffffff','fff0e4','d8b8b0'],gloss=1.6)
def h_flower(A,x,y,r): [leaf(A,x,y,a,r*1.5,r*.7,['3f8a4a','a2e07c']) for a in(.5,2.6,3.6,5.8)]; blossom(A,x,y,r*1.12)
def h_clover(A,x,y,r):
    for i in range(4): a=i*TAU/4+TAU/8; A.ball(x+math.cos(a)*r*.62,y+math.sin(a)*r*.62,r*.58,['d8f8a0','6ccc50','2f8038'])
    A.ball(x,y,r*.34,['fffbd0','ffd84a','c88a1e'])
def h_comb(A,x,y,r):
    for i in range(7): a=i*TAU/6; q=0 if i==6 else r*.86; hx=[(x+math.cos(a)*q+math.cos(j*TAU/6+TAU/12)*r*.5,y+math.sin(a)*q+math.sin(j*TAU/6+TAU/12)*r*.5) for j in range(6)]; A.put(A.ras([hx]),['fff0a0','ffc22e','b8690f'] if i in(6,1,3) else ['d8860f','a85a0c','6a3408'],r*.2,None,gloss=1.4)
def h_flame(A,x,y,r): [flame_(A,x+s*r*.45,y+r*.7,-math.pi/2+s*.42,r*(2.3-abs(s)*.5)*(1 if not A.fy else 1),r*1.0,.5*s) for s in(-1,1,0)]
def h_ice(A,x,y,r): 
    for i in range(6): shard(A,x,y,i*TAU/6-math.pi/2,r*1.35,r*.46,['ffffff','4a94cc','9fd8f6','f6fdff'])
    jewel(A,x,y,r*.5,['ffffff','8fd8ff','2f78c8'],('ffffff','b8e0f8','5a9ac8'))
def h_dragon(A,x,y,r): eye(A,x,y,r,['fff2a0','ffb01e','c8381e'])
def h_star(A,x,y,r): [star4(A,x,y,r*1.05,('fff2b0','f0b83a','b87a1e')) for _ in(0,)]; A.put(A.ras([[(x+math.cos(i*TAU/8+TAU/8-math.pi/2)*(r*.9 if i%2==0 else r*.34),y+math.sin(i*TAU/8+TAU/8-math.pi/2)*(r*.9 if i%2==0 else r*.34)) for i in range(8)]]),['ffffff','ffe9a0','e8a830'],r*.3); star4(A,x,y,r*1.35,('ffffff','fff6d0','ffd95c')); jewel(A,x,y,r*.45,['ffffff','6ad0ff','1f6fc8'])
def h_spider(A,x,y,r): A.ball(x,y+r*.3,r*.9,['7a5a78','3a2a40','1a1020']); A.ball(x,y-r*.6,r*.5,['8a6a88','4a3450','2a1c30']); A.put(A.ras([[(x,y-r*.1),(x+r*.35,y+r*.3),(x,y+r*.8),(x-r*.35,y+r*.3)]]),['ff8a8a','e8304a','8a1020'],2); [A.dot(x+s,y-r*.6,'ff5a5a') for s in(-2,1)]
gem_=lambda *c: (lambda A,x,y,r: jewel(A,x,y,r,list(c)))
STY=dict(flower=(s_flower,h_flower),gold=(s_gold,gem_('ffb0b8','e8203f','7a0a24')),gem=(s_gem,lambda A,x,y,r:jewel(A,x,y,r,['ffffff','5ff0e0','1f7f8f'],('ffffff','b8e8ec','4a8a98'))),book=(s_book,gem_('c0fff0','3f9f98','1a4a50')),leaf=(s_leaf,h_clover),sea=(s_sea,h_shell),ice=(s_ice,h_ice),rift=(s_rift,lambda A,x,y,r:jewel(A,x,y,r,['ffe0ff','e05cf0','5a1aa8'],('f4e4ff','b088e0','4a2a88'))),farm=(s_farm,h_comb),flame=(s_flame,h_flame),night=(s_night,h_moon),dragon=(s_dragon,h_dragon),wing=(s_wing,h_star),wither=(s_wither,lambda A,x,y,r:skull_(A,x,y,r,('a8b0c4','5a6274','262a38'),'7ff0ff')),ender=(s_ender,lambda A,x,y,r:eye(A,x,y,r,['ffd0ff','d060ff','6a1fb8'])),spider=(s_spider,h_spider),undead=(s_undead,lambda A,x,y,r:skull_(A,x,y,r)))
def web(A,x,y,R_,a0,a1,n=5):
    for i in range(n): 
        a=a0+(a1-a0)*i/(n-1); p=curve(x,y,a,R_,0,20); [A.dot(*q,'d8d2e4') for q in p]; [A.dot(q[0]+math.cos(a)*.6,q[1]+math.sin(a)*.6,'b8b0c8') for q in p]
    for r in np.linspace(R_*.28,R_*.92,4):
        for i in range(n-1):
            b0,b1=a0+(a1-a0)*i/(n-1),a0+(a1-a0)*(i+1)/(n-1); P0,P1=(x+math.cos(b0)*r,y+math.sin(b0)*r),(x+math.cos(b1)*r,y+math.sin(b1)*r); m=(x+math.cos((b0+b1)/2)*r*.86,y+math.sin((b0+b1)/2)*r*.86)
            for t in np.linspace(0,1,24): u=1-t; A.dot(u*u*P0[0]+2*u*t*m[0]+t*t*P1[0],u*u*P0[1]+2*u*t*m[1]+t*t*P1[1],'c4bcd4')
def membrane(A,x,y,a,L,s,cols=('4a0a1c','a01f34','ff7a5a')):   # dragon wing: bones with skin between
    an=[a-.55*s,a-.12*s,a+.32*s,a+.75*s]; Ls=[L,L*.96,L*.78,L*.55]; tip=[(x+math.cos(q)*l,y+math.sin(q)*l) for q,l in zip(an,Ls)]; ps=[]
    for i in range(3): mx_,my_=(tip[i][0]+tip[i+1][0])/2,(tip[i][1]+tip[i+1][1])/2; ps.append([(x,y),tip[i],(mx_*.76+x*.24,my_*.76+y*.24),tip[i+1]])
    (bx,by),=A.T([(x,y)]); A.put(A.ras(ps),list(cols),3,np.hypot(A.X-bx,A.Y-by)/L,add=.6*np.sin(np.arctan2(A.Y-by,A.X-bx)*22),extra=.2)
    for q,l in zip(an,Ls): A.ribbon(curve(x,y,q,l,.05*s),max(2.4,L*.09),.8,['f0d8a8','a8705a','5a1a24'],2,extra=.2)
def wingfan(A,x,y,a,L,s,cols=('d8b050','fff4d0','ffffff'),n=6):
    for ring,(k,m) in enumerate(((1,n),(.68,n-1),(.42,n-2))):
        for i in range(m): t=i/max(1,m-1); feather(A,x,y,a+s*(-.62+1.25*t),L*k*(1-.42*t),max(4.5,L*.17),cols)
def corner(st,lv,fx,fy):
    A=Art(96,96,fx,fy); sp,ht=STY[st]; r=random.Random(hash(st)%1000 if False else sum(map(ord,st))*7+lv); c=40; up=math.pi*1.25
    # canvas: frame corner at (40,40); outward is up and left
    n,L,edge=((3,17,0),(5,27,2),(7,37,3))[lv]
    if lv==0 and st in('gold','book'): n=2
    if st=='spider' and lv>=1: web(A,c+4,c+4,22+lv*10,math.pi*.97,math.pi*1.53,5+lv)
    if st=='dragon' and lv>=1: membrane(A,c,c,up,L*1.12,1)
    if st=='wing' and lv>=1: wingfan(A,c+2,c+2,up,L*1.05,1,n=5+lv)
    if st=='farm' and lv>=1: [drip(A,c+16+i*11,c+2,(9,13,7,10)[i],4) for i in range(3)]
    it=[]
    for i in range(n): t=(i-(n-1)/2)/max(1,(n-1)/2); it.append((abs(t),t))
    for ab,t in sorted(it,reverse=True):
        if st=='wing' and lv>=1: break
        if st=='dragon' and lv>=1 and ab<.5: continue
        sp(A,c+2+max(0,t)*7,c+2+max(0,-t)*7,up+t*(.95 if n>3 else .75),L*(1-.36*ab)*r.uniform(.94,1.06),r,1 if t>=0 else -1)
    for i in range(edge):                              # runners along both edges, getting smaller
        q=16+i*13; l=L*(.55-.12*i); sp(A,c+q,c+1,-math.pi/2+.55,l,r,1); sp(A,c+1,c+q,math.pi-.55,l,r,-1)
    ht(A,c+3,c+3,(7,9,11.5)[lv]); 
    if lv==2:
        for a,b in((c+27,c-1),(c-1,c+27)): ht(A,a,b,4.4) if st not in('flame','sea') else None
    if st in('rift','night','wing','gem','ice') and lv: [A.spark(c-r.uniform(6,30),c-r.uniform(6,30),{'rift':'ff9cf8','night':'ffd6f2'}.get(st,'ffffff'),2 if i%2 else 1) for i in range(2+lv*2)]
    if st=='flame' and lv: [A.dot(c-r.uniform(4,34),c-r.uniform(4,34),r.choice(('ffd24a','ff8a2a','fff2a8'))) for i in range(6+lv*4)]
    return A.o
def crown(st,lv,down=False):
    h=48 if down else 72; A=Art(160,h,False,down); sp,ht=STY[st]; r=random.Random(sum(map(ord,st))*3+lv+(9 if down else 0)); cx,cy=80,(h-14 if down else 52); k=.68 if down else 1; n,L=((2,20),(3,30),(5,42))[lv]; L*=k
    if st=='spider' and lv: web(A,cx,cy+2,L*.95,math.pi*1.08,math.pi*1.92,6+lv)
    for s in(-1,1):
        if st=='dragon' and lv: membrane(A,cx+s*7,cy,-math.pi/2+s*.95,L*1.25,s)
        if st=='wing' and lv: wingfan(A,cx+s*6,cy,-math.pi/2+s*.92,L*1.25,s,n=5+lv)
        for i in range(n-1,-1,-1):
            t=(i+.6)/n
            if st=='wing' and lv: continue
            if st=='dragon' and lv and i>1: continue
            sp(A,cx+s*(5+i*(9 if lv<2 else 10)),cy+1,-math.pi/2+s*(.30+t*.85),L*(1.02-.46*t),r,s)
        for i in range(lv+1): q=L*.8+13*i+8; sp(A,cx+s*q,cy+1,-math.pi/2+s*1.0,L*(.42-.07*i),r,s) if q<70 else None
    if lv and st in('gem','ice','rift'): sp(A,cx,cy+2,-math.pi/2,L*1.08,r,1)
    if lv and st in('flower','leaf','night','farm','sea','flame'): sp(A,cx-5,cy,-math.pi/2-.16,L*.95,r,-1); sp(A,cx+5,cy,-math.pi/2+.16,L*.95,r,1)
    if st=='farm' and lv and not down: [drip(A,cx+x,cy+3,6+abs(x)%7,4) for x in(-34,-21,21,34)]
    ht(A,cx,cy-(3 if not down else 0),(7,9.5,12.5)[lv]*(.85 if down else 1)); 
    if lv==2: [ht(A,cx+s*24,cy+1,5) for s in(-1,1) if st not in('flame','sea')]
    if st in('rift','night','wing','gem','ice') and lv: [A.spark(cx+r.uniform(-60,60),cy-r.uniform(10,40)*k,'ffffff',2 if i%2 else 1) for i in range(3+lv*2)]
    return A.o
def side(st,left):                                  # 40 x 80, frame edge at x=26 (left version)
    A=Art(40,80,not left,False); sp,ht=STY[st]; r=random.Random(sum(map(ord,st))+5)
    for s in(-1,1): sp(A,27,40+s*20,math.pi+s*.75,17,r,s); sp(A,27,40+s*10,math.pi+s*.42,24,r,s)
    ht(A,26,40,6.5); return A.o
def bud(st,down):                                   # 56 x 32 for long edges, frame edge at y=24 (top version)
    A=Art(56,32,False,down); sp,ht=STY[st]; r=random.Random(sum(map(ord,st))+8)
    for s in(-1,1): sp(A,28+s*12,25,-math.pi/2+s*.85,14,r,s); sp(A,28+s*5,25,-math.pi/2+s*.35,20,r,s)
    ht(A,28,24,5); return A.o
def sheet(st):
    S=C(512,512)
    for lv in range(3):
        for j,(fx,fy) in enumerate(((0,0),(1,0),(0,1),(1,1))): S.paste(corner(st,lv,bool(fx),bool(fy)),j*96,lv*96)
        S.paste(crown(st,lv),lv*160,288); S.paste(crown(st,lv,True),lv*160,360)
    S.paste(side(st,True),384,0); S.paste(side(st,False),424,0); S.paste(bud(st,False),384,80); S.paste(bud(st,True),440,80); return S
PAL=dict(flower=('3a1d3e','a84a7a','6a2c5a','3c1a38','ff9ec4'),gold=('2a1a10','8a5a1c','5a3a16','2c1a0c','ffd35a'),gem=('0c2630','2a7f8a','1a5562','0c2c36','b8fff6'),book=('2e1822','8a4a3c','5c2c2e','2e141c','ffd06a'),leaf=('10261a','3f7a3c','25522c','0f2a1a','e8ff9a'),sea=('08183a','2a78b0','134a80','082444','bff4ff'),ice=('14264a','6aa8d8','3a6ea4','1a3a64','ffffff'),rift=('1a0830','8a2ab0','541a7c','26093e','ff9cf8'),farm=('4a2410','e09030','a05c1c','4e2a0e','fff0a0'),flame=('200a10','c03a18','6a1a18','26080c','ffd24a'),night=('0e1030','4a4a98','2a2c66','121434','fff3c4'),dragon=('1c0814','9a2034','561424','200810','ffb01e'),wing=('2a3a6a','c8b070','8a86a8','4a4a78','fffbe0'),wither=('0c0e16','3a4a62','20283a','0c1018','8fefff'),ender=('0c0618','4a2080','28104a','10061e','f090ff'),spider=('140c18','5a2a3a','341a2a','160c16','ff5a5a'),undead=('121a14','4a6a4a','2a4030','101a14','c8f0a0'))
KIND_S=dict(flower='trees',leaf='trees',farm='field',night='trees',dragon='peaks',ice='peaks',flame='peaks',gem='shards',rift='shards',gold='ruin',book='ruin',wither='ruin',undead='graves',sea='waves',ender='islands',spider='cave',wing='clouds')
def land(st):
    """512 x 60 landscape that repeats sideways, and its 512 x 40 front layer"""
    a,b,c,d,e=[H(q) for q in PAL[st]]; kd=KIND_S[st]; r=random.Random(sum(map(ord,st))); w,h=512,60; o=C(w,h); X_=np.arange(w); P=TAU/w; BY=[[0,8,2,10],[12,4,14,6],[3,11,1,9],[15,7,13,5]]
    for y in range(h):
        for x in range(w): k=min(1,(y/(h-6))**1.25)*7; q=int(k)+(1 if (k-int(k))*16>BY[y%4][x%4] else 0); o.px(x,y,mix(a,b,min(1,q/7)))
    for _ in range(70): x,y=r.randrange(w),r.randrange(0,40); o.px(x,y,mix(a,e,r.uniform(.25,.8)))
    for _ in range(7): x,y=r.randrange(w),r.randrange(4,30); [o.px((x+i)%w,y+j,mix(b,e,.8 if i==j==0 else .4)) for i,j in((0,0),(1,0),(-1,0),(0,1),(0,-1))]
    sx=128
    for off in(0,):                                 # moon or sun, twice
        for y in range(-11,12):
            for x in range(-11,12):
                q=math.hypot(x,y)
                if q<9.5: o.px((sx+off+x)%w,17+y,mix(mix(b,e,.75),b,.45 if x+y>5 else 0))
                elif q<11.5 and (x+y)%2==0: o.px((sx+off+x)%w,17+y,mix(a,e,.35))
    def base(amp,mid,f): p=[r.uniform(0,TAU) for _ in f]; return mid-amp*sum(np.sin(X_*P*k+q)/(i+1) for i,(k,q) in enumerate(zip(f,p)))/1.6
    def fillc(H_,col,top,tgt=o,hh=h):
        for x in range(w):
            y0=int(max(0,H_[x])); 
            for y in range(y0,hh): z=y-y0; tgt.px(x,y,top if z==0 else mix(top,col,.6) if z==1 else mix(col,d,min(.75,z/26)) if (x*7+y*13)%11 else mix(col,top,.18))
    def feats(H_,col,lit,scale,n,tgt=o,hh=h):
        for i in range(n):
            x0=int((i+r.uniform(.1,.9))*w/n); g=int(H_[x0%w]); s=scale*r.uniform(.7,1.25)
            def p(x,y,c): 
                if 0<=y<hh: tgt.px(int(x)%w,int(y),c)
            if kd=='trees':
                for y in range(int(9*s)): p(x0,g-y,mix(col,K,.3)); p(x0+1,g-y,mix(col,K,.3))
                for _ in range(int(16*s)):
                    ax,ay=x0+r.gauss(0,5*s),g-9*s-r.random()*7*s; q=r.uniform(1.5,3.6)*s**.5
                    for yy in range(int(-q),int(q)+1):
                        for xx in range(int(-q*1.3),int(q*1.3)+1):
                            if (xx/1.3)**2+yy*yy<=q*q: p(ax+xx,ay+yy,lit if yy<-q*.3 else mix(col,lit,.45) if xx<0 else col)
            elif kd=='field':
                for y in range(int(11*s)): p(x0+(y//4),g-y,mix(col,lit,.4+.05*y)); 
                for y in range(int(6*s),int(12*s),2): p(x0+y//4-1,g-y,lit); p(x0+y//4+1,g-y,lit)
            elif kd in('peaks','shards'):
                H0=int((20 if kd=='peaks' else 24)*s); wd=(1.0 if kd=='peaks' else .26); ln=0 if kd=='peaks' else r.uniform(-.4,.4)
                for y in range(H0):
                    hw=int((H0-y)*wd*(1 if kd=='peaks' else min(1,(H0-y)/6)*2.4 if y>H0*.6 else 1.9))+1; hw=min(hw,5+int(3*s)) if kd=='shards' else hw
                    for xx in range(-hw,hw+1): p(x0+xx+ln*y,g-y+2,(mix(e,lit,.4) if kd=='peaks' and st=='ice' and y>H0*.62+((xx*5)%3) else lit if xx<-hw*.2 else mix(col,d,.35)) if not(st in('flame','dragon') and kd=='peaks' and y>H0*.8) else mix(e,lit,.4))
                if st=='flame': [p(x0+int(1.6*math.sin(y*.6)),g-H0+y+2,e if y%3 else mix(e,b,.5)) for y in range(H0-4)]
            elif kd=='ruin':
                hh_=int(r.uniform(12,24)*s)
                for y in range(hh_):
                    for xx in range(6): p(x0+xx,g-y+1,lit if xx==0 else mix(col,lit,.4) if xx in(1,3) else mix(col,d,.25))
                for xx in range(-2,8): p(x0+xx,g-hh_+1,lit); p(x0+xx,g-hh_+2,col)
                if i%2==0 and st!='wither': [p(x0+xx,g-hh_-2+abs(xx-20)//7,lit) or p(x0+xx,g-hh_-1+abs(xx-20)//7,col) for xx in range(0,w//n)]
                if st=='wither': [p(x0+2+q,g-hh_-j,e) for q in(0,1) for j in range(1,4-q)]
            elif kd=='graves':
                for y in range(int(11*s)):
                    for xx in range(-4,5): 
                        if y<8*s or xx*xx+(y-8*s)**2<18: p(x0+xx,g-y+1,lit if xx==-4 or y>10*s else col)
                [p(x0,g-y,d) for y in range(4,9)]; [p(x0+q,g-7,d) for q in(-1,1)]
            elif kd=='waves':
                q=int(9*s)
                for t in range(26): an=t*.24; rr=q*(1-t/40); [p(x0+math.cos(an+3.3)*rr,g-q*.6+math.sin(an+3.3)*rr+z,(mix(e,W,.4) if z==0 else lit if z<2 else col)) for z in range(3)]
            elif kd=='islands':
                yy0=r.randrange(12,34); ww=int(r.uniform(9,19)*s)
                for xx in range(-ww,ww+1): 
                    dd=int((1-abs(xx)/(ww+1))**.7*ww*.8)+1; [p(x0+xx,yy0+y,lit if y<1 else mix(col,lit,.4) if y<3 else mix(col,d,y/(ww))) for y in range(dd)]
                [p(x0-3+q,yy0-y,mix(col,d,.3)) for q in range(3) for y in range(1,int(12*s))]; [p(x0-2,yy0-int(12*s)-q,e) for q in range(2)]
            elif kd=='cave':
                q=int(r.uniform(8,20)*s); [p(x0+xx,y,lit if xx<0 and abs(xx)>=(q-y)*.3-1 else col) for y in range(q) for xx in range(-int((q-y)*.35),int((q-y)*.35)+1)]
                if i%2: L=r.randrange(12,30); [p(x0,y,mix(b,W,.3)) for y in range(q,q+L)]; [p(x0+a_,q+L+b_,K if (a_,b_)!=(0,1) else e) for a_ in(-1,0,1) for b_ in(0,1,2)]; [p(x0+s_*k_,q+L+k_//2,K) for s_ in(-1,1) for k_ in(2,3)]
            elif kd=='clouds':
                for _ in range(7):
                    ax,q=x0+r.gauss(0,12),r.uniform(3,8)*s
                    for yy in range(int(-q),1):
                        for xx in range(int(-q*1.7),int(q*1.7)+1):
                            if (xx/1.7)**2+yy*yy<=q*q: p(ax+xx,g+yy,mix(e,W,.3) if yy<-q*.6 else lit if yy<-q*.2 else mix(lit,col,.5))
    h1=base(5,40,(2,5,9)); far=mix(c,b,.45); feats(h1,far,mix(far,e,.30),.75,14); fillc(h1,far,mix(far,e,.3)); h2=base(4,50,(3,7,11)); feats(h2,c,mix(c,e,.42),1.0,9); fillc(h2,c,mix(c,e,.42))
    for x in range(w):
        for y in range(h-9,h): 
            if (y-(h-9))*16/9>BY[y%4][x%4]: o.px(x,y,mix(o.a[y,x,:3],K,.35))
    f=C(w,40); h3=base(3,30,(2,6,13)); feats(h3,mix(c,d,.35),mix(c,e,.35),1.15,11,f,40) if kd not in('cave','islands') else None; fillc(h3,mix(c,d,.4),mix(c,e,.38),f,40); return o,f
def full(st): S=sheet(st); a,b=land(st); S.paste(a,0,410); S.paste(b,0,471); return S
def job(st): full(st).img().save(f'/home/claude/art2/out/deco_{st}.png'); return st
def demo(st,lv,base=None,w=230,h=130):
    D=Image.open(f'/home/claude/art2/out/deco_{st}.png'); c=Image.new('RGBA',(w+90,h+80)); x,y=45,46; c.paste((26,20,34,255),(x,y,x+w,y+h)); 
    if base: 
        from themes import nine; c.alpha_composite(nine(base,w,h,0,0,96,96,24),(x,y))
    if lv==2:
        for s in(0,1): c.alpha_composite(D.crop((384+s*40,0,424+s*40,80)),((x-24) if s==0 else x+w-16,y+h//2-40))
    if lv: 
        L=lv; c.alpha_composite(D.crop((L*160,288,L*160+160,360)),(x+w//2-80,max(0,y-50))); c.alpha_composite(D.crop((L*160,360,L*160+160,408)),(x+w//2-80,y+h-14))
    for j,(a,b) in enumerate(((x-38,y-38),(x+w-58,y-38),(x-38,y+h-58),(x+w-58,y+h-58))): q=D.crop((j*96,lv*96,j*96+96,lv*96+96)); c.paste(q,(a,b),q)
    return c
if __name__=='__main__':
    from multiprocessing import Pool
    with Pool(2) as p: p.map(job,list(STY))
    P=Image.new('RGB',(3*324,17*214),'#6f8fb8')
    for i,st in enumerate(STY):
        for lv in range(3): q=demo(st,lv); P.paste(q,(lv*324,i*214),q)
    P.save('/home/claude/t9.png')
    Z=Image.new('RGB',(1040,17*62),'#1a1420')
    for i,st in enumerate(STY): q=Image.open(f'/home/claude/art2/out/deco_{st}.png'); Z.paste(q.crop((0,410,512,470)),(0,i*62)); z=q.crop((0,471,512,511)); Z.paste(z,(520,i*62+20),z)
    Z.save('/home/claude/t10.png'); P.crop((0,0,972,9*214)).save('/home/claude/t9a.png'); P.crop((0,9*214,972,17*214)).save('/home/claude/t9b.png')
