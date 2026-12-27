# The mana vat hanging from the row of hearts: three ways, put together from the mod's own pictures (the vat's pixels are the ones in the game).
import sys, os, json, colorsys, math
sys.path[:0]=['/home/claude/redo','/home/claude/vat']; os.chdir('/home/claude/vat'); sys.argv=['x','/home/claude/redo/vat-final3.json']
import render as R, defense2 as DF
from PIL import Image, ImageDraw, ImageFont
T='/home/claude/skyblock-progression-mod/gui/src/main/resources/assets/skyblock-progression-gui/textures/gui/'
op=lambda f:Image.open(T+f+'.png').convert('RGBA')
HQ=op('hearts20'); BF=op('barframes'); OF=op('orbflow'); OR=op('orbs')
SK=[m[0] for m in json.load(open('metals.json'))]
HC=[0xE8435A,0xF0782A,0xF2BD2E,0xFF7FB4,0x9A6BF0,0xEC5FD2]; MC=[0x3F8DF0,0x22B8C4,0x8FD0F5,0x5661DE,0x8A4DF0,0x5B3FD6]
rgb=lambda c:((c>>16)&255,(c>>8)&255,c&255)
def mix(a,b,k): return tuple(round(x*(1-k)+y*k) for x,y in zip(a,b))
def hue(c): return colorsys.rgb_to_hsv(*(v/255 for v in rgb(c)))[0]
HOLE=(0x14,0x0E,0x1A,255)
def over(im,p,x,y): im.alpha_composite(p,(round(x*2),round(y*2)))
def chain(im,skin,look,part,x,y,n=10,rev=False):
    """the holders of the first n hearts and what is left of the hearts (as Bars.hearts draws them)"""
    a=op('hearts_'+SK[skin]); wide=184 if n==10 else 10+16*n
    h=a.crop((0,100,wide*2,142))
    c=mix(rgb(HC[look]),rgb(0x120A16),.74); t=Image.new('RGBA',h.size); hp=h.load(); tp=t.load()
    for j in range(h.height):
        for i in range(h.width):
            r,g,b,al=hp[i,j]; tp[i,j]=(r*c[0]//255,g*c[1]//255,b*c[2]//255,al*0xF0//255)
    over(im,t,x,y); over(im,a.crop((0,0,wide*2,42)),x,y)
    for i in range(n):
        left=part*10-((9-i) if rev else i)
        if left<=.02: continue
        size=1 if left>=.98 else 7-int(left*6); p=HQ.crop(((size-1)*44,look*44,(size-1)*44+44,look*44+44))
        if left<.98: p.putalpha(p.getchannel('A').point(lambda v:int(v*(.45+.55*left))))
        over(im,p,x+8+i*16,y+1)
def window(skin):
    """the bar's round window as a whole circle, 26 x 26: the side where the bar runs in is the ring's own upper and right side, turned over the diagonal (the light comes from the upper left)"""
    u,v=skin%2*108+56,skin//2*52; b=BF.crop((u,v,u+52,v+52)).resize((26,26),Image.NEAREST); s=b.load(); o=Image.new('RGBA',(26,26)); d=o.load()
    for y in range(26):
        for X in range(26):
            x=X-1; dx,dy=x-11.5,y-12.5
            sx,sy=(x,y) if dx>0 or abs(dy)>abs(dx) else (y-1,x+1)
            if 0<=sx<26 and 0<=sy<26 and s[sx,sy][3]: d[X,y]=s[sx,sy]
    return o.resize((52,52),Image.NEAREST)
def vat(im,skin,mana,part,x,y): over(im,R.draw(part,t=5,hue=None if mana==0 else hue(MC[mana])-hue(MC[0]),scale=2,pal=R.theme(SK[skin])),x,y)
FONT={'0':['.###.','#...#','#..##','#.#.#','##..#','#...#','.###.'],'1':['..#..','.##..','..#..','..#..','..#..','..#..','#####'],'2':['.###.','#...#','....#','..##.','.#...','#...#','#####'],'3':['.###.','#...#','....#','..##.','....#','#...#','.###.'],'4':['...##','..#.#','.#..#','#...#','#####','....#','....#'],'5':['#####','#....','####.','....#','....#','#...#','.###.'],'6':['..##.','.#...','#....','####.','#...#','#...#','.###.'],'7':['#####','#...#','....#','...#.','..#..','..#..','..#..'],'8':['.###.','#...#','#...#','.###.','#...#','#...#','.###.'],'9':['.###.','#...#','#...#','.####','....#','...#.','.##..'],',':['.','.','.','.','.','#','#','#'],'/':['....#','...#.','...#.','..#..','.#...','.#...','#....'],' ':['...']*7}
def text(im,t,x,y,right=False):
    w=sum(len(FONT[c][0])+1 for c in t)-1; x=x-w if right else x; m=Image.new('L',(im.width//2,im.height//2)); p=m.load()
    for c in t:
        for j,r in enumerate(FONT[c]):
            for i,k in enumerate(r):
                if k=='#': p[x+i,y+j]=255
        x+=len(FONT[c][0])+1
    o=Image.new('L',m.size); 
    for a in(-1,0,1):
        for b in(-1,0,1): o.paste(255,(a,b),m)
    im.paste((0x10,0x28,0x2D,255),(0,0),o.resize(im.size,Image.NEAREST)); im.paste((255,255,255,255),(0,0),m.resize(im.size,Image.NEAREST))
BALL=['.oo.','oWLo','oLD#','.##.']
def bead(im,pal,x,y):
    p=Image.new('RGBA',(4,4))
    for j,r in enumerate(BALL):
        for i,k in enumerate(r):
            if k!='.': p.putpixel((i,j),pal[k]+(255,))
    over(im,p.resize((8,8),Image.NEAREST),x,y)
W,H=192,84
def scene(kind,skin,look,mana,hp,mp,defense=1250,nums=True):
    im=Image.new('RGBA',(W*2,H*2)); x,y=4,4; pal=R.theme(SK[skin])
    if kind=='A':
        chain(im,skin,look,hp,x,y); vx,vy=x+162-17,y+20; vat(im,skin,mana,mp,vx,vy)
    elif kind=='B':
        vx,vy=x+154-17,y+28; vat(im,skin,mana,mp,vx,vy)
        for (bx,by) in ((146,20),(148,23),(151,26)): bead(im,pal,x+bx-1.5,y+by); bead(im,pal,x+308-bx-1.5,y+by)
        chain(im,skin,look,hp,x,y)
    else:
        chain(im,skin,look,hp,x,y,9,True); wx,wy=x+153,y-1
        orb=OF.crop((0,look*40,40,look*40+40)); over(im,orb,wx+3,wy+3)
        over(im,window(skin),wx,wy); over(im,OR.crop((look*40,0,look*40+40,40)),wx+3,wy+4)
        vx,vy=wx+12-17,wy+25; vat(im,skin,mana,mp,vx,vy)
    d=DF.bar(defense,skin,8).resize((160,24),Image.NEAREST); over(im,d,x+3,y+25)
    if nums: text(im,'1,240 / 2,000',vx-3,vy+24,True)
    return im
def barnow(skin,look,mana,hp,mp,defense=1250):
    import now as N
    im=Image.new('RGBA',(W*2,H*2)); seg=14; b=N.bar(skin,look,hp,seg); x,y=8,0; over(im,b,x,y)
    vx,vy=x+18+10*seg-17-1,y+25; vat(im,skin,mana,mp,vx,vy); over(im,DF.bar(defense,skin,8).resize((160,24),Image.NEAREST),x+4,y+27); text(im,'1,240 / 2,000',vx-3,vy+24,True); return im
if __name__=='__main__':
    F=lambda n:ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',n); Z=4; cw,ch=W*Z,(H-2)*Z
    rows=[('Now, with the bar',barnow),('A   from the last heart',lambda *a:scene('A',*a)),('B   on two little chains',lambda *a:scene('B',*a)),('C   from a round window, like the bar',lambda *a:scene('C',*a))]
    sheet=Image.new('RGB',(cw*2+40,len(rows)*(ch+70)+20),(143,170,230)); d=ImageDraw.Draw(sheet)
    for k,(t,f) in enumerate(rows):
        yy=10+k*(ch+70)
        if k%2==0: d.rectangle((0,yy-10,sheet.width,yy+ch+60),fill=(126,152,214))
        d.text((24,yy+4),t,font=F(34),fill=(20,24,48))
        for j,look in enumerate(((1,3,0,.76,.62),(11,4,3,.95,.85))):
            i=f(*look).resize((W*Z,H*Z),Image.NEAREST); sheet.paste(i,(20+j*cw,yy+58),i)
    sheet.save('/home/claude/final6/mana-vat-on-the-hearts.png'); print(sheet.size)
