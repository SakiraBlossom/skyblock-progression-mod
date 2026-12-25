# Fits how the beach ball flies from a recording: v = (v - g) * d each tick going up and down, and the sideways speed times dh each tick.
import collections, math, sys
import numpy as np
def load(path):
    tr=collections.defaultdict(list); you={}
    for line in open(path):
        p=line.split()
        if len(p)<5 or not p[0].isdigit(): continue
        if p[1]=='YOU': you[int(p[0])]=tuple(map(float,p[2:5])); continue
        if p[1]=='NEW': continue
        tr[p[1]].append((int(p[0]),)+tuple(map(float,p[2:5])))
    return tr,you
def flights(s):
    T=[q[0] for q in s]; Y=[q[2] for q in s]
    mins=[i for i in range(3,len(s)-3) if Y[i]<=min(Y[i-3:i]) and Y[i]<=min(Y[i+1:i+4])]
    b=[0]+mins; out=[]
    for i in range(len(b)-1):
        seg=s[b[i]:b[i+1]+1]
        if seg[-1][0]-seg[0][0]>=26: out.append(seg)
    return out
if __name__=='__main__':
    tr,you=load(sys.argv[1]); s=tr[sys.argv[2]]; F=flights(s); print(len(F),'whole flights')
    best=None
    for g in np.arange(0.02,0.16,0.004):
        for d in np.arange(0.90,1.0001,0.005):
            tot=0; v0s=[]
            for seg in F:
                t0=seg[0][0]; ts=np.array([q[0]-t0 for q in seg[1:]]); ys=np.array([q[2]-seg[0][2] for q in seg[1:]])
                n=int(ts.max()); k=np.arange(1,n+1); a=d**k; gk=np.cumsum(d**k)             # v_k = v0*a_k - g*gk_k
                A=np.cumsum(a); B=np.cumsum(gk)
                Av=A[ts-1]; Bv=B[ts-1]; v0=float(np.dot(Av,ys+g*Bv)/np.dot(Av,Av)); r=v0*Av-g*Bv-ys; tot+=float(np.dot(r,r)); v0s.append(v0)
            if best is None or tot<best[0]: best=(tot,g,d,v0s)
    tot,g,d,v0s=best; npts=sum(len(f)-1 for f in F)
    print('up and down: g %.3f  d %.3f  rms error %.2f blocks; first speeds %s'%(g,d,math.sqrt(tot/npts),[round(v,2) for v in v0s]))
    bestH=None
    for dh in np.arange(0.80,1.0001,0.005):
        tot=0
        for seg in F:
            t0=seg[0][0]; ts=np.array([q[0]-t0 for q in seg[1:]]); n=int(ts.max()); A=np.cumsum(dh**np.arange(1,n+1))[ts-1]
            for ax in (1,3):
                xs=np.array([q[ax]-seg[0][ax] for q in seg[1:]]); v0=float(np.dot(A,xs)/np.dot(A,A)); r=v0*A-xs; tot+=float(np.dot(r,r))
        if bestH is None or tot<bestH[0]: bestH=(tot,dh)
    print('sideways: dh %.3f  rms error %.2f blocks'%(bestH[1],math.sqrt(bestH[0]/npts/2)))
