"""Rows of hearts and a column of drops: every size of a shrinking heart is drawn on its own, so its pixels never change size."""
import re
from relief import *
SRC=open('/home/claude/art3/vitals36.py').read(); ZS=[1.1333,1.0,.8667,.7333,.6,.4667,.3333]; CELL=44
def at(Z):
    M=int(round(30*Z)); s=SRC.replace("Z=1.2\n",f"Z={M/30}\n").replace("(36,36",f"({M},{M}").replace("C(40,40)","C(44,44)").replace("19+i,22,W","int(16*Z)+i,int(19*Z),W").replace("o.px(19,22+i,W)","o.px(int(16*Z),int(19*Z)+i,W)").replace("o.px(19+a,22+b_","o.px(int(16*Z)+a,int(19*Z)+b_")
    if Z<.8: s=s.replace("    [spark(o,*p) for p in","    [0 for p in").replace("range(-4,5)","range(0)")
    n={}; exec(s,n); return n
A=C(CELL*len(ZS)*3,CELL*12)
from scipy.ndimage import label
def warm(c): c=c.copy(); m=c[...,3]>0; L=c[...,:3].mean(-1,keepdims=True); c[...,:3]=np.where(m[...,None]&(L>70),np.clip(c[...,:3]*1.08+10,0,255),c[...,:3]); return c
def swell(c,full):
    """the outline moves out by one pixel, everything inside stays where it is; so the shape, the pixels and the light stay clean"""
    c=np.pad(c[::2,::2],((1,1),(1,1),(0,0))); m=c[...,3]>0; dark=m&(c[...,:3].mean(-1)<75); L,n=label(m); k=np.argmax([0]+[(L==q).sum() for q in range(1,n+1)]); b=L==k                 # the heart itself, not the sparkles around it
    N=lambda a:np.roll(a,1,0)|np.roll(a,-1,0)|np.roll(a,1,1)|np.roll(a,-1,1); rim=b&N(~m)&dark; core=b&~rim; o=c.copy(); ring=N(b)&~b
    near=lambda src:edt(~src,return_distances=False,return_indices=True); y,x=near(core); o[rim]=c[y[rim],x[rim]]; y,x=near(rim); o[ring]=c[y[ring],x[ring]]; o[ring,3]=255
    if full: o[ring]=c[ring]                             # a whole heart fills its socket up to the metal, but never covers it
    return o.repeat(2,0).repeat(2,1)
for j,Z in enumerate(ZS):
    n,n2=at(Z),at(Z*1.12)                                # drops a little bigger, so both rows look equally heavy
    for i,f in enumerate(n['HEARTS']+n2['DROPS']):
        o=f(); m=o.a[...,3]>0; ys,xs=np.nonzero(m); y0,y1,x0,x1=ys.min(),ys.max()+1,xs.min(),xs.max()+1; c=o.a[y0:y1,x0:x1][:CELL,:CELL]; h,w=c.shape[:2]
        if i==0: print(Z,w/2,h/2,end=' | ')
        A.a[i*CELL+(CELL-h)//4*2:,j*CELL+(CELL-w)//4*2:][:h,:w]=c
        y_,x_=i*CELL+(CELL-h)//4*2,(CELL-w)//4*2; A.a[y_:,(j+len(ZS))*CELL+x_:][:h,:w]=warm(c); b_=warm(swell(c,j==0)); A.a[y_-2:,(j+2*len(ZS))*CELL+x_-2:][:b_.shape[0],:b_.shape[1]]=b_
A.img().save('out/hearts20.png'); im=A.img(); b=Image.new('RGB',im.size,'#6d8a5a'); b.paste(im,(0,0),im); b.resize((im.width*3,im.height*3),0).save('/home/claude/n16.png')
