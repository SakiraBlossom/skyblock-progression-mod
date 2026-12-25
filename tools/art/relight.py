"""The bar frames with light and color worked over by the gold help sheets (shapes unchanged): the frame is a bent tube of metal.
Where it faces the light (upper left) the OUTER edge is bright and the inner row lies in its shade; on the far side the outer edge is dark
and the INNER row catches the light. The dark sits right next to the light. The far lower right edge of the round window catches a cool
light from behind (backlight), and the dark line is softer where it runs along lit metal."""
import sys
import orb
from orb import *
def rail2(q,outer,holes,marks):
    h,w=outer.shape; pad=8; o_=np.pad(outer,pad); yy,xx=np.mgrid[-4:5,-4:5]; o_=binary_closing(o_,structure=xx*xx+yy*yy<=18)[pad:-pad,pad:-pad]|outer
    E=lambda m:edt(np.pad(m,1,constant_values=False))[1:-1,1:-1]; d=E(o_); dh=edt(~holes); f=gf(np.pad(o_.astype(float),6),1.6)[6:-6,6:-6]; gy,gx=np.gradient(f); L=-(gx*-.52+gy*-.66)/(np.hypot(gx,gy)+1e-6); P_=P(w,h)
    back=mix(q['k'],H('1096fe'),.38); soft=mix(q['O'],q['K'],.3)
    for y in range(h):
        for x in range(w):
            if not o_[y,x] or holes[y,x]: continue
            l=L[y,x]
            if d[y,x]<=1: c=soft if l>.6 else q['O']
            elif dh[y,x]<=1.01: c=q['O']
            elif d[y,x]<=2.3: c=q['W'] if l>.5 else q['M'] if l>.15 else q['m'] if l>-.3 else q['k'] if l>-.86 else back
            else: c=q['1'] if l>.3 else q['2'] if l>-.3 else q['3']
            P_.p(x,y,c)
    veg=q['kind'] in('wood','vine'); a,b=(q['N'],q['n']) if veg else (q['g'],q['q'])
    for x,y,k in marks:
        if 0<=x<w and 0<=y<h and o_[y,x] and not holes[y,x]: P_.p(x,y,a if k else b)
    return P_
def frame26b(name):
    q=pal(name); w,h=54,26; y,x=np.mgrid[0:h,0:w]; cx,cy=40,13; c=np.hypot(x+.5-cx,y+.5-cy)
    outer=poly_(w,h,[(1,13),(7,4),(cx,4),(cx,22),(7,22)])|(c<=13.05); bar=(x>=8)&(x<=cx)&(y>=8)&(y<18); win=c<=9.6
    m=[(X,Y,X%2) for X in(20,21) for Y in(6,19)]+[(40,2,1),(39,2,0),(40,23,1),(39,23,0),(51,13,1),(51,12,0),(48,5,1),(48,20,0),(32,5,1),(32,20,0)]
    P_=rail2(q,outer,bar|win,m); P_.art(GEM,q,3,11); return P_.up()
# ---- the liquid in the bars and in the round window, lit as a liquid in a glass tube (glass and potion help sheets) ----
# rows from the top: the shade of the glass edge, the highlight streak (broken here and there, with a white glint), a soft step under it, the base,
# one clean step into the shadow, the shadow, the deepest row shifted toward violet, and on the bottom edge the light that comes back through the glass.
VIOLET=H('3c145a'); WHITE=H('ffffff')
def relit_fill(bare,full,prism=False):
    b=bare.a[...,:3]; f=full.a[...,:3]; o=P(64,10); o.a[...]=full.a
    if prism: return o,bare
    nb=P(64,10); nb.a[...]=bare.a
    for x in range(64):
        c3,c2,c1,c0=b[1,x],b[2,x],b[7,x],b[9,x]; line=next((k for k in range(3,10) if np.abs(b[k,x]-c2).sum()>4),9)
        col=[mix(c2,c1,.45),c3,mix(c3,c2,.6)]
        for y in range(3,10): col.append(c2 if y<line else mix(c2,c1,.5) if y==line else c1 if y<8 else mix(c0,VIOLET,.18) if y==8 else mix(c1,c3,.42))
        if x%32 in(27,28,29): col[1]=mix(c3,c2,.6); col[2]=c2
        if x%64 in(9,10): col[1]=mix(c3,WHITE,.7)
        for y in range(10):
            nb.p(x,y,col[y])
            if np.abs(f[y,x]-b[y,x]).sum()<=4: o.p(x,y,col[y])          # the little shapes in the liquid stay as they are
    return o,nb
PAIRS=[relit_fill(BARE[i],FULL[i],i==5) for i in range(len(FULL))]; FULL2=[p[0] for p in PAIRS]; BARE2=[p[1] for p in PAIRS]
def liquids2():
    o=P(512,140)
    for i,f in enumerate(FULL2): o.a[i*10:i*10+10]=np.tile(f.a,(1,8,1))
    return o.up()
def orb2(i,mask,s=0):
    """the round window: the same liquid flowing on, with the same rows of light"""
    f,b,ob=FULL2[i].a[...,:3],BARE2[i].a[...,:3],BARE[i].a[...,:3]; o=P(20,20); hi,mid,lo2,deep=ob[1,0],ob[2,0],ob[7,0],ob[9,0]
    mark=lambda x,y: f[y,x%64] if 0<=y<10 and np.abs(f[y,x%64]-b[y,x%64]).sum()>4 else None
    for y in range(20):
        for x in range(20):
            if not inside(x,y): continue
            r=math.hypot(x-9.5,y-9.5); u=(x+s)%64; yb=y-5
            if x<2 and 0<=yb<10: c=f[yb,u].copy()
            elif i==5: c=facets(u,yb,11)
            else:
                line=next(k for k in range(2,10) if np.abs(ob[k,u]-mid).sum()>4)
                c=mix(mid,lo2,.45) if y<2 else mix(hi,mid,.35) if y<4 else mid if yb<line else mix(mid,lo2,.5) if yb==line else lo2 if y<15 else mix(deep,VIOLET,.18) if y<18 else mix(lo2,hi,.42)
            for q in((u,yb),(u+34,yb+7),(u+17,yb-8)):
                k=mark(*q)
                if k is not None: c=k
            if r>8.8 and x>4: c=mix(c,K,.35)
            d=min((math.hypot(x-a,y-e) for a,e in mask),default=9)
            if d<=1.5: c=mix(c,SH,.72)
            elif d<=2.3: c=mix(c,SH,.38)
            o.p(x,y,c)
    for x,y in((4,4),(5,3),(3,6)): o.p(x,y,mix(o.a[y,x,:3],W,.6))
    return o
def build(tex,out):
    """paints frames, liquids and round windows anew from the mod's own pictures folder tex into out"""
    F=C(256,512)
    for i,n in enumerate(TH): F.paste(frame26b(n),i%2*108,i//2*52)
    F.img().save(out+'/barframes.png'); liquids2().img().save(out+'/liquids.png')
    O=Image.open(tex+'/orbs.png').convert('RGBA'); A=C(256,160); A.a[...]=np.asarray(O,float); FL=C(64*40,480)
    for i in range(12):
        cell=np.asarray(O.crop((i%6*40,i//6*40,i%6*40+40,i//6*40+40)),float); lo_=cell[::2,::2,3]>0; dy=1 if i<6 else 0; pts=[(x,y+dy) for y,x in zip(*np.nonzero(lo_))]
        A.a[80+i//6*40:120+i//6*40,i%6*40:i%6*40+40]=0; A.paste(orb2(i,pts).up(),i%6*40,80+i//6*40)
        for s in range(64): FL.paste(orb2(i,pts,s).up(),s*40,i*40)
    A.img().save(out+'/orbs.png'); FL.img().save(out+'/orbflow.png')

if __name__=='__main__':
    import os; os.makedirs('/home/claude/redo/tex2',exist_ok=True); build('../../gui/src/main/resources/assets/skyblock-progression-gui/textures/gui','/home/claude/redo/tex2'); print('built')
