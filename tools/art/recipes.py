"""Ideas for the recipe book in the crafting menu, put together from pieces of our own test pictures. 3 pixels per GUI pixel."""
import sys, random; sys.path.insert(0,'/home/claude/skyblock-progression-mod/tools/art')
import bags as B
from PIL import Image, ImageDraw, ImageFont, ImageEnhance
U='/home/claude/u191/'; CR=Image.open(U+'0018_b4-crafting-blossom.png').convert('RGB'); QB=Image.open(U+'chart-0004_5-quests-storybook.png').convert('RGB'); ST=Image.open(U+'0084_s2-storage-remembered-item.png').convert('RGB')
F=B.F; N=B.N; SM=ImageFont.truetype('/tmp/font/p.ttf',21); text=B.text; S=3
SWORD=B.M1[0]; ALL=B.M1[2]
CLEAN=B.M1[:]                     # pictures without a number
def cell(c,r,ox=2133-960*0,oy=0): return None
CC=[CR.crop((x+6,y+6,x+54,y+54)) for x,y in ()]
W_=[(153,396),(588,396)]
def craft(x,y): return CR.crop((x,y,x+48,y+48))
WOODPICK=craft(232,475); IRON=craft(595,403); COAL=craft(595,475); SKULL=craft(469,439); BOOK=craft(402,551)
PEARL=B.B1[8]; DIA=B.B1[3]
def slotf(o,x,y,s=66): o.paste(B.nine(B.SLOT,s,s,9),(x,y))
def put(o,im,x,y,k=1.0,big=1):
    im=im if big==1 else im.resize((48*big,48*big),0)
    if k<1: reg=o.crop((x,y,x+im.width,y+im.height)); im=Image.blend(reg,im,k)
    o.paste(im,(x,y))
def ring(o,x,y,w,h,c=(255,143,186),t=3): d=ImageDraw.Draw(o); [d.rectangle((x-1-i,y-1-i,x+w+i,y+h+i),outline=c) for i in range(t)]
def small(o,t,x,y,c,sh=True): d=ImageDraw.Draw(o); d.fontmode='1'; sh and d.text((x+2,y+2),t,font=SM,fill=tuple(v//4 for v in c)); d.text((x,y),t,font=SM,fill=c)
GREEN=(120,226,120); GOLD=(255,215,120); RED=(255,120,120); DIM=B.DIM; PINK=B.PINK
POOL=CLEAN+[WOODPICK,IRON,COAL,SKULL,BOOK]
def base():
    o=CR.copy(); return o
def ghost(o):                                          # the recipe you picked, pale in your own grid; what is still missing in red
    d=ImageDraw.Draw(o); xs=[153,225,297]; ys=[396,468,540]
    for j,y in enumerate(ys):
        for i,x in enumerate(xs): slotf(o,x-3,y-3)
    for i,j,p,k in ((1,0,PEARL,1),(1,1,PEARL,.45),(1,2,DIA,.45)): put(o,p,xs[i]+6,ys[j]+6,k)
    slotf(o,462,432); put(o,SWORD,468,438,.55)
def tabs(o,x,y,icons,sel=0,st=66):
    for i,p in enumerate(icons):
        slotf(o,x+i*(st+6),y); put(o,p,x+i*(st+6)+9,y+9)
        if i==sel: ring(o,x+i*(st+6),y,st,st)
def search(o,x,y,w,t='Search...'):
    d=ImageDraw.Draw(o); d.rectangle((x,y,x+w,y+42),fill=(24,16,28),outline=(110,74,70),width=3); text(o,t,x+12,y+8,(168,150,168),False)
def grid(o,x,y,cols,rows,seed=5,dark=.62,sel=1):
    r=random.Random(seed)
    for i in range(cols*rows):
        X,Y=x+i%cols*57,y+i//cols*57; slotf(o,X,Y,57); p=r.choice(POOL) if i!=sel else SWORD; can=r.random()<.3 or i==sel; put(o,p,X+4,Y+4,1 if can else .5)
        if can and i!=sel: d=ImageDraw.Draw(o); d.rectangle((X+45,Y+3,X+53,Y+11),fill=(28,60,28)); d.rectangle((X+47,Y+5,X+51,Y+9),fill=GREEN)
    ring(o,x+sel%cols*57,y+sel//cols*57,57,57)
TABS=[ALL,SWORD,WOODPICK,B.ICON['acc'],SKULL,IRON,B.M1[3],BOOK]
def one():
    o=base(); ghost(o); x,y,w,h=756,345,744,672; B.frame(o,x,y,w,h,'Recipes'); tabs(o,x+42,y+36,TABS); search(o,x+42,y+114,440)
    text(o,'Can craft',x+504,y+122,GREEN); d=ImageDraw.Draw(o); d.rectangle((x+652,y+118,x+680,y+146),fill=(24,16,28),outline=(110,74,70),width=3)
    grid(o,x+42,y+172,11,6); d.rectangle((x+684,y+172,x+692,y+512),fill=(30,18,26)); d.rectangle((x+684,y+172,x+692,y+232),fill=(196,138,108))
    Y=y+530; text(o,'Aspect of the End',x+42,Y,(120,150,255)); small(o,'Ender Pearl VIII',x+42,Y+36,DIM); text(o,'16 of 32',x+400,Y,RED); put(o,B.B1[8].crop((0,0,48,48)),x+342,Y-10); text(o,'3 of 1',x+610,Y,GREEN); put(o,DIA,x+552,Y-10); small(o,'Click: shows it in your grid',x+342,Y+40,DIM); return o
def two():
    o=QB.copy(); INK=(92,52,36); SOFT=(150,104,76); blank=QB.crop((880,560,1740,900)); PAPER=QB.getpixel((1200,700))
    btn=QB.crop((858,948,1318,1006))
    def paper(x0,y0,x1,y1):
        for y in range(y0,y1,300):
            for x in range(x0,x1,780): o.paste(blank.crop((0,0,min(780,x1-x),min(300,y1-y))),(x,y))
    paper(48,93,774,1030); paper(842,93,1794,1030); d=ImageDraw.Draw(o)
    def btxt(t,x,y,c=INK,f=F): d.fontmode='1'; d.text((x,y),t,font=f,fill=c)
    for t,ic,x0,x1,on in (('All recipes',B.M1[2],62,300,True),('Forge',COAL,318,552,False),('Trades and shops',B.M1[1],846,1100,False),('Aspect of the End',SWORD,1118,1466,True)):
        c=QB.getpixel((x0+16,58)); d.rectangle((x0+12,24,x1-14,62),fill=c); o.paste(ic.resize((30,30)),(x0+14,28)); f=F if F.getlength(t)<x1-x0-66 else SM; btxt(t,x0+52,30 if f is F else 33,(255,236,200) if on else (240,206,170),f)
    d.rectangle((60,98,750,140),fill=(24,16,28),outline=(110,74,70),width=3); d.text((74,106),'Search 2,716 recipes...',font=F,fill=(168,150,168))
    for i,p in enumerate(TABS):
        X=60+i*88; slotf(o,X,156,72); put(o,p,X+12,168)
        if i==1: ring(o,X,156,72,72,(200,60,60))
    d=ImageDraw.Draw(o); r=random.Random(5)
    for i in range(12*13):
        X,Y=62+i%12*57,246+i//12*57; slotf(o,X,Y,57); p=SWORD if i==1 else r.choice(POOL); k=1 if r.random()<.3 or i==1 else .5; put(o,p,X+4,Y+4,k)
        if k==1 and i!=1: d.rectangle((X+45,Y+3,X+53,Y+11),fill=(28,60,28)); d.rectangle((X+47,Y+5,X+51,Y+9),fill=GREEN)
    ring(o,62+57,246,57,57,(200,60,60)); btxt('Page 1 of 18',300,1003,SOFT)
    cx=1313
    def mid(t,y,c,f=F): btxt(t,int(cx-f.getlength(t)/2),y,c,f)
    slotf(o,cx-48,100,96); put(o,SWORD.resize((72,72),0),cx-36,112); mid('Aspect of the End',206,(60,84,190)); mid('Rare sword',240,SOFT,SM); mid('You need: Ender Pearl VIII',266,(178,58,52),SM)
    gx,gy=1000,306
    for j in range(3):
        for i in range(3): slotf(o,gx+i*78,gy+j*78,78)
    for i,j,p in ((1,0,PEARL),(1,1,PEARL),(1,2,DIA)): put(o,p,gx+i*78+15,gy+j*78+15)
    d.polygon([(gx+266,gy+108),(gx+316,gy+108),(gx+316,gy+92),(gx+346,gy+117),(gx+316,gy+142),(gx+316,gy+126),(gx+266,gy+126)],fill=(196,120,60),outline=INK); slotf(o,gx+380,gy+66,102); put(o,SWORD.resize((72,72),0),gx+395,gy+81)
    btxt('You have',880,568,SOFT)
    for k,(p,t,h,c) in enumerate(((PEARL,'Enchanted Eye of Ender','16 of 32',(178,58,52)),(DIA,'Enchanted Diamond','3 of 1',(60,130,60)))):
        Y=608+k*60; slotf(o,880,Y,54); put(o,p,883,Y+3); btxt(t,950,Y+12); btxt(h,1600,Y+12,c)
    btxt('Used to make',880,744,SOFT)
    for i,p in enumerate((B.M1[5],B.M1[6],B.M1[4])): slotf(o,880+i*66,782,60); put(o,p,886+i*66,788)
    btxt('Click an ingredient to see how to make it.',880,866,SOFT,SM)
    for x,t in ((866,'Show in my grid'),(1336,"Open Hypixel's page")):
        o.paste(btn,(x,936)); c=btn.getpixel((60,30)); d.rectangle((x+60,945,x+400,986),fill=c); btxt(t,int(x+230-F.getlength(t)/2),952,(255,240,214) if sum(c)<450 else INK)
    return o
def three():
    o=base(); ghost(o); x,y,w,h=756,345,744,672; B.frame(o,x,y,w,h,'Recipes'); tabs(o,x+42,y+36,TABS); search(o,x+42,y+114,656)
    rows=[('Aspect of the End','Enchanted Eye of Ender 16/32, Enchanted Diamond 3/1',SWORD,.5,(120,150,255)),('Wooden Pickaxe','Oak Planks 3/3, Stick 2/2',WOODPICK,1,(255,255,255)),('Cobblestone Minion I','Cobblestone 64/80, Wooden Pickaxe 1/1',SKULL,.8,(120,150,255)),('Enchanted Iron','Iron Ingot 0/160',IRON,0,(120,226,120)),('Enchanted Coal','Coal 0/160',COAL,0,(120,226,120)),('Potion Affinity Talisman','Nether Wart 0/144',B.M1[3],0,(255,255,255))]
    d=ImageDraw.Draw(o)
    for i,(t,s,p,k,c) in enumerate(rows):
        Y=y+174+i*76; o.paste(B.nine(B.SOFT,656,72,9),(x+42,Y)); d.rectangle((x+51,Y+9,x+688,Y+62),fill=(74,46,58) if i==0 else (58,38,50)); slotf(o,x+48,Y+6,60); put(o,p,x+54,Y+12); text(o,t,x+122,Y+9,c); small(o,s,x+122,Y+42,DIM)
        d.rectangle((x+590,Y+16,x+676,Y+28),fill=(24,16,28)); d.rectangle((x+592,Y+18,x+592+int(82*k),Y+26),fill=GREEN if k==1 else GOLD) if k else None
        if i==0: ring(o,x+42,Y,656,70)
    return o
if __name__=='__main__':
    P=[('1   Beside your crafting grid: pick an item and it shows in your grid',one()),('2   An open book: items left, everything about one recipe right',two()),('3   A list: every recipe is a row with what you have',three())]
    T=ImageFont.truetype('/tmp/font/p.ttf',40); out=Image.new('RGB',(1440,3*886),(34,24,30)); d=ImageDraw.Draw(out)
    for i,(t,p) in enumerate(P): d.text((24,i*886+16),t,font=T,fill=(255,226,238)); out.paste(p.resize((1440,810),Image.LANCZOS),(0,i*886+76)); p.save('/tmp/rec%d.png'%(i+1))
    out.save('/home/claude/final6/recipe-book-ideas.png'); print(out.size)
