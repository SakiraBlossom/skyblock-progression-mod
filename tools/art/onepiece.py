"""Health, mana and boss bars as ONE shape: a single outline and one metal rail that runs around the bar and the round window."""
import lo
from lo import *
from scipy.ndimage import binary_closing
def rail(q,outer,holes,marks):
    h,w=outer.shape; pad=8; o_=np.pad(outer,pad); yy,xx=np.mgrid[-4:5,-4:5]; o_=binary_closing(o_,structure=xx*xx+yy*yy<=18)[pad:-pad,pad:-pad]|outer
    E=lambda m:edt(np.pad(m,1,constant_values=False))[1:-1,1:-1]; d=E(o_); dh=edt(~holes); f=gf(np.pad(o_.astype(float),6),1.6)[6:-6,6:-6]; gy,gx=np.gradient(f); L=-(gx*-.52+gy*-.66)/(np.hypot(gx,gy)+1e-6); P_=P(w,h)
    for y in range(h):
        for x in range(w):
            if not o_[y,x] or holes[y,x]: continue
            l=L[y,x]; c=q['O'] if d[y,x]<=1 or dh[y,x]<=1.01 else (q['W'] if l>.25 else q['M'] if l>-.25 else q['m']) if d[y,x]<=2.3 else (q['2'] if l>-.05 else q['1'])
            P_.p(x,y,c)
    veg=q['kind'] in('wood','vine'); a,b=(q['N'],q['n']) if veg else (q['g'],q['q'])
    for x,y,k in marks:
        if 0<=x<w and 0<=y<h and o_[y,x] and not holes[y,x]: P_.p(x,y,a if k else b)
    return P_
def window(P_,cx,cy,r,col,q):
    for y in range(P_.h):
        for x in range(P_.w):
            k=math.hypot(x+.5-cx,y+.5-cy)
            if k<=r: P_.p(x,y,mix(H(col),K,.35) if k>r-1 and y<cy else mix(H(col),q['2'],.14) if y>cy+r*.35 else H(col))
GEM=[".OO.","OGgO","OgqO",".OO."]
def poly_(w,h,pts): im=Image.new('L',(w*8,h*8),0); ImageDraw.Draw(im).polygon([(x*8,y*8) for x,y in pts],fill=255); return np.array(im.resize((w,h),Image.BOX))>127
def barframe(name):
    q=pal(name); w,h=54,20; y,x=np.mgrid[0:h,0:w]; cx,cy=41,10; c=np.hypot(x+.5-cx,y+.5-cy)
    outer=poly_(w,h,[(1,10),(7,1),(cx,1),(cx,19),(7,19)])|(c<=10); bar=(x>=8)&(x<30)&(y>=5)&(y<15); win=c<=7.05
    m=[(X,Y,X%2) for X in(20,21) for Y in(3,16)]+[(x_,y_,k) for x_,y_,k in((48,6,1),(48,13,0),(41,1,1),(41,18,0),(50,10,1),(50,9,0))]
    P_=rail(q,outer,bar|win,m); window(P_,cx,cy,7.05,'20162a',q); P_.art(GEM,q,3,8); return P_.up()
def boss(name):
    q=pal(name); A=C(208,64); w,h=90,26; y,x=np.mgrid[0:h,0:w]; cx,cy=77,13; c=np.hypot(x+.5-cx,y+.5-cy)
    outer=poly_(w,h,[(0,13),(10,3),(cx,3),(cx,23),(10,23)])|(c<=13); bar=(x>=13)&(x<65)&(y>=8)&(y<18); win=c<=9.1
    m=[(X,Y,X%2) for X in range(24,40) if X%8 in(2,3) for Y in(5,20)]+[(77,2,1),(76,2,0),(77,23,1),(76,23,0),(87,13,1),(87,12,0),(85,6,1),(85,19,0),(69,6,1),(69,19,0)]
    P_=rail(q,outer,bar|win,m); window(P_,cx,cy,9.1,'2a1220',q); P_.art(["..O..",".OGO.","OGggO",".OqO.","..O.."],q,5,10); u=P_.up().a
    for (a,b,r0,r1,X,Y) in((0,20,3,23,56,2),(24,40,3,23,100,2),(62,90,0,26,0,4)): t=C((b-a)*2,(r1-r0)*2); t.a=u[r0*2:r1*2,a*2:b*2].copy(); A.paste(t,X,Y)
    k=P(7,16); k.art([r[::-1] for r in["OOOOO..","OWWMO..",".OWkO..",".OWkO..",".OWkOO.",".OWkMO.","OGgkMkO","OGgqMMO","OgqqMkO",".OWkMO.",".OWkOO.",".OWkO..",".OWkO..",".OWkO..","OMMkO..","OOOOO.."]],q,0,0); A.paste(k.up(),136,6)
    t=P(24,16); cl=mix(q['O'],q['2'],.28)
    for y_ in range(16):
        s=(15-y_)//2
        for x_ in range(s,24-s): d=min(x_-s,23-s-x_); t.p(x_,y_,q['O'] if d==0 or y_==0 else q['W'] if y_==1 else q['M' if x_<12 else 'm'] if d==1 else cl)
    A.paste(t.up(),152,4); return A
if __name__=='__main__':
    T_.barframe=barframe; T_.boss=boss; ims={}
    for n in THEMES: ims[n]=T_.atlas(n).img(); ims[n].save(f'out/{n}.png')
    V_=Image.open('out/vitals.png'); L_=Image.open('out/liquids.png'); S=Image.new('RGB',(2*260,6*64),'#7c97bd')
    for i,n in enumerate(['blossom','gold','crystal','storybook','night','dragon']):
        a=ims[n]; c=Image.new('RGBA',(250,64)); full=150
        for r,(row,hv) in enumerate(((i,0),(6+i,32))):
            b=a.crop((0,96,108,136)); t=Image.new('RGBA',(250,40)); t.alpha_composite(L_.crop((0,row*20,full,row*20+20)),(16,10)); t.alpha_composite(b.crop((0,0,40,40)),(0,0)); [t.alpha_composite(b.crop((40,0,40+min(16,12+full-z),40)),(z,0)) for z in range(40,12+full,16)]; t.alpha_composite(b.crop((56,0,108,40)),(12+full,0)); t.alpha_composite(V_.crop((128+i*32,hv,160+i*32,hv+32)),(22+full,6 if hv==0 else 4))
            S.paste(t.resize((250,40),0),((r)*260,i*64),t)
        w=0
    S=S.resize((1560,1152),0); S.save('/home/claude/n11.png')
    B=Image.new('RGB',(840,4*64),'#4a5a4a')
    for i,(n,row,e,p) in enumerate((('blossom',0,0,1),('gold',4,1,.6),('dragon',1,4,.35),('crystal',8,3,.08))):
        a=ims[n]; W_=408; c=Image.new('RGBA',(W_,60)); y=6; r=W_-50
        for z in range(26,r,128): c.alpha_composite(L_.crop((0,row*20,min(128,r-z),row*20+20)),(z,y+10))
        q_=int((r-26)*(1-p)); c.paste((20,14,26,255),(26,y+10,26+q_,y+30)); c.alpha_composite(a.crop((104,194,144,234)),(0,y)); [c.alpha_composite(a.crop((148,194,180,234)),(z,y)) for z in range(40,W_-60,32)]
        if p<1: c.alpha_composite(a.crop((184,198,198,230)),(26+q_-8,y+4))
        c.alpha_composite(a.crop((48,196,104,248)),(W_-56,y-6)); c.alpha_composite(V_.crop((128+e*32,112,160+e*32,144)),(W_-42,y+4)); B.paste(c,(4,i*64),c)
    B.crop((0,0,416,256)).resize((1664,1024),0).save('/home/claude/n12.png')
