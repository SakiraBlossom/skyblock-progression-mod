"""Corner pieces and bottom crest that get grander the harder a theme is to get (SakiraBlossom's wish).
Level 0 = the five themes you start with, level 1..9 = the theme of that rank. The old piece (emblem in its mount, repainted clean by corners2)
stays as the core; around and behind it more metal grows with every level: beads, longer leaves, a spike on the corner, feathers, small gems,
barbs, a third feather, sparkles. After sets of rank frames (technique only): each tier keeps the one before and adds a layer, and stays mirrored.
The crest is mirrored around one middle column, so the game can center it on any width (it doubles that column on even widths)."""
import sys; sys.path.insert(0,'.')
from relight import *
import corners2 as C2
from PIL import Image
LEVEL=dict(wood=0,blossom=0,gold=0,crystal=0,storybook=0,meadow=1,ocean=2,frost=3,amethyst=4,honey=5,ember=6,night=7,dragon=8,superior=9)
N=40; PAD=10                                             # corner canvas; the old 16 x 16 piece sits at (PAD, PAD) of the upper left one
def grid(w,h): y,x=np.mgrid[0:h,0:w]; return x+.5,y+.5
def seg(w,h,ax,ay,bx,by,r0,r1=.5,p=1.0):
    x,y=grid(w,h); L2=(bx-ax)**2+(by-ay)**2; t=np.clip(((x-ax)*(bx-ax)+(y-ay)*(by-ay))/L2,0,1); d=np.hypot(x-(ax+t*(bx-ax)),y-(ay+t*(by-ay))); return d<=r0+(r1-r0)*t**p
def disc(w,h,cx,cy,r): x,y=grid(w,h); return np.hypot(x-cx,y-cy)<=r
def shade(m,q,gems=(),sparks=()):
    """metal in clean steps with light from the upper left, a dark line around it, small gems in a setting, white sparkles"""
    h,w=m.shape; o=P(w,h); pad=np.pad(m,1); line=(pad[:-2,1:-1]|pad[2:,1:-1]|pad[1:-1,:-2]|pad[1:-1,2:])&~m
    f=gf(np.pad(m.astype(float),4),1.1)[4:-4,4:-4]; gy,gx=np.gradient(f); L=(gx*.6+gy*.8)/(np.hypot(gx,gy)+1e-6); edge=edt(np.pad(m,1))[1:-1,1:-1]
    for y in range(h):
        for x in range(w):
            if line[y,x]: o.p(x,y,mix(q['O'],q['K'],.3) if (L[y,x]>.35) else q['O'])
            elif m[y,x]:
                l=L[y,x]; o.p(x,y,q['W'] if (l>.6 and edge[y,x]<=1.01) else q['M'] if l>.15 else q['m'] if l>-.55 else q['k'])
    for (gx_,gy_) in gems:
        for j,r in enumerate([".KK.","KGgK","KgqK",".KK."]):
            for i,ch in enumerate(r):
                if ch!='.': o.p(int(gx_)+i,int(gy_)+j,q[ch])
    for (sx,sy) in sparks:
        for dx,dy in ((0,0),(1,0),(-1,0),(0,1),(0,-1)): o.p(int(sx)+dx,int(sy)+dy,q['w'] if (dx,dy)==(0,0) else q['W'])
    return o
def corner_parts(level):
    """the added metal of the upper left corner as a mask, plus places of gems and sparkles. The frame's middle line runs at y = PAD + 4 (top side).
    Every level keeps what the one before had and adds one clear thing."""
    c=PAD+4.0; e=PAD+5.0; m=np.zeros((N,N),bool); gems=[]; sparks=[]
    both=lambda a:a|a.T                                  # the same on the left side: mirrored over the diagonal
    far=PAD+(19 if level<7 else 23)
    if level==1: m|=both(disc(N,N,PAD+17.2,c,1.9))                                        # 1: a bead at the end of each arm
    if level>=2: m|=both(seg(N,N,PAD+11,c,far,c,3.1,.8)); m|=both(disc(N,N,far+1.4,c,1.8))   # 2: a long leaf with the bead at its tip (7: longer)
    if level>=3: s=5 if level<9 else 9; m|=seg(N,N,e,e,e-s,e-s,2.7,.6)                    # 3: a point on the corner (9: a long one)
    if level>=4: m|=disc(N,N,e,e,7.3)                                                     # 4: a second ring around the emblem
    if level>=5: gems+=[(PAD+14,PAD+2),(PAD+2,PAD+14)]                                    # 5: a small gem on each arm
    if level>=6: m|=both(seg(N,N,PAD+10,PAD+2,PAD+18.5,PAD-3,2.5,.6))                     # 6: a feather over each arm
    if level>=8: m|=both(seg(N,N,PAD+7,PAD+1,PAD+12.5,PAD-6.5,2.4,.6))                    # 8: a second, steeper feather: a wing
    if level>=9: gems+=[(PAD+19,PAD+2),(PAD+2,PAD+19)]; sparks+=[(e-10.5,e-10.5),(PAD+20.5,PAD-5),(PAD-5,PAD+20.5)]   # 9: more gems and sparkles
    return m,gems,sparks
def corner(name,k,level=None):
    """corner piece k (0 upper left, 1 upper right, 2 lower left, 3 lower right) as a 32 x 32 canvas"""
    q=pal(name); level=LEVEL[name] if level is None else level; m,gems,sparks=corner_parts(level); fx,fy=k%2==1,k>=2
    flip=lambda a:(a[:,::-1] if fx else a)[::(-1 if fy else 1)]
    fp=lambda p_,wd:((N-wd-p_[0]) if fx else p_[0],(N-wd-p_[1]) if fy else p_[1])
    o=shade(flip(m),q,[fp(g_,4) for g_ in gems],[fp(s_,1) for s_ in sparks])
    core=C2.repaint(name,C2.BOXES[k])[0]; ox,oy=(N-16-PAD if fx else PAD),(N-16-PAD if fy else PAD)
    for y in range(16):
        for x in range(16):
            if core.a[y,x,3]>0: o.a[oy+y,ox+x]=core.a[y,x]
    return o
CW,CH=55,16                                               # crest canvas: odd width, the middle column is column 27
def crest(name,level=None):
    q=pal(name); level=LEVEL[name] if level is None else level; cx=CW/2; cy=CH/2; m=np.zeros((CH,CW),bool); gems=[]; sparks=[]
    ln=(8,8,11,11,11,11,11,14,14,17)[level]
    m|=seg(CW,CH,cx+3,cy,cx+5+ln,cy,2.9,.8)                                               # the wing
    if level>=1: m|=disc(CW,CH,cx+6.4+ln,cy,1.8)                                          # 1: a bead at each end
    if level>=3: m|=seg(CW,CH,cx,cy+3,cx,cy+(6.4 if level<9 else 7.5),2.1,.6)|seg(CW,CH,cx,cy-3,cx,cy-6.4,1.7,.6)     # 3: a drop below, a point above
    if level>=4: m|=disc(CW,CH,cx,cy,6.3)                                                 # 4: a second ring around the emblem
    if level>=5: gems+=[(cx+8,cy-2)]                                                      # 5: a small gem on each wing
    if level>=6: m|=seg(CW,CH,cx+6,cy-1,cx+13,cy-5,2.3,.6)                                # 6: a feather over each wing
    if level>=8: m|=seg(CW,CH,cx+6,cy+1,cx+13,cy+5,2.3,.6)                                # 8: and one under it
    if level>=9: gems+=[(cx+14,cy-2)]; sparks+=[(cx+ln+9.5,cy-.5)]
    m|=m[:,::-1]; gems+=[(CW-4-g_[0],g_[1]) for g_ in gems]; sparks+=[(CW-1-s_[0],s_[1]) for s_ in sparks]
    o=shade(m,q,gems,sparks); core=C2.repaint(name,C2.BOXES[4])[0]                         # the old crest's middle: its emblem, columns 11..21, rows moved down by 2
    for y in range(12):
        for x in range(11,22):
            if core.a[y,x,3]>0: o.a[y+2,x-16+CW//2]=core.a[y,x]
    return o
img=lambda p_:Image.fromarray(np.rint(np.clip(p_.up().a,0,255)).astype(np.uint8))
def mock(name,w=105,h=56,pad=13,level=None):
    """a panel as the game would draw it: frame, mirrored gems, the four corner pieces, the crest centered on the bottom border"""
    import panel2 as P2
    t=Image.open(C2.T+name+'.png').convert('RGBA').crop((0,0,96,96)); o=Image.new('RGBA',((w+2*pad)*2,(h+2*pad)*2)); X=Y=pad*2
    o.alpha_composite(P2.nine(t,w,h),(X,Y)); P2.gems(o,name,X,Y,w,h)
    for k,(dx,dy) in enumerate(((-1-PAD,-1-PAD),(w+1+PAD-N,-1-PAD),(-1-PAD,h+1+PAD-N),(w+1+PAD-N,h+1+PAD-N))): o.alpha_composite(img(corner(name,k,level)),(X+dx*2,Y+dy*2))
    c=img(crest(name,level)); k=CW//2; y0=Y+(h-3-CH//2)*2
    if w%2: o.alpha_composite(c,(X+((w-CW)//2)*2,y0))
    else: o.alpha_composite(c.crop((0,0,(k+1)*2,CH*2)),(X+(w//2-k-1)*2,y0)); o.alpha_composite(c.crop((k*2,0,CW*2,CH*2)),(X+(w//2)*2,y0))
    return o
if __name__=='__main__':
    from PIL import ImageDraw, ImageFont
    F=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',20); S=2
    names=sorted(LEVEL,key=lambda n:(LEVEL[n],list(LEVEL).index(n))); m0=mock('gold'); cw=m0.width*S+12; ch=m0.height*S+28
    out=Image.new('RGBA',(2*cw+8,7*ch+8),(143,170,230,255)); d=ImageDraw.Draw(out)
    label={0:'from the start'}
    for i,name in enumerate(names):
        x=8+(i%2)*cw; y=4+(i//2)*ch; lv=LEVEL[name]; d.text((x+6,y),'%s: %s'%(name.capitalize(),label.get(lv,'rank %d'%lv)),font=F,fill=(30,30,50))
        m=mock(name,105 if i%2 else 104,56); out.alpha_composite(m.resize((m.width*S,m.height*S),Image.NEAREST),(x,y+22))
    out.convert('RGB').save('/home/claude/final6/menu-corners-by-rank.png'); print(out.size)
    g=Image.new('RGBA',(2*(N+CW+6)*3+40,5*(N*3+34)+8),(143,170,230,255)); d=ImageDraw.Draw(g)
    for lv in range(10):
        x=10+(lv%2)*((N+CW+6)*3+20); y=6+(lv//2)*(N*3+34); d.text((x,y),'Level %d'%lv,font=F,fill=(30,30,50))
        g.alpha_composite(img(corner('gold',0,lv)).resize((N*3,N*3),Image.NEAREST),(x,y+26)); g.alpha_composite(img(crest('gold',lv)).resize((CW*3,CH*3),Image.NEAREST),(x+(N+4)*3,y+26+8*3))
    g.convert('RGB').save('/tmp/grand-gold.png')
