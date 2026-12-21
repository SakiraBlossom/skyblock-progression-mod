"""Dungeon compass as a half circle, for every theme: outer ring, a band for the marks, a small dome for the degrees, and a base. dial.png, 2 columns of 104 x 60"""
import onepiece
from onepiece import *
from compass import POINT
W_,H_=104,60; CX,CY=52,52; RO,RB,RI,RD=48,44,31,28      # outer edge, outside and inside of the band, dome
def dial(n):
    q=pal(n); y,x=np.mgrid[0:H_,0:W_]; r=np.hypot(x+.5-CX,y+.5-CY); up=y<CY
    base=poly_(W_,H_,[(1,CY-1),(103,CY-1),(98,CY+6),(6,CY+6)]); outer=(r<=RO)&up|base; hole=up&(((r<=RB)&(r>=RI))|(r<=RD))&(y<CY-1)
    marks=[(int(round(CX-.5+46*math.sin(a))),int(round(CY-.5-46*math.cos(a))),i%2) for i,a in enumerate(np.radians(np.arange(-84,85,7)))]+[(X,CY+2,X%2) for X in range(16,90) if X%12 in(4,5)]
    o=rail(q,outer,hole,marks); G=[".OO.","OGgO","OgqO",".OO."]
    o.art(G,q,5,CY); o.art(G,q,95,CY); o.art(["..OO..",".OGGO.","OGggqO","OgggqO",".OgqO.","..OO.."],q,49,CY-1); o.art(POINT,q,46,1); return o
if __name__=='__main__':
    A=C(416,840); S=Image.new('RGB',(4*112,4*66),'#54606a')
    for i,n in enumerate(THEMES): A.paste(dial(n).up(),i%2*208,i//2*120)
    im=A.img(); glass=Image.new('RGBA',im.size)              # the dark glass belongs to the picture
    for i in range(len(THEMES)):
        for y in range(CY-1):
            for x in range(W_):
                r=math.hypot(x+.5-CX,y+.5-CY); c=(20,14,26,238) if RI<=r<=RB else (20,14,26,165) if r<=RD else None
                if c: glass.paste(c,(i%2*208+x*2,i//2*120+y*2,i%2*208+x*2+2,i//2*120+y*2+2))
    glass.alpha_composite(im); im=glass; im.save('out/dial.png')
    for i,n in enumerate(THEMES):
        t=Image.new('RGBA',(W_,H_))
        t.alpha_composite(im.crop((i%2*208,i//2*120,i%2*208+208,i//2*120+120)).resize((W_,H_),0)); S.paste(t,(i%4*112+4,i//4*66+3),t)
    S.resize((S.width*4,S.height*4),0).save('/home/claude/n33.png')
