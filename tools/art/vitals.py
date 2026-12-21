import sys; sys.path.insert(0,'/home/claude/art2')
from relief import *
from scipy.ndimage import binary_dilation, zoom
def field(w,h): y,x=np.mgrid[0:h,0:w].astype(float); return x+.5,y+.5
def lerpc(stops,k):
    k=np.clip(k,0,1); o=np.zeros(k.shape+(3,)); 
    for (a,c),(b,e) in zip(stops,stops[1:]):
        m=(k>=a)&(k<=b); q=((k-a)/(b-a))[...,None]; o=np.where(m[...,None],H(c)*(1-q)+H(e)*q,o)
    return o
def quant(c,n=14): return np.round(c/n)*n
def forge(mask,cols,ht,s=1.1,gloss=1,p=22,cold=False,extra=0,outline=True,blur=.55,tone=0):
    """mask, colors and heights -> picture with outline"""
    h,w=mask.shape; m=np.pad(mask,1); hh=np.pad(ht,1); cc=np.pad(quant(np.clip(cols,0,255)),((1,1),(1,1),(0,0)))
    t=light(hh,s,blur=blur,gloss=gloss,p=p)+tone; sil=edt(m); gy,gx=np.gradient(gf(m.astype(float),1.2)); far=(-gx*.6-gy*.6)>.10
    if extra: t=np.where((sil>1)&(sil<=2.3)&far&(t<0),t+extra,t)
    o=C(w+2,h+2); o.a=paint(cc,np.clip(t,-1,1),m,cold)
    if outline:
        for y in range(h+2):
            for x in range(w+2):
                if m[y,x]: continue
                nb=[(x+i,y+j) for i,j in((1,0),(0,1),(-1,0),(0,-1)) if 0<=x+i<w+2 and 0<=y+j<h+2 and m[y+j,x+i]]
                if nb: c=cc[nb[0][1],nb[0][0]]; o.px(x,y,mix(c*.26,SH,.32)*(1.3 if any(a>x or b>y for a,b in nb) else .8))
    return o
def dome(m,R): d=edt(m); return R*np.sqrt(np.clip(1-(1-np.clip(d/R,0,1))**2,0,1))
def poly(w,h,*ps,k=8):
    im=Image.new('L',(w*k,h*k),0); d=ImageDraw.Draw(im)
    for p in ps: d.polygon([(x*k,y*k) for x,y in p],fill=255)
    return np.array(im.resize((w,h),Image.BOX))>127
def ell(w,h,x,y,rx,ry,a=0): X,Y=field(w,h); u,v=X-x,Y-y; c,s=math.cos(a),math.sin(a); return ((u*c+v*s)/rx)**2+((-u*s+v*c)/ry)**2<=1
def heartmask(n=24,cx=None,cy=0,sc=1.0):     # classic curve, slightly plump
    cx=n/2 if cx is None else cx; X,Y=field(n,n); u=(X-cx)/(n*.43*sc); v=-(Y-n*.44-cy)/(n*.43*sc)
    return ((u*u+(v*1.06+.02)**2-.74*np.abs(u)*.0-.0)*0+ (u*u+(1.12*v-.78*np.sqrt(np.abs(u)+1e-9)+.30)**2))<=.98
def dropmask(n=24):
    X,Y=field(n,n); m=np.hypot(X-n/2,Y-n*.63)<=n*.33; w=np.clip((Y-n*.04)/(n*.46),0,1)**1.25*n*.31; return m|((np.abs(X-n/2)<=w)&(Y<n*.6)&(Y>n*.03))
N=30
def put(m,x=3,y=3): o=np.zeros((N,N),bool); o[y:y+m.shape[0],x:x+m.shape[1]]=m; return o
HM=put(heartmask()); DM=put(dropmask())
X,Y=field(N,N); ang=np.arctan2(Y-15,X-15)
def facet(m,cx,cy,n,rot=0,depth=3.2,tbl=.38,R=11):
    """cut gem: flat table in the middle, n sloping sides"""
    a=np.arctan2(Y-cy,X-cx)+rot; k=(np.floor(a/(2*np.pi)*n)+.5)*2*np.pi/n-rot; r=((X-cx)*np.cos(k)+(Y-cy)*np.sin(k))/R; h=depth*(1-np.clip((r-tbl)/(1-tbl),0,1)); return h*2.0, r<tbl
def layer(*L):
    o=C(N+2,N+2)
    for l in L: o.paste(l,0,0)
    return o
def spark(o,x,y,c='ffffff',r=2):
    for i in range(-r,r+1):
        for a,b in((i,0),(0,i)): o.px(x+a,y+b,mix(H('ffffff'),H(c),abs(i)/r*.9))
    return o
def gleam(o,pts,c=W):
    for x,y in pts: o.px(x+1,y+1,c)
    return o
KL=(X+Y*.9-10)/36.
def h_rose():
    c=lerpc([(0,'ff6a78'),(.45,'ee2f4c'),(1,'b3123f')],KL); o=forge(HM,c,dome(HM,9)*1.15,extra=.5)
    return gleam(o,[(8,8),(9,8),(8,9),(9,9),(7,9),(8,7),(10,8),(7,11),(12,7)])
def flamecrown(cols):
    fl=poly(N,N,[(3,13),(2,7),(6,9),(6,3),(10,7),(13,0),(17,7),(21,1),(22,7),(27,5),(27,13),(22,20),(8,20)]); d=(Y)/20.; return forge(fl,lerpc(cols,d),dome(fl,4),s=.8,extra=.3)
def h_ember():
    b=flamecrown([(0,'c42a14'),(.45,'f0601c'),(.75,'ffb02e'),(1,'ffe27a')]); m=HM&(Y>7.5)|put(heartmask(24,cy=1.2)); c=lerpc([(0,'ffd23e'),(.30,'ff9a22'),(.6,'ea4b1a'),(1,'8e1524')],KL)
    cr=np.abs(np.sin(X*.62+np.sin(Y*.5)*1.6)+np.cos(Y*.55+X*.2))<.17; ht=dome(m,8); c=np.where((cr&(edt(m)>2))[...,None],H('ffe98a'),c); o=forge(m,c,ht-cr*.9,extra=.55); return gleam(layer(b,o),[(8,10),(9,10),(8,11),(7,11)])
def h_honey():
    m=HM; c=lerpc([(0,'ffe25a'),(.45,'f7ae1e'),(1,'b4640f')],KL); hx=np.zeros((N,N))
    for j in range(-1,8):
        for i in range(-1,8):
            cx,cy=i*6+(3 if j%2 else 0)+1.5,j*5.2+1.5; q=np.maximum(np.abs(X-cx)*1.0,np.abs(X-cx)*.5+np.abs(Y-cy)*.9); hx=np.maximum(hx,(q<2.55)*1.0)
    d=dome(m,8); ht=d-hx*1.1*(edt(m)>1.5); c=np.where((hx>0)[...,None],c,mix(c,H('fff0a0'),.35)); o=forge(m,c,ht,extra=.45)
    dr=poly(N,N,[(5,2),(13,1),(15,4),(18,1),(25,2),(27,8),(26,13),(24,14),(23,9),(20,9),(19,16),(17,16),(16,9),(11,9),(10,13),(8,13),(7,9),(4,9),(3,6)])&binary_dilation(m); dr|=ell(N,N,18,16.5,1.6,1.9); q=forge(dr,lerpc([(0,'fff2a6'),(1,'ffbe2a')],Y/16),dome(dr,4)*1.4,gloss=1.6,extra=.2)
    return gleam(layer(o,q),[(7,5),(8,5),(7,6),(20,5),(21,5),(17,14)])
def petals(cx,cy,r,rx,ry,n=5,rot=-math.pi/2): return [ell(N,N,cx+r*math.cos(rot+i*2*math.pi/n),cy+r*math.sin(rot+i*2*math.pi/n),rx,ry,rot+i*2*math.pi/n) for i in range(n)]
def flowr(cx,cy,r,c1,c2,mid):
    ps=petals(cx,cy,r,r*.95,r*.74); m=np.zeros((N,N),bool); ht=np.zeros((N,N))
    for p in ps: m|=p; ht=np.maximum(ht,dome(p,3)*1.1)
    k=np.hypot(X-cx,Y-cy)/(r*2); cen=ell(N,N,cx,cy,max(1.1,r*.42),max(1.1,r*.42)); c=lerpc([(0,c2),(.5,c1),(1,mixh(c1,'ffffff',.25))],k); c=np.where(cen[...,None],H(mid),c)
    return [forge(m,c,ht+cen*.8,s=.8,extra=.15)]
def mixh(a,b,k): return '%02x%02x%02x'%tuple(int(v) for v in mix(H(a),H(b),k))
def leafs(ps): return [forge(p,lerpc([(0,'b8ec86'),(1,'3f8a4a')],KL*1.1),dome(p,2.4),extra=.2) for p in ps]
def h_blossom():
    c=lerpc([(0,'ffc2dc'),(.4,'ff7fb4'),(.75,'d94a90'),(1,'8f2c74')],KL); v=np.abs(((X-15)*(1 if 1 else 1)+np.sin(Y*.35)*2.2))<.55; ht=dome(HM,8)*1.1-v*.6*(edt(HM)>3); o=forge(HM,c,ht,extra=.55)
    lf=leafs([ell(N,N,23,22.5,4.4,1.9,-.7),ell(N,N,15.5,26,4,1.7,.5)]); return gleam(layer(o,*lf,*flowr(21,19,3.4,'ffb3d4','ee4f96','ffd84a'),*flowr(7.5,6,2.3,'ffd0e4','f77fb2','ffe27a')),[(7,10),(8,10),(7,11),(8,11),(6,11)])
def h_star():
    c=lerpc([(0,'d9c2ff'),(.35,'9a6bf0'),(.7,'5a34c4'),(1,'2b1a78')],KL); h1,t=facet(HM,15,13,9,.3,3,.34,12); c=np.where(t[...,None],mix(c,H('c9a8ff'),.35),c); o=forge(HM,c,h1+dome(HM,2.5),s=1.0,extra=.6,cold=True,blur=.35)
    st=poly(N,N,[(15,5),(17,11),(23,13),(17,15),(15,22),(13,15),(7,13),(13,11)]); q=forge(st,lerpc([(0,'ffffff'),(.5,'ffe9a0'),(1,'ffb84a')],np.hypot(X-15,Y-13)/9),dome(st,3)*1.2,extra=.2); o=layer(o,q)
    [spark(o,*p) for p in((6,8,'d8c8ff',2),(26,6,'ffe9a0',2),(24,20,'c9a8ff',1),(10,22,'9ad8ff',1))]; return o
def h_prism():
    hue=(ang+2.6)/(2*np.pi); hue=hue%1; c=lerpc([(0,'fff38a'),(.16,'ff9a3a'),(.32,'ff3f6a'),(.46,'e03fc8'),(.6,'5a4af0'),(.74,'2fb8f0'),(.88,'4ae07a'),(1,'fff38a')],hue); h1,t=facet(HM,15,13,12,.1,3.2,.40,12); c=np.where(t[...,None],mix(c,W,.42),c); o=forge(HM,c,h1+dome(HM,2.5),s=1.0,extra=.7,blur=.35,cold=True)
    cw=poly(N,N,[(6,1),(9,5),(12,0),(15,4),(18,0),(21,5),(24,1),(23,8),(7,8)]); b=forge(cw,lerpc([(0,'fff2b0'),(1,'e8a020')],Y/9),dome(cw,3)*1.2,extra=.2); o=layer(o,b)
    for x,g in((10,'ff4a6a'),(16,'6af0ff'),(22,'ff4a6a')): o.px(x-1,7,H(g)); o.px(x,7,H(g)*.7); o.px(x-1,6,mix(H(g),W,.6))
    [spark(o,*p) for p in((9,12,'fff6c0',2),(25,17,'ffc0f0',2),(17,25,'b0f0ff',1))]; return o
def dead(m):
    n=np.random.default_rng(3); ht=dome(m,8)*.9; c=lerpc([(0,'8a2a38'),(.5,'5a1424'),(1,'2a0a18')],KL); 
    cr=np.zeros((N,N),bool); 
    for pts in([(16,6),(13,10),(17,13),(13,17),(16,21),(14,25)],[(17,13),(22,12),(24,15)],[(13,17),(8,16),(7,13)],[(13,10),(9,8)]):
        im=Image.new('L',(N,N),0); ImageDraw.Draw(im).line(pts,fill=255,width=2 if len(pts)>3 else 1); cr|=np.array(im)>0
    c=np.where(cr[...,None],H('16060e'),c); return forge(m,c,ht-cr*2.6,extra=.25,gloss=.5)
def d_drop():
    c=lerpc([(0,'9adcff'),(.4,'3f8df0'),(1,'1c3cb0')],KL); return gleam(forge(DM,c,dome(DM,8)*1.15,extra=.6),[(10,15),(10,16),(11,14),(10,17),(11,15),(14,7)])
def swirl(m,c1,c2,c3):
    r=np.hypot(X-15,Y-18); a=np.arctan2(Y-18,X-15); k=(np.sin(a*1+r*.75)+1)/2; return lerpc([(0,c1),(.5,c2),(1,c3)],k),k
def d_tide():
    c,k=swirl(DM,'0f6f94','1fb4c4','8ff4e4'); foam=k>.93; c=np.where(foam[...,None],H('f0fffb'),c); o=forge(DM,c,dome(DM,8)+k*1.8,extra=.5,cold=True); cs=ell(N,N,22,24,4,3); 
    q=forge(cs,lerpc([(0,'ffe2c4'),(1,'f08f86')],(X-18)/8),dome(cs,3)+np.abs(np.sin(np.arctan2(Y-27,X-22)*5))*1.0,extra=.2); return gleam(layer(o,q),[(10,14),(10,15),(14,7)])
def d_frost():
    sh=poly(N,N,[(4,15),(9,17),(9,23),(5,22)],[(26,13),(21,17),(21,23),(26,21)],[(10,3),(13,8),(10,13)],[(20,4),(17,9),(20,13)],[(15,29),(11,24),(19,24)]); b=forge(sh,lerpc([(0,'f4fdff'),(1,'6fb4e4')],Y/30),dome(sh,2)*1.3,cold=True); h1,t=facet(DM,15,18,8,.2,3.2,.36,9.5); c=lerpc([(0,'ffffff'),(.4,'a8def8'),(1,'3f7fc4')],KL); c=np.where(t[...,None],mix(c,W,.4),c)
    o=layer(b,forge(DM,c,h1+dome(DM,2),cold=True,extra=.6,blur=.35)); 
    for i in range(-4,5): o.px(16+i,19,W); o.px(16,19+i,W)
    for a,b_ in((-2,-2),(2,2),(-2,2),(2,-2),(-3,-3),(3,3),(3,-3),(-3,3)): o.px(16+a,19+b_,H('eafcff'))
    return o
def d_moon():
    c=lerpc([(0,'8a94f0'),(.45,'4650c8'),(1,'1a1a5e')],KL); o=forge(DM,c,dome(DM,8),extra=.5,cold=True); mo=ell(N,N,14.5,18,6,6)&~ell(N,N,17.8,16.4,5.2,5.2); q=forge(mo,lerpc([(0,'fffbe0'),(1,'e8b860')],(X+Y-20)/18),dome(mo,2.5)*1.3,extra=.2); o=layer(o,q)
    [spark(o,*p) for p in((20,17,'fff3c4',2),(17,8,'c9d0ff',1),(21,23,'c9d0ff',1))]; return o
def d_storm():
    c=lerpc([(0,'d0a0ff'),(.4,'8a4df0'),(1,'331a80')],KL); n=np.sin(X*.7+np.sin(Y*.6)*1.4)*.5; o=forge(DM,c,dome(DM,8)+n,extra=.5); b=poly(N,N,[(18,6),(9,19),(14,19),(11,28),(22,15),(16.5,15),(21,6)]); q=forge(b,lerpc([(0,'fffbd0'),(1,'ffc21e')],(Y-6)/22),dome(b,2.5)*1.4,extra=.1); return layer(o,q)
def d_cosmic():
    r=np.hypot(X-15,Y-18); a=np.arctan2(Y-18,X-15); k=(np.sin(a*2+r*.8)+1)/2; c=lerpc([(0,'160c44'),(.35,'3a2aa8'),(.65,'a03cd0'),(.88,'ff7fd0'),(1,'ffe0f4')],k*(1.1-r/18)); o=forge(DM,c,dome(DM,8)*.9,extra=.6,cold=True); core=ell(N,N,15,18,2.4,1.9); o=layer(o,forge(core,np.broadcast_to(H('fff6d8'),(N,N,3)).copy(),dome(core,2),outline=False))
    rg=ell(N,N,15,18,13,4,-.35)&~ell(N,N,15,18,11.2,2.6,-.35); rg&=~(DM&((Y-18)+(X-15)*.36<0)); q=forge(rg,lerpc([(0,'ffe9a0'),(1,'ff8fd8')],X/30),dome(rg,1.5)); o=layer(o,q); [spark(o,*p) for p in((12,11,'ffffff',1),(20,24,'bfe0ff',1),(16,6,'ffd6f2',1))]; return o
HEARTS=[h_rose,h_ember,h_honey,h_blossom,h_star,h_prism]; DROPS=[d_drop,d_tide,d_frost,d_moon,d_storm,d_cosmic]
if __name__=='__main__':
    P=Image.new('RGB',(7*34,68),'#2a2233')
    for j,(L,m) in enumerate(((HEARTS,HM),(DROPS,DM))):
        for i,o in enumerate([f() for f in L]+[dead(m)]): q=o.img(); P.paste(q,(i*34+1,j*34+1),q)
    P.resize((P.width*7,P.height*7),0).save('/home/claude/t2.png')
