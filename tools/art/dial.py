"""Dungeon compass as a wide, low half circle, for every theme: outer ring, a band for the marks, a small dome for the degrees, and a base. dial.png, 2 columns of 148 x 42"""
import onepiece
from onepiece import *
from compass import POINT
W_,H_=148,42; CX,CY=74,37; RO,RB,RI,RD=(70,33),(67,30),(50,17),(48,15)      # (half width, height): outer edge, outside and inside of the band, dome
def dial(n):
    q=pal(n); y,x=np.mgrid[0:H_,0:W_]; up=y<CY; e=lambda r:((x+.5-CX)/r[0])**2+((y+.5-CY)/r[1])**2<=1
    base=poly_(W_,H_,[(2,CY-1),(146,CY-1),(142,CY+4),(6,CY+4)]); outer=e(RO)&up|base; band=up&e(RB)&~e(RI)&(y<CY-1); dome=up&e(RD)&(y<CY-1)
    marks=[(X,CY+1,X%2) for X in range(16,134) if X%12 in(1,2) and abs(X-CX)>6]
    o=rail(q,outer,band|dome,marks); G=[".OO.","OGgO","OgqO",".OO."]
    o.art(G,q,6,CY); o.art(G,q,138,CY); o.art(["..OO..",".OGGO.","OGggqO","OgggqO",".OgqO.","..OO.."],q,71,CY-1); o.art(POINT,q,68,1); return o,band,dome
if __name__=='__main__':
    im=Image.new('RGBA',(592,588)); S=Image.new('RGB',(3*156,5*48),'#54606a')
    for i,n in enumerate(THEMES):
        o,band,dome=dial(n); a=np.zeros((H_,W_,4),np.uint8); a[band]=(20,14,26,150); a[dome]=(20,14,26,95)      # see-through glass
        t=Image.fromarray(a,'RGBA').resize((W_*2,H_*2),0); A=C(W_*2,H_*2); A.paste(o.up(),0,0); t.alpha_composite(A.img()); im.paste(t,(i%2*296,i//2*84))
        s=t.resize((W_,H_),0); S.paste(s,(i%3*156+4,i//3*48+3),s)
    im.save('out/dial.png'); S.resize((S.width*4,S.height*4),0).save('/home/claude/n34.png')
