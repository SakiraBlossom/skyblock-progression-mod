# Draws the holder of the mana vat afresh at its new angle (45 degrees further round the glass), as flowing bands like in the user's design:
# a band over the left of the glass, a thorn on top that reaches up to the health bar, a small plate with the gem, and a scroll that ends in a curl.
import numpy as np, math, json, sys
W,H=46,48; CX,CY=27,30; RIN=12.6
SS=4
ys,xs=np.mgrid[0:H*SS,0:W*SS]; X=(xs+.5)/SS-CX; Y=(ys+.5)/SS-CY          # fine grid, relative to the middle of the glass
LIGHT=(-0.55,-0.83)                                                      # the light comes from the upper left
canvas=[['.']*W for _ in range(H)]
def pol(r,deg): a=math.radians(deg); return (r*math.sin(a), -r*math.cos(a))     # 0 = up, clockwise positive
def stroke(points, widths, flat=0.0):
    """a band along the points (relative to the middle); widths = half width at each point. Own outline, lit from the upper left."""
    pts=np.array(points,float); wd=np.array(widths,float)
    # dense resampling
    seg=np.hypot(*np.diff(pts,axis=0).T); n=max(2,int(seg.sum()*6)); t=np.concatenate([[0],np.cumsum(seg)])/seg.sum()
    u=np.linspace(0,1,n); px=np.interp(u,t,pts[:,0]); py=np.interp(u,t,pts[:,1]); pw=np.interp(u,t,wd)
    best=np.full(X.shape,99.0); bx=np.zeros(X.shape); by=np.zeros(X.shape); bw=np.ones(X.shape)
    for i in range(n):
        d=np.hypot(X-px[i],Y-py[i])-pw[i]
        m=d<best; best=np.where(m,d,best); bx=np.where(m,px[i],bx); by=np.where(m,py[i],by); bw=np.where(m,pw[i],bw)
    mask=best<=0
    c=mask.reshape(H,SS,W,SS).mean(axis=(1,3))>=0.5
    # per pixel: where across the band it lies, seen from the light
    cxm=bx.reshape(H,SS,W,SS).mean(axis=(1,3)); cym=by.reshape(H,SS,W,SS).mean(axis=(1,3)); cw=bw.reshape(H,SS,W,SS).mean(axis=(1,3))
    for y in range(H):
        for x in range(W):
            if not c[y,x]: continue
            if any(not(0<=x+p<W and 0<=y+q<H) or not c[y+q,x+p] for p,q in((1,0),(-1,0),(0,1),(0,-1))): canvas[y][x]='#'; continue
            ox=(x+.5-CX)-cxm[y,x]; oy=(y+.5-CY)-cym[y,x]; w=max(.6,cw[y,x])
            l=(ox*LIGHT[0]+oy*LIGHT[1])/w                      # +1 on the lit edge, -1 on the dark edge
            canvas[y][x]='W' if l>0.62 else 'L' if l>0.12 else 'M' if l>-0.45 else 'D'
    return c
def arc(r,a0,a1,step=3): 
    n=max(2,int(abs(a1-a0)/step)+1); return [pol(r,a0+(a1-a0)*i/(n-1)) for i in range(n)]
def bez(p0,p1,p2,n=14): return [((1-t)**2*p0[0]+2*(1-t)*t*p1[0]+t*t*p2[0],(1-t)**2*p0[1]+2*(1-t)*t*p1[1]+t*t*p2[1]) for t in np.linspace(0,1,n)]
# 1 the band around the upper left of the glass, from a little right of the top to the left side, where it rolls up in a curl
b=arc(17.7,11,-112)
cc=pol(21.3,-124)                                                     # middle of the curl
curl=[(cc[0]+rr*math.sin(math.radians(a)), cc[1]-rr*math.cos(math.radians(a))) for a,rr in zip(np.linspace(40,-330,26),np.linspace(3.9,1.2,26))]
stroke(b+curl, [2.35]*len(b)+list(np.linspace(2.0,1.15,len(curl))))
# 2 the thorn on top: grows out of the band, leans to the right and ends in a point; it is what the vat hangs from
th=bez((1.5,-17.4),(-0.2,-22.4),(5.2,-25.9),n=18)
stroke(th,list(2.45*(1-np.linspace(0,1,len(th)))**0.75+0.5))
# 3 the plate with the gem on the band, upper left
g=pol(18.9,-40)
pl=[(g[0]-1.2,g[1]+1.0),(g[0]+1.2,g[1]-1.0)]
stroke(pl,[3.3,3.3])
gx,gy=int(round(g[0]+CX-1)),int(round(g[1]+CY-1))
for dx,dy,k in((0,0,'G'),(1,0,'H'),(0,1,'g'),(1,1,'h')): canvas[gy+dy][gx+dx]=k
for dx,dy in((-1,0),(-1,1),(0,-1),(1,-1),(2,0),(2,1),(0,2),(1,2)):
    if canvas[gy+dy][gx+dx]!='.': canvas[gy+dy][gx+dx]='#'
# the rings of the glass, afresh
def ring(x,y):
    r=math.hypot(x-CX,y-CY)
    if 12.6<r<=13.55: return '#'
    if 13.55<r<=14.55:
        a=math.degrees(math.atan2(-(y-CY),x-CX))
        if 28<=a<=52: return 'W'
        if -60<=a<28 or 52<a<=75: return 'L'
        if 75<a<=150: return 'M'
        return 'D'
    if 14.55<r<=15.5: return '#'
    return None
for y in range(H):
    for x in range(W):
        r=math.hypot(x-CX,y-CY)
        if r<=12.6: canvas[y][x]='.'
        k=ring(x,y)
        if k and (canvas[y][x]=='.' or r<=14.55): canvas[y][x]=k
rows=[''.join(r) for r in canvas]
yy=[y for y in range(H) if rows[y].strip('.')]; xx=[x for x in range(W) if any(rows[y][x]!='.' for y in range(H))]
y0,y1,x0,x1=min(yy),max(yy),min(xx),max(xx)
rows=[r[x0:x1+1] for r in rows[y0:y1+1]]
V=json.load(open('vat.json'))
V.update(rows=rows,cx=CX-x0,cy=CY-y0,w=x1-x0+1,h=y1-y0+1)
json.dump(V,open(sys.argv[1] if len(sys.argv)>1 else 'vat45.json','w'),indent=0)
print(V['w'],V['h'],'centre',V['cx'],V['cy'])
for i,r in enumerate(rows): print('%2d %s'%(i,r))
