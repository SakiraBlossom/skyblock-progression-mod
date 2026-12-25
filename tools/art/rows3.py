# The rows of hearts and drops (hearts20.png: 12 looks x 7 sizes x 3 beats, 44 px cells) with the same own colors and second light as the
# round-window gems. Beat 0 is relit; beat 1 (a little brighter) and beat 2 (grown by one pixel) are made from it the way tools/art/hearts20.py made them.
import sys, numpy as np
from PIL import Image
from scipy.ndimage import label, distance_transform_edt as edt
sys.path.insert(0,'/home/claude/redo'); import gems3
CELL=44; N=7
def warm(c): c=c.copy(); m=c[...,3]>0; L=c[...,:3].mean(-1,keepdims=True); c[...,:3]=np.where(m[...,None]&(L>70),np.clip(c[...,:3]*1.08+10,0,255),c[...,:3]); return c
def swell(c,full):
    c=np.pad(c[::2,::2],((1,1),(1,1),(0,0))); m=c[...,3]>0; dark=m&(c[...,:3].mean(-1)<75); L,n=label(m); k=np.argmax([0]+[(L==q).sum() for q in range(1,n+1)]); b=L==k
    Nb=lambda a:np.roll(a,1,0)|np.roll(a,-1,0)|np.roll(a,1,1)|np.roll(a,-1,1); rim=b&Nb(~m)&dark; core=b&~rim; o=c.copy(); ring=Nb(b)&~b
    near=lambda src:edt(~src,return_distances=False,return_indices=True); y,x=near(core); o[rim]=c[y[rim],x[rim]]; y,x=near(rim); o[ring]=c[y[ring],x[ring]]; o[ring,3]=255
    if full: o[ring]=c[ring]
    return o.repeat(2,0).repeat(2,1)
def build(src,relit):
    A=np.asarray(Image.open(src).convert('RGBA')).astype(np.float64); O=np.zeros_like(A)
    for i in range(12):
        ref=None
        for j in range(N):
            cell=A[i*CELL:(i+1)*CELL,j*CELL:(j+1)*CELL]; ys,xs=np.nonzero(cell[...,3]>0); y0,y1,x0,x1=ys.min(),ys.max()+1,xs.min(),xs.max()+1; c=cell[y0:y1,x0:x1]
            if relit:
                small=np.rint(c[::2,::2]).astype(np.uint8); r,ref=gems3.relight(small,gems3.G[i],True,ref,True); c=r.repeat(2,0).repeat(2,1).astype(np.float64)
            h,w=c.shape[:2]; O[i*CELL+y0:,j*CELL+x0:][:h,:w]=c
            O[i*CELL+y0:,(j+N)*CELL+x0:][:h,:w]=warm(c); b=warm(swell(c,j==0)); O[i*CELL+y0-2:,(j+2*N)*CELL+x0-2:][:b.shape[0],:b.shape[1]]=b
    return np.rint(O.clip(0,255)).astype(np.uint8)
if __name__=='__main__':
    src='/home/claude/redo/tex2/hearts20-before-unique.png'
    same=build(src,False); was=np.asarray(Image.open(src).convert('RGBA'))
    d=(same.astype(int)-was.astype(int)); print('identity check: differing pixels',int((np.abs(d).sum(-1)>0).sum()),'of',was.shape[0]*was.shape[1])
    new=build(src,True); Image.fromarray(new).save('/home/claude/redo/tex2/hearts20-unique.png')
    for name,arr in (('was',was),('new',new)):
        im=Image.fromarray(arr); bg=Image.new('RGBA',im.size,(143,170,230,255)); bg.alpha_composite(im); bg.crop((0,0,308,528)).resize((924,1584),Image.NEAREST).convert('RGB').save('/tmp/rows-%s.png'%name)
