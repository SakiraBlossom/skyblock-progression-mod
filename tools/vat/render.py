# Draws the vat the way the mod will: frame, dark glass, liquid by level, shine. Used to check the art before it goes into the mod.
import json, math, colorsys
from PIL import Image
import sys
V=json.load(open(sys.argv[1] if len(sys.argv)>1 else 'vat.json')); rows=V['rows']; W=V['w']; H=V['h']; CX=V['cx']; CY=V['cy']; RIN=V['rin']
PAL={k:tuple(int(v[i:i+2],16) for i in (0,2,4)) for k,v in V['pal'].items()}
MET=json.load(open('metals.json'))
def theme(name):
    m=dict(MET)[name]; h=lambda c: tuple(int(c[i:i+2],16) for i in (0,2,4))
    O,K,k,mm,M,Wc=[h(c) for c in m[:6]]
    mixc=lambda a,b,t: tuple(int(a[i]*(1-t)+b[i]*t) for i in range(3))
    p=dict(PAL); p.update({'#':O,'s':O,'D':k,'M':mm,'L':M,'W':Wc,'d':K,'B':mixc(k,(16,150,254),.42),'o':mixc(O,K,.65),'n':(10,16,36)}); return p
GLASS=(22,28,48)
TEAL=(2,115,133); TEAL2=(28,128,132); DEEP=(11,52,151); ROYAL=(10,70,232); BRIGHT=(16,150,254); SURF=(23,149,209); SHINE=(197,231,238)
def tint(c,hue):
    if hue is None: return c
    h,s,v=colorsys.rgb_to_hsv(*(x/255 for x in c)); 
    r,g,b=colorsys.hsv_to_rgb((h+hue)%1,s,v); return (int(r*255),int(g*255),int(b*255))
CXF=CX-(.5 if V.get('half') else 0); CYF=CY-(.5 if V.get('half') else 0)        # the middle of the glass may lie between four pixels
def inside(x,y): return (x-CXF)**2+(y-CYF)**2<=RIN*RIN
TOP=min(y for y in range(H) for x in range(W) if inside(x,y)); BOT=max(y for y in range(H) for x in range(W) if inside(x,y))
def liquid(x,y,surface,t,hue=None):
    if y==surface:
        c=SHINE if round(x-CXF+.01) in (8,9) else SURF
        return tint(c,hue)
    # as in the design: sea green, and a band of deep blue along the glass at the left and the bottom, widest at the lower left
    dx=x-CXF; dy=y-CYF; dist=(dx*dx+dy*dy)**.5 or 1
    w=max(0.0,(-dx*0.75+dy*0.65)/dist)       # 1 at the lower left, 0 at the right and the top
    edge=RIN-dist; band=0.6+5.2*w
    if edge>band+1.1: c=TEAL
    elif edge>band: c=TEAL if (x+y)%2==0 else DEEP
    else:
        c=DEEP
        if w>0.55 and (x*3+y*5)%7<3: c=ROYAL
        if w>0.8 and edge<band-1.5 and (x+y)%2==0: c=ROYAL
        if w>0.9 and edge<1.6 and (x+2*y)%4==0: c=BRIGHT
    # small rings of air that rise slowly through the green
    for i,(bx,br) in enumerate(((7,2.0),(1,1.5),(11,1.5))):
        yy=BOT-2-((t*0.2+i*9)%22); xx=CXF+bx
        rr=((x-xx)**2+(y-yy)**2)**.5
        if abs(rr-br)<0.55 and c==TEAL and y>surface+1: c=TEAL2
    return tint(c,hue)
LOOK=V.get('look',1); MIDW=(6,84,142); LIGHTW=(34,158,150)
def liquid2(x,y,surface,t,hue=None):
    """the water lit from the upper left (potion sheets): a glow under the line on the lit side, the shadow as a clean crescent on the far side with a deeper core,
    and on the very edge there the bright backlight; one clean step between the tones instead of a checkerboard"""
    dx=x-CXF; dy=y-CYF; dist=(dx*dx+dy*dy)**.5 or 1; edge=RIN-dist
    if y==surface: return tint(SHINE if round(dx) in (-9,-8) else SURF,hue)
    low=max(0.0,(dx*.75+dy*.65)/dist); lit=max(0.0,(-dx*.75-dy*.65)/dist); band=.4+5.0*low
    if edge>band+1.2:
        c=TEAL
        if y==surface+1 and dx<-1: c=LIGHTW
        if lit>.3 and edge<1.7: c=LIGHTW
    elif edge>band: c=MIDW
    else:
        c=DEEP
        if low>.6 and edge<band-1.7: c=ROYAL
        if low>.7 and edge<1.15: c=BRIGHT
    for i,(bx,br) in enumerate(((-6,2.0),(1,1.5),(-10,1.5))):
        yy=BOT-2-((t*0.2+i*9)%22); xx=CXF+bx; rr=((x-xx)**2+(y-yy)**2)**.5
        if abs(rr-br)<0.55 and c in (TEAL,LIGHTW) and y>surface+1: c=TEAL2
    return tint(c,hue)
def glass2(x,y):
    dx=x-CXF; dy=y-CYF; d=math.hypot(dx,dy) or 1; lit=(-dx-dy)/d/1.414
    if d>RIN-1.4 and -lit>.62: return (40,54,92)            # far edge: light comes back through the glass
    if RIN-2.4<d<=RIN-1.2 and lit>.72: return (58,78,122)   # a thin reflection just inside the edge on the lit side
    if math.hypot(dx+4.5,dy+4.5)>13.6: return (27,35,62)   # a little lighter toward the far side, in a soft crescent
    return GLASS
# ---- look 3: the liquid colored the way the potion and bottle sheets do it (one family of color; lightest at the surface, deeper and bluer toward the
# bottom and the far side, a thin light on the far edge; the glass with a curved white streak on the lit side) ----
W3=dict(LINE=(96,208,216),SHINE=(214,244,246),LIGHT=(30,160,164),BASE=(2,115,133),MID=(4,88,128),DEEP=(10,60,120),DEEPEST=(16,40,100),BACK=(40,140,200),AIR=(60,180,180))
def liquid3(x,y,surface,t,hue=None):
    dx=x-CXF; dy=y-CYF; far=(dx*dx+dy*dy)**.5 or 1; edge=RIN-far; k=y-surface
    if k==0: return tint(W3['SHINE'] if round(dx) in (-6,-5) else W3['LINE'],hue)
    low=max(0.0,(dx*.6+dy*.8)/far); e=edge/(1+.9*low); c='BASE'
    if low>.15:
        if e<1.0: c='BACK' if (edge<1.05 and low>.8) else 'DEEPEST'
        elif e<2.2: c='DEEP'
        elif e<3.6: c='MID'
    if k<=2 and c in('BASE','MID'): c='LIGHT'
    for i,(bx,br) in enumerate(((-6,2.0),(1,1.5),(5,1.5))):
        yy=BOT-2-((t*0.2+i*9)%22); xx=CXF+bx; rr=((x-xx)**2+(y-yy)**2)**.5
        if abs(rr-br)<0.55 and c in('BASE','LIGHT','MID') and k>1: c='AIR'
    return tint(W3[c],hue)
def glass3(x,y):
    dx=x-CXF; dy=y-CYF; far=math.hypot(dx,dy) or 1; lit=(-dx-dy)/far/1.414
    if far>RIN-1.3 and lit<-.55: return (36,62,92)
    if far>RIN-1.3 and lit>.35: return (30,52,80)
    return (16,26,44)
def streak3(px):
    """the white light on the glass: a curved streak along the lit side, as on the sheets, and a small dot further round"""
    for y in range(H):
        for x in range(W):
            dx=x-CXF; dy=y-CYF; far=math.hypot(dx,dy) or 1; lit=(-dx-dy)/far/1.414
            if RIN-3.1<far<=RIN-2.2 and rows[y][x]=='.':
                if lit>.93: px[x,y]=(243,250,253,255)
                elif lit>.87: px[x,y]=(150,180,214,255)
    X,Y=int(CX-2),int(CY-10)
    if rows[Y][X]=='.': px[X,Y]=(214,236,246,255)
def draw(part,t=0,hue=None,scale=1,pal=None):
    pal=pal or PAL
    im=Image.new('RGBA',(W,H),(0,0,0,0)); px=im.load()
    n=BOT-TOP+1; filled=0 if part<=0 else max(1,round(n*part)); surface=BOT-filled+1
    for y in range(H):
        for x in range(W):
            k=rows[y][x]
            if k!='.': px[x,y]=pal[k]+(255,)
            elif inside(x,y):
                px[x,y]=((liquid3 if LOOK==3 else liquid2 if LOOK==2 else liquid)(x,y,surface,t,hue) if filled and y>=surface else (glass3(x,y) if LOOK==3 else glass2(x,y) if LOOK==2 else GLASS))+(255,)
    # the shine on the glass, as in the design: a square of four and a dot
    if LOOK==3:
        # the water's color shows on the metal right next to it: the inner row of the rim, only as high as the water stands (the user's rule)
        if filled:
            for y in range(surface,H):
                for x in range(W):
                    dx=x-CXF; dy=y-CYF; far=math.hypot(dx,dy) or 1
                    if RIN+1<far<=RIN+1.88 and rows[y][x] in 'DMLWd':
                        wx=int(round(x-2*dx/far)); wy=max(surface,int(round(y-2*dy/far))); wc=liquid3(wx,wy,surface,t,hue); c=px[x,y]
                        px[x,y]=tuple(int(c[i]*.6+wc[i]*.4) for i in range(3))+(255,)
        streak3(px); return im.resize((W*scale,H*scale),Image.NEAREST) if scale>1 else im
    sx,sy=V.get('shine',(6,-8))
    for (dx,dy) in ((sx,sy),(sx+1,sy),(sx,sy+1),(sx+1,sy+1)):
        if 0<=CX+dx<W: px[CX+dx,CY+dy]=(243,250,253,255)
    if V.get('glow') and LOOK!=2:
        pass
    if LOOK==2 and CY+sy+3<surface: px[CX+sx+3,CY+sy+3]=(150,170,205,255)
    if V.get('glow') and LOOK!=2:
        # glass help sheets: a second, small light under the big one, and a pale edge on the far side where light comes back through the glass
        if px[CX+sx+3,CY+sy+3][:3]==GLASS: px[CX+sx+3,CY+sy+3]=(150,170,205,255)
        for y in range(H):
            for x in range(W):
                d=math.hypot(x-CXF,y-CYF)
                if RIN-1.4<d<=RIN and (x-CXF)+(y-CYF)>.62*d*1.414 and rows[y][x]=='.' and px[x,y][:3]==GLASS: px[x,y]=(40,54,92,255)
    return im.resize((W*scale,H*scale),Image.NEAREST) if scale>1 else im
if __name__=='__main__':
    S=8; parts=[0.0,0.4,0.64,1.0]
    out=sys.argv[2] if len(sys.argv)>2 else 'preview.png'
    sheet=Image.new('RGB',(len(parts)*2*(W*S+16)+16,H*S+32),(143,170,230))
    for j,pal in enumerate((None,theme('wood'))):
        for i,p in enumerate(parts):
            im=draw(p,t=i*7,scale=S,pal=pal); sheet.paste(im,(16+(j*len(parts)+i)*(W*S+16),16),im)
    sheet.save(out); print(sheet.size, TOP, BOT)
