import sys; sys.path.insert(0,'/home/claude/art3')
import vitals as V
from vitals import *
src=open('/home/claude/art/art.py').read(); ns={}; exec(src[src.index('THEMES={'):src.index('def KIND')],dict(H=H,dict=dict),ns); THEMES=ns['THEMES']
i=src.index('def T(kind'); j=src.index('ORN=dict('); exec(src[i:j],dict(H=H,THEMES=THEMES)); 
class _D: pass
THEMES={'wood':dict(zip('kind fr fl fd inn in2 slot edge sel btn txt sub acc'.split(),[v if i in(0,10,11,12) else H(v) for i,v in enumerate(('wood','a8743e','e2b574','3a2212','2b1d14','35251a','1b120b','7e5631','ffdc8c','8c5d33','fff2dc','dcbd95','ffc766'))])),**THEMES}         # plain oak, nothing else; the first one
# metal of the brackets and beads, material, gem color
X_=dict(wood=('cb9152','bark','aab4bc'),blossom=('e6b25a','wood','ff6fae'),gold=('f2c14a','gold','e0304a'),crystal=('cfeef0','gem','7ff0e4'),storybook=('e8b04a','leather','3f8f8a'),meadow=('c9a24a','vine','ffd84a'),ocean=('e2c07a','rope','fff1e0'),frost=('dcecf6','ice','5ab4f0'),amethyst=('c8a8e8','gem','ff6fe0'),honey=('ffd24a','hex','ff8a1e'),ember=('8a7a7c','lava','ff7a1e'),night=('c4c8ee','stars','ff9edb'),dragon=('d8a040','scale','ffb01e'),superior=('f0c04a','ivory','6ad0ff'))
def motif(kind,u,v,T,met,gem):
    """relief along a band. u = along (repeats after 48), v = -1..1 across. Returns height and colors."""
    h=np.zeros(u.shape); c=np.broadcast_to(T['fr'],u.shape+(3,)).copy(); P=2*np.pi
    def cc(m,col): c[m]=col if isinstance(col,np.ndarray) else H(col)
    if kind in('wood','vine','bark'):
        h+=.35*np.sin(v*7+np.sin(u*P/24)*1.2); w=np.sin(u*P/24)*.55; m=np.abs(v-w)<.26; h+=m*1.1; cc(m,met if kind=='wood' else '9ad05a')
        for k in(0,24):
            for off,sg in((6,-1),(18,1)): q=(((u-k-off+24)%48-24)/2.8)**2+((v+sg*.45)/.5)**2<1; h+=q*1.5; cc(q,'8fd06a' if kind=='wood' else 'e8f58a')
        q=(((u-12+24)%48-24)/2.6)**2+(v/.75)**2<1; h+=q*1.6; cc(q,'ff9ec4' if kind=='wood' else 'fff3a8'); q=(((u-12+24)%48-24)/1.0)**2+(v/.3)**2<1; cc(q,'ffe27a')
    elif kind=='gold':
        a=np.sin(u*P/12); m=np.abs(v-a*.6)<.32; n=np.abs(v+a*.6)<.32; h+=np.maximum(m*(1.3+.8*np.cos(u*P/12)),n*(1.3-.8*np.cos(u*P/12))); cc(~(m|n),T['fr']*.42); q=(((u-12+24)%48-24)/3.4)**2+(v/.95)**2<1; h=np.where(q,2.6*(1-np.abs((u-12+24)%48-24)/5),h); cc(q,gem)
    elif kind in('gem','ice'):
        k=np.abs(((u*1.0+v*4)%16)-8)/8; k2=np.abs(((u-v*6)%24)-12)/12; h+=3.2*np.maximum(k,k2); cc(k2>.80,T['fl']); 
        if kind=='ice': m=v<-.35+.4*np.abs(np.sin(u*P/16)); h+=m*1.4; cc(m,'ffffff')
    elif kind=='leather':
        r=np.random.default_rng(2).random((64,64)); h+=r[(np.abs(v*9).astype(int))%64,(u.astype(int))%48]*.7; m=(np.abs(v)<.34)&((u%8)<5.2); h+=m*1.8; cc(m,met); m=((u-12+24)%48-24)**2/9+(v/.95)**2<1; h=np.where(m,2.8,h); cc(m,met); m=((u-12+24)%48-24)**2/3+(v/.5)**2<1; cc(m,gem)
    elif kind=='rope':
        k=((u+v*3.5)%8)/8; h+=2.4*np.sin(k*np.pi)*np.sqrt(np.clip(1-v*v*.9,0,1)); cc(k<.16,T['fd']); q=(((u-12+24)%48-24)/3.6)**2+(v/1.05)**2<1; h=np.where(q,3.4*np.sqrt(np.clip(1-(((u-12+24)%48-24)/3.8)**2-(v/1.1)**2,0,1)),h); cc(q,'fff1e0')
    elif kind=='hex':
        for i in range(-1,14):
            for s_ in(-1,1): q=np.maximum(np.abs(u-i*6-(1.5 if s_>0 else 4.5)),0)/2.7+np.abs(v-s_*.55)*.9; m=q<.92; h-=m*1.5; cc(m,mix(T['fr'],H('ff9a1e'),.6)*.82)
        m=v<-.2+.75*np.clip(np.sin(u*P/24),0,1)**3; h+=m*2.2; cc(m,'ffd84a')
    elif kind=='lava':
        q=np.abs(np.sin(u*P/24+np.sin(v*2.5)*1.1)+.55*np.sin(u*P/12+v*2.4+1)); m=q<.26; h+=1.4-1.9*m+.5*np.sin(u*P/8+v*4); cc(~m,mix(T['fr'],H('2a1a20'),.62)); cc(m,'ff8a2a'); cc(q<.11,'ffe88a')
    elif kind=='stars':
        h+=.3*np.sin(v*8+np.sin(u*P/48)*2); 
        for k,r in((12,3.6),(36,2.4),(0,1.4),(24,1.4)): a=np.abs((u-k+24)%48-24); q=(a/r)**.7+(np.abs(v)/(r/3.4))**.7<1; h+=q*1.8; cc(q,met if k!=12 else 'fff0b8')
    elif kind=='scale':
        for r_ in range(-1,3):
            for i in range(-1,9): x=i*6+(3 if r_%2 else 0); y=r_*.62-.55; a=(u-x+24)%48-24; q=(a/3.4)**2+((v-y)/.62)**2<1; b=q&(v>y-.1); h=np.where(b,1.0+3.0*np.clip((v-y)/.62,0,1),h); c[b]=mix(T['fr'],T['fl'],.06+.42*((i*7+r_)%3)/2); c[b&(a/3.4*a/3.4+((v-y)/.62)**2>.72)]=T['fr']*.45
    elif kind=='ivory':
        a=np.sin(u*P/24); m=np.abs(v-a*.55)<.24; h+=m*1.5; cc(m,met); q=np.abs(v+a*.55)<.20; h+=q*.9; cc(q&~m,mix(H(met) if isinstance(met,str) else met,W,.35)); d=np.abs((u-12+24)%48-24); q=(d/4)**.8+np.abs(v)**.8<1; h+=q*1.8; cc(q,gem)
    return h,c
def surf(kind,x,y,base,fl):
    """calm version of the material for flat faces"""
    P=2*np.pi; c=np.broadcast_to(base,x.shape+(3,)).copy(); x=x%48
    if kind in('wood','bark','vine','stars'): h=.55*np.sin(y*1.5+1.6*np.sin(x*P/48+y*.13))+.35*np.sin(y*.62+np.sin(x*P/24)*.8); k=((x-34)/6)**2+((y-14)/3.0)**2; h=np.where(k<1,np.sin(k*7)*.6,h)
    elif kind in('gem','ice'): h=2.6*np.abs((((x+y*.9)%24)-12)/12)+1.3*np.abs((((x-y*1.3)%48)-24)/24)
    elif kind=='hex':
        h=np.zeros(x.shape)
        for j in range(-1,8):
            for i in range(-1,6): cx,cy=i*12+(6 if j%2 else 0),j*9; q=np.maximum(np.abs((x-cx)),np.abs(x-cx)*.5+np.abs(y-cy)*.87); h=np.maximum(h,np.where(q<5.2,.9,0))
        h=-h*.8
    elif kind=='lava': h=.6*np.sin(x*P/16+np.sin(y*.5)*1.4)+.5*np.sin(y*.55+np.sin(x*P/24)*1.8)
    elif kind=='scale': 
        h=np.zeros(x.shape)
        for j in range(-1,9):
            for i in range(-1,7): cx,cy=i*8+(4 if j%2 else 0),j*6; b=(((x-cx)/4.4)**2+((y-cy)/5.6)**2<1)&(y>cy-1); h=np.where(b,.25*np.clip(y-cy,0,6),h)
    elif kind=='rope': h=.7*np.sin(y*.8+np.sin(x*P/24)*1.6)
    elif kind=='gold': h=.35*np.sin((x-y)*P/12)+.35*np.sin((x+y)*P/12)
    elif kind=='leather': r=np.random.default_rng(7).random((96,96)); h=gf(r,.8,mode='wrap')[(y.astype(int))%96,(x.astype(int))%48]*2.2
    else: h=.5*np.sin(x*P/24+np.sin(y*.3)*2)+.3*np.sin(y*.7+x*P/48)
    return h,c
def boxd(w,h,r,cut=False):
    x,y=field(w,h); dx,dy=np.minimum(x,w-x),np.minimum(y,h-y); d=np.minimum(dx,dy); q=(dx<r)&(dy<r)
    return np.where(q,(dx+dy-r)/1.0 if cut else r-np.hypot(r-dx,r-dy),d),x,y,dx,dy
def bead(d,a,b): k=(d-(a+b)/2)/((b-a)/2); return np.sqrt(np.clip(1-k*k,0,1))*(b-a)*.55
def tones(cols,ht,mask,s=1.05,gloss=1,tone=0,cold=False,blur=.5,ao=1,al=None):
    t=light(ht,s,blur=blur,gloss=gloss,ao=ao)+tone; o=C(mask.shape[1],mask.shape[0]); o.a=paint(quant(np.clip(cols,0,255),10),np.clip(t,-1,1),mask,cold)
    if al is not None: o.a[...,3]=np.where(mask,al,0)
    return o
OUT=lambda T:T['fd']*.42+SH*.18
def inner(T,x,y,kind,light_):
    """quiet wallpaper inside panels, repeats after 48"""
    P=2*np.pi; a=np.sin(x*P/24)*np.sin(y*P/24); b=np.sin(x*P/48+y*P/48)*np.sin(x*P/48-y*P/48); k=.5+.30*a+.25*b
    m=(np.abs(((x+12)%24)-12)/7+np.abs(((y+12)%24)-12)/7); lo=(np.abs(m-1)<.10); dia=m<.28; c=mix(T['inn'][None,None],T['in2'][None,None],np.clip(k,0,1)[...,None]); c=np.where(lo[...,None],mix(c,T['fr'],.13 if not light_ else .16),c); return np.where(dia[...,None],mix(c,T['fr'],.24),c)
def frame(name):
    T=THEMES[name]; met,kind,gem=X_[name]; met=H(met); n=96; d,x,y,dx,dy=boxd(n,n,6); hor=dy<=dx; u=np.where(hor,x-24+48,y-24+48)%48
    v=(d-6.0)/3.0; v=np.where((hor&(y>n/2))|(~hor&(x>n/2)),-v,v); mh,mc=motif(kind,u,np.clip(v,-1,1),T,met,H(gem)); band=(d>=3)&(d<9.2); ht=np.zeros((n,n)); c=np.broadcast_to(T['fr'],(n,n,3)).copy()
    ht+=bead(d,.8,3.4)*1.5; ht=np.where(band,.5+mh,ht); c[band]=mc[band]; e=(d<3); c[e]=mix(T['fr'],T['fl'],.35); q=d>=9; ht=np.where(q,bead(d,8.8,11.2)*1.6,ht); c[q]=met
    o=tones(c,ht,(d>0)&(d<11.2),s=.85,cold=kind in('gem','ice')); light_=name=='storybook'; bg=inner(T,x,y,kind,light_)
    for yy in range(n):
        for xx in range(n):
            D=d[yy,xx]
            if D<=0: continue
            if D<1 or 3<=D<3.6 and kind!='rope': o.px(xx,yy,mix(OUT(T),T['fr'],0 if D<1 else .12))
            elif D>=11.2: q=D-11.2; o.px(xx,yy,mix(bg[yy,xx],OUT(T),max(0,.62-.13*q) if q<5 else 0),255 if light_ else 246)
    return o
# --- corner pieces ------------------------------------------------------------------------------------
def emblem(name,n=22):
    k=n/24.; 
    def P(d,c,*p): d.polygon([(a*k,b*k) for a,b in p],fill=ord(c))
    def E(d,c,x,y,x2,y2): d.ellipse([x*k,y*k,x2*k-1,y2*k-1],fill=ord(c))
    def star(cx,cy,r,q=.45,m=5): return [(cx+math.sin(i*math.pi/m)*(r if i%2==0 else r*q),cy-math.cos(i*math.pi/m)*(r if i%2==0 else r*q)) for i in range(2*m)]
    def bloom(d,cs,R=6.6,r=5.4,m=5,c='a'): [E(d,cs[i%len(cs)],12+R*math.sin(i*2*math.pi/m)-r,12-R*math.cos(i*2*math.pi/m)-r,12+R*math.sin(i*2*math.pi/m)+r,12-R*math.cos(i*2*math.pi/m)+r) for i in range(m)]
    F=dict(
     wood=(lambda d:(E(d,'a',0,0,24,24),E(d,'b',2,2,22,22),E(d,'c',4.5,4.5,20,20),E(d,'b',6.5,6.5,18,18),E(d,'c',9,9,16,16),E(d,'d',11,11,14,14),P(d,'d',(12,12),(23,8.5),(23,10.5))),dict(a='6b4323',b='e6bd80',c='b98046',d='6f4524')),
     blossom=(lambda d:(bloom(d,'abdef'),[P(d,'g',(12,12),(12+9*math.sin(i*1.2566-.12),12-9*math.cos(i*1.2566-.12)),(12+9*math.sin(i*1.2566+.12),12-9*math.cos(i*1.2566+.12))) for i in range(5)],E(d,'c',8,8,16,16),E(d,'h',10,10,14,14)),dict(a='ff9ec4',b='ffa9cb',d='ff93bd',e='ffa2c7',f='ff98c0',g='e0508e',c='ffd34a',h='c8752a')),
     gold=(lambda d:(P(d,'g',*star(12,12,12,.72,8)),E(d,'d',4.5,4.5,19.5,19.5),P(d,'r',(12,5),(17,7),(19,12),(17,17),(12,19),(7,17),(5,12),(7,7)),P(d,'s',(12,8),(16,12),(12,16),(8,12))),dict(g='eeb63a',d='5a3410',r='d8203f',s='ff6a7a')),
     crystal=(lambda d:(P(d,'a',(3,22),(0,12),(4,7),(8,12),(9,22)),P(d,'b',(7,23),(8,6),(12,0),(16,6),(17,23)),P(d,'a',(15,22),(16,13),(20,8),(24,13),(21,22)),P(d,'c',(12,1),(15.5,7),(15,22),(12,22)),P(d,'d',(2,23),(12,19),(22,23))),dict(a='5fd0d8',b='b8fff6',c='7fe8ea',d='3b7f8d')),
     storybook=(lambda d:(E(d,'a',0,0,24,24),E(d,'b',3,3,21,21),P(d,'c',*star(12,12.5,9.5,.48)),P(d,'d',*star(12,12.5,4.5,.48))),dict(a='e8b04a',b='8f2a34',c='ffd96a',d='fff3b8')),
     meadow=(lambda d:([ (E(d,c,a,b,a+11,b+11),E(d,'e',a+3.5,b+3.5,a+7.5,b+7.5)) for a,b,c in((0,0,'a'),(12,0,'b'),(0,12,'b'),(12,12,'a'))],P(d,'d',(11,14),(13,14),(16,24),(13,24)),E(d,'c',9,9,15,15)),dict(a='5fbf48',b='74cc56',e='b4ec84',c='fff0a0',d='3f8a3a')),
     ocean=(lambda d:(P(d,'a',(12,1),(19,3),(24,9),(22,16),(16,20),(8,20),(2,16),(0,9),(5,3)),[P(d,'b',(12,20),(12+13*math.sin(t-.09),20-19*math.cos(t-.09)),(12+13*math.sin(t+.09),20-19*math.cos(t+.09))) for t in(-1.0,-.5,0,.5,1.0)],P(d,'d',(6,19),(18,19),(20,24),(4,24)),E(d,'c',8,14,16,22)),dict(a='ffc4a0',b='e8706e',c='fffaf0',d='f0a088')),
     frost=(lambda d:([P(d,'a',(12+1.6*math.cos(t),12+1.6*math.sin(t)),(12+12*math.sin(t),12-12*math.cos(t)),(12-1.6*math.cos(t),12-1.6*math.sin(t))) for t in [i*math.pi/3 for i in range(6)]],[P(d,'b',(12+6*math.sin(t),12-6*math.cos(t)),(12+10*math.sin(t+.42),12-10*math.cos(t+.42)),(12+8.5*math.sin(t),12-8.5*math.cos(t)),(12+10*math.sin(t-.42),12-10*math.cos(t-.42))) for t in [i*math.pi/3 for i in range(6)]],P(d,'c',*[(12+4.5*math.sin(i*math.pi/3),12-4.5*math.cos(i*math.pi/3)) for i in range(6)])),dict(a='dff4ff',b='8fd4f8',c='4aa0e8')),
     amethyst=(lambda d:(P(d,'m',(12,0),(21,6),(22,16),(12,24),(2,16),(3,6)),P(d,'a',(12,2),(19,7),(12,9),(5,7)),P(d,'b',(5,7),(12,9),(12,17),(4,15)),P(d,'c',(19,7),(12,9),(12,17),(20,15)),P(d,'d',(4,15),(12,17),(20,15),(12,22))),dict(m='d8c0f0',a='f0c8ff',b='b06cf0',c='8a3fd8',d='5a22a8')),
     honey=(lambda d:(E(d,'w',0,2,11,13),E(d,'w',13,2,24,13),E(d,'a',6,6,18,24),P(d,'k',(6,12),(18,12),(18,14.5),(6,14.5)),P(d,'k',(6.5,17.5),(17.5,17.5),(16,20.5),(8,20.5)),E(d,'k',8,3,16,10),E(d,'e',9,5,11.5,8),E(d,'e',12.5,5,15,8)),dict(w='dff2ff',a='ffc22e',k='3a2230',e='ffffff')),
     ember=(lambda d:(P(d,'a',(13,0),(16,6),(21,8),(20,12),(24,17),(18,24),(6,24),(0,17),(3,11),(4,5),(9,8)),P(d,'b',(13,7),(17,12),(19,17),(15,23),(8,23),(5,17),(9,12)),P(d,'c',(12,13),(16,18),(13,23),(9,22),(8,18))),dict(a='d8361e',b='ff9420',c='fff0a0')),
     night=(lambda d:(E(d,'a',0,0,24,24),E(d,'d',7,-3,26,16),E(d,'c',3,13,8,18),E(d,'c',9,18,12,21),P(d,'b',*star(17,8,6.5,.35,4))),dict(a='f6e6a8',c='d0b070',d='2c2f66',b='ff9edb')),
     dragon=(lambda d:(P(d,'a',(0,12),(5,4),(12,1),(19,4),(24,12),(19,20),(12,23),(5,20)),P(d,'b',(3,12),(8,6),(16,6),(21,12),(16,18),(8,18)),P(d,'e',(7,12),(12,7),(17,12),(12,17)),P(d,'c',(12,6),(14,12),(12,18),(10,12))),dict(a='7a1428',b='ffb01e',e='ffe86a',c='1a0508')),
     superior=(lambda d:(P(d,'g',*star(12,12,12,.40,8)),P(d,'a',*star(12,12,12,.45,4)),P(d,'b',(12,7),(17,12),(12,17),(7,12))),dict(g='f0b83a',a='fffbe8',b='6ad0ff')))
    f,p=F[name]; return draw(n,n,f),{k_:H(v_) for k_,v_ in p.items()}
def fl(rows,h,v):
    r=[q[::-1] for q in rows] if h else rows; return r[::-1] if v else r
def bracket(d):
    """scrolled metal corner under the emblem"""
    d.polygon([(0,0),(27,0),(29,3),(25,6),(16,6),(13,8),(8,13),(6,16),(6,25),(3,29),(0,27)],fill=ord('m')); d.ellipse([22,4,28,10],fill=ord('m')); d.ellipse([4,22,10,28],fill=ord('m')); d.ellipse([24,6,26,8],fill=ord('k')); d.ellipse([6,24,8,26],fill=ord('k')); d.line([(17,3),(23,3)],fill=ord('k')); d.line([(3,17),(3,23)],fill=ord('k'))
UPRIGHT={'wood','crystal','ember','ocean','honey','storybook','blossom','night','meadow'}
def corner(name,h,v):
    met=H(X_[name][0]); o=C(32,32); b=sculpt(fl(draw(30,30,bracket),h,v),dict(m=met,k=met*.45),.05,R=3,flat='k',cold=X_[name][1] in('gem','ice')); o.paste(b,0,0)
    r,p=emblem(name); e=sculpt(r if name in UPRIGHT else fl(r,h,v),p,.1,R=4,s=1.15,cold=X_[name][1] in('gem','ice')); x=0 if not h else 32-e.w; y=0 if not v else 32-e.h; o.paste(e,x,y); return o
# --- slots, buttons, ribbons ----------------------------------------------------------------------------
def slot(name,sel,n):
    T=THEMES[name]; met,kind,gem=X_[name]; met=H(met); d,x,y,dx,dy=boxd(n,n,7); light_=name=='storybook'; e=mix(T['sel'],met,.25) if sel else mix(T['edge'],T['fr'],.5)
    base=mix(T['in2'],T['fr'],.17) if not light_ else mix(T['slot'],W,.42); base=mix(mix(base,W,.14),T['sel'],.16) if sel else base; sh,_=surf(kind,x+2,y+3,base,None); c=np.broadcast_to(base,(n,n,3)).copy(); rim=d<4.6; c[rim]=e; ht=np.where(rim,bead(d,.8,4.6)*1.35,-1.4+np.clip(5.5-d,0,1)*1.2+sh*.16)
    cs=np.abs(dx-dy)<1.3; cm=(dx<9)&(dy<9)&rim; c[cm]=met; ht=np.where(cm,ht+.7,ht); q=((n/2-x)**2<9)&rim|((n/2-y)**2<9)&rim; ht=np.where(q,ht+.5,ht)
    o=tones(c,ht,d>0,s=.9,ao=.6,tone=np.where(rim,0,.12-.24*(y/n)),cold=kind in('gem','ice'))
    for yy in range(n):
        for xx in range(n):
            D=d[yy,xx]
            if 0<D<1: o.px(xx,yy,OUT(T))
            elif 4.6<=D<5.7: o.px(xx,yy,mix(o.a[yy,xx,:3],OUT(T),.7 if yy<n/2 or xx<4+n*.12 else .38))
    if sel:
        g=sculpt(["..aaa..",".abbba.","abbcbba","abcccba","abbcbba",".abbba.","..aaa.."],dict(a=met,b=H(gem),c=mix(H(gem),W,.6)),.1,R=2)
        for a,b in((-1,-1),(n-8,-1),(-1,n-8),(n-8,n-8)): o.paste(g,a,b)
    return o
def soft(name):
    T=THEMES[name]; met,kind,gem=X_[name]; met=H(met); n=48; d,x,y,dx,dy=boxd(n,n,8); light_=name=='storybook'; c=np.where((d<4.4)[...,None],T['fr'],inner(T,x,y,kind,light_)); ht=np.where(d<4.4,bead(d,.8,4.4)*1.4,0.); cm=(dx+dy<17)&(d<4.4); c[cm]=met; ht=np.where(cm,ht+.7,ht)
    o=tones(c,ht,d>0,s=.9,cold=kind in('gem','ice')); bg=inner(T,x,y,kind,light_)
    for yy in range(n):
        for xx in range(n):
            D=d[yy,xx]
            if D<=0: continue
            if D<1: o.px(xx,yy,OUT(T))
            elif D>=4.4: o.px(xx,yy,mix(bg[yy,xx],OUT(T),max(0,.6-.16*(D-4.4))),252 if light_ else 240)
    g=sculpt([".aaa.","abbba","abcba","abbba",".aaa."],dict(a=met,b=H(gem),c=mix(H(gem),W,.6)),.1,R=2)
    for a,b in((1,1),(n-8,1),(1,n-8),(n-8,n-8)): o.paste(g,a,b)
    return o
def button(name,hover):
    T=THEMES[name]; met,kind,gem=X_[name]; met=H(met); w,h=48,40; d,x,y,dx,dy=boxd(w,h,5,True); light_=name=='storybook'; b=mix(T['btn'],T['fr'],.30 if not light_ else .05); b=mix(b,W if not light_ else T['fl'],.16) if hover else b
    sh,c=surf(kind,(x-8)*1.5+48,y,b,T['fl']); e=mix(T['sel'],met,.4) if hover else mix(T['fr'],met,.30); rim=d<4; c[rim]=e; cm=(dx+dy<13)&rim; c[cm]=met; ht=np.where(rim,bead(d,.8,4.2)*1.5+cm*.6,sh*.55+np.clip((d-4)/2.5,0,1)*1.3)
    o=tones(c,ht,d>0,s=.9,tone=.10-.22*y/h,cold=kind in('gem','ice'))
    for yy in range(h):
        for xx in range(w):
            D=d[yy,xx]
            if 0<D<1: o.px(xx,yy,OUT(T))
            elif 4<=D<4.8: o.px(xx,yy,mix(o.a[yy,xx,:3],OUT(T),.6))
    return o
def plate(name):
    """ribbon: folded tails, metal piping, a gem on each side"""
    T=THEMES[name]; met,kind,gem=X_[name]; met=H(met); w,h=64,32; x,y=field(w,h); dx=np.minimum(x,w-x); cloth=T['fr'] if name not in('frost','superior') else mix(T['fr'],W,.1)
    tail=(dx<16)&(y>7)&(y<30.5)&~((dx<6)&(np.abs(y-19)<(6-dx)*1.05)); body=(dx>=9)&(y>1)&(y<25); m=tail|body; c=np.broadcast_to(cloth,(h,w,3)).copy(); c[tail&~body]=cloth*.66; fold=(dx>=9)&(dx<16)&(y>=25)&(y<25+(16-dx)*.0+(dx-9)*.8); c[(dx>=9)&(dx<16)&(y>=25)]=cloth*.36
    ht=np.where(body,3+1.0*np.sin(np.clip((y-1)/24,0,1)*np.pi)*2,0)+np.where(tail&~body,np.sin(dx*.55+y*.12)*1.0,0); wv=.30*np.sin(x*2*np.pi/6)*np.sin(y*1.6); ht+=np.where(body,wv,0)
    pip=body&((np.abs(y-3.5)<1.1)|(np.abs(y-22.5)<1.1)|(np.abs(dx-11.5)<1.1)); c[pip]=met; ht=np.where(pip,ht+1.1,ht); tp=tail&~body&((np.abs(y-10)<.9)|(np.abs(y-28)<.9)); c[tp]=met*.8; ht=np.where(tp,ht+.8,ht)
    o=tones(c,ht,m,s=.75,gloss=.8,cold=kind in('gem','ice')); E_=[(a,b) for b in range(h) for a in range(w) if m[b,a] and any(not(0<=a+i<w and 0<=b+j<h and m[b+j,a+i]) for i,j in((1,0),(-1,0),(0,1),(0,-1)))]
    for a,b in E_: o.px(a,b,OUT(T))
    for b in range(8,25):
        for a in(8,w-9): o.px(a,b,OUT(T))
    g=sculpt(["..a..",".aba.","abcba",".aba.","..a.."],dict(a=met,b=H(gem),c=mix(H(gem),W,.6)),.1,R=2)
    for a in(12,w-19): o.paste(g,a,9)
    return o
# --- health bar frame, boss bar frame ------------------------------------------------------------------
def band6(T,name,u,d,lit,per):
    met,kind,gem=X_[name]; return None
def barframe(name):
    T=THEMES[name]; met,kind,gem=X_[name]; met=H(met); w,h=108,40; x,y=field(w,h); ox=np.maximum(np.maximum(16-x,x-60),0); oy=np.maximum(np.maximum(10-y,y-30),0); d=np.where((ox>0)&(oy>0),np.hypot(ox,oy)*.9+.3,np.maximum(ox,oy)); m=(d>0)&(d<7.6)&(x<80); up=y<20
    v=np.where(up,-(d-3.7)/1.9,(d-3.7)/1.9); mh,mc=motif(kind,(x-40)*3%48,np.clip(v,-1,1),T,met,H(gem)) if kind not in('wood','vine','ivory','gold','stars') else motif(kind,(x-40)*1.5%48,np.clip(v,-1,1)*.95,T,met,H(gem))
    c=mc.copy(); ht=.6+mh*.6; e=d>=5.4; ht=np.where(e,bead(d,5.2,7.6)*1.6,ht); c[e]=mix(T['fr'],T['fl'],.3); q=d<2; ht=np.where(q,bead(d,.2,2.2)*1.5,ht); c[q]=met
    tip=poly(w,h,[(16,5),(6,8),(0,20),(6,32),(16,35)])&(x<16)&(d>0); m|=tip; T2=tip&(d>=7.6); c[T2]=met; ht=np.where(T2,1.5*np.clip(3-(d-9)*.1,0,3)*.5,ht)
    o=tones(c,ht,m,s=.85,cold=kind in('gem','ice'))
    for yy in range(h):
        for xx in range(w):
            if m[yy,xx] and (any(not(0<=xx+i<w and 0<=yy+j<h) or (not m[yy+j,xx+i] and not(ox[yy+j,xx+i]==0 and oy[yy+j,xx+i]==0)) for i,j in((1,0),(-1,0),(0,1),(0,-1)))): o.px(xx,yy,OUT(T))
            elif m[yy,xx] and d[yy,xx]<=.9: o.px(xx,yy,mix(OUT(T),T['fr'],.12))
    o.paste(medal(name,40),62,0); r,p=emblem(name,18); e_=sculpt(r,p,.1,R=4,cold=kind in('gem','ice')); o.paste(e_,0,10)
    for yy in range(10,30):
        for xx in range(16,60): 
            if xx>=20: o.a[yy,xx]=0 if xx<62 else o.a[yy,xx]
    return o
def medal(name,n,hole='20162a'):
    """round setting with notches, beads and four studs"""
    T=THEMES[name]; met,kind,gem=X_[name]; met=H(met); x,y=field(n,n); R=n/2; r=np.hypot(x-R,y-R); a=np.arctan2(y-R,x-R); w=R*.36; r0=R-w; c=np.broadcast_to(T['fr'],(n,n,3)).copy(); ht=np.zeros((n,n)); k=(r-r0)/w
    A=k>.66; B=(k>.22)&~A; D=(k>0)&(k<=.22); ht=np.where(A,bead(k,.64,1.0)*w*1.4,ht); c[A]=mix(T['fr'],T['fl'],.3); nt=np.cos(a*16)>.1; ht=np.where(B,.6+nt*1.0,ht); c[B]=T['fr']; c[B&~nt]=T['fr']*.62; ht=np.where(D,1.4,ht); c[D]=met; m=(r<R-.1)&(k>0)
    o=tones(c,ht,m,s=.9,cold=kind in('gem','ice'))
    for yy in range(n):
        for xx in range(n):
            q=r[yy,xx]
            if q<R and q>R-1.1: o.px(xx,yy,OUT(T))
            elif q<=r0: v=(yy-(R-r0))/(2*r0); o.px(xx,yy,mix(mix(H(hole)*.55,mix(H(hole),T['fr'],.22),max(0,min(1,round(v*5)/5))),OUT(T),.7 if q>r0-1.1 else .3 if q>r0-2.1 and yy<R else 0))
    g=sculpt([".aaa.","abbba","abcba","abbba",".aaa."],dict(a=met,b=H(gem),c=mix(H(gem),W,.6)),.1,R=2); s=int(R-3)
    for a_,b_ in((s,-1),(s,n-6),(-1,s),(n-6,s)): o.paste(g,a_,b_)
    return o
def boss(name):
    """208 x 64: medallion, pointed end, middle, marker, tab"""
    T=THEMES[name]; met,kind,gem=X_[name]; met=H(met); o=C(208,64); o.paste(medal(name,52,'2a1220'),0,4); W_,h=80,40; x,y=field(W_,h); x=x[:,::-1]; cy=20; oy=np.maximum(np.abs(y-cy)-10,0); m=(np.abs(y-cy)<19.6)&(x>np.abs(y-cy)*1.05); hole=(np.abs(y-cy)<=10)&(x>25)
    dt=edt(np.pad(m,((1,1),(0,1)),constant_values=False))[1:-1,:-1] ; ih=np.where(hole,0,np.maximum(np.where(x<25,25-x,0),oy)); c=np.broadcast_to(T['fr'],(h,W_,3)).copy(); u=(x*1.5)%48; v=np.where(y<cy,-1,1)*(oy-4.4)/2.2; mh,mc=motif(kind,u,np.clip(v,-1,1)*.95,T,met,H(gem)); bnd=(x>=25)&(oy>2.2)&(oy<6.8); ht=.8+0*x; ht=np.where(bnd,.5+mh*.6,ht); c[bnd]=mc[bnd]
    e=dt<2.9; ht=np.where(e,bead(dt,.6,3.1)*1.6,ht); c[e]=mix(T['fr'],T['fl'],.35); q=(ih>0)&(ih<=2.2); ht=np.where(q,bead(ih,0,2.4)*1.5,ht); c[q]=met; cap=(x<25)&~e&~q; sh,_=surf(kind,x,y,T['fr'],None); ht=np.where(cap,sh*.4+1+np.clip(dt-3,0,4)*.35,ht)
    p=tones(c,ht,m&~hole,s=.85,cold=kind in('gem','ice'))
    for yy in range(h):
        for xx in range(W_):
            if m[yy,xx] and dt[yy,xx]<=1.01: p.px(xx,yy,OUT(T))
            elif 0<ih[yy,xx]<=1 and m[yy,xx]: p.px(xx,yy,mix(OUT(T),T['fr'],.10))
    L=C(40,40); L.a=p.a[:,40:].copy(); Mi=C(32,40); Mi.a=p.a[:,8:40].copy()
    r=draw(13,13,lambda d:(d.polygon([(6,0),(12,6),(6,12),(0,6)],fill=ord('m')),d.polygon([(6,2),(10,6),(6,10),(2,6)],fill=ord('g')),d.polygon([(6,4),(8,6),(6,8),(4,6)],fill=ord('w')))); L.paste(sculpt(r,dict(m=met,g=H(gem),w=mix(H(gem),W,.6)),.1,R=3),17,12)
    o.paste(L,56,2); o.paste(Mi,100,2)
    r=draw(12,30,lambda d:(d.rectangle([2,2,6,27],fill=ord('m')),d.rectangle([1,0,7,3],fill=ord('l')),d.rectangle([1,26,7,29],fill=ord('l')),d.polygon([(11,14),(6,6),(6,23)],fill=ord('m')),d.polygon([(4,9),(7,14),(4,20),(1,14)],fill=ord('g')))); o.paste(sculpt(r,dict(m=met,l=mix(met,W,.3),g=H(gem)),.1,R=3),136,6)
    n,hh=48,32; x,y=field(n,hh); e1=(y>1)&(x>(hh-y)*.42+.5)&(x<n-((hh-y)*.42+.5)); d=np.minimum(np.minimum(x-(hh-y)*.42,n-(hh-y)*.42-x)*.92,y-1); c=np.broadcast_to(T['fd']*.75+T['fr']*.12,(hh,n,3)).copy(); ht=np.where(d<4.2,bead(d,.8,4.2)*1.5,0); c[d<4.2]=met; t=tones(c,ht,e1,s=.85)
    for yy in range(hh):
        for xx in range(n):
            if e1[yy,xx] and d[yy,xx]<1: t.px(xx,yy,OUT(T))
            elif e1[yy,xx] and d[yy,xx]>=4.2: t.px(xx,yy,mix(OUT(T),T['fr'],.10+.20*round(yy/hh*5)/5))
    o.paste(t,152,4); return o
def crest(name):
    """centre piece for the top and bottom edge of panels, 64 x 24"""
    met=H(X_[name][0]); o=C(64,24)
    def f(d): d.polygon([(0,9),(12,5),(20,7),(25,2),(37,2),(42,7),(50,5),(61,9),(50,14),(42,13),(37,19),(25,19),(20,13),(12,14)],fill=ord('m')); d.ellipse([8,6,14,12],fill=ord('k')); d.ellipse([47,6,53,12],fill=ord('k')); d.ellipse([10,8,12,10],fill=ord('g')); d.ellipse([49,8,51,10],fill=ord('g')); d.line([(17,10),(23,10)],fill=ord('k')); d.line([(38,10),(44,10)],fill=ord('k'))
    o.paste(sculpt(draw(62,22,f),dict(m=met,k=met*.42,g=H(X_[name][2])),.05,R=3,flat='k',cold=X_[name][1] in('gem','ice')),0,0); r,p=emblem(name,18); e=sculpt(r,p,.1,R=4,cold=X_[name][1] in('gem','ice')); o.paste(e,22,1); return o
def atlas(name):
    T=THEMES[name]; met,kind,gem=X_[name]; A=C(256,256); A.paste(frame(name),0,0); A.paste(slot(name,False,36),96,0); A.paste(slot(name,False,44),132,0); A.paste(slot(name,True,44),176,0); A.paste(soft(name),0,192); A.paste(button(name,False),96,48); A.paste(button(name,True),144,48); A.paste(plate(name),192,48); A.paste(barframe(name),0,96)
    r=draw(42,26,lambda d:(d.polygon([(0,8),(24,8),(24,0),(41,13),(24,25),(24,17),(0,17)],fill=ord('a')),d.polygon([(4,11),(27,11),(27,7),(35,13),(27,18),(27,14),(4,14)],fill=ord('b')))); A.paste(sculpt(r,dict(a=mix(T['fr'],H(met),.45),b=mix(H(gem),T['fr'],.25)),.1,R=4),160,96)
    for i,(h,v) in enumerate(((0,0),(1,0),(0,1),(1,1))): A.paste(corner(name,h,v),i*32,144)
    r=draw(120,6,lambda d:(d.polygon([(0,2),(44,1),(44,4),(0,3)],fill=ord('a')),d.polygon([(119,2),(75,1),(75,4),(119,3)],fill=ord('a')),d.ellipse([43,0,48,5],fill=ord('a')),d.ellipse([71,0,76,5],fill=ord('a')),d.polygon([(59,0),(68,2),(68,3),(59,5),(51,3),(51,2)],fill=ord('b')))); A.paste(sculpt(r,dict(a=mix(T['fr'],H(met),.6),b=H(gem)),.05,R=2),0,180)
    A.paste(crest(name),128,144); A.paste(boss(name),48,192); return A
def nine(a,w,h,sx,sy,sw,sh,c):
    t=np.array(a.crop((sx,sy,sx+sw,sy+sh))); mw,mh=sw-2*c,sh-2*c
    fx=[u if u<c else sw-(w-u) if w-u<=c else c+(u-c)%mw for u in range(w)]; fy=[v if v<c else sh-(h-v) if h-v<=c else c+(v-c)%mh for v in range(h)]; return Image.fromarray(t[np.ix_(fy,fx)])
def preview(name,a,heart=0,hp=.7):
    c=Image.new('RGBA',(300,212)); c.alpha_composite(nine(a,290,150,0,0,96,96,24),(5,56))
    for j,(x,y) in enumerate(((3,54),(265,54),(3,176),(265,176))): c.alpha_composite(a.crop((j*32,144,j*32+32,176)),(x,y))
    c.alpha_composite(a.crop((128,144,192,168)),(118,190)); c.alpha_composite(nine(a,150,32,192,48,64,32,20),(75,46))
    for i in range(5): c.alpha_composite(a.crop((132,0,176,44) if i!=1 else (176,0,220,44)),(28+i*49,84))
    c.alpha_composite(nine(a,118,34,96,48,48,40,8),(28,138)); c.alpha_composite(nine(a,118,34,144,48,48,40,8),(152,138)); b=a.crop((0,96,108,136)); c.alpha_composite(b.crop((0,0,40,40)),(8,2)); [c.alpha_composite(b.crop((40,0,56,40)),(48+16*z,2)) for z in range(9)]; c.alpha_composite(b.crop((56,0,108,40)),(192,2)); h=V.HEARTS[heart]().img(); c.alpha_composite(h,(202,6)); return c
if __name__=='__main__':
    import os; from multiprocessing import Pool
    def job(n): a=atlas(n).img(); a.save(f'/home/claude/art3/out/{n}.png'); return n
    with Pool(2) as p: p.map(job,list(THEMES))
    ns_=list(THEMES); P=Image.new('RGB',(4*304,4*216),'#5f86bd')
    for i,n in enumerate(ns_): q=preview(n,Image.open(f'/home/claude/art3/out/{n}.png'),i%6); P.paste(q,(i%4*304,i//4*216),q)
    P.resize((P.width*2,P.height*2),0).save('/home/claude/n3.png'); Q=Image.new('RGB',(912,3*216),'#5f86bd'); [Q.paste(P.crop((x,y,x+304,y+216)),(i%3*304,i//3*216)) for i,(x,y) in enumerate([(j%4*304,j//4*216) for j in(3,7,8,9,10,11,12,0,2)])]; Q.resize((1824,1296),0).save('/home/claude/n3a.png')
