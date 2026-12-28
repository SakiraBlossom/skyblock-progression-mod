"""Pictures for the Discord server: the icon and four banners. Same pixel art as the website's mods page (tools/art/isles.py), 192 x 64 pixels, shown five times as big."""
import sys,os; HERE=os.path.dirname(os.path.abspath(__file__)); A=os.path.join(HERE,'..','art'); os.chdir(A); sys.path.insert(0,A)
from isles import *
from PIL import ImageDraw,ImageFont
FONT=sys.argv[1]; OUT=os.path.join(HERE,'art'); W0,H0=208,72; B=5
def bands(cs): 
    i=Image.new('RGB',(W0,H0)); d=ImageDraw.Draw(i)
    for n,c in enumerate(cs): d.rectangle((0,n*H0//len(cs),W0,H0),fill=tuple(int(v) for v in h(c)[0]))
    return i.convert('RGBA')
DUSK='ffb48a fba281 f2907e e67f82 d86f88 c9638d b85a90'.split(); EVE='c9638d b85a90 a65292 934b91 81458f 6f3f8b'.split(); NIGHT='423178 372c6e 2d2662 251f55 1e1947'.split()
def put(i,b,x,y): i.alpha_composite(b,(x,y)) if x>=0 and y>=0 else i.alpha_composite(b.crop((max(0,-x),max(0,-y),b.width,b.height)),(max(0,x),max(0,y)))
def cl(n,p): cs,w,hh,b,s=CL[n]; return cloud(cs,w,hh,h(CP[p]),b,s).img()
def banner(name,title,sky,isle_,pal,sx,extra=()):
    i=bands(sky)
    if pal=='dusk': s=ball(20,[4,4,4],h('fff1b0 fff6cf ffe39a ffc77e')).img(); put(i,s,86,2)
    if pal=='night': 
        put(i,stars(70,W0,H0).img(),0,0); m=ball(9,[3,3,3],h('cfd6ff ffffff eceaff cfcdf6 c3c0ec aaa6dc'),((-3,-2,2),(3,2,2.4))).img(); put(i,m,170,-4)
    for n,x,y in extra: put(i,cl(n,pal),x,y)
    b=build(isle_).img(); put(i,b,sx,-1)
    i=i.convert('RGB').resize((W0*B,H0*B),0); d=ImageDraw.Draw(i); f=ImageFont.truetype(FONT,74 if len(title)<30 else 62)
    x=sx*B+88*B+10; c=tuple(int(v) for v in h({'dusk':'7a2c5c','eve':'4a1f5c','night':'120e2e'}[pal])[0]); ls=title.split('\n')
    for n,l in enumerate(ls):
        y=H0*B//2+int((n-(len(ls)-1)/2)*84)
        for dx in range(-4,5,2):
            for dy in range(-4,13,2): d.text((x+dx,y+dy),l,font=f,fill=c,anchor='lm')
        d.text((x,y),l,font=f,fill=(255,248,230),anchor='lm')
    i.save(f'{OUT}/{name}.png')
banner('welcome','Skyblock\nProgression',DUSK,'tracker','dusk',0,((0,150,4),(1,112,50)))
banner('mods','The mods',EVE,'gui','eve',0,((2,132,40),(1,150,4)))
banner('voices','Voices wanted',NIGHT,'dub','night',0,((1,120,46),))
banner('rules','The rules',EVE,'secrets','eve',0,((0,140,42),(1,104,2)))
g=Image.new('RGBA',(44,44),(*[int(v) for v in h('262052')[0]],255)); g.alpha_composite(img(look('B',next(m for m in MODS if m[0]=='tracker'))),(2,2)); g.resize((528,528),0).convert('RGB').save(f'{OUT}/icon.png')
s=Image.new('RGB',(W0*B,H0*B*4)); 
for n,k in enumerate(('welcome','rules','mods','voices')): s.paste(Image.open(f'{OUT}/{k}.png'),(0,n*H0*B))
s.save('/home/claude/discord/banners.png'); print([ (f,os.path.getsize(OUT+'/'+f)) for f in sorted(os.listdir(OUT))])
