"""The picture that leads to the video on the page about the mods: an open quest book under the evening sky, with the gold ring of the icons as the play button.
usage: video.py <folder with the pictures of the mods page>  -> video.png (112 x 64, one pixel is --px wide on the page)"""
import sys,random
from PIL import Image
D=sys.argv[1]; W,H=112,64; h=lambda c:tuple(int(c[i:i+2],16) for i in(1,3,5))+(255,)
im=Image.new('RGBA',(W,H)); p=im.load(); OUT=h('#1a1236')
def dot(x,y,c):
    if 0<=x<W and 0<=y<H: p[x,y]=h(c) if isinstance(c,str) else c
# the sky: plain bands like on the page, from night down to dusk
for y in range(H):
    c=[(7,'#1b2350'),(15,'#263069'),(24,'#3b3a80'),(33,'#57428c'),(42,'#7a4b90'),(51,'#a35890'),(58,'#cc6c8a'),(64,'#ec8d84')]
    for x in range(W): p[x,y]=h(next(k for a,k in c if y<a))
r=random.Random(11)
for _ in range(26):
    x,y=r.randrange(W),r.randrange(30); dot(x,y,r.choice(('#8f8cc9','#c9c4ee','#fff6e4')))
for x,y in ((14,8),(96,11),(24,22)):
    dot(x,y,'#ffffff')
    for a,b in((1,0),(-1,0),(0,1),(0,-1)): dot(x+a,y+b,'#b9b2e6')
for n,x,y in (('cloud1-eve',-18,38),('cloud2-eve',86,36)):
    s=Image.open('%s/%s.png'%(D,n)).convert('RGBA'); im.alpha_composite(s.crop((max(0,-x),0,s.width,s.height)),(max(0,x),y))
p=im.load()
# light out of the book: three steps, no blur
def over(x,y,c,k):
    if 0<=x<W and 0<=y<H: q=p[x,y]; m=h(c); p[x,y]=tuple(round(q[i]*(1-k)+m[i]*k) for i in range(3))+(255,)
for y in range(0,44):
    w=8+(44-y)*.62
    for x in range(W):
        d=abs(x-55.5)
        if d<w*.45: over(x,y,'#ff9ec4',.26)
        elif d<w*.75: over(x,y,'#e88ac0',.18)
        elif d<w: over(x,y,'#b87ac8',.14)
# the book. top(x): how the upper edge of a page bends; the middle is the fold
CX=56; half=39
def bend(a): return round(4*max(0,1-a/9)**1.6 + 3.2*(max(0,a-13)/26)**1.7)        # down into the fold, and falling away to the outside
TOP,LOW=36,53
for x in range(CX-half-3,CX+half+3):                                               # cover: red with a lighter rim, outlined
    a=x-CX+.5; a=abs(a); b=bend(min(a,half))
    t,l=TOP+b+(1 if a>half else 2),LOW+b+4
    for y in range(t,l+1): dot(x,y,'#b8344f' if a>half else '#8d2443')
    dot(x,l,'#6a1738'); dot(x,l+1,OUT); dot(x,t-1,OUT) if a>half else None
for s in(-1,1):
    x=CX+half+3 if s>0 else CX-half-4; b=bend(half)
    for y in range(TOP+b,LOW+b+6): dot(x,y,OUT)
    e=CX+half+2 if s>0 else CX-half-3
    for y in range(TOP+b+1,LOW+b+5): dot(e,y,'#e0586a')
    for y in (TOP+b+1,TOP+b+2,TOP+b+3,LOW+b+2,LOW+b+3,LOW+b+4): dot(e,y,'#ffc64a'); dot(e-s,y,'#e39a34')
for x in range(CX-half,CX+half):
    a=abs(x-CX+.5); b=bend(a)
    for y in range(TOP+b,LOW+b+1):
        c='#fff1d2' if 9<=a<30 else '#f6dfb4' if a>=5 else '#dcb888' if a>=2 else '#a97a58'
        if a>=36: c='#ecd0a0'
        dot(x,y,c)
    dot(x,TOP+b-1,OUT); dot(x,TOP+b,'#fffaea' if a>=5 else '#e6c698')
    dot(x,LOW+b+1,'#e9c896'); dot(x,LOW+b+2,'#b98a5e' if (x//3)%4 else '#d8b07c'); dot(x,LOW+b+3,'#d9b482')
for y in range(TOP+3,LOW+8): dot(CX-1,y,'#7d5040'); dot(CX,y,'#93624c')
def ink(x,y,c): dot(x,y+bend(abs(x-CX+.5)),c)                                       # writes on the bent page
# left page: steps with ticks
for k,(w,done) in enumerate(((17,1),(14,1),(19,1),(12,0))):
    y=TOP+2+k*4; x=CX-32
    if done:                                                                        # a tick, drawn with a brush
        for a,b in((0,1),(1,2),(2,1),(3,0),(4,-1)): dot(x+a,y+b+2,'#2f8f4e'); dot(x+a,y+b+1,'#4fb85a')
    else:
        for a in range(4):
            for b in range(3): dot(x+a,y+b+1,'#c9a274' if a in(0,3) or b in(0,2) else '#fff1d2')
    for a in range(w): ink(x+7+a,y+1,'#8a5a48' if done else '#c9a274')
# right page: a small tree of steps
def gem(x,y,a,b,c):
    for i,row in enumerate(('.oo.','oabo','obco','.oo.')):
        for j,q in enumerate(row):
            if q!='.': dot(x+j,y+i+1,{'o':'#5a2f3c','a':a,'b':b,'c':c}[q])
for a,b in((20,41),(19,42),(18,43),(17,44),(24,41),(25,42),(26,43),(27,44)): ink(CX+a-1,b,'#c08a6a')
gem(CX+20,TOP+1,'#fff0b0','#ffc64a','#d98a2c'); gem(CX+13,TOP+8,'#b8f08a','#5cc060','#2f7d4a'); gem(CX+27,TOP+8,'#d6b0ff','#9a6cf0','#5a3aa8')
for a in range(8): ink(CX+11+a,TOP+14,'#c9a274'); ink(CX+25+a,TOP+14,'#c9a274')
# petals and sparks that come out of it
def petal(x,y,f=1):
    for i,row in enumerate(('...oo','..opo','.oppo','oqpo.','.oo..')):
        for j,q in enumerate(row if f>0 else row[::-1]):
            if q!='.': dot(x+j,y+i,{'o':'#8f3a6e','p':'#ffc4dc','q':'#ff8fbb'}[q])
for x,y,f in((27,28,1),(20,14,-1),(35,8,1),(80,26,-1),(88,17,1),(74,5,-1),(94,29,1)): petal(x,y,f)
def spark(x,y,c='#fff3c0'):
    dot(x,y,'#ffffff')
    for a,b in((1,0),(-1,0),(0,1),(0,-1)): dot(x+a,y+b,c)
for x,y in((31,20),(82,10),(24,33),(87,33)): spark(x,y)
# the ring of the icons (its own pixels), night inside and a cream triangle
s=Image.open(D+'/icon-chart.png').convert('RGBA'); q=s.load(); X,Y=36,1
for y in range(40):
    for x in range(40):
        d=((x-19.5)**2+(y-19.5)**2)**.5
        if q[x,y][3]==0: continue
        dot(X+x,Y+y,q[x,y] if d>16.4 else ('#2a1c52' if y<14 else '#35235f' if y<24 else '#432a6c'))
for i in range(15):                                                                 # the triangle: 13 wide, with one shaded side
    w=round(13*(1-abs(i-7)/7.6))
    for x in range(w): dot(X+15+x,Y+12+i,'#fff6e4' if i<8 else '#f3cfa0')
    dot(X+15+w,Y+12+i,'#1a1236'); dot(X+14,Y+12+i,'#1a1236')
im.save(D+'/video.png',optimize=True); print(im.size)
if len(sys.argv)>2: im.resize((W*10,H*10),0).save(sys.argv[2])
