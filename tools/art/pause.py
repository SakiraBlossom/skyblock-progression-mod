"""Mock-ups of the pause screen in the theme's look, on a photo of the real one (labels and icons are read from the photo)."""
import sys; sys.path.insert(0,'.')
from small2 import *
import compare_ranks as CR
from PIL import ImageFilter, ImageFont
PH=Image.open('/home/claude/peek/0000_pause-scale3.png').convert('RGB'); G=np.asarray(PH).astype(int)[1::3,1::3]          # one sample per GUI pixel, 640 x 360
BT=[('back',218,98,204),('adv',218,122,98),('stat',324,122,98),('i0',274,146,20),('i1',298,146,20),('i2',322,146,20),('i3',346,146,20),('opt',218,170,98),('lan',324,170,98),('quit',218,194,204)]
def back():                                              # the blurred world without the buttons
    a=np.asarray(PH.resize((1280,720),Image.BOX)).astype(float); 
    for x0,x1,y0,y1 in ((420,860,60,440),):
        L,R_=a[y0:y1,x0-8:x0].mean(1),a[y0:y1,x1:x1+8].mean(1); t=np.linspace(0,1,x1-x0)[None,:,None]; a[y0:y1,x0:x1]=L[:,None]*(1-t)+R_[:,None]*t
    return Image.fromarray(a.astype(np.uint8)).convert('RGBA')
def label(x,y,w,h=20):
    r=G[y+3:y+h-3,x+3:x+w-3]; m=(r.min(-1)>=250); ys,xs=np.nonzero(m); return m[ys.min():ys.max()+1,xs.min():xs.max()+1],ys.min()+3
def icon(n):
    c=[G[146:166,x:x+20] for x in (274,298,322,346)]; same=lambda a,b:np.abs(a-b).max(-1)<4; a,b,f,d=c
    if n==3: m=(d.max(-1)>75); src=d
    else:
        bg=np.where(same(a,b)[...,None]|same(a,f)[...,None],a,np.where(same(b,f)[...,None],b,np.array([110,110,110]))); src=c[n]; m=~same(src,bg)
        if n==2: m[3:17,3:17]|=True; m&=np.abs(src-src.mean(-1,keepdims=True)).max(-1)>6
    m[:2]=m[-2:]=False; m[:,:2]=m[:,-2:]=False; o=np.zeros((20,20,4),np.uint8); o[...,:3]=src; o[...,3]=m*255; return Image.fromarray(o).resize((40,40),0)
def put_text(o,m,x,y,col,shadow=True):                   # x, y in GUI pixels
    for dx,c in (((1,tuple(v//4 for v in col)),) if shadow else ())+((0,col),):
        t=Image.new('RGBA',(m.shape[1],m.shape[0]),c+(0,)); t.putalpha(Image.fromarray((m*255).astype(np.uint8))); o.alpha_composite(t.resize((t.width*2,t.height*2),0),((x+dx)*2,(y+dx)*2))
TXT=dict(blossom=(255,241,228),dragon=(255,238,240),gold=(255,243,207),wood=(255,242,220),ocean=(235,245,255),superior=(255,253,242))
STY=dict(CR.STYLE,wood='leaf',blossom='flower',gold='gold',crystal='gem',storybook='book')
TITLE=label(294-20,30,52+40,30)[0]
def face(s,w,h,hot): return stretch(s,(144 if hot else 96,48,48,40),8,w,h)
def buttons(o,s,name,off=(0,0),place=None,skin=None):
    for n,x,y,w in BT:
        x2,y2,w2=(place[n] if place else (x+off[0],y+off[1],w)); hot=n=='adv'
        o.alpha_composite((skin or face)(s,w2,20,hot),(x2*2,y2*2))
        if n[0]=='i' and len(n)==2: o.alpha_composite(icon(int(n[1])),(x2*2,y2*2)); continue
        m,ty=label(x,y,w); put_text(o,m,x2+(w2-m.shape[1]+1)//2,y2+ty,TXT.get(name,(255,255,255)) if not skin else (74,43,34),not skin)
def title(o,s,name,cx,y): o.alpha_composite(pl(s,120),((cx-60)*2,y*2)); put_text(o,TITLE,cx-TITLE.shape[1]//2,y+4,TXT.get(name,(255,255,255)),False)
def land(name,w,front=False):
    t=Image.open(C2.T+'deco_%s.png'%STY[name]).convert('RGBA'); u=(64-(w-26))%256; o=Image.new('RGBA',(w*2,40 if front else 60)); px=0
    while px<w: n=min(256-u,w-px); o.paste(t.crop((u*2,472 if front else 410,(u+n)*2,512 if front else 470)),(px*2,0)); px+=n; u=0
    return o
def frame_panel(o,name,x,y,w,h):
    CR.W_,CR.H_=w,h; plate=CR.plate; crop=Image.Image.crop
    if name=='dragon':
        s=Image.open(C2.T+name+'.png').convert('RGBA'); X,Y=x*2,y*2; o.alpha_composite(P2.nine(s.crop((0,0,96,96)),w,h),(X,Y)); P2.gems(o,name,X,Y,w,h); t=Image.open(C2.T+'deco_dragon.png').convert('RGBA'); r=8
        def deco(a,b,u,v,q,k): o.alpha_composite(t.crop((u,v,u+q,v+k)),(X+a*2,Y+b*2))
        for k in (0,1):
            f=27 if k==0 else w//2+38; room=w//2-65; n=max(1,room//27)
            for i in range(n): bx=f+room*(2*i+1)//(2*n)-14; deco(bx,-11,384,80,56,32); deco(bx,h-5,440,80,56,32)
        deco(w//2-40,-25,320,288,160,72); deco(w//2-40,h-7,320,360,160,48)
        for i in range(4): deco(-19 if i%2==0 else w-29,-19 if i<2 else h-29,i*96,192,96,96)
        n=max(1,(h-56)//42)
        for i in range(n): sy=28+(h-56)*(2*i+1)//(2*n)-20; deco(-12,sy,384,0,40,80); deco(w-8,sy,424,0,40,80)
    else: m=mock(name,w,h,20); o.alpha_composite(m,((x-20)*2,(y-20)*2))
import panel2 as P2
def A(name):
    o=back(); s=Image.open(C2.T+name+'.png').convert('RGBA'); x,w=218-16,204+32; dy=14; y=98+dy-46; h=116+46+17
    frame_panel(o,name,x,y,w,h); l=land(name,w-12); o.alpha_composite(l,((x+6)*2,(y+6)*2)); q=pal(name); d=np.zeros((2,(w-12)*2,4),np.uint8); d[0]=[*map(int,q['m']),255]; d[1]=[*map(int,q['O']),255]
    o.alpha_composite(Image.fromarray(d.repeat(2,0)),((x+6)*2,(y+36)*2)); s2=C2.sheet_with(name) if False else None
    if name!='dragon':                                   # the corners lie over the picture
        c=[img(corner(name,k)) for k in (0,1)]; o.alpha_composite(c[0],((x-1-PAD)*2,(y-1-PAD)*2)); o.alpha_composite(c[1],((x+w+1+PAD-N)*2,(y-1-PAD)*2))
    else: 
        t=Image.open(C2.T+'deco_dragon.png').convert('RGBA'); o.alpha_composite(t.crop((0,192,96,288)),((x-19)*2,(y-19)*2)); o.alpha_composite(t.crop((96,192,192,288)),((x+w-29)*2,(y-19)*2))
    title(o,s,name,320,y-6); buttons(o,s,name,(0,dy)); return o
def bk(t,box,c,w,h):                                     # Skin.book
    u,v,sw,sh=box; W,H_=w*2,h*2; o=Image.new('RGBA',(W,H_)); src=t.crop((u,v,u+sw,v+sh)); y=0
    while y<H_:
        sv,dh=(0,c) if y<c else (sh-c,H_-y) if y>=H_-c else (c,min(max(1,sh-2*c),H_-c-y)); x=0
        while x<W: su,dw=(0,c) if x<c else (sw-c,W-x) if x>=W-c else (c,min(sw-2*c,W-c-x)); o.paste(src.crop((su,sv,su+dw,sv+dh)),(x,y)); x+=dw
        y+=dh
    return o
F8=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf',15)
def B(name):
    o=back(); t=Image.open(C2.T+'book_%s.png'%name).convert('RGBA'); w,h=388,190; x,y=320-w//2,78; mid=320
    o.alpha_composite(bk(t,(0,0,96,96),32,w,h),(x*2,y*2)); o.alpha_composite(bk(t,(96,0,96,96),32,mid-x-7,h-12),((x+7)*2,(y+5)*2)); o.alpha_composite(bk(t,(0,96,96,96),32,x+w-7-mid,h-12),(mid*2,(y+5)*2))
    lx,W=x+17,164; yy=y+44; pos=dict(back=(lx,yy,W),adv=(lx,yy+24,80),stat=(lx+84,yy+24,80),opt=(lx,yy+72,80),lan=(lx+84,yy+72,80),quit=(lx,yy+96,W)); pos.update({'i%d'%k:(lx+W//2-46+k*24,yy+48,20) for k in range(4)})
    strip=lambda s,w2,h2,hot: bk(t,(172 if hot else 124,140,48,40),10,w2,h2)
    buttons(o,None,name,place=pos,skin=strip); s=Image.open(C2.T+name+'.png').convert('RGBA'); title(o,s,name,x+7+(mid-x-7)//2,y+17)
    rx=mid+14; rw=x+w-7-mid-28; l=land(name,rw); o.alpha_composite(l,(rx*2,(y+16)*2)); d=ImageDraw.Draw(o); acc=tuple(int(v) for v in mix(np.array([200,60,60.]),H('4A2B22'),.4))
    rows=[('Place','Village'),('Purse','130,950'),('Bank','1.2M'),('Rank','Veteran'),('Goal','Combat 24'),('Next','Talk to the Lumberjack')]
    for i,(a,b) in enumerate(rows): d.text((rx*2,(y+54+i*18)*2),a,font=F8,fill=acc); d.text((rx*2+(0 if i in(0,5) and False else 92),(y+54+i*18)*2),b,font=F8,fill=(74,43,34))
    return o
def C(name):
    o=back(); s=Image.open(C2.T+name+'.png').convert('RGBA'); q=pal(name); dy=2
    def chain(x,y0,y1):                                  # links seen from the front and from the side in turn
        c=P(5,y1-y0)
        for y in range(y1-y0):
            k=y%7
            row={0:'.OOO.',1:'OWMMO',2:'OMOkO',3:'OmOkO',4:'OmkkO',5:'.OMO.',6:'.OkO.'}[k]
            for i,ch in enumerate(row):
                if ch!='.': c.p(i,y,q[ch])
        o.alpha_composite(img(c),((x-2)*2,y0*2))
    for x in (238,401):
        chain(x,78,200)
    chain(320,214,222) if False else None
    w=170; o.alpha_composite(pl(s,w),((320-w//2)*2,68*2)); put_text(o,TITLE,320-TITLE.shape[1]//2,72,TXT.get(name,(255,255,255)),False)
    # the theme's own things sit on the ends of the top beam
    for k,(cx,fl) in enumerate(((320-w//2+3,0),(320+w//2-3,1))):
        if name=='dragon': t=Image.open(C2.T+'deco_dragon.png').convert('RGBA').crop((fl*96,192,fl*96+96,288)); o.alpha_composite(t,((cx-24)*2,(76-24)*2))
        else: c=img(corner(name,fl)); o.alpha_composite(c.crop((0,0,c.width,(PAD+16)*2)) ,((cx-(PAD+8 if not fl else N-PAD-8))*2,(76-PAD-8)*2))
    def cap(s_,w2,h2,hot):
        f=face(s_,w2,h2,hot).copy()
        if w2>30:
            e=P(4,20)
            for y in range(20):
                for x in range(4):
                    if y in(0,19): e.p(x,y,q['O'])
                    else: e.p(x,y,q['O'] if x in(0,3) else q['W'] if y==1 else q['M'] if x==1 and y<10 else q['m'] if y<14 else q['k'])
            f.alpha_composite(img(e),(0,0)); f.alpha_composite(img(e),(w2*2-8,0))
        return f
    for n,x,y,w2 in BT:
        o.alpha_composite(cap(s,w2,20,n=='adv'),(x*2,(y+dy)*2))
        if n[0]=='i' and len(n)==2: o.alpha_composite(icon(int(n[1])),(x*2,(y+dy)*2)); continue
        m,ty=label(x,y,w2); put_text(o,m,x+(w2-m.shape[1]+1)//2,y+dy+ty,TXT.get(name,(255,255,255)))
    c=img(crest(name)) if name!='dragon' else Image.open(C2.T+'deco_dragon.png').convert('RGBA').crop((320,360,480,408)); o.alpha_composite(c,(640-c.width//2,(215+dy)*2-(CY*2-6 if name!='dragon' else 14))); return o
if __name__=='__main__':
    F=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',24); names=sys.argv[1].split(',') if len(sys.argv)>1 else ['blossom','dragon']; W,H_=820,500
    out=Image.new('RGB',(len(names)*W+ (len(names)-1)*8,3*(H_+42)),(40,44,60)); d=ImageDraw.Draw(out)
    for r,(f,t) in enumerate(((A,'A: framed panel with the landscape of the theme'),(B,'B: open book, your progress on the right page (example text)'),(C,'C: signs hanging from chains'))):
        d.text((12,r*(H_+42)+7),t,font=F,fill=(240,240,250))
        for i,n in enumerate(names): m=f(n).convert('RGB').crop((640-W//2,60,640+W//2,60+H_)); out.paste(m,(i*(W+8),r*(H_+42)+42))
    out.save('/home/claude/final6/pause-screen-ideas.png'); print(out.size); out.resize((out.width*3//4,out.height*3//4)).save('/tmp/pause.png')
