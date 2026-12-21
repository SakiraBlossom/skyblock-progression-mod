"""One metal frame with heart shaped sockets (2 x 10) and one with drop shaped sockets (10 below each other), for every theme."""
import onepiece
from onepiece import *
Q=np.array(Image.open('out/hearts20.png').convert('RGBA'))
def sil(row): return Q[row*44:row*44+44:2,44:88:2,3]>0              # whole heart / drop, 22 x 22, one pixel per interface pixel
HS,DS=sil(0),sil(6)
OX,OY=4,5; HP,VP=16,17; DP=15
END=['....OOO.....', '...OWWMO....', '..OWOOOMO...', '..OMO..OMO..', '...OWO.OMO..', '....O..OMO..', 'OOOOOOOMMOO.', 'WWWWMMMMOWMO', 'OOOOGgOOOOMO', '...OGgqO.OMO', '...OgqqO.OmO', 'OOOOgqOOOOmO', 'MMMMmmmmOMmO', 'OOOOOOOmmOO.', '....O..OmO..', '...OMO.OmO..', '..OmO..OmO..', '..OMOOOmO...', '...OMMmO....', '....OOO.....']
CAP=["....OO....","...OGgO...","OO.OgqO.OO","OWO.OO.OMO",".OWMMMMMO.","..OOOOOO.."]
def plate_(q,inner,W_,H_,joints):
    d=edt(~inner); f=gf(inner.astype(float),1.1); gy,gx=np.gradient(f); L=(gx*-.5+gy*-.7)/(np.hypot(gx,gy)+1e-6)*-1; o=P(W_,H_)
    for y in range(H_):
        for x in range(W_):
            if inner[y,x] or d[y,x]>2.3: continue
            if d[y,x]<=1.5:
                l=L[y,x]; o.p(x,y,q['W'] if l>.45 else q['M'] if l>-.2 else q['m'])
            else: o.p(x,y,q['O'])
    for x,y in joints: o.art([".OO.","OGgO","OgqO",".OO."],q,x,y)
    return o
def frame(name):       # a row of hearts, a shorter row of drops, one ornament that holds both
    q=pal(name); W_,H_=184,46; m=np.zeros((H_,W_),bool)
    for i in range(10): m[OY-3:OY+19,OX+i*HP-3:OX+i*HP+19]|=HS
    for i in range(10): m[OY+VP-3:OY+VP+19,OX+10+i*DP-3:OX+10+i*DP+19]|=DS
    o=plate_(q,m,W_,H_,[]); ys,xs=np.nonzero(m); e=P(W_,H_); e.art(END,q,xs.max()-4,OY+16-9); k=(o.a[...,3]>0)|m; e.a[k]=o.a[k]; return e,m
def hollow(m):       # grey, the game colors it like the heart
    o=P(m.shape[1],m.shape[0]); up=~np.roll(m,1,0); 
    for y,x in zip(*np.nonzero(m)): e=m[y-1:y+2,x-1:x+2].all(); a=not m[y-2,x] or not m[y-1,x]; o.p(x,y,H('808080') if a else H('ffffff') if e else H('b8b8b8'))
    return o
def curve(pts,n=60):
    P_=[]
    for a in pts:
        a=[np.array(p,float) for p in a]
        for t in np.linspace(0,1,n):
            b=a
            while len(b)>1: b=[u*(1-t)+v*t for u,v in zip(b,b[1:])]
            P_.append(tuple(b[0]))
    return P_
def spiral(cx,cy,r0,r1,a0,a1): return [(cx+(r0+(r1-r0)*t)*math.cos(a0+(a1-a0)*t),cy+(r0+(r1-r0)*t)*math.sin(a0+(a1-a0)*t)) for t in np.linspace(0,1,60)]
JW,JH,JX,JY=64,72,38,22      # canvas; where the middle of the heart window sits
def joint(name):
    """golden scrolls that hold the two round windows together; the second one is 24 lower"""
    q=pal(name); m=np.zeros((JH,JW),bool); k=8; im=Image.new('L',(JW*k,JH*k),0); d=ImageDraw.Draw(im)
    def leaf(pts,w0,w1):                                # a scroll that gets thinner towards its tip
        p=curve(pts)
        for i_,(x,y) in enumerate(p): w=(w0+(w1-w0)*i_/(len(p)-1))*k/2; X_,Y_=(x+JX)*k,(y+JY)*k; d.ellipse((X_-w,Y_-w,X_+w,Y_+w),fill=255)
    for f in(lambda p:p,lambda p:[(x,24-y) for x,y in p]):
        leaf([f([(2,-11),(-8,-15.5),(-15,-9.5),(-24,-11.5),(-25,-15.5)])],6,2.6)        # lies on the bar, tip turned up
        leaf([f([(-6,-12),(-11,-17),(-16,-15.5)])],4.6,2.6)
        leaf([f([(5,-10),(14,-15),(19,-10),(15.5,-5.5)])],5,2.6)
        leaf([f([(10,3),(19,2),(21,8),(17,12.4)])],4.6,4)
    m=np.array(im.resize((JW,JH),Image.BOX))>135; hole=np.zeros_like(m)
    A=rail(q,m,hole,[]); A.art([".OO.","OGgO","OgqO",".OO."],q,JX+15,JY+10)
    B=P(JW,JH); B.art(["..OOOOOO..",".OWMGgMMO.","OWMOGgOMmO","OMmOgqOmmO",".OmmgqmmO.","..OOOOOO.."],q,JX-3,JY+9); return A,B

if __name__=='__main__':
    S=Image.new('RGB',(3*250,3*130),'#6d8a5a'); g=Image.open('out/hearts20.png'); Fr=Image.open('out/barframes.png'); O=Image.open('out/orbs.png'); L_=Image.open('out/liquids.png'); J=C(128*13//1,144*2)
    h2=lambda im,box:im.crop(box).resize(((box[2]-box[0])//2,(box[3]-box[1])//2),0)
    def tint(im,c): q=np.array(im).astype(float); q[...,:3]*=np.array(c)/255; return Image.fromarray(q.astype('uint8'))
    w=['blossom','gold','crystal','storybook','night','dragon']; cols=['e8435a','f0782a','f2bd2e','ff7fb4','9a6bf0','a07cf0']
    for k,n in enumerate(THEMES):
        A=C(368,184); a,m=frame(n); A.paste(a.up(),0,0); A.paste(hollow(m).up(),0,92); im=A.img(); im.save(f'out/hearts_{n}.png'); a,b=joint(n); J.paste(a.up(),k*128,0); J.paste(b.up(),k*128,144)
    Ji=J.img(); Ji.save('out/joints.png')
    for i,n in enumerate(w):
        k=list(THEMES).index(n); lo_=i%6; im=Image.open(f'out/hearts_{n}.png'); t=Image.new('RGBA',(246,130)); y=5; x=20
        def bar(x,y,full,row,part):
            u,v=k%2*108,k//2*52; t.paste((20,14,26,255),(x+8,y+8,x+12+full,y+18)); z=round(full*(1-part)); l=h2(L_,(0,row*20,(full-z+4)*2,row*20+20)); t.alpha_composite(l,(x+8+z,y+8)); t.alpha_composite(h2(O,(row%6*40,80+row//6*40,row%6*40+40,120+row//6*40)),(x+8+full,y+3))
            t.alpha_composite(h2(Fr,(u,v,u+40,v+52)),(x,y)); [t.alpha_composite(h2(Fr,(u+40,v,u+40+min(8,6+full-p)*2,v+52)),(x+p,y)) for p in range(20,6+full,8)]; t.alpha_composite(h2(Fr,(u+56,v,u+108,v+52)),(x+6+full,y)); t.alpha_composite(h2(O,(row%6*40,row//6*40,row%6*40+40,row//6*40+40)),(x+8+full,y+(4 if row<6 else 3)))
        cx=x+8+160+10; t.alpha_composite(h2(Ji,(k*128,0,k*128+128,144)),(cx-JX,0),(0,JY-13-y)); bar(x,y,160,lo_,.8); bar(x+40,y+24,120,6+lo_,.9); t.alpha_composite(h2(Ji,(k*128,144,k*128+128,288)),(cx-JX,0),(0,JY-13-y))
        yy=78; hd=tint(h2(im,(0,92,368,92+42)),H(cols[lo_])*.26+H('1a0c18')*.4); t.alpha_composite(hd,(20,yy)); t.alpha_composite(tint(h2(im,(0,92+42,368,184)),(24,28,66)),(20,yy+21)); t.alpha_composite(h2(im,(0,0,368,92)),(20,yy))
        for h_ in range(10):
            for p,row,X_,Y_ in((6.4-h_,lo_,OX+h_*HP,OY),(8.6-h_,6+lo_,OX+10+h_*DP,OY+VP)):
                if p>0: s_=1 if p>=1 else 7-int(p*6); t.alpha_composite(h2(g,(s_*44,row*44,s_*44+44,row*44+44)),(20+X_-3,yy+Y_-3))
        S.paste(t,(i%3*250,i//3*195),t)
    S=S.resize((2250,1170),0); S.save('/home/claude/n18.png')
