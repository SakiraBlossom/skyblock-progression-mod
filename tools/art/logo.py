"""Logo for Skyblock Progression: drawn on a 40 x 40 grid (x3 = 120 for Google, x1 and x0.5 for browser tabs). Own motifs from the website: a floating island
under the evening sky, the blossom tree, the nodes and progress rings of the map."""
import sys; sys.path.insert(0,'.')
from grow import *
import small2
G=40
SKY=[H(c) for c in '241a40 2e2150 3d2a5f 53336b 6d3d70 8c4a74 ad5a74 cc7174'.split()]
BLOS=R('4a1a48 b0457f ee78ab ffa8c8 ffe3ec'); WOOD=R('2a1420 5c3230 8a5238 b87a4c e2ac74'); GRASS=[H(c) for c in 'c8f07a 86cf4a 4f9a3a 2f6a34'.split()]
ROCK=[H(c) for c in 'b08a86 8a6470 664a5e 463248'.split()]; INKC=H('1a1028'); GOLD=[H(c) for c in 'fff3b0 ffd25a e0a02c 9a6420 3a2014'.split()]
GEMS=dict(red='ff5a62 ffb3b0 b8262f',green='6fd84a d8ffb0 2f8a34',blue='4ab8f0 c8f2ff 2464b0',violet='b06cf0 ecd0ff 6a30b0',pink='ff8cc4 ffe0f0 c04a90',gold='ffcf4a fff6c0 d08a20')
def sky(cv,r=9,circle=None):
    for y in range(G):
        for x in range(G):
            if circle:
                if math.hypot(x+.5-20,y+.5-20)>circle: continue
            else:
                dx,dy=max(r-x-.5,x+.5-(G-r),0),max(r-y-.5,y+.5-(G-r),0)
                if r and math.hypot(dx,dy)>r: continue
            cv.o.p(x,y,SKY[min(7,int(y/G*8))])
def stars(cv,pts):
    for x,y,b in pts:
        cv.o.p(x,y,H('ffffff'))
        if b:
            for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)): cv.o.p(x+dx,y+dy,H('d9b8e8'))
def island(cv,cx,top,w,h,jag=(0,2,1,3,0,2,1,2,0,3,1,2,0,1,2,0,1,3,0,2,1,0,2,1,0,2,1,3)):
    hw=w/2; dep={}
    for x in range(int(cx-hw),int(math.ceil(cx+hw))):
        t=abs(x+.5-cx)/hw; dep[x]=max(2,int(round(h*(1-t**1.35)+ (jag[(x*7)%len(jag)]-1)*(.55 if t<.85 else 0))))
    cells={}
    for x,d in dep.items():
        rise=1 if abs(x+.5-cx)>hw-1.6 else 0
        for k in range(rise,d+2):
            y=top+k; g=k-rise
            hang=2+(1 if (x*5)%3==0 else 0)
            if g<hang: c=GRASS[0] if g==0 and x<cx+hw*.35 else GRASS[1] if g<=1 else GRASS[2] if x<cx+hw*.4 else GRASS[3]
            else:
                u=(x+.5-cx)/hw+(.18 if (x+y)%5==0 else 0)+(k/h)*.25; c=ROCK[0] if u<-.55 else ROCK[1] if u<-.05 else ROCK[2] if u<.5 else ROCK[3]
            cells[(x,y)]=c
    for (x,y) in list(cells):
        for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
            if (x+dx,y+dy) not in cells: cv.o.p(x+dx,y+dy,INKC)
    for (x,y),c in cells.items(): cv.o.p(x,y,c)
def tree(cv,cx,base,k=1.):
    A=Arm(cv,lambda a,b:(cx+a,base-b)); cv.paint(A.m(A.bez([(-.3*k,-1),(-1.2*k,3*k),(1.2*k,6*k),(.2*k,11*k)],[2.2*k,1.35*k,1.2*k,1.*k])),WOOD)
    A.stroke([(0,5*k),(3.5*k,8*k)],[.9*k,.6*k],WOOD,outline=False)
    cl=[(0,14.6,5.2),(-5.9,11.8,3.9),(5.9,11.6,4.0),(-3.3,17.6,3.5),(3.7,17.4,3.6),(-1.8,11.3,3.2),(2.6,11.6,2.9)]
    cl=[(a*k,b*k,r*k) for a,b,r in cl]; cv.paint(A.m(cl),BLOS)
    for a,b,r in (cl[2],cl[1],cl[4],cl[3],cl[0]): cv.paint(A.m([(a,b,r-.6)]),BLOS,outline=False)      # every clump of blossoms is lit on its own
    for a,b in ((-6.5,12.6),(-1,17),(3.2,13.6),(6.8,12),(-2.6,13.2)):
        x,y=A.f(a*k,b*k)
        if k>.8: cv.o.p(int(x),int(y),BLOS[4])
def node(cv,x,y,r,col):
    c,l,d=[H(v) for v in GEMS[col].split()]
    for j in range(G):
        for i in range(G):
            q=math.hypot(i+.5-x,j+.5-y); lit=(i+.5-x)*-.6+(j+.5-y)*-.8
            if q>r+1: continue
            cv.o.p(i,j,INKC if q>r else (GOLD[0] if lit>r*.55 else GOLD[1] if lit>-r*.3 else GOLD[2]) if q>r-1.25 else l if lit>(r-1.25)*.45 else c if lit>-(r-1.25)*.45 else d)
def limb(cv,pts,w=1.0):
    A=Arm(cv,lambda a,b:(a,b)); m=np.zeros((G,G),bool)
    for (x0,y0),(x1,y1) in zip(pts,pts[1:]): m|=A.m([(x0+(x1-x0)*t,y0+(y1-y0)*t,w) for t in np.linspace(0,1,40)])
    return m
def v1(r=9):
    cv=Cv(G,G); sky(cv,r); stars(cv,[(6,9,1),(33,7,0),(35,16,1),(4,20,0),(10,4,0)]); island(cv,20,27,25,9); tree(cv,20,28,1.02); return cv.o
def v2(r=9):
    cv=Cv(G,G); sky(cv,r); stars(cv,[(4,28,0),(36,28,0),(5,5,0),(35,4,0)]); island(cv,20,30,22,7)
    m=limb(cv,[(20,31),(20,8)],1.25)|limb(cv,[(20,25),(9,21)],1.)|limb(cv,[(20,25),(31,21)],1.)|limb(cv,[(20,17.5),(11.5,11.5)],1.)|limb(cv,[(20,17.5),(28.5,11.5)],1.)
    cv.paint(m,WOOD)
    for x,y,rr,c in ((20,7,4.2,'pink'),(10.5,11.5,3.4,'blue'),(29.5,11.5,3.4,'violet'),(7.5,21,3.4,'green'),(32.5,21,3.4,'red')): node(cv,x,y,rr,c)
    return cv.o
def v3(r=9,bg=False):
    cv=Cv(G,G)
    if bg:
        for y in range(G):
            for x in range(G): cv.o.p(x,y,H('1a1028'))
    R0=19.6
    for y in range(G):
        for x in range(G):
            u,v=x+.5-20,y+.5-20; q=math.hypot(u,v); lit=(-u*.6-v*.8)/max(q,.1); ang=(math.degrees(math.atan2(u,-v)))%360
            if q>R0: continue
            if q>R0-1: c=INKC
            elif q>R0-2.1: c=GOLD[0] if lit>.6 else GOLD[1] if lit>-.1 else GOLD[2] if lit>-.7 else GOLD[3]
            elif q>R0-4.9: c=(H('ffb3b0') if q>R0-2.9 else H('ff5a62') if q>R0-4.0 else H('b8262f')) if ang<285 else (H('2a1a38') if q<R0-2.9 else H('140c20'))
            elif q>R0-6: c=INKC
            else: c=SKY[min(7,int((y-6)/28*8))]
            cv.o.p(x,y,c)
    stars(cv,[(11,14,0),(29,13,0)]); island(cv,20,25,16,5); tree(cv,20,26,.72); return cv.o
def v4(r=9):
    cv=Cv(G,G); sky(cv,r); stars(cv,[(6,6,1),(15,9,0),(35,30,1),(30,35,0),(4,18,0)])
    island(cv,8.5,30,11,5); A=Arm(cv,lambda a,b:(8.5+a,30-b)); A.stroke([(0,0),(0,3.4)],[.8,.6],LEAF); A.leaf(0,3,-3.6,5.6,1.5); A.leaf(0,3,3.6,6.2,1.6)
    island(cv,20,23,11,5); tree(cv,20,24,.46)
    island(cv,31,16,13,6); tree(cv,31,17,.66); return cv.o
def im(o): return Image.fromarray(np.rint(np.clip(o.a,0,255)).astype(np.uint8))
if __name__=='__main__':
    from PIL import ImageDraw, ImageFont
    F=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',26); f2=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',17)
    V=(('1: blossom island',v1),('2: skill tree',v2),('3: island in a progress ring',v3),('4: growing up',v4)); W=560; Hh=580; out=Image.new('RGB',(2*W,2*Hh),(236,232,240)); d=ImageDraw.Draw(out)
    for n,(t,f) in enumerate(V):
        x,y=(n%2)*W,(n//2)*Hh; i=im(f()); d.text((x+24,y+16),t,font=F,fill=(40,26,60)); b=i.resize((400,400),0); out.paste(b,(x+24,y+60),b)
        d.rectangle((x+440,y+60,x+540,y+460),fill=(46,30,24)); yy=y+72
        for s in (80,40,20): j=i.resize((s,s),Image.LANCZOS if s<40 else 0); out.paste(j,(x+490-s//2,yy),j); yy+=s+22
        j=i.resize((16,16),Image.LANCZOS); out.paste(j,(x+482,yy),j)
        # as a tab in the browser
        d.rounded_rectangle((x+24,y+484,x+330,y+524),10,fill=(66,52,84)); j=i.resize((22,22),Image.LANCZOS); out.paste(j,(x+36,y+493),j); d.text((x+68,y+493),'Skyblock Progression',font=f2,fill=(240,236,246))
        d.text((x+24,y+540),'Big, 80, 40, 20 and 16 pixels, and as a browser tab',font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',14),fill=(90,80,110))
    out.save('/home/claude/final6/logo-ideas.png'); print(out.size)
