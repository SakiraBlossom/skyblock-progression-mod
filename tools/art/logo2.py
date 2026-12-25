"""The chosen logo (island in a progress ring), simpler: a flat ring in two tones, a sky of four bands, a round blossom crown in three tones, a smooth island.
Colors after dusk and cherry-blossom palettes. 40 x 40 grid."""
import sys; sys.path.insert(0,'.')
from logo import *
h=lambda s:[H(c) for c in s.split()]
PAL={'Twilight':dict(sky=h('262052 5a3d84 b85c92 f59a7c'),ring=h('ffe9a0 ffc64a d8862a'),track=H('3a2a5e'),line=H('1a1236'),leaf=h('ffe6f0 ff9fc6 d85c9c'),wood=h('c98256 6e3a44'),grass=h('a8e070 4fa552'),rock=h('a57a92 6f4f7c 47315e')),
     'Cherry night':dict(sky=h('1b1c4a 34357c 5f5cae a493d6'),ring=h('ffc2cc ff6f91 c23a6c'),track=H('2a2860'),line=H('121236'),leaf=h('fff0f6 ffb3d2 e06ba4'),wood=h('c08066 64384e'),grass=h('9fdc86 3f9a68'),rock=h('9088b8 5d568e 39356a')),
     'Aurora':dict(sky=h('10294a 14506e 1f8a8c 7fd6b4'),ring=h('fff0a8 ffcf52 d8902c'),track=H('123a58'),line=H('0a1a30'),leaf=h('ffeaf0 ff9dbd dc5a8c'),wood=h('c98a5a 6a3e3c'),grass=h('d2ee7a 5fae48'),rock=h('8a8fa8 58607e 363e5c')),
     'Spring day':dict(sky=h('5fb2ee 8fcdf6 bfe6fa fdeedd'),ring=h('d9c2ff 9b72ea 6440b4'),track=H('d6e2f6'),line=H('2c2350'),leaf=h('fff2f7 ffa9ca e46a9c'),wood=h('c98a5c 7a4640'),grass=h('a6e066 4ea84e'),rock=h('b49a90 846a72 5c4a5e'))}
def draw(p,solid=None):
    o=P(G,G)
    if solid is not None: o.a[...,:3]=solid; o.a[...,3]=255
    R0=19.8
    for y in range(G):
        for x in range(G):
            u,v=x+.5-20,y+.5-20; q=math.hypot(u,v); ang=math.degrees(math.atan2(u,-v))%360; lit=(-u*.6-v*.8)/max(q,.1)
            if q>R0: continue
            if q>R0-1.1 or R0-6.1<q<=R0-5.1: c=p['line']
            elif q>R0-5.1: c=(p['ring'][0] if q>R0-2.3 and lit>-.2 else p['ring'][2] if q<R0-4.1 and lit>-.2 or q>R0-2.3 else p['ring'][1]) if ang<284 else p['track']
            else: c=p['sky'][min(3,int((y-6)/28*4))]
            o.p(x,y,c)
    def disc_(cs):
        m=np.zeros((G,G),bool)
        for a,b,r in cs: m|=np.hypot(X-a,Y-b)<=r
        return m
    X,Y=grid(G,G); ring=lambda m:(np.pad(m,1)[:-2,1:-1]|np.pad(m,1)[2:,1:-1]|np.pad(m,1)[1:-1,:-2]|np.pad(m,1)[1:-1,2:])&~m
    isl=np.zeros((G,G),bool); half={25:8,26:9,27:9,28:7,29:6,30:4,31:2}                     # half widths of the island, row by row
    for y,w in half.items(): isl[y,20-w:20+w]=True
    trunk=np.zeros((G,G),bool); trunk[17:26,19:21]=True; trunk[24:26,18:22]=True; trunk[25,17:23]=True
    crown=disc_([(20,12.2,5.2),(14.6,15.2,3.6),(25.4,15.2,3.6),(20,15.6,4.2)]); inside=np.hypot(X-20,Y-20)<=R0-6.1
    for m in (isl,trunk,crown):
        for y,x in zip(*np.nonzero(ring(m)&inside)): o.p(x,y,p['line'])
    for y,x in zip(*np.nonzero(isl)):
        t=(x+.5-20)/9; o.p(x,y,p['grass'][0] if y==25 or (y==26 and x<20) else p['grass'][1] if y==26 or (y==27 and x%4 in(0,1)) else p['rock'][0] if t+ (y-27)*.09<-.2 else p['rock'][1] if t+(y-27)*.05<.38 else p['rock'][2])
    for y,x in zip(*np.nonzero(trunk)): o.p(x,y,p['wood'][0] if x<20 else p['wood'][1])
    up=lambda m,dx,dy:np.roll(np.roll(m,dy,0),dx,1)
    hi=disc_([(18.5,10.5,2.4),(13.5,14,1.6),(24.5,13.5,1.2)])&crown; dark=crown&~(up(crown,-1,-2)&up(crown,-2,-1))
    for y,x in zip(*np.nonzero(crown)): o.p(x,y,p['leaf'][2] if dark[y,x] else p['leaf'][0] if hi[y,x] else p['leaf'][1])
    return o
if __name__=='__main__':
    F=ImageFont=__import__('PIL.ImageFont',fromlist=['x']); from PIL import ImageDraw
    B=F.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',26); f2=F.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',17); W,Hh=560,560
    out=Image.new('RGB',(2*W,2*Hh),(236,232,240)); d=ImageDraw.Draw(out)
    for n,(t,p) in enumerate(PAL.items()):
        x,y=(n%2)*W,(n//2)*Hh; i=im(draw(p)); d.text((x+24,y+16),'%d: %s'%(n+1,t),font=B,fill=(40,26,60)); b=i.resize((400,400),0); out.paste(b,(x+24,y+60),b)
        d.rectangle((x+440,y+60,x+540,y+260),fill=(46,30,24)); d.rectangle((x+440,y+260,x+540,y+460),fill=(255,255,255))
        for k,y0 in enumerate((y+68,y+268)):
            yy=y0
            for s in (80,40,20,16): j=i.resize((s,s),Image.LANCZOS if s<40 else 0); out.paste(j,(x+490-s//2,yy),j); yy+=s+9
        d.rounded_rectangle((x+24,y+484,x+330,y+524),10,fill=(66,52,84)); j=i.resize((22,22),Image.LANCZOS); out.paste(j,(x+36,y+493),j); d.text((x+68,y+493),'Skyblock Progression',font=f2,fill=(240,236,246))
    out.save('/home/claude/final6/logo-colors.png'); print(out.size)
