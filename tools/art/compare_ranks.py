"""The rank themes as the game really draws them today (Skin.panel with Skin.garnish) next to the new, smaller growth."""
import sys; sys.path.insert(0,'.')
from grow import *
import panel2 as P2
from PIL import ImageDraw, ImageFont
STYLE=dict(meadow='leaf',ocean='sea',frost='ice',amethyst='rift',honey='farm',ember='flame',night='night',dragon='dragon',superior='wing')
CORNER=(-1,1,1,1,1,1,2,2,2,2); CROWN=(-1,-1,0,1,1,1,1,2,2,2); FOOT=(-1,-1,-1,-1,1,1,1,1,2,2)
W_,H_,PD=190,94,32
def plate(o,s,X,Y,w):
    p=s.crop((192,48,256,80)); o.alpha_composite(p.crop((0,0,20,32)),(X,Y))
    for x in range(20,w*2-20,4): o.alpha_composite(p.crop((20,0,24,32)),(X+x,Y))
    o.alpha_composite(p.crop((44,0,64,32)),(X+w*2-20,Y))
def panel(name,old):
    s=Image.open(C2.T+name+'.png').convert('RGBA'); o=Image.new('RGBA',((W_+2*PD)*2,(H_+2*PD)*2)); X=Y=PD*2; r=LEVEL[name]
    if old:
        o.alpha_composite(P2.nine(s.crop((0,0,96,96)),W_,H_),(X,Y)); P2.gems(o,name,X,Y,W_,H_); t=Image.open(C2.T+'deco_'+STYLE[name]+'.png').convert('RGBA')
        def deco(x,y,u,v,w,h): o.alpha_composite(t.crop((u,v,u+w,v+h)),(X+x*2,Y+y*2))
        if r>=8:
            for k in (0,1):
                f=27 if k==0 else W_//2+38; room=W_//2-65; n=room//27
                for i in range(n): bx=f+room*(2*i+1)//(2*n)-14; deco(bx,-11,384,80,56,32); deco(bx,H_-5,440,80,56,32)
        if CROWN[r]>=0: deco(W_//2-40,-25,CROWN[r]*160,288,160,72)
        if FOOT[r]>=0: deco(W_//2-40,H_-7,FOOT[r]*160,360,160,48)
        for i in range(4): deco(-19 if i%2==0 else W_-29,-19 if i<2 else H_-29,i*96,CORNER[r]*96,96,96)
    else:
        m=mock(name,W_,H_,PD); o.alpha_composite(m)
    plate(o,s,X+45*2,Y-12,100)
    sl=s.crop((96,0,132,36))
    for j in range(3):
        for i in range(7): o.alpha_composite(sl,(X+(18+i*22)*2,Y+(17+j*22)*2))
    return o
if __name__=='__main__':
    F=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',18); cw,ch=(W_+2*PD)*2+4,(H_+2*PD)*2-6; n=list(STYLE)
    out=Image.new('RGBA',(2*cw,9*ch+34),(143,170,230,255)); d=ImageDraw.Draw(out); d.text((14,6),'Left: in the game now',font=F,fill=(30,30,50)); d.text((cw+14,6),'Right: the new, smaller set',font=F,fill=(30,30,50))
    for i,name in enumerate(n):
        for k in (0,1): out.alpha_composite(panel(name,k==0),(k*cw,20+i*ch))
        d.text((10,34+i*ch),{'night':'Blossom Night','superior':'Starlight'}.get(name,name.capitalize())+' (%d)'%LEVEL[name],font=F,fill=(30,30,50))
    out.convert('RGB').save('/home/claude/final6/menu-ranks-now-and-new.png'); print(out.size); out.convert('RGB').resize((out.width*3//4,out.height*3//4)).save('/tmp/cmp.png')
