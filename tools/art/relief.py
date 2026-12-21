"""Pixel art from height maps: every shape gets volume, a ramp of tones whose hue shifts, gloss, bounce light and a colored outline."""
import numpy as np, math, random
from PIL import Image, ImageDraw
from scipy.ndimage import distance_transform_edt as edt, gaussian_filter as gf, grey_dilation
def H(h): h=h.lstrip('#'); return np.array([int(h[i:i+2],16) for i in(0,2,4)],float)
def mix(a,b,k): return a*(1-k)+b*k
W=np.array([255,255,255.]); K=np.zeros(3); SH=np.array([34,10,58.]); HI=np.array([255,246,206.])
STEPS=np.array([-1,-.72,-.48,-.24,0,.22,.44,.68,1])
def ramp(c,cold=False):
    """nine tones: shadows go to violet, lights to warm white (or cool white)"""
    hi=np.array([236,255,255.]) if cold else HI; out=[]
    for t in STEPS:
        if t<0:
            k=-t; q=mix(c,c*.30+SH*.42,k**.85); m=q.mean(); q=m+(q-m)*(1+.25*k)
        else:
            m=c.mean(); q=m+(c-m)*(1+.35*t*(1-t)*2); q=mix(q*(1+.22*t),hi,t**1.5*.92)
        out.append(np.clip(q,0,255))
    return np.array(out)
def light(h,s=1.0,blur=.55,ao=1.0,gloss=1.0,p=22):
    """height map -> tone from -1 to 1"""
    g=gf(h,blur) if blur else h; gy,gx=np.gradient(g); nx,ny,nz=-gx*s,-gy*s,np.ones_like(h); l=np.sqrt(nx**2+ny**2+1); nx,ny,nz=nx/l,ny/l,nz/l
    L=np.array([-.52,-.66,.54]); d=nx*L[0]+ny*L[1]+nz*L[2]; t=(d-.54)*1.55
    hv=np.array([-.30,-.38,.875]); sp=np.clip(nx*hv[0]+ny*hv[1]+nz*hv[2],0,1)**p; sp=np.where(l>1.12,sp,0)
    t=t+sp*.55*gloss-np.clip(gf(h,2.2)-h,0,3)*.16*ao; return np.clip(t,-1,1)
def paint(cols,t,mask,cold=False,jit=0,rng=None):
    """cols: h x w x 3 base colors; t: tone. Quantized, so it stays pixel art."""
    h,w=t.shape; a=np.zeros((h,w,4)); cache={}
    if jit: t=t+(rng.random((h,w))-.5)*jit
    q=np.abs(t[...,None]-STEPS).argmin(-1)
    for y in range(h):
        for x in range(w):
            if mask[y,x]:
                k=tuple(cols[y,x]); 
                if k not in cache: cache[k]=ramp(np.array(k),cold)
                a[y,x,:3]=cache[k][q[y,x]]; a[y,x,3]=255
    return a
class C:
    def __init__(s,w,h): s.w,s.h=w,h; s.a=np.zeros((h,w,4))
    def px(s,x,y,c,al=255):
        x,y=int(x),int(y)
        if 0<=x<s.w and 0<=y<s.h: s.a[y,x,:3]=np.clip(c,0,255); s.a[y,x,3]=al
    def paste(s,o,x,y):
        for j in range(o.h):
            for i in range(o.w):
                if o.a[j,i,3]>0 and 0<=x+i<s.w and 0<=y+j<s.h: s.a[y+j,x+i]=o.a[j,i]
    def img(s): return Image.fromarray(np.clip(s.a,0,255).astype('uint8'),'RGBA')
def flip(o,h=False,v=False):
    n=C(o.w,o.h); a=o.a
    if h: a=a[:,::-1]
    if v: a=a[::-1]
    n.a=a.copy(); return n
def draw(w,h,fn):
    im=Image.new('L',(w,h),0); fn(ImageDraw.Draw(im)); a=np.array(im); return [''.join('.' if v==0 else chr(v) for v in r) for r in a]
def sculpt(rows,pal,grad=.14,R=5,s=1.15,flat='',gloss=1,tex=None,cold=False,bounce=True):
    """letters -> relief. flat: letters that are engraved (sink in) instead of standing out."""
    h,w=len(rows),len(rows[0]); G=np.full((h+2,w+2),'.',dtype='<U1'); G[1:-1,1:-1]=[list(r) for r in rows]; M=G!='.'; ht=np.zeros(M.shape); cols=np.zeros(M.shape+(3,))
    rd=lambda d,r: r*np.sqrt(np.clip(1-(1-np.clip(d/r,0,1))**2,0,1))
    sil=edt(M); ht+=rd(sil,R)*.62*M
    for ch in set(G[M]):
        m=G==ch; cols[m]=pal[ch]; d=edt(m)
        ht+=(rd(d,max(1.5,R*.55))*.62)*m*(-.75 if ch in flat else 1)
    if tex is not None: ht+=tex(M.shape,G)*M
    t=light(ht,s,gloss=gloss); yy=np.linspace(1,-1,h+2)[:,None]; t=t+yy*grad
    # drop shadow of one part on the next (down right)
    for y in range(1,h+1):
        for x in range(1,w+1):
            if M[y,x] and M[y-1,x-1] and G[y,x]!=G[y-1,x-1] and ht[y-1,x-1]>ht[y,x]+.25: t[y,x]-=.26
    if bounce:                                 # reflected light just inside the far edge, like a gem
        inn=(sil>1)&(sil<=2.3); 
        gy,gx=np.gradient(gf(M.astype(float),1.2)); far=(-gx*.6-gy*.6)>.10; t=np.where(inn&far&(t<-.1),t+.42,t)
    a=paint(cols,np.clip(t,-1,1),M,cold); o=C(w+2,h+2); o.a=a
    for y in range(h+2):                       # outline takes the color of what it surrounds; a bit lighter on the lit side
        for x in range(w+2):
            if M[y,x]: continue
            nb=[(x+i,y+j) for i,j in((1,0),(0,1),(-1,0),(0,-1)) if 0<=x+i<w+2 and 0<=y+j<h+2 and M[y+j,x+i]]
            if nb: c=pal[G[nb[0][1],nb[0][0]]]; lit=any(nx>x or ny>y for nx,ny in nb); o.px(x,y,mix(c*.24,SH,.34)*(1.25 if lit else .8))
    return o
