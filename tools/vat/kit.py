# A small kit for drawing the mana vat's holder afresh, part by part: every part gets its own dark line and its own light and shade
# (light from the upper left, like the bar's frame). Letters as in ManaVat.java: # line, W L M D d metal from white to darkest, g G h H gem.
import numpy as np, math, json
def sh(m,dy,dx):
    o=np.zeros_like(m); h,w=m.shape
    ys=slice(max(dy,0),h+min(dy,0)); yd=slice(max(-dy,0),h+min(-dy,0)); xs=slice(max(dx,0),w+min(dx,0)); xd=slice(max(-dx,0),w+min(-dx,0))
    o[ys,xs]=m[yd,xd]; return o
class Vat:
    RIN=12.6
    def __init__(s,w,h,cx,cy,rim=2,half=False,rin=None):
        # half: the middle of the glass lies BETWEEN pixels (cx, cy count pixel edges), so the vat has an even width, like the bar's round window it hangs under
        s.half=half; s.RIN=rin or s.RIN; o=.5 if half else 0
        s.w,s.h,s.cx,s.cy=w,h,cx,cy; s.k=np.full((h,w),'.',dtype='<U1'); yy,xx=np.mgrid[0:h,0:w]; s.dx=(xx+o-cx).astype(float); s.dy=(yy+o-cy).astype(float); s.d=np.hypot(s.dx,s.dy)
        r0=s.RIN+1; r1=r0+rim-.1; ring=(s.d>r0)&(s.d<=r1); s.outline(ring|(s.d<=r0)); s.k[(s.d>s.RIN)&(s.d<=r0)]='#'
        # a ring of gold is a bent tube: the light (upper left) sits on its OUTER edge where the ring faces the light, and on its INNER edge on the far side;
        # the dark sits right next to the light, which is what makes metal look like metal (gold help sheets)
        l=(-s.dx-s.dy)/np.maximum(s.d,1e-6)/math.sqrt(2); outer=ring&(s.d>r1-1.02) if rim>1 else ring
        tone=np.where(l>.9,'W',np.where(l>.35,'L',np.where(l>-.3,'M',np.where(l>-.9,'D','d'))))
        s.k[ring]=tone[ring]
        if rim>1:
            inner=ring&~outer; t2=np.where(l>.3,'D',np.where(l>-.35,'M',np.where(l>-.94,'L','W'))); s.k[inner]=t2[inner]
        s.rim=ring; s.r1=r1
    def outline(s,m):
        e=(sh(m,1,0)|sh(m,-1,0)|sh(m,0,1)|sh(m,0,-1))&~m; s.k[e]='#'
    def metal(s,m,spec=(),flat=None):
        m=m&np.ones_like(m); s.outline(m)
        lit=m&(~sh(m,1,0)|~sh(m,0,1)); dark=m&(~sh(m,-1,0)|~sh(m,0,-1))
        s.k[m]='M'; s.k[lit&~dark]='L'; s.k[dark&~lit]='D'; s.k[m&~sh(m,-1,0)&~sh(m,0,-1)&sh(m,1,0)&sh(m,0,1)]='d'
        if flat: s.k[m]=flat
        for x,y in spec:
            X,Y=(int(math.floor(x+s.cx)),int(math.floor(y+s.cy))) if s.half else (int(round(x+s.cx)),int(round(y+s.cy)))
            if 0<=Y<s.h and 0<=X<s.w and m[Y,X]: s.k[Y,X]='W'
        return m
    # ---- light and color by the help sheets (gold, sphere, glass and potion sheets): one light from the upper left, every shape lit as what it is ----
    LIGHT=(-.57,-.66,.49)
    def ball(s,x,y,r):
        """a small ball: brightest toward the light, dark on the far side, and on its far edge the cool light that comes back from the water (backlight)"""
        m=s.disc(x,y,r); s.outline(m); px,py=s.dx-x,s.dy-y; z=np.sqrt(np.maximum(0,r*r-px*px-py*py)); l=(px*s.LIGHT[0]+py*s.LIGHT[1]+z*s.LIGHT[2])/r
        t=np.where(l>.8,'W',np.where(l>.45,'L',np.where(l>0,'M',np.where(l>-.42,'D','B')))); s.k[m]=t[m]; return m
    def band(s,m,x0,x1):
        """a band round something (collar, neck): light and dark run across it in stripes like on a gold tube, the top row a step lighter, the bottom row a step darker"""
        s.outline(m); order='dDMLW'; u=(s.dx-x0)/max(1e-6,x1-x0)
        t=np.where(u<.1,'M',np.where(u<.2,'L',np.where(u<.32,'W',np.where(u<.45,'L',np.where(u<.62,'M','D')))))
        top=m&~sh(m,1,0); bot=m&~sh(m,-1,0)
        for y in range(s.h):
            for x in range(s.w):
                if not m[y,x]: continue
                c=t[y,x]
                i=order.index(c); i=min(4,i+1) if top[y,x] and not bot[y,x] else max(0,i-1) if bot[y,x] and not top[y,x] else i; c=order[i]
                if u[y,x]>.9 and bot[y,x]: c='B'                       # only the far lower corner catches the backlight
                s.k[y,x]=c
        return m
    def torus(s,x,y,r0,r1):
        """a small ring: the light sits where the ring faces it, the dark next to it, the backlight on the far edge"""
        m=s.ring(x,y,r0,r1); s.outline(m); px,py=s.dx-x,s.dy-y; d=np.maximum(np.hypot(px,py),1e-6); l=(-px-py)/d/math.sqrt(2)
        t=np.where(l>.85,'W',np.where(l>.3,'L',np.where(l>-.3,'M',np.where(l>-.93,'D','B')))); s.k[m]=t[m]; return m
    def relight_rim(s):
        """the rim of the glass again, with a short white light, the dark right next to the light, and the cool backlight on the far edge"""
        r1=s.r1; ring=s.rim; l=(-s.dx-s.dy)/np.maximum(s.d,1e-6)/math.sqrt(2); outer=ring&(s.d>r1-1.02)
        t=np.where(l>.985,'W',np.where(l>.42,'L',np.where(l>-.2,'M',np.where(l>-.72,'D',np.where(l>-.9,'d','B'))))); s.k[outer]=t[outer]
        inner=ring&~outer; t2=np.where(l>.72,'d',np.where(l>.3,'D',np.where(l>-.35,'M',np.where(l>-.985,'L','W')))); s.k[inner]=t2[inner]
        s.k[(s.d>s.RIN)&(s.d<=s.RIN+1)]='n'                # the line between rim and glass takes the color of the glass (colored outlines)
    def selout(s):
        """the dark line is softer where it runs along lit metal on the side of the light (colored outlines)"""
        K=s.k; out=K.copy()
        for y in range(s.h):
            for x in range(s.w):
                if K[y,x]!='#': continue
                r=K[y,x+1] if x+1<s.w else '.'; b=K[y+1,x] if y+1<s.h else '.'; l=K[y,x-1] if x>0 else '.'; t=K[y-1,x] if y>0 else '.'
                if (r in 'WL' and l=='.') or (b in 'WL' and t=='.'): out[y,x]='o'
        s.k=out
    def disc(s,x,y,r): return np.hypot(s.dx-x,s.dy-y)<=r
    def ring(s,x,y,r0,r1): q=np.hypot(s.dx-x,s.dy-y); return (q>r0)&(q<=r1)
    def box(s,x0,y0,x1,y1): return (s.dx>=x0)&(s.dx<=x1)&(s.dy>=y0)&(s.dy<=y1)
    def stroke(s,pts,steps=40):
        """a flowing band along a middle line: points (x, y, width), relative to the middle of the glass"""
        def cr(p0,p1,p2,p3,t): return tuple(.5*((2*p1[i])+(-p0[i]+p2[i])*t+(2*p0[i]-5*p1[i]+4*p2[i]-p3[i])*t*t+(-p0[i]+3*p1[i]-3*p2[i]+p3[i])*t**3) for i in range(3))
        m=np.zeros((s.h,s.w),bool); Q=[pts[0]]+list(pts)+[pts[-1]]
        for i in range(len(pts)-1):
            for k in range(steps+1):
                x,y,w=cr(Q[i],Q[i+1],Q[i+2],Q[i+3],k/steps); m|=np.hypot(s.dx-x,s.dy-y)<=w/2+.08
        return m
    def gem(s,x,y,rows):
        """rows of letters, placed with its upper left at x, y (relative to the middle); a dark line goes round it"""
        X,Y=int(x+s.cx),int(y+s.cy); m=np.zeros((s.h,s.w),bool)
        for j,r in enumerate(rows):
            for i,c in enumerate(r):
                if c!='.': m[Y+j,X+i]=True
        s.outline(m)
        for j,r in enumerate(rows):
            for i,c in enumerate(r):
                if c!='.': s.k[Y+j,X+i]=c
    def mirror(s,m): return m|m[:,::-1] if s.w==2*s.cx+1 else m
    def crop(s):
        ys=[y for y in range(s.h) if (s.k[y]!='.').any()]; xs=[x for x in range(s.w) if (s.k[:,x]!='.').any()]
        y0,y1,x0,x1=min(ys),max(ys),min(xs),max(xs); s.k=s.k[y0:y1+1,x0:x1+1]; s.cx-=x0; s.cy-=y0; s.h,s.w=s.k.shape
    def save(s,path,hook=None):
        s.crop(); V=json.load(open('vat.json')); V.update(rows=[''.join(r) for r in s.k],w=s.w,h=s.h,cx=int(s.cx),cy=int(s.cy),rin=s.RIN,hook=(int(s.cx) if s.half else int(s.cx)+1) if hook is None else hook,shine=[-7,-8],glow=1,half=1 if s.half else 0,look=getattr(s,'look',1))
        json.dump(V,open(path,'w'),indent=0); return V
