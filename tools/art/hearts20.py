"""Rows of hearts and a column of drops: every size of a shrinking heart is drawn on its own, so its pixels never change size."""
import re
from relief import *
SRC=open('/home/claude/art3/vitals36.py').read(); ZS=[1.1333,1.0,.8667,.7333,.6,.4667,.3333]; CELL=44
def at(Z):
    M=int(round(30*Z)); s=SRC.replace("Z=1.2\n",f"Z={M/30}\n").replace("(36,36",f"({M},{M}").replace("C(40,40)","C(44,44)").replace("19+i,22,W","int(16*Z)+i,int(19*Z),W").replace("o.px(19,22+i,W)","o.px(int(16*Z),int(19*Z)+i,W)").replace("o.px(19+a,22+b_","o.px(int(16*Z)+a,int(19*Z)+b_")
    if Z<.8: s=s.replace("    [spark(o,*p) for p in","    [0 for p in").replace("range(-4,5)","range(0)")
    n={}; exec(s,n); return n
A=C(CELL*len(ZS)*2,CELL*12)
def bigger(c):
    c=c[::2,::2]; h,w=c.shape[:2]; r=sorted(list(range(h))+[h//3,h-1-h//3]); k=sorted(list(range(w))+[w//4,w-1-w//4]); return c[r][:,k].repeat(2,0).repeat(2,1)
for j,Z in enumerate(ZS):
    n=at(Z)
    for i,f in enumerate(n['HEARTS']+n['DROPS']):
        o=f(); m=o.a[...,3]>0; ys,xs=np.nonzero(m); y0,y1,x0,x1=ys.min(),ys.max()+1,xs.min(),xs.max()+1; c=o.a[y0:y1,x0:x1][:CELL,:CELL]; h,w=c.shape[:2]
        if i==0: print(Z,w/2,h/2,end=' | ')
        A.a[i*CELL+(CELL-h)//4*2:,j*CELL+(CELL-w)//4*2:][:h,:w]=c
        y_,x_=i*CELL+(CELL-h)//4*2,(j+len(ZS))*CELL+(CELL-w)//4*2; b_=bigger(c) if j<5 else c; o_=2 if j<5 else 0; A.a[y_-o_:,x_-o_:][:b_.shape[0],:b_.shape[1]]=b_
A.img().save('out/hearts20.png'); im=A.img(); b=Image.new('RGB',im.size,'#6d8a5a'); b.paste(im,(0,0),im); b.resize((im.width*3,im.height*3),0).save('/home/claude/n16.png')
