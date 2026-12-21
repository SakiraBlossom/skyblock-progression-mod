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
def hearts(name):
    q=pal(name); W_,H_=184,46; m=np.zeros((H_,W_),bool)
    for i in range(20): m[OY+i//10*VP-3:OY+i//10*VP+19,OX+i%10*HP-3:OX+i%10*HP+19]|=HS
    j=[(OX+i*HP+HP-3,OY-3) for i in range(9)] if 0 else []
    o=plate_(q,m,W_,H_,j)
    ys,xs=np.nonzero(m); r=xs.max(); e=P(W_,H_); e.art(END,q,r-3,(ys.min()+ys.max())//2-9); k=(o.a[...,3]>0)|m; e.a[k]=o.a[k]; return e,m
def drops(name):
    q=pal(name); W_,H_=24,176; m=np.zeros((H_,W_),bool)
    for i in range(10): m[10+i*DP-3:10+i*DP+19,1:23]|=DS
    o=plate_(q,m,W_,H_,[]); ys,xs=np.nonzero(m); cx=(xs.min()+xs.max()+1)//2; o.art(CAP,q,cx-5,ys.min()-7); o.art(CAP[::-1],q,cx-5,ys.max()+2); return o,m
def hollow(m):       # grey, the game colors it like the heart
    o=P(m.shape[1],m.shape[0]); up=~np.roll(m,1,0); 
    for y,x in zip(*np.nonzero(m)): e=m[y-1:y+2,x-1:x+2].all(); a=not m[y-2,x] or not m[y-1,x]; o.p(x,y,H('808080') if a else H('ffffff') if e else H('b8b8b8'))
    return o
if __name__=='__main__':
    hh=dh=None; S=Image.new('RGB',(4*250,2*190),'#6d8a5a')
    for k,n in enumerate(THEMES):
        A=C(512,352); a,m=hearts(n); b,dm=drops(n); A.paste(a.up(),0,0); A.paste(b.up(),400,0); A.paste(hollow(m).up(),0,100); A.paste(hollow(dm).up(),456,0); im=A.img(); im.save(f'out/hearts_{n}.png')
        w=['blossom','gold','crystal','storybook','night','frost','dragon','superior']
        if n in w:
            i=w.index(n); X_,Y_=i%4*250+4,i//4*190+4; g=Image.open('out/hearts20.png'); t=Image.new('RGBA',(246,186)); hx=lambda im,box:im.crop(box).resize(((box[2]-box[0])//2,(box[3]-box[1])//2),0)
            def tint(im,c): q=np.array(im).astype(float); q[...,:3]*=np.array(c)/255; return Image.fromarray(q.astype('uint8'))
            lo_=i%6; cols=['e8435a','f0782a','f2bd2e','ff7fb4','9a6bf0','a07cf0']; ck=(H(cols[lo_])*.26+H('1a0c18')*.4)
            t.alpha_composite(tint(hx(im,(0,100,368,192)),ck),(0,0)); t.alpha_composite(hx(im,(0,0,368,92)),(0,0)); t.alpha_composite(tint(hx(im,(456,0,504,352)),(24,28,66)),(196,0)); t.alpha_composite(hx(im,(400,0,448,352)),(196,0))
            for h_ in range(20):
                p=13.4-h_; 
                if p>0: s_=1 if p>=1 else 7-int(p*6); t.alpha_composite(hx(g,(s_*44,lo_*44,s_*44+44,lo_*44+44)),(OX+h_%10*HP-3,OY+h_//10*VP-3))
            for h_ in range(10):
                p=6.6-h_
                if p>0: s_=1 if p>=1 else 7-int(p*6); t.alpha_composite(hx(g,(s_*44,(6+lo_)*44,s_*44+44,(6+lo_)*44+44)),(197,10+h_*DP-3))
            S.paste(t,(X_,Y_),t)
    S.resize((2000,760),0).save('/home/claude/n18.png')
