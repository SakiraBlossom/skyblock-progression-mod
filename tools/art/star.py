"""The level star: Sakira's four petals as a cut crystal in the same metal setting as the hearts. star.png: 25 steps from empty to full; starframes.png: the setting for every theme"""
import sockets as K
from sockets import *
n=36; mid=n/2; y,x=np.mgrid[0:n,0:n]+.5; R_=14.9
def petal(s,a): return (a<=1)&(s<=np.where(a<=.40,.30+.05*np.clip(a/.40,0,1),.35*(1-np.clip((a-.40)/.60,0,1)**1.9)))
def ins(k): u,v=np.abs(x-mid)/R_/k,np.abs(y-mid)/R_/k; return petal(u,v)|petal(v,u)
m=ins(1)
def crystal(k):
    g=ins(k)&m; o=P(n,n); d=edt(np.pad(g,1))[1:-1,1:-1]; big=k*R_
    for j,i in zip(*np.nonzero(g)):
        dx,dy=x[j,i]-mid,y[j,i]-mid; vert=abs(dy)>=abs(dx); nx,ny=(math.copysign(1,dx),.35*math.copysign(1,dy)) if vert else (.35*math.copysign(1,dx),math.copysign(1,dy))
        l=-(nx*.62+ny*.78); edge=d[j,i]<=2.05
        v=l*.62-(dx+dy)/(big+1)*.55+(.16 if edge and l>0 else -.12 if edge else 0)      # the side of the facet, and the light from the top left like on the hearts
        T=['17543f','237048','34964a','58bf49','86dd4e','b4f267','e2ffa0']; c=H('0f3327') if d[j,i]<=1 else H(T[int(np.clip((v+.95)/1.9*7,0,6))])
        o.p(i,j,c)
    if big>6:
        for a,b in((-2,-.62*big),(-3,-.55*big),(-2,-.55*big),(-.62*big,-2),(-.55*big,-3),(-.55*big,-2)):
            i,j=int(mid+a),int(mid+b)
            if g[j,i] and d[j,i]>1: o.p(i,j,W)
    return o
A=C(72*5,72*5)
for f in range(25):
    h=P(n,n)
    for j,i in zip(*np.nonzero(m)): h.p(i,j,H('0d1a16') if not m[j-2,i] or not m[j-1,i] else H('182c24'))
    if f:
        c=crystal(max(.2,f/24)); k=c.a[...,3]>0; h.a[k]=c.a[k]
    A.paste(h.up(),f%5*72,f//5*72)
A.img().save('out/star.png'); F=C(72*14,72)
for t,nm in enumerate(THEMES):
    q=pal(nm); o=plate_(q,m,n,n,[])
    for a,b in((16,0),(16,32),(0,16),(32,16)): o.art([".OO.","OGgO","OgqO",".OO."],q,a,b)
    F.paste(o.up(),t*72,0)
F.img().save('out/starframes.png')
S=Image.new('RGB',(6*40,3*40),'#6d8a5a'); a=A.img(); b=F.img()
for i in range(18):
    f=[0,4,9,14,19,24,24,24,24,24,24,24,12,12,12,12,12,12][i]; t=[0,0,0,0,0,0,1,2,3,6,10,11,1,2,3,6,10,12][i]
    c=a.crop((f%5*72,f//5*72,f%5*72+72,f//5*72+72)).resize((36,36),0); c.alpha_composite(b.crop((t*72,0,t*72+72,72)).resize((36,36),0)); S.paste(c,(i%6*40+2,i//6*40+2),c)
S.resize((1440,720),0).save('/home/claude/n21.png')
