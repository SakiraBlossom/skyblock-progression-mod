"""Slots, buttons, name plate and thin frame in the clean style of the big frame: a dark line, one row of metal lit from the upper left, a calm face.
Sizes and places in the theme sheet stay the same; the face colors are taken from the old pieces, so every theme keeps its look."""
import sys; sys.path.insert(0,'.')
from grow import *
OLDS='/home/claude/redo/tex2/corners-old/'
def face(name,box):                                      # the most common color inside the old piece
    a=np.asarray(Image.open(OLDS+name+'.png').convert('RGBA').crop(box)).reshape(-1,4); v,c=np.unique(a[a[:,3]>0],axis=0,return_counts=True); return v[c.argmax()].astype(float)
def old_(name,u,v,w,h): return np.asarray(Image.open(OLDS+name+'.png').convert('RGBA').crop((u,v,u+w*2,v+h*2))).astype(float)[::2,::2]
def frame_(w,h,q,f,sunk,gems=False,bright=False,old=None,pattern=False):
    """sunk: a slot (dark along the upper left inside, a light row at the bottom); else raised: a button (light row on top, shade at the bottom)"""
    o=P(w,h); hi,lo=old[1,w//2,:3],old[h//2,w-2,:3]                      # the theme's own edge colors: the lit top and the shaded right side of the old piece
    if hi@[.3,.59,.11]<lo@[.3,.59,.11]: hi,lo=lo,hi
    if (hi-lo)@[.3,.59,.11]<28: lo=mix(lo,q['O'],.35)
    if bright: hi=mix(hi,H('ffffff'),.25)
    for y in range(h):
        for x in range(w):
            dx,dy=min(x,w-1-x),min(y,h-1-y); d=min(dx,dy)
            if dx+dy==0: continue
            lit=(y<=x and y<h-1-x) or (x<=y and x<w-1-y) if w==h else (dy<=dx and y<h/2) or (dx<dy and x<w/2)
            if d==0: o.p(x,y,q['O']); continue
            if d==1: o.p(x,y,hi if lit else lo); continue
            c=old[y,x,:3] if pattern and 3<=x<w-3 and 4<=y<h-4 else f[:3]
            if sunk: c=mix(c,q['O'],.45) if (y==2 or x==2) else mix(c,H('ffffff'),.10) if y==h-3 else c
            else: c=mix(c,H('ffffff'),.20) if y==2 else mix(c,q['O'],.32) if y==h-3 else mix(c,q['O'],.14) if y==h-4 else c
            o.p(x,y,c,f[3] if f[3]>0 else 255)
    if gems:
        for x,y in ((1,1),(w-3,1),(1,h-3),(w-3,h-3)): o.p(x,y,q['G']); o.p(x+1,y,q['g']); o.p(x,y+1,q['g']); o.p(x+1,y+1,q['q'])
    return o
def plate_(q,old,f):
    """the ribbon for titles, 32 x 16: a rounded bar of metal, a gem in a dark setting at each end, mirrored; the middle 12 columns repeat"""
    w,h=32,16; o=P(w,h)
    for y in range(1,h-1):
        cut=max(0,3-y+1,y-(h-5)) if y<4 or y>h-5 else 0
        for x in range(cut,w-cut):
            edge=x in(cut,w-1-cut) or y in(1,h-2); o.p(x,y,q['O'] if edge else q['W'] if y==2 else q['3'] if y==3 else q['2'] if y<h-5 else q['1'] if y==h-4 else q['k'] if y==h-3 else mix(q['2'],q['1'],.4))
    for y in range(4,h-5):                               # the pattern of the old plate, between the gems
        for x in range(8,w-8):
            if np.abs(old[y,x,:3]-f[:3]).sum()>6: o.p(x,y,old[y,x,:3])
    for x0 in (3,w-7):
        for j,r in enumerate([".KK.","KGgK","KgqK",".KK."]):
            for i,ch in enumerate(r):
                if ch!='.': o.p(x0+i,6+j,q[ch])
    return o
def pieces(name):
    q=pal(name); fb=lambda b:face(name,b); storyb=name=='storybook'
    old=lambda u,v,w,h:old_(name,u,v,w,h)
    return {(96,0):frame_(18,18,q,fb((104,8,124,20)),True,old=old(96,0,18,18)),(132,0):frame_(22,22,q,fb((140,8,168,24)),True,old=old(132,0,22,22)),(176,0):frame_(22,22,q,fb((186,10,212,24)),True,True,True,old=old(176,0,22,22)),
            (96,48):frame_(24,20,q,fb((104,56,136,76)),False,old=old(96,48,24,20),pattern=True),(144,48):frame_(24,20,q,fb((152,56,184,76)),False,False,True,old=old(144,48,24,20),pattern=True),
            (192,48):plate_(q,old(192,48,32,16),fb((212,56,236,72))),(0,192):frame_(24,24,q,fb((12,204,36,228)),True,True,old=old(0,192,24,24))}
def sheet(name):
    s=Image.open(C2.T+name+'.png').convert('RGBA').copy()
    for (u,v),p_ in pieces(name).items(): im=img(p_); s.paste(im,(u,v))
    return s
def stretch(s,box,c,w,h):
    u,v,sw,sh=box; W,H_=w*2,h*2; t=s.crop((u,v,u+sw,v+sh)); o=Image.new('RGBA',(W,H_)); y=0
    while y<H_:
        sv,dh=(0,c) if y<c else (sh-(H_-y),H_-y) if y>=H_-c else (c,min(sh-2*c,H_-c-y)); x=0
        while x<W:
            su,dw=(0,c) if x<c else (sw-(W-x),W-x) if x>=W-c else (c,min(sw-2*c,W-c-x)); o.paste(t.crop((su,sv,su+dw,sv+dh)),(x,y)); x+=dw
        y+=dh
    return o
def pl(s,w):
    t=s.crop((192,48,256,80)); o=Image.new('RGBA',(w*2,32)); o.paste(t.crop((0,0,20,32)),(0,0))
    for x in range(20,w*2-20,24): o.paste(t.crop((20,0,min(44,20+w*2-20-x),32)),(x,0))
    o.paste(t.crop((44,0,64,32)),(w*2-20,0)); return o
def show(s):
    o=Image.new('RGBA',(350,176)); o.alpha_composite(pl(s,90),(0,0)); o.alpha_composite(stretch(s,(96,48,48,40),8,80,20),(0,42)); o.alpha_composite(stretch(s,(144,48,48,40),8,80,20),(172,42))
    for i in range(4): o.alpha_composite(s.crop((132,0,176,44)),(i*48,92))
    o.alpha_composite(s.crop((176,0,220,44)),(192,92)); o.alpha_composite(s.crop((96,0,132,36)),(244,96)); o.alpha_composite(s.crop((96,0,132,36)),(284,96)); o.alpha_composite(stretch(s,(0,192,48,48),12,70,18),(200,0)); return o
if __name__=='__main__':
    from PIL import ImageDraw, ImageFont
    F=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',20); names=sys.argv[1].split(',') if len(sys.argv)>1 else ['gold']; S=2
    cells=[(n,k) for n in names for k in (0,1)]; ch=142*S+36; out=Image.new('RGBA',(730,len(cells)*ch+6),(110,138,190,255)); d=ImageDraw.Draw(out)
    for i,(n,k) in enumerate(cells):
        s=sheet(n) if k else Image.open(C2.T+n+'.png').convert('RGBA'); d.text((14,6+i*ch),n.capitalize()+(': new' if k else ': in the game now'),font=F,fill=(20,20,40)); m=show(s).crop((0,0,350,142)); out.alpha_composite(m.resize((m.width*S,m.height*S),0),(14,32+i*ch))
    out.convert('RGB').save('/home/claude/final6/menu-small-parts-gold.png' if names==['gold'] else '/tmp/small-some.png'); print(out.size)
    if len(sys.argv)>2 and sys.argv[2]=='write':
        for n in LEVEL: sheet(n).save(C2.T+n+'.png')
        print('written')
