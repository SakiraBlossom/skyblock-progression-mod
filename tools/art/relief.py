"""Pixel art from height maps: every shape gets volume, a ramp of tones whose hue shifts, gloss, bounce light and a colored outline."""
import numpy as np, math, random
from PIL import Image, ImageDraw
from scipy.ndimage import distance_transform_edt as edt, gaussian_filter as gf, grey_dilation
def H(h): h=h.lstrip('#'); return np.array([int(h[i:i+2],16) for i in(0,2,4)],float)
def mix(a,b,k): return a*(1-k)+b*k
W=np.array([255,255,255.]); K=np.zeros(3); SH=np.array([34,10,58.]); HI=np.array([255,246,206.])
STEPS=np.array([-.95,-.5,0,.42,.9])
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
        x,y=int(x)//2*2,int(y)//2*2
        if 0<=x<s.w and 0<=y<s.h: s.a[y:y+2,x:x+2,:3]=np.clip(c,0,255); s.a[y:y+2,x:x+2,3]=al
    def paste(s,o,x,y):
        x,y=int(x)//2*2,int(y)//2*2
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
def half_letters(rows):
    """2 x 2 letters -> 1: the most common one, small marks win over big areas"""
    h,w=len(rows),len(rows[0]); G=np.full((h+h%2,w+w%2),'.',dtype='<U1'); G[:h,:w]=[list(r) for r in rows]; from collections import Counter
    tot=Counter(G.ravel()); H_,W_=G.shape; o=np.full((H_//2,W_//2),'.',dtype='<U1')
    for y in range(H_//2):
        for x in range(W_//2):
            c=Counter(G[2*y:2*y+2,2*x:2*x+2].ravel()); 
            if c['.']>2: continue
            del c['.']; o[y,x]=max(c,key=lambda k:(c[k]+(.9 if tot[k]<30 else 0),-tot[k]))
    return o
def dbl(a): return a.repeat(2,0).repeat(2,1)
def outline_(o,M,col,W_,H_):
    for y in range(H_):
        for x in range(W_):
            if M[y,x]: continue
            nb=[(x+i,y+j) for i,j in((1,0),(0,1),(-1,0),(0,-1)) if 0<=x+i<W_ and 0<=y+j<H_ and M[y+j,x+i]]
            if nb: c=np.clip(col(*nb[0]),0,255); o[y,x,:3]=mix(c*.24,SH,.34); o[y,x,3]=255
def sculpt(rows,pal,grad=.14,R=5,s=1.15,flat='',gloss=1,tex=None,cold=False,bounce=True):
    h0,w0=len(rows),len(rows[0]); a_,b_=max(4,w0-2),max(4,h0-2); rows=[''.join(rows[int((y+.5)*h0/b_)][int((x+.5)*w0/a_)] for x in range(a_)) for y in range(b_)]
    g=half_letters(rows); h,w=g.shape; G=np.full((h+2,w+2),'.',dtype='<U1'); G[1:-1,1:-1]=g; M=G!='.'; cols=np.zeros(M.shape+(3,)); sil=edt(M); R=max(1.6,R*.5)
    ht=R*np.sqrt(np.clip(1-(1-np.clip(sil/R,0,1))**2,0,1))*.8*M
    for ch in set(G[M]):
        m=G==ch; cols[m]=pal[ch]
        if m.sum()>14 and ch not in flat: d=edt(m); ht+=np.clip(d,0,1.5)*.35*m
    t=light(ht,1.0,blur=.45,gloss=0,ao=.4)*.95+np.linspace(1,-1,h+2)[:,None]*(grad+.08)
    for ch in set(G[M]):
        if (G==ch).sum()<=14: t[G==ch]*=.35            # small marks stay one clean color
    a=paint(cols,np.clip(t,-1,1),M,cold); outline_(a,M,lambda x,y:pal[G[y,x]],w+2,h+2); o=C(2*w+4,2*h+4); o.a=dbl(a); return o
