"""book textures, one per theme (256 x 256), and the item box frames"""
import sys; sys.path.insert(0,'/home/claude/art2')
from themes import *
PA,PB,PC,PD=H('f3e3c0'),H('e6cfa2'),H('cfae7c'),H('a97f55')
def paper(name,right,n=96):
    """page: paper with fibres and stains, page edges at the bottom, a double ink frame with corner ornaments, shadow toward the spine"""
    x,y=field(n,n); acc=mix(THEMES[name]['fr'],H('8a5a40'),.45); r=np.random.default_rng(5); no=gf(r.random((48,48)),1.3,mode='wrap'); no=(no-no.mean())/no.std(); no=np.tile(no,(2,2)); fine=np.tile(r.random((48,48)),(2,2))
    sp=x if right else n-x; ou=n-sp; c=np.broadcast_to(PA,(n,n,3)).copy(); m=np.ones((n,n),bool)
    k=np.where(no>1.35,.55,np.where(no>.8,.28,0)); c=mix(c,PB,k[...,None]); c=np.where((fine>.994)[...,None],mix(PB,PC,.4),c)
    d=np.minimum(np.minimum(ou,y),n-9-y)
    for a,b,q in((0,1,.85),(1,2,.45),(2,3,.18)): c=np.where(((d>=a)&(d<b))[...,None],mix(c,PC,q),c)
    ink=mix(PC,acc,.35); inn=np.minimum(np.minimum(ou,np.where(y<n/2,y,1e3)),np.minimum(np.where(y>=n/2,n-9-y,1e3),np.where(sp>26,1e3,sp-6)))
    f1=(inn>=6)&(inn<7.0); f2=(inn>=9)&(inn<10); c=np.where(f1[...,None],mix(c,ink,.75),c); c=np.where(f2[...,None],mix(c,ink,.38),c)
    for lo,hi,q in((0,2,.62),(2,4,.46),(4,7,.30),(7,11,.17),(11,16,.08)): c=np.where(((sp>=lo)&(sp<hi))[...,None],mix(c,H('6a4334'),q),c)
    ey=y-(n-9); lay=ey>=0; tone_=np.where((ey.astype(int)%3)==0,.0,np.where((ey.astype(int)%3)==1,.35,.8)); c=np.where(lay[...,None],PB[None,None]*(1-tone_[...,None])+PD[None,None]*tone_[...,None],c); c=np.where((lay&(fine>.93))[...,None],PC,c)
    o=C(n,n); o.a[...,:3]=quant(c,6); o.a[...,3]=255
    for a,b in((0,0),(1,0),(0,1),(2,0),(0,2)): 
        X_=n-1-a if right else a; o.a[b,X_,3]=0
    # corner ornament in ink
    orn=["111111100000","100000111100","101111000110","101221100010","101211110010","100111121000","110010112100","010010011210","011000000110","001100000010","000100000000","000110000000"]
    for v in(0,1):
        for j,row in enumerate(orn):
            for i,ch in enumerate(row):
                if ch!='0': a=11+i; b=11+j; X_=n-1-a if right else a; Y_=n-9-1-b if v else b; o.px(X_,Y_,mix(PA,ink,.95 if ch=='2' else .72))
    return o
def cover(name):
    T=THEMES[name]; met,kind,gem=X_[name]; met=H(met); n=96; d,x,y,dx,dy=boxd(n,n,10); base=mix(T['fr'],T['fd'],.42) if name!='storybook' else H('8f3f34'); sh,_=surf(kind,x,y,base,None); c=np.broadcast_to(base,(n,n,3)).copy(); ht=sh*.7+np.clip(d,0,4)*.8; st=(d>5)&(d<6.6)&(((x+y)%8)<5); c[st]=met; ht=np.where(st,ht+.9,ht)
    q=(dx+dy<30); c[q]=met; eng=q&(np.abs(dx+dy-25)<1.3); ht=np.where(q,4.6+np.where(eng,-1.6,0)+.2*np.sin((x-y)*1.2),ht); rv=(np.hypot(dx-9,dy-9)<3.2); ht=np.where(rv,7,ht); c[rv]=H(gem)
    o=tones(c,ht,d>0,s=.7,cold=kind in('gem','ice'))
    for yy in range(n):
        for xx in range(n):
            if 0<d[yy,xx]<1.2: o.px(xx,yy,OUT(T))
    return o
def spine(name):                                     # 24 x 96, the fold in the middle: top 24, repeat 48, bottom 24
    T=THEMES[name]; met=H(X_[name][0]); w,h=24,96; o=C(w,h)
    for yy in range(h):
        for xx in range(w):
            k=abs(xx-11.5)/12; c=mix(H('4a2c28'),PB,min(1,k**.8*1.05)); c=mix(c,PC,.25 if xx<12 else .05); a=255
            if yy>=h-10: c=mix(T['fd'],T['fr'],.35*k); 
            if yy<4 and abs(xx-11.5)>yy*3+1: a=255
            o.px(xx,yy,np.round(c/8)*8,a)
    return o
def tab(name,on):
    """paper divider with a colored edge; active is lighter and taller"""
    T=THEMES[name]; w,h=48,40; x,y=field(w,h); top=0 if on else 6; d=np.minimum(np.minimum(x,w-x),y-top); r=9; dx=np.minimum(x,w-x); yy_=y-top; q=(dx<r)&(yy_<r); d=np.where(q,r-np.hypot(r-dx,r-yy_),d); m=d>0; base=mix(T['fr'],H('c98a5a'),.25) if on else mix(mix(T['fr'],T['fd'],.35),H('8a5a40'),.2); no=np.sin(x*.7+np.sin(y*.4))*.2; c=np.broadcast_to(base,(h,w,3)).copy(); met=H(X_[name][0]); st=(d>3.2)&(d<4.6); c[st]=met; ht=np.clip(d,0,4)*1.0+no+st*.8; o=tones(c,ht,m,s=.7,tone=(.12 if on else -.05)-.3*y/h)
    for b in range(h):
        for a in range(w):
            if 0<d[b,a]<1.15: o.px(a,b,OUT(T))
            elif not on and m[b,a] and b>h-7: o.px(a,b,mix(o.a[b,a,:3],K,.10*(b-h+7)))
    return o
def flag(col,hot):
    """ribbon bookmark with a swallowtail, 52 x 34"""
    w,h=52,34; x,y=field(w,h); m=(y>2)&(y<h-2)&(x<w-1-np.clip(9-np.abs(y-h/2)*.75,0,9)); c=np.broadcast_to(mix(H(col),W,.12 if hot else 0),(h,w,3)).copy(); ed=(np.abs(y-6)<1.1)|(np.abs(y-(h-6))<1.1); c[ed]=mix(H(col),H('ffe6a0'),.62); ht=2.2*np.sin(x*.22)+ed*.8+.3*np.sin(x*2*np.pi/3)*np.sin(y*1.7); o=tones(c,ht,m,s=.5,tone=np.where(x<9,-.55+.06*x,.02))
    d=edt(np.pad(m,((1,1),(1,1))))[1:-1,1:-1]
    for b in range(h):
        for a in range(w):
            if m[b,a] and d[b,a]<=1 and a>0: o.px(a,b,mix(H(col)*.25,SH,.35))
    return o
def strip(hot,sel):
    """paper strip for list rows with torn edges, 48 x 40"""
    w,h=48,40; r=random.Random(3); o=C(w,h); base=mix(PB,PC,.30); base=mix(base,W,.35) if hot else base; ink=H('d2553f') if sel else mix(PC,PD,.55)
    nk={}; 
    for (sx) in(17,): nk[sx]=r.choice((1,2))
    for y in range(h):
        for x in range(w):
            dy=min(y,h-1-y); dx=min(x,w-1-x)
            if dx+dy<2 or (dy<1 and x in nk) or (dx<1 and y in(17,)): continue
            c=mix(base,PA,.22*(1-y/h)); g=math.sin(y*.9+math.sin(x*2*math.pi/32)*1.1); c=mix(c,PC,.12 if g>.75 else 0)
            if dy==0 or dx==0: c=ink
            elif dy==1 or dx==1: c=mix(base,W,.42) if y<h/2 else mix(base,PD,.30)
            o.px(x,y,np.round(c/5)*5)
    if sel:
        for y in range(h):
            for x in range(w):
                dy=min(y,h-1-y); dx=min(x,w-1-x)
                if dx+dy<9 and dx+dy>=2: o.px(x,y,mix(H('d2553f'),H('ff9a78'),.45 if dx+dy>6 else .1 if y<h/2 else 0) if not(dx==0 or dy==0) else H('7a2430'))
    return o
def seal(name):
    """round setting for the picture of a step, with ornament lines left and right: 128 x 48"""
    T=THEMES[name]; o=C(128,48); ink=mix(PC,mix(T['fr'],H('8a5a40'),.4),.55)
    def ln(x0,x1,y,c):
        for x in range(x0,x1): o.px(x,y,c)
    for s_ in(0,1):
        f=lambda x:127-x if s_ else x
        for x in range(2,40): o.px(f(x),23,ink); o.px(f(x),24,mix(ink,PA,.5))
        for (cx,r) in((12,5),(26,3.4)):
            for y in range(-6,7):
                for x in range(-6,7):
                    q=abs(x)+abs(y)
                    if abs(q-r)<.9: o.px(f(cx+x),23+y,ink)
                    elif q<r-.9: o.px(f(cx+x),23+y,PA if r<4 else mix(ink,PA,.55) if q>1 else ink)
        for i in range(9): a=i*.32-1.2; o.px(f(int(38+3*math.cos(a)*0-2+i//3)),int(12+i*2.7),ink) if i%2==0 else None
    o.paste(medal(name,48,'c9a67a'),40,0)
    for y in range(48):
        for x in range(40,88):
            r=math.hypot(x+.5-64,y+.5-24)
            if r<24-24*.36: k=r/15.4; o.px(x,y,np.round(mix(H('fff6dc'),H('c79a68'),max(0,k-.35)*1.1)/6)*6)
    return o
def banner(name):
    """title strip on a page: 64 x 28, colored paint with torn ends"""
    T=THEMES[name]; w,h=64,28; o=C(w,h); base=mix(T['fr'],H('b8483c'),.15); r=random.Random(2); L=[r.randrange(0,5) for _ in range(h//2+1)]; R_=[r.randrange(0,5) for _ in range(h//2+1)]
    for y in range(1,h-1):
        for x in range(w):
            if x<L[y//2] or x>=w-R_[y//2]: continue
            c=tone_(base,.16-.36*y/h+(.08 if math.sin(y*1.7+math.sin(x*2*math.pi/24))>.7 else 0)); 
            if y in(1,h-2): c=OUT(T)
            elif y in(3,h-4): c=mix(base,H(X_[name][0]),.75)
            o.px(x,y,c)
    return o
def tone_(c,n): return mix(c,W,n) if n>0 else mix(c,K,-n)
FL=('c23a3a','3a78c4','5a9a3a','8a45a8')
def atlasb(name):
    A=C(256,256); A.paste(cover(name),0,0); A.paste(paper(name,False),96,0); A.paste(paper(name,True),0,96); A.paste(spine(name),96,96); A.paste(tab(name,False),124,96); A.paste(tab(name,True),172,96)
    A.paste(strip(False,False),124,140); A.paste(strip(True,False),172,140); A.paste(strip(True,True),124,180)
    for i,c in enumerate(FL): A.paste(flag(c,False),i*52,222)
    A.paste(banner(name),192,8); A.paste(seal(name),0,194-0) if False else None
    return A
def tipframes():
    """gray frames that take the color of the rarity: 4 kinds, 64 x 64 each, corner 20, band 9"""
    A=C(256,64)
    for i in range(4):
        n=64; d,x,y,dx,dy=boxd(n,n,3+i,True); hor=dy<=dx; u=np.where(hor,x,y); ht=np.zeros((n,n)); c=np.full((n,n,3),150.); th=(5,7,9,9.6)[i]; m=(d>0)&(d<th); ht=bead(d,.6,3.4)*1.6
        if i>=1: q=(d>=3.4)&(d<th); ht=np.where(q,bead(d,th-3,th)*1.5,ht); c[(d>=3.4)&(d<th-2.6)]=70
        if i==2: q=(d>=3)&(d<6.4); w_=np.abs(((u+d*1.2)%8)-4); ht=np.where(q,w_*.7,ht); c[q]=165
        if i==3: q=(d>=2.8)&(d<7); a=np.abs((u%12)-6); g=(a/4.2+np.abs(d-4.9)/2.4)<1; ht=np.where(q,.3,ht); c[q]=60; ht=np.where(g,2.6*(1-(a/4.2)),ht); c[g]=205; s_=(np.abs(a-6)<1.2)&q; c[s_]=170; ht=np.where(s_,2,ht)
        o=tones(c,ht,m,s=.9); g=o.a[...,:3].mean(-1,keepdims=True); o.a[...,:3]=np.clip(g*1.16,0,255)
        for yy in range(n):
            for xx in range(n):
                if 0<d[yy,xx]<1: o.px(xx,yy,np.full(3,18.))
                elif th-1<=d[yy,xx]<th: o.px(xx,yy,np.full(3,30.))
        A.paste(o,i*64,0)
    return A
def book(c,B,name,x,y,w,h,mid,S=None):
    """preview, coordinates in picture pixels"""
    N9=lambda *a:c.alpha_composite(nine(B,*a[2:]),(a[0],a[1])); N9(x,y,w,h,0,0,96,96,32); p=14; lw=mid-x-p; rw=x+w-p-mid; N9(x+p,y+10,lw,h-24,96,0,96,96,32); N9(mid,y+10,rw,h-24,0,96,96,96,32)
if __name__=='__main__':
    for n in THEMES: atlasb(n).img().save(f'/home/claude/art2/out/book_{n}.png'); 
    S=C(256,48*7)
    for i,n in enumerate(THEMES): S.paste(seal(n),i%2*128,i//2*48)
    S.img().save('/home/claude/art2/out/seals.png'); tipframes().img().save('/home/claude/art2/out/tipframe.png')
    P=Image.new('RGB',(1000,640),'#33303f')
    for i,n in enumerate(('blossom','night')):
        B=Image.open(f'/home/claude/art2/out/book_{n}.png'); c=Image.new('RGBA',(490,330)); 
        for j in range(3): c.alpha_composite(nine(B,90,40,172 if j==0 else 124,96,48,40,16),(40+j*94,2))
        book(c,B,n,10,30,440,290,230)
        for j in range(4): c.alpha_composite(B.crop((j*52,222,j*52+52,256)),(434,70+j*44))
        for j in range(4): q=(124,180) if j==1 else (172,140) if j==2 else (124,140); c.alpha_composite(nine(B,160,40,*q,48,40,10),(48,90+j*46))
        c.alpha_composite(nine(B,130,28,192,8,64,28,8),(64,54)); s=Image.open('/home/claude/art2/out/seals.png'); k=list(THEMES).index(n); c.alpha_composite(s.crop((k%2*128,k//2*48,k%2*128+128,k//2*48+48)),(272,54)); P.paste(c,(i*500+5,5),c)
    t=Image.open('/home/claude/art2/out/tipframe.png'); P.paste(t,(20,400),t)
    P.crop((0,0,1000,480)).resize((2000,960),0).save('/home/claude/t7.png')
