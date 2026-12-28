"""Pictures of the website's mods page: one floating island per mod with its icon standing on it, clouds, stepping stones, sun, moon and stars.
Everything is on one pixel grid (the page shows one pixel as 5 or 4 screen pixels). Technique after references: hanging rock columns with a lit, a front and a
shaded side, shorter ones in front of longer dark ones; warm rock near the grass and cooler rock below; a grass lip that hangs over the edge; clouds with
bright tops, cool bellies and thin streaks. Own drawings."""
import sys,os,random; sys.path.insert(0,'.')
from icons import *
W,HH=88,84
def lerp(a,b,t): return tuple(int(round(p+(q-p)*t)) for p,q in zip(a,b))
def ramp(a,b,t): return [lerp(p,q,t) for p,q in zip(h(a),h(b))]
LINE=T['line']
class C:
    def __init__(s,w,hh): s.a=np.zeros((hh,w,4),np.uint8); s.w,s.h=w,hh
    def p(s,x,y,c,a=255):
        if 0<=x<s.w and 0<=y<s.h: s.a[y,x]=(*c,a)
    def on(s,x,y): return 0<=x<s.w and 0<=y<s.h and s.a[y,x,3]>0
    def put(s,b,x0,y0):
        for y,x in zip(*np.nonzero(b[...,3])):
            if 0<=x+x0<s.w and 0<=y+y0<s.h: s.a[y+y0,x+x0]=b[y,x]
    def outline(s,c=LINE):
        m=s.a[...,3]>0; r=nd.binary_dilation(m)&~m
        s.a[r]=(*c,255)
    def img(s): return Image.fromarray(s.a)
def tones(t):
    """t 0: the first island in the evening light, 1: the last one at night."""
    return dict(grass=ramp('d6f27a a2da62 5fae52 3a7c50 285a52','a8ecb0 66c49a 3c8f86 2a6476 21466a',t),
                rock=ramp('f0b892 cc8278 9c5a6e 6e3f62 452a50','a9b2e2 7b82c2 565a9e 3b3c7a 272656',t),
                soil=ramp('e09a66 b06a50 7c4450','8f82b8 675c96 473f74',t))
def rocks(o,r,rk,cx,half,top,deep,peak,seed_w,dark,cut=1.0):
    """A row of hanging columns from x = cx-half to cx+half. Each has a lit left side, a front and a shaded right side, and ends in a slanted tip."""
    x=cx-half
    while x<cx+half:
        w=min(r.randint(*seed_w),cx+half-x); mid=x+w/2; u=(mid-peak)/(half+2-abs(peak-cx)*(1 if (mid<peak)==(peak<cx) else -1)); env=max(0,1-abs(u)**1.25)
        d=max(2,int(deep*env*r.uniform(.72,1.06)*cut)); lean=r.choice((-1,0,1)); crack=[top+int(d*q) for q in (r.uniform(.25,.45),r.uniform(.6,.8))]
        for y in range(d):
            f=y/d; a=int(max(0,(f-.45)/.55)**1.4*w*(.62 if lean>=0 else .3)); b=int(max(0,(f-.45)/.55)**1.4*w*(.62 if lean<=0 else .3))
            for k in range(a,w-b):
                s=(k+.5)/w; t=1 if s<.28 else 2 if s<.7 else 3
                if f>.62: t+=1
                if (x+k-cx)/half>.45: t+=1
                if (x+k-cx)/half<-.5 and s<.28 and f<.5: t-=1
                t+=dark; yy=top+y
                if yy in crack and w>3: t+=1
                elif yy-1 in crack and w>3 and s<.7: t-=1
                o.p(x+k,yy,rk[max(0,min(4,t))])
        for y in range(d):                                                       # a dark joint between two columns
            if o.on(x+w-1,top+y) and y<d*.7: o.p(x+w-1,top+y,rk[min(4,4)])
        x+=w
def isle(seed,t,half=33,deep=30,peak=4,vines=5,fall=None):
    """The island without anything on it: returns the canvas and its colors. The grass plate is about y 40 to 46."""
    r=random.Random(seed); c=tones(t); o=C(W,HH); cx=W//2; G5=c['grass']; rk=c['rock']; top=46
    rocks(o,r,rk,cx,half-7,top,deep,cx+peak,(4,7),1); rocks(o,r,rk,cx,half-2,top,int(deep*.62),cx+peak//2,(5,9),0)
    for x in range(cx-half+1,cx+half-1):                                         # a strip of warm soil right under the grass
        for y in range(top-1,top+2+r.choice((0,0,1))):
            if o.on(x,y) or y<top+1: o.p(x,y,c['soil'][0 if x<cx-half*.35 and y<top+1 else 1 if x<cx+half*.4 else 2])
    for x in range(cx-half,cx+half):                                             # the plate seen a little from above
        u=(x+.5-cx)/half; back=int(round(41+2.6*u**4+.6*np.sin(x*.7+seed))); front=int(round(46-1.6*u**6))
        for y in range(back,front):
            f=(y-back)/max(1,front-back); o.p(x,y,G5[0] if y==back and r.random()<.75 else G5[1] if f<.62 and not(r.random()<.07) else G5[2] if x<cx+half*.55 else G5[2] if f<.8 else G5[3])
        n=r.choice((1,1,2,2,3,4)) if x%2 else r.choice((1,2,2,3))                # the lip: tufts hanging over the edge
        for y in range(front,front+n): o.p(x,y,G5[2 if y==front else 3])
        if n>2: o.p(x,front+n-1,G5[4])
    for _ in range(vines):
        x=r.randint(cx-half+3,cx+half-4); n=r.randint(5,11)
        for k in range(n):
            xx=x+(1 if (k//3)%2 else 0); o.p(xx,46+k,G5[2 if k%3==0 else 3])
            if k%3==1: o.p(xx+r.choice((-1,1)),46+k,G5[2])
    if fall is not None: water(o,fall,42,r,t)
    for _ in range(4):                                                           # crumbs that broke off
        x=cx+peak+r.randint(-20,20); y=min(HH-6,top+int(deep*r.uniform(.72,1.02))+4); s=r.randint(2,3)
        if any(o.on(x+i,y+j) for i in range(-2,s+2) for j in range(-2,s+2)): continue
        for i in range(s):
            for j in range(s-(i==s-1)): o.p(x+i,y+j,rk[1 if i==0 else 3])
    return o,c
def water(o,x0,y0,r,t):
    w=ramp('ffffff c4f2ff 7fd2f6 4c9ce0','e8f4ff 9cc4ff 6a92ea 4866c2',t)
    for x in range(x0-6,x0+3):                                                   # a little pond, then over the edge
        for y in range(y0,y0+3):
            if (x-(x0-2))**2/24+(y-y0-1)**2/3<=1: o.p(x,y,w[1 if y==y0 else 2])
    n=30
    for k in range(5):
        for y in range(y0+1,y0+n-abs(k-2)*2-r.randint(0,4)):
            v=(y*3+k*7+seedless(k,y))%11; o.p(x0+k-1,y,w[0 if v<2 else 1 if v<5 else 2 if k<4 else 3])
    for _ in range(7): o.p(x0+1+r.randint(-4,4),y0+n+r.randint(-3,2),w[0 if r.random()<.5 else 1])
def seedless(a,b): return (a*37+b*b*5)%7
# ---- things on the islands. (x, y) is the spot on the ground they stand on ----
def blob(o,cs,rp,light=(-1,-2)):
    m=np.zeros((o.h,o.w),bool); yy,xx=np.mgrid[:o.h,:o.w]+.5
    for a,b,q in cs: m|=np.hypot(xx-a,yy-b)<=q
    e=nd.binary_dilation(m)&~m; o.a[e]=(*LINE,255); up=lambda k:np.roll(np.roll(m,k[1],0),k[0],1)
    lo=m&~up((-2,-2))                                                            # low right: shade; high left of each ball: light
    hi=np.zeros_like(m)
    for a,b,q in cs: hi|=np.hypot(xx-a+q*.34,yy-b+q*.42)<=q*.52
    for y,x in zip(*np.nonzero(m)): o.p(x,y,rp[3] if lo[y,x] and (x+y)%7 else rp[2] if lo[y,x] else rp[0] if hi[y,x] and (x*3+y*5)%9<6 else rp[1] if hi[y,x] or (x*5+y*3)%11<4 else rp[2])
LEAF=h('fff0f4 ffbdd6 ff8fbe d85c9c 9a3c80')
def stick(o,pts,c,line=True):
    if line:
        for x,y in pts:
            for i,j in ((1,0),(-1,0),(0,1),(0,-1)):
                if (x+i,y+j) not in pts: o.p(x+i,y+j,LINE)
    for (x,y),k in zip(pts,c if isinstance(c,list) else [c]*len(pts)): o.p(x,y,k)
def tree(o,x,y,s=1.0,leaf=LEAF):
    wd=RAMP['wood']; n=int(13*s); pts=[(x+(1 if k>n*.5 else 0)+i,y-k) for k in range(n) for i in (0,1)]+[(x-1,y),(x+2,y)]
    stick(o,pts,[wd[1 if i%2==0 else 3] for i in range(len(pts))]); a,b=x+1.5,y-n
    blob(o,[(a,b-5*s,5.6*s),(a-6*s,b-1.5*s,4.2*s),(a+6*s,b-1.5*s,4.2*s),(a,b-.5*s,4.6*s)],leaf)
def petals(o,r,x0,x1,y0,y1,n,cs):
    for _ in range(n):
        x,y=r.randint(x0,x1),r.randint(y0,y1)
        if o.on(x,y): o.p(x,y,cs[r.randrange(len(cs))])
def flower(o,x,y,c,g):
    o.p(x,y,g[3]); o.p(x,y-1,g[2]); o.p(x,y-2,c[0]); o.p(x-1,y-2,c[1]); o.p(x+1,y-2,c[1]); o.p(x,y-3,c[1])
def tuft(o,x,y,g): 
    for i,k in ((-1,2),(0,3),(1,1),(2,2)):
        for j in range(k): o.p(x+i,y-j,g[1 if j==k-1 else 2 if j else 3])
def box(o,x,y,w,hh,rp,bands=()):
    for i in range(-1,w+1):
        for j in range(-1,hh+1):
            e=i in(-1,w) or j in(-1,hh); 
            if e and (i in(-1,w)) and (j in(-1,hh)): continue
            o.p(x+i,y-hh+1+j,LINE if e else rp[1 if j==0 or i==0 else 3 if i==w-1 or j==hh-1 else 2])
    for j in bands:
        for i in range(w): o.p(x+i,y-hh+1+j,rp[3])
def glow(o,x,y,q,c):
    """Light on what is already there, in two flat steps."""
    for j in range(-q,q+1):
        for i in range(-q,q+1):
            d=np.hypot(i,j)
            if d<=q and o.on(x+i,y+j) and tuple(o.a[y+j,x+i,:3])!=tuple(LINE): o.a[y+j,x+i,:3]=lerp(tuple(o.a[y+j,x+i,:3]),c,.34 if d<q*.55 else .16)
def fire(o,x,y):
    """A small campfire: a ring of stones, two logs and a flame of four flat tones."""
    f=h('fffbd2 ffdf62 ff9a3c d8473f'); rows=['...3...','...33..','..323..','..3223.','.32213.','.321123','3210123','.32123.']
    pts={(x-3+i,y-9+j):f[int(q)] for j,l in enumerate(rows) for i,q in enumerate(l) if q!='.'}
    wd=RAMP['wood']
    for i in range(-4,5): pts[(x+i,y-1)]=wd[2 if i<0 else 3]; 
    for i in range(-3,4): pts[(x+i,y)]=wd[3 if i<0 else 1]
    for i,k in ((-5,0),(-4,0),(4,1),(5,1)): pts[(x+i,y)]=h('c9c3dc 7f7aa6')[k]
    stick(o,list(pts),list(pts.values()))
def sign(o,x,y):
    wd=RAMP['wood']; stick(o,[(x+i,y-k) for k in range(20) for i in (0,1)],[wd[1 if i%2==0 else 3] for i in range(40)])
    for yy,s in ((y-18,1),(y-10,-1)):
        pts=[(x+i*s+(1 if s<0 else 0),yy+j) for j in range(5) for i in range(-3,8-abs(j-2))]
        stick(o,pts,[wd[0 if j==0 else 2 if j==4 else 1] for j in range(5) for i in range(-3,8-abs(j-2))])
        for i in range(-1,4): o.p(x+i*s+(1 if s<0 else 0),yy+2,wd[3])
def flag(o,x,y,s=1):
    """A checkpoint: a green flag with a tick, waving to one side."""
    pole=RAMP['steel']; stick(o,[(x,y-k) for k in range(26)],[pole[1 if k%6 else 2] for k in range(26)]); o.p(x,y-26,RAMP['gold'][1]); o.p(x,y-27,LINE)
    d=lambda i:round(1.1*np.sin(i*.75)); pts={(x+s*i,y-25+j+d(i)):RAMP['green'][1 if j<2 else 2 if j<7 else 3] for i in range(1,14) for j in range(9)}
    for (a,b) in pts:
        for i,j in ((1,0),(-1,0),(0,1),(0,-1)):
            if (a+i,b+j) not in pts and a+i!=x: o.p(a+i,b+j,LINE)
    for q,c in pts.items(): o.p(*q,c)
    i0=2 if s>0 else 12
    for i,j in ((0,4),(1,5),(2,6),(3,5),(4,4),(5,3),(6,2)): 
        a=i0+s*i; a=a if s>0 else a-1; o.p(x+s*a,y-25+j+d(a),h('ffffff')[0]); o.p(x+s*a,y-24+j+d(a),h('ffffff')[0])
def lamp(o,x,y):
    wd=RAMP['wood']; stick(o,[(x,y-k) for k in range(22)]+[(x+i,y-21) for i in range(1,8)],[wd[1]]*22+[wd[2]]*7)
    box(o,x+4,y-12,5,6,RAMP['gold']); 
    for i in range(1,4):
        for j in range(1,5): o.p(x+4+i,y-17+j,h('fff6b8 ffd052')[0 if i<3 and j<4 else 1])
    o.p(x+6,y-19,LINE); o.p(x+6,y-20,LINE)
def crystal(o,x,y,n,w,lean,rp):
    pts=[]; col=[]
    for k in range(n):
        ww=w if k<n-w else max(1,n-k)
        for i in range(ww):
            pts.append((x+i+(w-ww)//2+round(lean*k),y-k)); s=(i+.5)/ww; col.append(rp[0 if s<.3 and k>n*.45 else 1 if s<.5 else 2 if s<.8 else 3])
    stick(o,pts,col)
def pillar(o,r,x,y,n,g):
    st=ramp('dfe2f0 b4b8d2 8186ab 575b84 3a3c66','dfe2f0 b4b8d2 8186ab 575b84 3a3c66',0)
    for j in range(n):
        for i in range(8):
            if j>=n-3 and i>(4 if j==n-1 else 6-(j==n-2)): continue
            row=j//4; joint=j%4==3 or (i+row*4)%8==7; o.p(x+i,y-j,st[3] if joint else st[1 if i<3 else 2 if i<6 else 3])
    m=o.a.copy(); 
    for j in range(-1,n+1):
        for i in range(-1,9):
            xx,yy=x+i,y-j
            if not (0<=i<8 and 0<=j<n and not(j>=n-3 and i>(4 if j==n-1 else 6-(j==n-2)))) and any(0<=i+a<8 and 0<=j+b<n and not(j+b>=n-3 and i+a>(4 if j+b==n-1 else 6-(j+b==n-2))) for a,b in ((1,0),(-1,0),(0,1),(0,-1))): o.p(xx,yy,LINE)
    for i in range(0,6): 
        for k in range(r.choice((1,2,3,5))): o.p(x+i,y-n+1+k+(1 if i>4 else 0),g[1 if k==0 else 2])
def mush(o,x,y):
    for k in range(3): o.p(x,y-k,h('fff1e0')[0]); o.p(x+1,y-k,h('d8b9a8')[0])
    for i,j,c in ((-2,3,2),(-1,3,2),(0,3,2),(1,3,2),(2,3,3),(3,3,3),(-1,4,1),(0,4,0),(1,4,2),(2,4,2),(0,5,1),(1,5,2)): o.p(x+i,y-j,RAMP['red'][c])
def logs(o,x,y,w):
    box(o,x,y,w,4,RAMP['wood'],(2,)); 
    for i,j in ((0,0),(1,0),(0,1),(1,1),(0,2),(1,2),(0,3),(1,3)): o.p(x+i,y-j,RAMP['wood'][0 if (i+j)%2 else 1])
def medal(k):
    return np.array(img(look('B',next(m for m in MODS if m[0]==k))))
def build(k):
    r=random.Random(k); S=dict(gui=(5,.0,34,31,5,5,None),chart=(11,.14,34,29,-6,5,None),tracker=(8,.3,34,32,3,4,70),qol=(21,.46,34,28,-4,6,None),secrets=(34,.62,35,33,6,7,None),opt=(3,.8,34,31,-3,4,None),dub=(13,.95,34,28,4,5,None))[k]
    o,c=isle(*S); g=c['grass']; o.outline(); cx=W//2
    if k=='gui': tree(o,cx-29,42,1.0); tree(o,cx+27,42,.62); petals(o,r,cx-32,cx+32,42,45,16,LEAF[:3])
    if k=='chart': 
        sign(o,cx+27,43); blob(o,[(cx-27,39.5,3.4),(cx-22.5,40.5,2.6),(cx-31,41,2.4)],g)
    if k=='tracker': flag(o,cx-25,43,-1)
    if k=='qol': lamp(o,cx+23,43); box(o,cx-32,43,9,8,RAMP['wood'],(3,)); box(o,cx-29,35,6,5,RAMP['wood'],(2,))
    if k=='secrets': pillar(o,r,cx-32,43,22,g); pillar(o,r,cx+25,43,13,g)
    if k=='opt':
        for a in ((cx-31,43,9,4,-.18),(cx-25,43,16,5,-.05),(cx+24,43,18,5,.08),(cx+29,43,10,4,.2)): crystal(o,*a,RAMP['violet'])
    if k=='dub': logs(o,cx-34,43,8); logs(o,cx+22,43,10)
    for x in range(cx-15,cx+15):                                                 # the medal's shadow on the grass
        for y in (43,44):
            if abs(x+.5-cx)<(13 if y==43 else 10): o.p(x,y,g[3])
    o.put(medal(k),cx-20,4)
    if k=='gui': [flower(o,x,y,q,g) for x,y,q in ((cx-14,45,LEAF[0:2]),(cx+16,45,h('ffffff ffe28a')),(cx+21,44,LEAF[1:3]),(cx-20,45,h('fff1a8 ff9a5c')))]
    if k=='chart':
        for x,y in ((cx-17,45),(cx-9,46),(cx+8,46),(cx+17,45)):
            for i in range(4): o.p(x+i,y-1,h('e6d2c8')[0]); o.p(x+i,y,h('9c8296')[0])
    if k=='tracker':
        for x,y in ((cx-20,45),(cx-15,43),(cx-14,46)): tuft(o,x,y,g)
        flower(o,cx+15,45,h('ffffff ffc6de'),g)
    if k=='qol':
        glow(o,cx+29,29,11,h('ffd77a')[0]); [tuft(o,x,45,g) for x in (cx-17,cx+15)]
    if k=='secrets': mush(o,cx-17,45); mush(o,cx+19,45); [tuft(o,x,45,g) for x in (cx-12,cx+14)]
    if k=='opt': glow(o,cx-24,36,9,h('c99bff')[0]); glow(o,cx+27,35,9,h('c99bff')[0]); crystal(o,cx-19,45,5,3,0,RAMP['violet']); crystal(o,cx+17,45,4,3,0,RAMP['violet'])
    if k=='dub': fire(o,cx-20,45); [tuft(o,x,45,g) for x in (cx+17,cx+20)]
    for x in range(cx-9,cx+10):                                                  # blades in front of the medal, so it stands in the grass
        if (x*7+3)%5<2: o.p(x,43,g[1]); o.p(x,44,g[2])
    return o
# ---- sky ----
def cloud(cs,w,hh,rp,base,streaks=(),fade=False):
    o=C(w,hh); yy,xx=np.mgrid[:hh,:w]+.5; m=np.zeros((hh,w),bool); hi=np.zeros_like(m); md=np.zeros_like(m)
    for a,b,q in cs:
        d=np.hypot(xx-a,yy-b); m|=d<=q
    for x in np.nonzero(m.any(0))[0]:                                            # no hole between two balls at the bottom
        q=np.nonzero(m[:,x])[0].min(); m[q:max(q,base-(0 if w//6<x<w*5//6 else 1)),x]=True
    m&=yy<base
    for a,b,q in cs: hi|=(np.hypot(xx-a+q*.22,yy-b+q*.34)<=q*.74); md|=(np.hypot(xx-a+q*.1,yy-b+q*.12)<=q*.86)
    for y,x in zip(*np.nonzero(m)):
        low=(base-y)/base; o.p(x,y,rp[0] if hi[y,x] and low>.34 else rp[1] if md[y,x] and low>.2 else rp[2] if low>.1 or (x//3+y)%2 else rp[3])
    for x0,y,n,k in streaks:
        for x in range(x0,x0+n): 
            if 0<=x<w and 0<=y<hh: o.p(x,y,rp[k])
    return o
CL=[([(9,15,6),(18,11,8),(29,8,8.5),(39,12,7),(47,16,5)],54,24,20,((2,20,40,2),(10,21,30,3),(44,18,9,2),(20,23,14,3))),
    ([(8,12,5),(16,8,6.6),(25,11,5.4),(32,14,3.6)],40,19,15,((1,15,30,2),(6,16,22,3),(24,18,10,3))),
    ([(8,19,6.5),(18,14,9),(31,9,9.5),(44,13,8.5),(55,17,7.5),(64,20,5)],72,30,25,((0,25,58,2),(8,26,40,3),(60,23,11,2),(22,28,26,3)))]
CP=dict(dusk='fff0cf ffc3a0 ef8f92 c8688a',eve='ffc7c2 e08cb0 a963a4 7d4a94',night='8f93dc 6468b8 454593 323274')
def steps(seed,t):
    """Six small stones in the air: the way from one island to the next."""
    r=random.Random(seed); o=C(104,26); c=tones(t)
    for n in range(6):
        x=4+n*17+r.randint(-2,2); y=5+int(9*(.5+.5*np.sin(n*1.7+seed)))+(n*1); w=r.choice((7,8,9))
        for i in range(w):
            u=abs((i+.5)/w*2-1); o.p(x+i,y,c['grass'][0 if i<w*.6 else 1]); o.p(x+i,y+1,c['grass'][2 if i%3 else 3])
            for j in range(int((1-u**1.5)*4*r.uniform(.8,1.2))+1): o.p(x+i,y+2+j,c['rock'][1 if i<w*.35 else 2 if i<w*.7 else 3])
    o.outline(); return o
def ball(q,rings,cols,marks=None):
    n=2*(q+len(rings)*rings[0] if rings else q)+2; o=C(n,n); yy,xx=np.mgrid[:n,:n]+.5; d=np.hypot(xx-n/2,yy-n/2)
    for k in range(len(rings),0,-1):
        for y,x in zip(*np.nonzero(d<=q+k*rings[0])): o.p(x,y,cols[0],(20,34,52)[len(rings)-k] if len(rings)==3 else 40)
    for y,x in zip(*np.nonzero(d<=q)):
        t=(y-(n/2-q))/(2*q); o.p(x,y,cols[1 if t<.4 else 2 if t<.72 else 3])
    if marks:
        for a,b,s in marks:
            for y,x in zip(*np.nonzero(np.hypot(xx-n/2-a,yy-n/2-b)<=s)): o.p(x,y,cols[4]); 
            for y,x in zip(*np.nonzero((np.hypot(xx-n/2-a,yy-n/2-b)<=s)&(np.hypot(xx-n/2-a-1,yy-n/2-b-1)>s-.4))): o.p(x,y,cols[5])
    return o
def stars(n=150,w=160,hh=120):
    r=random.Random(77); o=C(w,hh); cs=h('ffffff cfd8ff ffe9c0 9ea6ea')
    for _ in range(n):
        x,y=r.randrange(w),r.randrange(hh); c=cs[r.choice((0,1,1,2,3,3,3))]; o.p(x,y,c,r.choice((255,190,130)))
    for _ in range(6):
        x,y=r.randrange(4,w-4),r.randrange(4,hh-4)
        for i,j,a in ((0,0,255),(1,0,220),(-1,0,220),(0,1,220),(0,-1,220),(2,0,110),(-2,0,110),(0,2,110),(0,-2,110)): o.p(x+i,y+j,cs[0],a)
    return o
def small(k):
    return img(look('B',next(m for m in MODS if m[0]==k)))
if __name__=='__main__':
    out=sys.argv[1]; os.makedirs(out,exist_ok=True); KS=['gui','chart','tracker','qol','secrets','opt','dub']
    for k in KS: build(k).img().save(f'{out}/isle-{k}.png'); small(k).save(f'{out}/icon-{k}.png')
    for n,(cs,w,hh,b,s) in enumerate(CL):
        for p,v in CP.items(): cloud(cs,w,hh,h(v),b,s).img().save(f'{out}/cloud{n+1}-{p}.png')
    for n in range(6): 
        i=steps(n+2,n/6+.05).img(); (i if n%2==0 else i.transpose(Image.FLIP_LEFT_RIGHT)).save(f'{out}/steps{n+1}.png')
    ball(26,[5,5,5],h('fff1b0 fff6cf ffe39a ffc77e')).img().save(f'{out}/sun.png')
    ball(17,[4,4,4],h('cfd6ff ffffff eceaff cfcdf6 c3c0ec aaa6dc'),((-6,-4,3.2),(5,3,4.2),(-3,8,2.2),(8,-8,2))).img().save(f'{out}/moon.png')
    stars().img().save(f'{out}/stars.png')
    B=5; sheet=Image.new('RGB',(4*W*B,2*HH*B),(150,86,140)); 
    for n,k in enumerate(KS): i=Image.open(f'{out}/isle-{k}.png').resize((W*B,HH*B),0); sheet.paste(i,(n%4*W*B,n//4*HH*B),i)
    sheet.save('/home/claude/mods/art/isles.png'); print('ok')
