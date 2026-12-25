"""The panel frame of the menus as the same bent tube of metal as the bar frames (relight.rail2), drawn in whole art pixels:
clean rows of light and dark instead of the fine checkerboard. A first try for the Gold theme, to compare before the other themes follow."""
import sys; sys.path.insert(0,'.')
from relight import *
from PIL import Image
T='/home/claude/skyblock-progression-mod/gui/src/main/resources/assets/skyblock-progression-gui/textures/gui/'
# Each theme's own pattern in the two middle rows, as two strings that repeat along the side (their length divides 24, the length of a side piece).
# A digit is a step of the frame's own material (0 dark .. 4 light), a letter another color of the theme, '.' the plain row.
# After border charts on a pixel grid (technique only): a rope is slanted strokes, a vine a stepped stem with a leaf at each step, leather a row of stitches.
MOTIF={'gold':('.','.'),
       'bark':('..2222......','........1111'),                      # strokes of wood grain
       'wood':('.....N......','......n.....'),                      # a pair of leaves between the flowers
       'gem':('443322','223344'),                                   # facets that turn along the rod
       'leather':('44..','....'),                                   # a row of stitches
       'vine':('1111.4..','.4..1111'),                              # a stepped stem with a leaf at each step
       'rope':('4..1','..1.'),                                      # the slanted strands of a rope
       'ice':('44444444','4...4.4.'),                               # snow on top, icicles hanging in
       'hex':('...1','.1..'),                                       # the walls of honey cells
       'lava':('11gy1111','0000g000'),                              # dark rock with a glowing crack
       'stars':('1111W1111111','000000000300'),                     # night sky with a bright and a faint star
       'scale':('14....','...14.'),                                 # plates that overlap, each with a dark edge and a glint
       'ivory':('....','mmmm')}                                     # ivory with a line of gold
DARKER={'4':'3','3':'2','2':'1','1':'0','0':'0'}
def panel2(name,beads=False,studs=0,thick=6,motif=True):
    """Rows across the frame, from the outside in: the dark line, a bead of metal, two rows of the frame's own material, a second bead, the dark line.
    On the sides that face the light (top, left) the outer bead is bright and the inner one lies in shade; on the far sides it is the other way round,
    so there is always a dark row right next to a light one (the rule of the gold help sheets). beads: a notch every 4 pixels, like a strung row of beads."""
    q=pal(name); n=48; o=P(n,n); hole=np.zeros((n,n),bool)
    for y in range(n):
        for x in range(n):
            dx,dy=min(x,n-1-x),min(y,n-1-y); d=min(dx,dy)
            if dx+dy<2: continue
            if d>=thick: hole[y,x]=True; continue
            top=dy<dx and y<n/2 or dy==dx and y<n/2 and x<n/2; left=dx<dy and x<n/2; lit=top or left or (dx==dy and x<n/2 and y<n/2)
            along=x if dy<dx else y
            if d==0 or d==thick-1 or dx+dy==2: c=mix(q['O'],q['K'],.3) if (lit and d==0) else q['O']
            elif d==1: c=q['W'] if lit else q['k']
            elif d==thick-2: c=q['K'] if lit else q['M']
            elif d==2: c=q['3'] if lit else q['2']
            else: c=q['2'] if lit else q['1']
            if motif and d in (2,3):
                r=MOTIF[q['kind']][d-2]; ch=r[along%len(r)]
                if ch!='.': c=q[ch if lit or ch not in DARKER else DARKER[ch]]
            if beads and 2<=d<=thick-3 and d!=1:
                k=along%4
                if d==2 and k==1: c=q['4']
                if d==3 and k==3: c=q['0'] if not lit else q['1']
                if d==2 and k==3: c=q['2'] if lit else q['1']
            o.p(x,y,c)
    # studs: 0 = none, 1 = bare 2 x 2 gem (the first try), 2 = gem in a setting (a ring of dark metal around it, as gems sit in the reference frames), 3 = a wider gem in a setting
    SET={2:[".KK.","KGgK","KgqK",".KK."],3:[".KKK.","KGggK","KggqK",".KKK."]}
    for a in (23,):
        if studs==1:
            for (x,y) in ((a,2),(a,n-4),(2,a),(n-4,a)): o.p(x,y,q['G']); o.p(x+1,y,q['g']); o.p(x,y+1,q['g']); o.p(x+1,y+1,q['q'])
        elif studs in SET:
            rows=SET[studs]; w=len(rows[0]); x0=a-(w-2)//2
            for j,r in enumerate(rows):
                for i,ch in enumerate(r):
                    if ch=='.': continue
                    c=q[ch]
                    o.p(x0+i,1+j,c); o.p(x0+i,n-5+j,c); o.p(1+j,x0+i,c); o.p(n-5+j,x0+i,c)
    return o.up(),hole
def tile(name,**k):
    """the new 96 x 96 tile: the new frame over the old inside"""
    old=np.asarray(Image.open(T+name+'.png').convert('RGBA')).copy()[:96,:96]; new,hole=panel2(name,**k); new=np.rint(np.clip(new.a,0,255)).astype(np.uint8)
    hole2=hole.repeat(2,0).repeat(2,1); inside=old[40:56,40:56].reshape(-1,4)
    out=old.copy(); out[~hole2]=new[~hole2]
    return Image.fromarray(out)
def nine(t,w,h,c=24):
    """the game's way of stretching the tile (Skin.nine): corners stay, sides and middle repeat"""
    W,H=w*2,h*2; o=Image.new('RGBA',(W,H)); sw=sh=96; mw=sw-2*c
    py=0
    while py<H:
        if py<c: sv,dh=0,c
        elif py>=H-c: dh=H-py; sv=sh-dh
        else: sv,dh=c,min(mw,H-c-py)
        px=0
        while px<W:
            if px<c: su,dw=0,c
            elif px>=W-c: dw=W-px; su=sw-dw
            else: su,dw=c,min(mw,W-c-px)
            o.paste(t.crop((su,sv,su+dw,sv+dh)),(px,py)); px+=dw
        py+=dh
    return o
# The gems are not part of the repeating tile: the game sets them itself (Skin.gems), one in the middle of each side and pairs every 24 pixels outward,
# so they mirror exactly. A side with an odd length gets the gem that is one pixel longer, so it sits on the middle pixel.
GEMS={'even':[".KK.","KGgK","KgqK",".KK."],'wide':[".KKK.","KGggK","KggqK",".KKK."],'tall':[".KK.","KGgK","KggK","KgqK",".KK."]}
GEM_AT={'even':(224,0),'wide':(234,0),'tall':(246,0)}           # a free corner of every theme sheet
def gem(name,kind):
    q=pal(name); rows=GEMS[kind]; o=P(len(rows[0]),len(rows))
    for j,r in enumerate(rows):
        for i,ch in enumerate(r):
            if ch!='.': o.p(i,j,q[ch])
    return Image.fromarray(np.rint(np.clip(o.up().a,0,255)).astype(np.uint8))
def sheet_with(name):
    """the theme sheet with the new frame tile and the three gem pieces"""
    s=Image.open(T+name+'.png').convert('RGBA'); s.paste(tile(name),(0,0))
    for kind,(u,v) in GEM_AT.items(): g_=gem(name,kind); s.paste(Image.new('RGBA',g_.size),(u,v)); s.paste(g_,(u,v))
    return s
def gems(o,name,X,Y,w,h):
    """as Skin.gems does it; X, Y in sheet pixels, w, h in interface pixels"""
    if w>=48:
        k=0
        while True:
            gw=4+(w&1); c=(w-gw)//2; left,right=c-k*24,c+k*24
            if left<20: break
            for px in ({left} if k==0 else {left,right}):
                g_=gem(name,'even' if w%2==0 else 'wide'); o.alpha_composite(g_,(X+px*2,Y+2)); o.alpha_composite(g_,(X+px*2,Y+(h-5)*2))
            k+=1
    if h>=48:
        k=0
        while True:
            gh=4+(h&1); c=(h-gh)//2; top,bottom=c-k*24,c+k*24
            if top<20: break
            for py in ({top} if k==0 else {top,bottom}):
                g_=gem(name,'even' if h%2==0 else 'tall'); o.alpha_composite(g_,(X+2,Y+py*2)); o.alpha_composite(g_,(X+(w-5)*2,Y+py*2))
            k+=1
def mock(name,t,w=150,h=80,pad=6,new=True):
    """a panel as the game draws it (Skin.plainPanel): the stretched tile, the gems, the four corner pieces and the piece at the bottom"""
    old=Image.open(T+name+'.png').convert('RGBA'); o=Image.new('RGBA',((w+2*pad)*2,(h+2*pad)*2)); X=Y=pad*2
    o.alpha_composite(nine(t,w,h),(X,Y))
    if new: gems(o,name,X,Y,w,h)
    for (u,dx,dy) in ((0,-1,-1),(32,w-16+1,-1),(64,-1,h-16+1),(96,w-16+1,h-16+1)): o.alpha_composite(old.crop((u,144,u+32,176)),(X+dx*2,Y+dy*2))
    if w>=90: o.alpha_composite(old.crop((128,144,192,168)),(X+(w//2-16)*2,Y+(h-8)*2))
    slot=old.crop((96,0,132,36))
    for j in range((h-24)//21):
        for i in range((w-24)//21): o.alpha_composite(slot,(X+26+i*42,Y+26+j*42))
    return o
NAMES='wood blossom gold crystal storybook meadow ocean frost amethyst honey ember night dragon superior'.split()
if __name__=='__main__':
    from PIL import ImageDraw, ImageFont
    S=2; F=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',20)
    mw,mh=104,57; cw=(mw+12)*2*S+16; ch=(mh+12)*2*S+30                      # an even width and an odd height, to see both kinds of gem
    sheet=Image.new('RGBA',(2*cw+8,7*ch+8),(143,170,230,255)); d=ImageDraw.Draw(sheet)
    for i,name in enumerate(NAMES):
        m=mock(name,tile(name),mw,mh); x=8+(i%2)*cw; y=4+(i//2)*ch
        d.text((x+6,y),name.capitalize(),font=F,fill=(30,30,50)); sheet.alpha_composite(m.resize((m.width*S,m.height*S),Image.NEAREST),(x,y+22))
    sheet.convert('RGB').save('/home/claude/final6/menu-frames-all-themes.png'); print(sheet.size)
    big=mock('gold',tile('gold'),171,60); big.resize((big.width*3,big.height*3),Image.NEAREST).save('/tmp/gold-wide.png')
    if len(sys.argv)>1 and sys.argv[1]=='write':
        for name in NAMES: sheet_with(name).save(T+name+'.png')
        print('written',len(NAMES))
