"""vitals.png 512 x 512: bar fillings, hearts, drops, small hearts, boss emblems; star.png: the level star growing"""
from vitals import *
FW,FH=128,20; fx,fy=field(FW,FH); P2=2*np.pi; per=P2/FW
def fill(c,ht,spots=(),cold=False,s=.9,gloss=1):
    """liquid with a glassy light edge on top and a dark foot"""
    h=ht+np.where(fy<3,(fy-0)*.5,0)-np.where(fy>FH-4,(fy-FH+4)*.9,0); pad=lambda a:np.concatenate([a[:,-8:],a,a[:,:8]],1); t=light(pad(h),s,gloss=gloss)[:,8:-8]+.34-.62*fy/FH; t=np.where(fy<1,-.1,np.where(fy<2,.75,np.where(fy<3,.45,t))); t=np.where(fy>FH-2,-.72,t)
    o=C(FW,FH); o.a=paint(quant(np.clip(c,0,255),12),np.clip(t,-1,1),np.ones((FH,FW),bool),cold)
    for x,y,k,col in spots:
        for i,j in {'d':((0,0),),'+':((0,0),(1,0),(-1,0),(0,1),(0,-1)),'*':((0,0),(1,0),(-1,0),(0,1),(0,-1),(2,0),(-2,0),(0,2),(0,-2)),'o':((0,-1),(-1,0),(0,1),(1,0))}[k]: o.px((x+i)%FW,y+j,H(col) if k!='*' or abs(i)+abs(j)<2 else mix(H(col),o.a[y,x%FW,:3],.45))
    return o
rn=random.Random(7); rs=lambda n,k,cols,y0=4,y1=16:[(rn.randrange(FW),rn.randrange(y0,y1),k if isinstance(k,str) else rn.choice(k),rn.choice(cols)) for _ in range(n)]
wave=lambda a,b,p=0:np.sin(fx*per*a+np.sin(fy*b+p)*1.3+p)
def cells(n,seed):                                  # wandering cell pattern that repeats sideways
    r=np.random.default_rng(seed); p=np.stack([r.random(n)*FW,r.random(n)*FH],1); D=[]
    for x,y in p: dx=np.abs(fx-x); dx=np.minimum(dx,FW-dx); D.append(np.hypot(dx,(fy-y)*1.25))
    D=np.sort(np.array(D),0); return D[0],D[1]-D[0]
def fills():
    L=[]; g=lambda k,*c: lerpc(list(zip(np.linspace(0,1,len(c)),c)),k)
    w=wave(6,.5); L.append(fill(g((w+1)/2,'d4213f','ee3a55','ff5f74'),w*1.0,rs(16,('o','d'),['ff9aa8','ffc0c8'])))
    d,e=cells(26,2); cr=e<1.7; c=g(np.clip(d/7,0,1),'e2481a','b32a16','7a1a18'); c=np.where(cr[...,None],H('ffb02e'),c); c=np.where((e<.8)[...,None],H('fff0a0'),c); L.append(fill(c,np.clip(e,0,4)*.7,rs(8,'d',['fff6c0'])))
    q=np.zeros((FH,FW)); 
    for i in range(17):
        for j in range(4): cx=i*8*FW/128+(4 if j%2 else 0); cy=j*6.6; dx=np.abs(fx-cx); dx=np.minimum(dx,FW-dx); q=np.maximum(q,(np.maximum(dx,dx*.5+np.abs(fy-cy)*.87)<3.2)*1.)
    dr=fy<5+3.2*np.clip(np.sin(fx*per*7)+.4*np.sin(fx*per*11),0,2); c=np.where((q>0)[...,None],H('d8860f'),H('f8c233')); c=np.where(dr[...,None],H('ffd95a'),c); L.append(fill(c,np.where(dr,2.6,-q*1.3),gloss=1.3))
    w=wave(4,.4); o=fill(g((w+1)/2,'e2568f','ff7fb4','ff9cc8'),w*.8)
    for k in range(9):
        cx,cy=int(k*14.2+4),(5,12,8)[k%3]+1
        for i in range(5): 
            a=i*1.2566+k; o.px((cx+round(2*math.sin(a)))%FW,cy-round(2*math.cos(a)),H('ffe3ef')); o.px((cx+round(1.2*math.sin(a)))%FW,cy-round(1.2*math.cos(a)),H('ffc2da'))
        o.px(cx,cy,H('ffd84a')); o.px((cx+7)%FW,(cy+6)%14+3,H('fff0f6')); o.px((cx+8)%FW,(cy+6)%14+3,H('ffd0e2'))
    L.append(o)
    w=wave(3,.35)+.6*wave(7,.6,2); L.append(fill(g((w+1.6)/3.2,'3a1f9c','6a3fd8','a86bff','e0a8ff'),w*.9,rs(9,'*',['ffffff','ffe9a0'],5,15)+rs(26,'d',['ffffff','c9b0ff','ffe9a0']),cold=True))
    k=np.abs(((fx+fy*.9)%16)-8)/8; k2=np.abs(((fx-fy*1.3)%32)-16)/16; c=g(((fx+fy*1.6)/FW)%1,'ff4a6a','ff9a3a','ffe04a','5ae07a','34c4f0','6a5cf4','e85ad8','ff4a6a'); c=np.where((k2>.82)[...,None],mix(c,W,.45),c); L.append(fill(c,2.6*np.maximum(k,k2),rs(7,'*',['ffffff'],5,15),cold=True))
    w=wave(5,.5); L.append(fill(g((w+1)/2,'1f5fd0','3f8df0','6fb4ff'),w*1.0,rs(18,('o','d'),['a8d8ff','d8f0ff'])))
    s=np.sin(fx*per*8)*2.0+10; f=np.abs(fy-s)<1; s2=np.sin(fx*per*8+2.2)*1.6+15; f2=np.abs(fy-s2)<.9; c=np.where((fy>s)[...,None],H('128aa0'),H('34ccd0')); c=np.where((fy>s2)[...,None],H('0f6f94'),c); c=np.where((f|f2)[...,None],H('d8fff6'),c); L.append(fill(c,(f|f2)*1.6+wave(8,.3)*.5,rs(8,'d',['ffffff'],3,8),cold=True))
    k=np.abs(((fx+fy*1.1)%16)-8)/8; k2=np.abs(((fx-fy*1.7)%32)-16)/16; L.append(fill(g(np.maximum(k,k2),'5aa6e0','9fd6f8','e8faff'),2.8*np.maximum(k,k2),rs(9,'*',['ffffff'],5,15),cold=True))
    w=wave(3,.3); o=fill(g((w+1)/2,'20246e','3f49b8','6f7ae0'),w*.9,rs(26,'d',['fff3c4','c9d0ff','ffffff'])+rs(4,'+',['ffffff'],5,14),cold=True)
    for cx in(14,56,98):
        for y in range(-4,5):
            for x in range(-4,5):
                if x*x+y*y<=17 and (x-2)**2+(y+1)**2>10: o.px(cx+x,10+y,H('fff6cc') if x+y<-3 else H('f0cc7a'))
    L.append(o)
    w=wave(4,.5)+.5*wave(9,.7,1); o=fill(g((w+1.5)/3,'3c1a94','7238dc','a868ff'),w*1.0)
    for x0 in(4,46,88):
        x,y=x0,10
        for i in range(30): y+=rn.choice((-1,0,1,-2,2)) if i%3==0 else 0; y=max(4,min(15,y)); o.px((x+i)%FW,y,H('fff6b0')); o.px((x+i)%FW,y+1,H('ffd23e')); 
        for i in range(5): o.px((x+12+i)%FW,min(16,y+2+i//1),H('ffe97a')) if y+2+i<17 else 0
    L.append(o)
    w=wave(2,.3)+.7*wave(5,.45,1.4); o=fill(g((w+1.7)/3.4,'150c48','3526a4','7a35cc','e060c8','ffc0ea'),w*.9,rs(30,'d',['ffffff','bfe0ff','ffd6f2'])+rs(7,'*',['ffffff','bfe0ff'],5,15),cold=True); L.append(o)
    d,e=cells(22,9); c=g(np.clip(d/7,0,1),'6e1626','4a0f1e','300a18'); c=np.where((e<1.3)[...,None],H('16060e'),c); L.append(fill(c,np.clip(e,0,4)*.7,gloss=.4))
    w=wave(5,.5); L.append(fill(g((w+1)/2,'3f8f2c','66c23e','a0e858'),w*1.0,rs(22,('o','o','d'),['d8ff9a','f0ffc8'])))
    return L
def small(big):                                     # 18 x 16 heart for the classic row
    return big
def mini(look,heart):
    m=np.zeros((N,N),bool); n=16; X_,Y_=field(n,n); sm=heartmask(n) if heart else dropmask(n); return sm
def minis():
    hc=[('ff7a86','ee2f4c','a81038'),('ffd23e','f2641c','9a1c20'),('fff08a','f5ae1e','b0620f'),('ffd0e4','ff7fb4','b83c80'),('dcc8ff','9a6bf0','3a22a0'),None]; dc=[('a8e0ff','3f8df0','1c3cb0'),('b0fff0','22b8c4','0f6f94'),('ffffff','9fd6f8','4a8cd0'),('a8b0ff','4650c8','1a1a5e'),('e0b8ff','8a4df0','331a80'),('ff9adc','5b3fd6','160c44')]; out=[]
    for hrt,L in((1,hc),(0,dc)):
        sm=heartmask(16) if hrt else dropmask(16); x,y=field(16,16)
        for c in L+[('5a4a60','3c3044','241c2c'),('8a2a38','5a1424','2a0a18')]:
            k=(x+y-5)/20.
            if c is None: q=lerpc([(0,'fff38a'),(.25,'ff9a3a'),(.45,'ff3f6a'),(.6,'b04af0'),(.75,'2fa8f0'),(.9,'4ae07a'),(1,'fff38a')],(np.arctan2(y-8,x-8)/(2*np.pi)+.9)%1)
            else: q=lerpc([(0,c[0]),(.42,c[1]),(1,c[2])],k)
            o=forge(sm,q,dome(sm,6),extra=.45,gloss=.4 if c in L[-0:] and False else 1); 
            if c is None or c[0] not in('5a4a60',): gleam(o,[(4,4),(5,4),(4,5)] if hrt else [(6,9),(6,10)],mix(H(c[0]) if c else W,W,.75))
            out.append(o)
    return out
EMB=dict(
 crown=(lambda d:(P(d,'g',(1,25),(0,8),(7,15),(14,3),(21,15),(28,8),(27,25)),R(d,'h',2,22,26,26),E(d,'r',12,14,17,19),E(d,'b',5,17,8,20),E(d,'b',20,17,23,20),E(d,'h',12,0,16,5),E(d,'h',0,5,3,9),E(d,'h',25,5,28,9)),dict(g='f0b83a',h='ffe08a',r='e8304a',b='5ab4ff')),
 zombie=(lambda d:(R(d,'a',4,3,24,25),R(d,'b',4,3,24,8),P(d,'b',(4,8),(8,12),(11,8),(15,11),(19,8),(24,11),(24,8)),R(d,'k',7,13,12,17),R(d,'k',16,13,21,17),R(d,'r',9,14,11,16),R(d,'r',18,14,20,16),R(d,'k',9,20,20,22),R(d,'w',11,20,12,21),R(d,'w',16,20,17,21)),dict(a='86d060',b='3f8a48',k='14220f',r='ff4a3a',w='f0ecd0')),
 skull=(lambda d:(E(d,'a',2,1,26,21),R(d,'a',8,17,20,26),E(d,'k',6,9,13,16),E(d,'k',15,9,22,16),R(d,'r',8,11,10,13),R(d,'r',18,11,20,13),P(d,'k',(14,15),(16,19),(12,19)),R(d,'k',11,22,11,26),R(d,'k',14,22,14,26),R(d,'k',17,22,17,26)),dict(a='ece4cc',k='241824',r='ff6a4a')),
 wither=(lambda d:(E(d,'c',0,10,9,19),E(d,'c',19,10,28,19),R(d,'a',6,3,22,20),R(d,'a',9,18,19,25),R(d,'e',8,9,12,12),R(d,'e',16,9,20,12),P(d,'k',(14,13),(16,16),(12,16)),R(d,'k',9,19,19,20),R(d,'k',11,20,11,24),R(d,'k',14,20,14,24),R(d,'k',17,20,17,24),R(d,'e',3,13,5,14),R(d,'e',23,13,25,14)),dict(a='8a94ac',c='5c6680',e='bfe8ff',k='12141c')),
 dragon=(lambda d:(P(d,'h',(3,0),(9,9),(4,11)),P(d,'h',(25,0),(19,9),(24,11)),P(d,'a',(7,6),(21,6),(25,13),(20,20),(18,27),(10,27),(8,20),(3,13)),P(d,'b',(11,8),(17,8),(16,20),(12,20)),P(d,'e',(5,13),(11,15),(10,18)),P(d,'e',(23,13),(17,15),(18,18)),R(d,'k',11,23,12,24),R(d,'k',16,23,17,24)),dict(a='7a5ca0',b='a888d0',h='d8c8b0',e='f070ff',k='140c1c')),
 spider=(lambda d:([LN(d,'l',2,(14+s*4,13),(14+s*10,5+i*6),(14+s*13,9+i*7)) for s in(-1,1) for i in range(3)],E(d,'a',7,9,21,26),E(d,'a',9,3,19,13),E(d,'e',10,6,12,8),E(d,'e',16,6,18,8),E(d,'e',12,3,13,4),E(d,'e',15,3,16,4),P(d,'r',(14,13),(18,17),(14,22),(10,17)),P(d,'w',(11,12),(12,15),(13,12)),P(d,'w',(15,12),(16,15),(17,12))),dict(l='4a3a48',a='3a2c3c',e='ff3a4a',r='e8304a',w='f0e8d8')),
 ender=(lambda d:(E(d,'m',0,2,28,26),E(d,'a',4,5,24,23),E(d,'b',8,7,20,21),P(d,'k',(14,6),(17,14),(14,22),(11,14)),E(d,'w',9,9,12,12)),dict(m='2c1a48',a='8a3fe0',b='e08aff',k='14081e',w='ffffff')),
 blaze=(lambda d:(P(d,'a',(14,0),(18,7),(24,6),(23,12),(28,17),(22,26),(6,26),(0,17),(5,12),(4,6),(10,7)),P(d,'b',(14,8),(19,13),(22,19),(18,25),(10,25),(6,19),(9,13)),P(d,'k',(8,15),(13,18),(9,20)),P(d,'k',(20,15),(15,18),(19,20)),R(d,'k',11,22,17,23)),dict(a='e0461e',b='ffb42e',k='4a100e')))
import types
EMB={k:v for k,v in EMB.items()}
def P(d,c,*p): d.polygon(list(p),fill=ord(c))
def E(d,c,x,y,x2,y2): d.ellipse([x,y,x2,y2],fill=ord(c))
def R(d,c,x,y,x2,y2): d.rectangle([x,y,x2,y2],fill=ord(c))
def LN(d,c,w,*p): d.line(list(p),fill=ord(c),width=w,joint='curve')
def star():
    """four petals; frames 0..24 grow from the middle"""
    n=80; mid=n/2-.0; x,y=field(n,n); R_=37.
    def petal(s,a): return (a<=1)&(s<=np.where(a<=.36,.36,.43*(1-np.clip((a-.36)/.64,0,1)**1.7)))
    ins=lambda k:petal(np.abs(x-mid)/R_/k,np.abs(y-mid)/R_/k)|petal(np.abs(y-mid)/R_/k,np.abs(x-mid)/R_/k)
    m=ins(1); d=edt(m); hor=np.abs(x-mid)>np.abs(y-mid); r=np.hypot(x-mid,y-mid)/R_; side=np.where(hor,np.abs(y-mid),np.abs(x-mid)); S=C(n*5,n*5); rim=d<4.5
    for f in range(25):
        k=f/24; full=ins(max(k,.001))&~rim if f else np.zeros_like(m); edge=full&(edt(full)<=1.6)&(f<24); c=np.zeros((n,n,3)); c[:]=H('251c30'); ht=np.zeros((n,n)); c[full]=lerpc([(0,'f4ff9a'),(.35,'a6e650'),(.75,'5cb83a'),(1,'2f8a44')],r)[full]
        ht=np.where(full,4.2-side*.42+.5*np.sin(r*22),np.where(rim,0,-1.2+.25*np.sin(r*26))); c[edge]=H('fbffd8'); c[rim]=mix(H('4f8f96'),H('e8d47a'),k); ht=np.where(rim,bead(d,.8,4.5)*1.7,ht); t=light(ht,.95); t=np.where(edge,.8,t); o=C(n,n); o.a=paint(quant(c,10),np.clip(t,-1,1),m)
        ol=binary_dilation(m,iterations=2)&~m; ol|=m&(d<=1)
        for a,b in zip(*np.nonzero(ol)): o.px(b,a,H('10181f'))
        g=sculpt(['..aa..','.abba.','abccba','abccba','.abba.','..aa..'],dict(a=H('d8b04a'),b=H('ff7fb4') if f==24 else H('6fd0d6'),c=W),.1,R=2)
        for a,b in((36,1),(36,71),(1,36),(71,36)): o.paste(g,a,b)
        S.paste(o,f%5*n,f//5*n)
    return S
from themes import bead
if __name__=='__main__':
    A=C(512,512)
    for i,o in enumerate(fills()): A.paste(o,0,i*FH)
    for j,(L,m) in enumerate(((HEARTS,HM),(DROPS,DM))):
        for i,o in enumerate([f() for f in L]+[dead(m)]): A.paste(o,128+i*32,j*32)
    for i,o in enumerate(minis()): A.paste(o,128+i%8*20,64+i//8*20)
    for i,(k,(f,p)) in enumerate(EMB.items()): A.paste(sculpt(draw(30,28,f),{a:H(b) for a,b in p.items()},.1,R=5),128+i%8*32,112)
    A.img().save('out/vitals.png'); star().img().save('out/star.png')
    im=A.img(); P_=Image.new('RGB',(400,264),'#33303f'); q=im.crop((0,0,400,264)); P_.paste(q,(0,0),q); s=Image.open('out/star.png')
    for i,f in enumerate((0,9,17,24)): q=s.crop((f%5*80,f//5*80,f%5*80+80,f//5*80+80)); P_.paste(q,(130+i*66 if False else 134+i*66,160 if i%2 else 160),q)
    P_.resize((1600,1056),0).save('/home/claude/n4.png')
