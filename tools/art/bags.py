"""Ideas for the screen with all bags at once, drawn with the pieces of the real menus (cut from our own test pictures). 3 pixels per GUI pixel."""
from PIL import Image, ImageDraw, ImageFont, ImageEnhance
import random, sys
U='/home/claude/u183/'; BG=Image.open(U+'0015_b1-bag-blossom.png').convert('RGB'); MN=Image.open(U+'0017_b3-menu-blossom.png').convert('RGB'); SK=Image.open(U+'0016_b2-skills-blossom.png').convert('RGB')
F=ImageFont.truetype('/tmp/font/p.ttf',27); N=ImageFont.truetype('/tmp/font/n.ttf',24); S=3
CLEAN=BG.copy(); CLEAN.paste(MN.crop((1500,370,1920,790)),(1500,370)); CLEAN.paste(BG.crop((860,310,1380,392)),(16,310)); BIG=CLEAN
SLOT=BG.crop((312,18,378,84)); SLOT.paste(BG.crop((240,234,306,300)),(0,0))
def item(im,x,y): return im.crop((x,y,x+48,y+48))
B1=[item(BG,33+72*c,27) for c in (0,1,2,3,8)]+[item(BG,33+72*c,99) for c in (0,1,5)]+[item(BG,33+72*3,171),item(BG,33+72*2,243)]
M1=[item(MN,144+72*c,477) for c in range(7)]+[item(MN,216+72*c,549) for c in range(5)]+[item(MN,216+72*c,636) for c in range(4)]
ICON=dict(storage=item(BG,702,28),acc=item(BG,774,28),sacks=item(BG,702,100),quiver=item(BG,774,100),potion=item(BG,702,172),fish=item(BG,774,172))
def nine(src,w,h,c):
    W,H=src.size; o=Image.new(src.mode,(w,h)); mid=src.crop((c,c,c+3,c+3)).resize((max(1,w-2*c),max(1,h-2*c)),0); o.paste(mid,(c,c))
    o.paste(src.crop((c,0,W-c,c)).resize((w-2*c,c),0),(c,0)); o.paste(src.crop((c,H-c,W-c,H)).resize((w-2*c,c),0),(c,h-c)); o.paste(src.crop((0,c,c,H-c)).resize((c,h-2*c),0),(0,c)); o.paste(src.crop((W-c,c,W,H-c)).resize((c,h-2*c),0),(w-c,c))
    for a,b,x,y in ((0,0,0,0),(W-c,0,w-c,0),(0,H-c,0,h-c),(W-c,H-c,w-c,h-c)): o.paste(src.crop((a,b,a+c,b+c)),(x,y))
    return o
def slot(st=19): return nine(SLOT,st*S,st*S,6)
FILL=MN.getpixel((90,450)); SOFT=BG.crop((1539,942,1899,1059))
def cutout(box,edge):                                     # frame pieces: what is not the green world around them
    im=MN.crop(box).convert('RGBA'); return im
def tile(o,strip,x,y,w,h):
    a,b=strip.size
    for i in range(0,w,a):
        for j in range(0,h,b): o.paste(strip.crop((0,0,min(a,w-i),min(b,h-j))),(x+i,y+j))
def frame(o,x,y,w,h,title):                               # the big frame of the menus
    x0,y0,x1,y1=15,346,747,736
    o.paste(Image.new('RGB',(w-30,h-30),FILL),(x+15,y+15))
    tile(o,MN.crop((105,346,225,376)),x+80,y,w-160,30); tile(o,MN.crop((105,706,285,736)),x+80,y+h-30,w-160,30)
    tile(o,MN.crop((15,430,45,670)),x,y+80,30,h-160); tile(o,MN.crop((717,430,747,670)),x+w-30,y+80,30,h-160)
    for a,b,c,d in ((x0,y0,x,y),(x1-84,y0,x+w-84,y),(x0,y1-84,x,y+h-84),(x1-84,y1-84,x+w-84,y+h-84)): o.paste(MN.crop((a,b,a+84,b+84)),(c,d))
    o.paste(MN.crop((330,700,432,736)),(x+w//2-51,y+h-36))
    tw=int(F.getlength(title))+90; px=x+(w-tw)//2; pl=MN.crop((228,333,532,375)); o.paste(pl.crop((0,0,33,42)),(px,y-13)); tile(o,pl.crop((33,0,39,42)),px+33,y-13,tw-66,42); o.paste(pl.crop((271,0,304,42)),(px+tw-33,y-13)); text(o,title,px+45,y-10)
def num(o,t,x,y,c):                                       # x: right edge
    d=ImageDraw.Draw(o); d.fontmode='1'; x-=int(N.getlength(t)); d.text((x+3,y+3),t,font=N,fill=tuple(v//4 for v in c)); d.text((x,y),t,font=N,fill=c)
def text(o,t,x,y,c=(255,255,255),sh=True):
    d=ImageDraw.Draw(o); d.fontmode='1'
    if sh: d.text((x+3,y+3),t,font=F,fill=tuple(v//4 for v in c))
    d.text((x,y),t,font=F,fill=c)
BAGS=[('acc','Accessory Bag',45,33),('potion','Potion Bag',45,12),('fish','Fishing Bag',45,20),('quiver','Quiver',45,27),('sacks','Sacks',45,17)]
def grid(o,x,y,cols,n,full,seed,live,st=19):
    r=random.Random(seed); s=slot(st); pool=(B1+M1)
    for i in range(n):
        X,Y=x+i%cols*st*S,y+i//cols*st*S; o.paste(s,(X,Y))
        if i<full: o.paste(r.choice(pool),(X+4,Y+4))
    if not live:
        h=(n+cols-1)//cols*st*S; reg=o.crop((x,y,x+cols*st*S,y+h)); o.paste(Image.blend(reg,Image.new('RGB',reg.size,FILL),.38),(x,y))
PINK=(255,157,196); DIM=(196,178,190)
def head(o,b,x,y,w,live):
    k,name,n,full=b; o.paste(ICON[k],(x,y-6)); text(o,name,x+57,y+5,(255,255,255) if live else (232,218,226)); num(o,'%d/%d'%(full,n),x+w-3,y+4,PINK if live else DIM)
def ring(o,x,y,w,h):
    d=ImageDraw.Draw(o)
    for i in range(3): d.rectangle((x-3-i,y-3-i,x+w+2+i,y+h+2+i),outline=(255,143,186))
def one(title='Your Bags'):                                                # one window, every bag a card
    o=CLEAN.copy(); w,h=9*57*3+2*24+2*42,732; x=(1920-w)//2; y=336; frame(o,x,y,w,h,title)
    for i,b in enumerate(BAGS):
        X=x+42+i%3*(513+24); Y=y+36+i//3*345; live=i==0; head(o,b,X,Y,513,live); grid(o,X,Y+48,9,b[2],b[3],i,live)
        if live: ring(o,X,Y+48,513,285)
    return o
def two():                                                # rows: the bag on the left, its items to the right
    o=CLEAN.copy(); w,h=18*57+300+84,732; x=(1920-w)//2-60; y=336; frame(o,x,y,w,h,'Your Bags')
    for i,b in enumerate(BAGS[:4]):
        X=x+42; Y=y+30+i*171; live=i==0; k,name,n,full=b
        if Y+171>y+h-6: break
        big=nine(SLOT,66,66,9); big.paste(ICON[k],(9,9)); o.paste(big,(X,Y+12)); text(o,name,X,Y+84,(255,255,255) if live else (232,218,226)); num(o,'%d/%d'%(full,n),X+82+int(N.getlength('%d/%d'%(full,n))),Y+30,PINK if live else DIM)
        grid(o,X+300,Y,18,n,full,i,live,19)
        if live: ring(o,X+300,Y,1026,171)
    d=ImageDraw.Draw(o); d.rectangle((x+w-36,y+90,x+w-28,y+h-90),fill=(30,18,26)); d.rectangle((x+w-36,y+90,x+w-28,y+420),fill=(196,138,108)); return o
def three():                                              # every bag its own small window
    o=CLEAN.copy(); x0,y0=39,342
    for i,b in enumerate(BAGS):
        live=i==0; w,h=513+36,285+60; X=x0+i%3*(w+24)+ (0 if i<3 else (w+24)//2); Y=y0+i//3*(h+18)
        f=nine(SOFT,w,h,9); f.paste(Image.new('RGB',(w-18,h-18),FILL),(9,9)); o.paste(f,(X,Y)); k,name,n,full=b; tw=int(F.getlength(name))+110; px=X+12
        pl=MN.crop((228,333,532,375)); o.paste(pl.crop((0,0,33,42)),(px,Y-13)); tile(o,pl.crop((33,0,39,42)),px+33,Y-13,tw-66,42); o.paste(pl.crop((271,0,304,42)),(px+tw-33,Y-13)); 
        ic=ICON[k]; o.paste(ic,(px+9,Y-17)); text(o,name,px+66,Y-10); num(o,'%d/%d'%(full,n),X+w-18,Y+9,PINK if live else DIM)
        grid(o,X+18,Y+45,9,n,full,i,live)
        if live: ring(o,X+18,Y+45,513,285)
    return o
def store():                                              # the same window with the storage: pages, scrolled with the wheel
    global BAGS
    keep=BAGS; BAGS=[('storage','Ender Chest 1',45,38),('storage','Ender Chest 2',45,24),('storage','Backpack 1',45,41),('storage','Backpack 2',36,30),('storage','Backpack 3',27,9),('storage','Backpack 4',45,45)]
    try: o=one('Storage')
    finally: BAGS=keep
    x,w=(1920-(9*57*3+2*24+2*42))//2,9*57*3+2*24+2*42; d=ImageDraw.Draw(o); d.rectangle((x+w-36,426,x+w-28,990),fill=(30,18,26)); d.rectangle((x+w-36,426,x+w-28,610),fill=(196,138,108)); return o
if __name__=='__main__':
    P=[('1   One window: the bag picture and its name above its items',one()),('2   Rows: the bag on the left, its items next to it',two()),('3   Every bag gets its own little window',three()),('Storage works the same way (drawn here like 1)',store())]
    T=ImageFont.truetype('/tmp/font/p.ttf',44); out=Image.new('RGB',(1440,4*(810+76)),(34,24,30)); d=ImageDraw.Draw(out)
    for i,(t,p) in enumerate(P): d.text((24,i*886+14),t,font=T,fill=(255,226,238)); out.paste(p.resize((1440,810),Image.LANCZOS),(0,i*886+76)); p.save('/tmp/bags%d.png'%(i+1))
    out.save('/home/claude/final6/bags-screen-ideas.png')
