"""Frame of the dungeon compass for every theme: left end, middle (repeats), right end, and the pointer for straight ahead. compass.png, 2 columns"""
import onepiece
from onepiece import *
W_,H_=48,22
POINT=["OOOOOOOOOOO",".OWMGGgMmO.","..OWGgqmO..","...OgqqO...","....OqO....",".....O....."]
def comp(n):
    q=pal(n); y,x=np.mgrid[0:H_,0:W_]; outer=poly_(W_,H_,[(0,11),(8,2),(40,2),(48,11),(40,20),(8,20)]); hole=(x>=9)&(x<39)&(y>=6)&(y<16)
    o=rail(q,outer,hole,[(X,Y,X%2) for X in(20,21,28,29) for Y in(4,17)]); G=[".OO.","OGgO","OgqO",".OO."]; o.art(G,q,3,9); o.art(G,q,41,9); return o
def point(n): o=P(12,8); o.art(POINT,pal(n),0,0); return o
if __name__=='__main__':
    A=C(256,336); S=Image.new('RGB',(2*250,7*30),'#3b3330')
    for i,n in enumerate(THEMES):
        a,b=comp(n).up(),point(n).up(); A.paste(a,i%2*128,i//2*48); A.paste(b,i%2*128+100,i//2*48)
    im=A.img(); im.save('out/compass.png')
    for i,n in enumerate(THEMES):
        c=im.crop((i%2*128,i//2*48,i%2*128+128,i//2*48+48)).resize((64,24),0); X,Y=i%2*250+8,i//2*30+4; w=230
        t=Image.new('RGBA',(w,24)); t.paste((18,12,24,255),(9,6,w-9,16)); t.paste(c.crop((0,0,16,22)),(0,0),c.crop((0,0,16,22)))
        for x in range(16,w-16,16): m=c.crop((16,0,16+min(16,w-16-x),22)); t.paste(m,(x,0),m)
        t.paste(c.crop((32,0,48,22)),(w-16,0),c.crop((32,0,48,22))); p=c.crop((50,0,61,6)); t.paste(p,(w//2-5,1),p); S.paste(t,(X,Y),t)
    S.resize((1500,630),0).save('/home/claude/n32.png')
