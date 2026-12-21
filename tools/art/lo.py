"""Themes, bars, boss bar, book, liquids and star, drawn pixel by pixel at interface size and doubled at the end."""
import sys; sys.path.insert(0,'/home/claude/art3')
import themes as T_
from themes import *
from relief import dbl,ramp,half_letters
THEMES=T_.THEMES; X_=T_.X_
class P:                                                   # small canvas in interface pixels
    def __init__(s,w,h): s.w,s.h=w,h; s.a=np.zeros((h,w,4))
    def p(s,x,y,c,al=255):
        if 0<=x<s.w and 0<=y<s.h: s.a[y,x,:3]=c; s.a[y,x,3]=al
    def r(s,x,y,w,h,c,al=255): [s.p(i,j,c,al) for j in range(y,y+h) for i in range(x,x+w)]
    def up(s): o=C(s.w*2,s.h*2); o.a=dbl(s.a); return o
    def art(s,rows,pal,x,y,mx=False):
        for j,r in enumerate(rows):
            for i,ch in enumerate(r[::-1] if mx else r):
                if ch!='.': s.p(x+i,y+j,pal[ch])
def pal(name):
    t=THEMES[name]; met,kind,gem=X_[name]; cold=kind in('gem','ice'); f=ramp(t['fr'],cold); m=ramp(H(met),cold); g=ramp(H(gem)); O=t['fd']*.5+SH*.25
    d={str(i):f[i] for i in range(5)}; d.update(O=O,m=m[2],M=m[3],W=m[4],k=m[1],K=m[0],g=g[2],G=g[4],q=g[1],n=H('5fae48'),N=H('b4ec84'),p=H('ff9ec4'),y=H('ffe27a'),w=H('ffffff')); d['kind']=kind; d['t']=t; return d
MOT=dict(bark=["221222212232","112111121211"],wood=["22nN22222pp2","1122nN211pp1"],vine=["33nN3333NN33","2233nN22yN22"],gold=["3232323232Gg","1212121212gq"],gem=["234432112344","344321123443"],ice=["wwwwwwwwwwww","344323443234"],leather=["222MMM222MMM","111111111111"],rope=["134113411341","341134113411"],hex=["331133113311","113311331133"],lava=["22gG22222gg2","112gG1111111"],stars=["22222M222222","1w1111111111"],scale=["321321321321","132132132132"],ivory=["44M444M444M4","3M3M3M3M3M3M"])
def ringd(w,h,cut=2):
    y,x=np.mgrid[0:h,0:w]; dx,dy=np.minimum(x,w-1-x),np.minimum(y,h-1-y); d=np.minimum(dx,dy); return np.where(dx+dy<cut,-1,d),dx,dy
def inn_(d): return mix(d['t']['inn'],d['t']['in2'],.5)
def frame(name):
    q=pal(name); o=P(48,48); d,dx,dy=ringd(48,48); m=MOT[q['kind']]; bg=inn_(q); li=name=='storybook'
    for y in range(48):
        for x in range(48):
            D=d[y,x]; hor=dy[y,x]<=dx[y,x]; lit=(y<24 and hor) or (x<24 and not hor); u=((x if hor else y)-12)%12
            if D<0: continue
            c=q['O'] if D in(0,5) else q['W' if lit else 'm'] if D==1 else q[m[(D-2) if lit else (3-D)][u]] if D<4 else q['k' if lit else 'M'] if D==4 else mix(bg,q['O'],.4) if D==6 and lit else bg
            o.p(x,y,c,255 if D<6 or li else 246)
    return o.up()
def rrect(o,x0,y0,w,h,rings,fill,q,cut=2,al=255):
    d,dx,dy=ringd(w,h,cut)
    for y in range(h):
        for x in range(w):
            D=d[y,x]
            if D<0: continue
            if dx[y,x]+dy[y,x]==cut and cut>1: D=0
            hor=dy[y,x]<=dx[y,x]; lit=(y<h/2 and hor) or (x<w/2 and not hor); r=rings[D] if D<len(rings) else None
            o.p(x0+x,y0+y,(r[0] if lit else r[1]) if r else fill(x,y),255 if r else al)
def slot(name,sel,n):
    q=pal(name); t=q['t']; n//=2; o=P(n,n); li=name=='storybook'; e=ramp(t['sel'] if sel else mix(t['edge'],t['fr'],.5),q['kind'] in('gem','ice')); base=mix(t['in2'],t['fr'],.16) if not li else mix(t['slot'],W,.45); base=mix(mix(base,W,.12),t['sel'],.18) if sel else base
    rrect(o,0,0,n,n,[(q['O'],)*2,(e[3],e[2]),(mix(base,q['O'],.55),mix(base,W,.08))],lambda x,y:mix(base,W,.07) if y>n*.62 else base,q)
    if sel:
        for a,b in((0,0),(n-4,0),(0,n-4),(n-4,n-4)): o.art([".OO.","OGgO","OgqO",".OO."],q,a,b)
    else:
        for a,b in((1,1),(n-2,1),(1,n-2),(n-2,n-2)): o.p(a,b,q['M'])
        for a,b in((2,1),(1,2),(n-3,1),(n-2,2),(1,n-3),(2,n-2),(n-2,n-3),(n-3,n-2)): o.p(a,b,q['M'])
    return o.up()
def soft(name):
    q=pal(name); o=P(24,24); bg=inn_(q); li=name=='storybook'; rrect(o,0,0,24,24,[(q['O'],)*2,(q['3'],q['1']),(q['O'],mix(bg,q['O'],.5))],lambda x,y:bg,q,al=252 if li else 238)
    for a,b in((0,0),(20,0),(0,20),(20,20)): o.art([".OO.","OWMO","OMkO",".OO."],q,a,b)
    return o.up()
def button(name,hover):
    q=pal(name); t=q['t']; w,h=24,20; o=P(w,h); li=name=='storybook'; b=mix(t['btn'],t['fr'],.30 if not li else .05); b=mix(b,W if not li else t['fl'],.16) if hover else b; r=ramp(b); e=ramp(t['sel'] if hover else mix(t['fr'],H(X_[name][0]),.35)); hi,lo_=mix(b,r[3],.55),mix(b,r[1],.55); ln=mix(b,r[1],.28); kd=q['kind']
    def f(x,y):
        if y==2: return hi
        if y==h-3: return lo_
        u=x-4
        if kd in('gem','ice'): return mix(b,r[3],.22) if (u+y)%16<5 else b
        if kd in('wood','bark','vine','stars','leather','ivory','rope'): return ln if (y==6 and u%16 in range(2,11)) or (y==11 and u%16 in(12,13,14,15,0,1,2,3)) or (y==15 and u%16 in range(5,12)) else b
        if kd=='hex': return ln if (y in(6,12) and u%8 in(1,2,3,4)) or (y in(7,8,10,11) and u%8 in((0,5) if y in(7,11) else (0,5))) else b
        if kd=='scale': return ln if (y%4==2 and (u+(y//4)*4)%8 in(2,3,4)) else b
        return ln if (u+y)%8==0 else b
    rrect(o,0,0,w,h,[(q['O'],)*2,(e[3],e[1])],f,q)
    for a,c in((1,1),(w-2,1),(1,h-2),(w-2,h-2)): o.p(a,c,q['M'])
    return o.up()
def plate(name):
    """title sign: one solid piece with pointed ends and a stud in each, like the bars; wood shows its grain"""
    q=pal(name); t=q['t']; o=P(32,16); b=t['fr'] if name not in('frost','superior') else mix(t['fr'],W,.1); r=ramp(b); kd=q['kind']; li=name=='storybook'
    m=np.zeros((16,32),bool)
    for y in range(1,15):
        e=int(round(max(0,abs(y-7.5)-1.5)*.62)); m[y,e:32-e]=True
    d=edt(np.pad(m,1))[1:-1,1:-1]
    for y in range(16):
        for x in range(32):
            if not m[y,x]: continue
            D=d[y,x]; ln=False; u=(x-10)%12
            if kd in('bark','wood','vine','stars','leather','ivory'): ln=(y==5 and u in range(1,8)) or (y==8 and (u>8 or u<2)) or (y==11 and u in range(3,10))
            c=q['O'] if D<=1 else (q['W'] if y<8 else q['m']) if D<=2 else mix(b,r[3],.35) if y==3 else mix(b,r[1],.55) if y>=12 else mix(b,r[1],.34) if ln else b
            o.p(x,y,c)
    for x in(3,25): o.art([".OO.","OGgO","OgqO",".OO."],q,x,6)
    return o.up()
def medal(name,n,hole='20162a'):
    q=pal(name); n//=2; o=P(n,n); R=n/2; y,x=np.mgrid[0:n,0:n]; r=np.hypot(x+.5-R,y+.5-R); a=np.arctan2(y+.5-R,x+.5-R); L=-np.sin(a+math.pi/4); b=2 if n<24 else 4
    for j in range(n):
        for i in range(n):
            k=R-r[j,i]
            if k<0: continue
            l=L[j,i]
            if k<1: c=q['O']
            elif k<2: c=q['4' if l>.55 else '3' if l>-.3 else '2']
            elif k<b: c=q['2' if l>0 else '1'] if int((a[j,i]+math.pi)*8/math.pi)%2 else q['3' if l>0 else '2']
            elif n>=24 and k<b+1: c=q['k' if l>0 else 'M']
            elif k<b+(2 if n>=24 else 1): c=q['O']
            else: c=mix(H(hole),q['2'],.12) if j>n*.55 else H(hole)
            o.p(i,j,c)
    h=n//2
    for a_,b_ in((h-2,0),(h-2,n-4),(0,h-2),(n-4,h-2)): o.art([".OO.","OGgO","OgqO",".OO."],q,a_,b_)
    return o.up()
def emb(name,n):  r,p=T_.emblem(name,n); return sculpt(r,p,.1,cold=X_[name][1] in('gem','ice'))
def barframe(name):
    q=pal(name); o=P(54,20); m=MOT[q['kind']]
    for y in range(20):
        for x in range(42):
            ox=max(8-x,x-29,0); oy=max(5-y,y-14,0); d=max(ox,oy)
            if d==0 or d>4 or (ox>0 and oy>0 and ox+oy>6): continue
            up=y<10 or x<8 and y<10; c=q['O'] if d in(1,4) or (ox>0 and oy>0 and ox+oy>5) else q['W' if up else 'm'] if d==3 else q[m[0 if up else 1][(x-20)%8 if q['kind'] in('rope','gem','ice','hex') else (x-20)%12]] if False else q['2' if up else '1']
            o.p(x,y,c)
    for x in range(20,28):                                 # one small mark per 8 pixels
        for y,k in((2,0),(17,1)):
            if x-20 in(3,4): o.p(x,y,q['g' if x-20==3 else 'q'] if q['kind'] not in('wood','vine') else q['N' if x-20==3 else 'n'])
    A=o.up(); A.paste(medal(name,40),62,0); e=emb(name,18); A.paste(e,0,10); 
    M_=A.a; M_[10:30,16:60]=0; return A
def boss(name):
    q=pal(name); A=C(208,64); A.paste(medal(name,52,'2a1220'),0,4); o=P(40,20); w=40
    for y in range(20):
        for x in range(w):
            k=abs(y-9.5); lim=28+ (9.5-k)*1.0
            if x>lim+1: continue
            edge=x>lim or y in(0,19); hole=5<=y<15 and x<27
            if hole: continue
            up=y<10; c=q['O'] if edge or (5<=y<15 and x==27) or y in(4,15) and x<28 else q['W' if up else 'm'] if y in(1,18) or x>lim-1 else q['3' if up else '1'] if y in(2,17) and x<28 else q['2']
            o.p(x,y,c)
    for x in(3,4,11,12,19,20): [o.p(x,y,q['g' if x%2 else 'q'] if q['kind'] not in('wood','vine') else q['N' if x%2 else 'n']) for y in(2,17)]
    o.art(["..O..",".OGO.","OGggO",".OqO.","..O.."],q,29,7); u=o.up(); L=C(40,40); L.a=u.a[:,40:][:,::-1].copy(); Mi=C(32,40); Mi.a=u.a[:,8:40].copy(); A.paste(L,56,2); A.paste(Mi,100,2)
    k=P(7,16); k.art(["OOOOO..","OWWMO..",".OWkO..",".OWkO..",".OWkOO.",".OWkMO.","OGgkMkO","OGgqMMO","OgqqMkO",".OWkMO.",".OWkOO.",".OWkO..",".OWkO..",".OWkO..","OMMkO..","OOOOO.."],q,0,0); k.a=k.a[:,::-1].copy(); A.paste(k.up(),136,6)
    t=P(24,16); cl=mix(q['O'],q['2'],.28)
    for y in range(16):
        s=(15-y)//2; 
        for x in range(s,24-s): d=min(x-s,23-s-x); t.p(x,y,q['O'] if d==0 or y==0 else q['W'] if y==1 else q['M' if x<12 else 'm'] if d==1 else cl)
    A.paste(t.up(),152,4); return A
MARKS=True
def facets(x,y,deep=8):                                  # light through crystal; also works above and below the bar, for the round window
    st=['ff8fd2','c78bff','8a8cff','62b8ff','62ecea','8fd0ff','b08cff','f08cf0']; u=(x+y*.8)%64; n=int(u//8)%8; v=u%8; yy=y%10; up=yy<9.5-v*1.25; b=mix(H(st[n]),H(st[(n+1)%8]),.0 if up else .5)
    c=mix(b,W,.34) if up and yy<6 else b if up else mix(b,H('4a2aa8'),.34)
    if y>=deep: c=mix(c,H('3a1c8c'),.38)
    if y==1 and deep==8: c=mix(c,W,.55)
    if int(abs(yy-(9.5-v*1.25))*2)==0 and 1<yy<8: c=mix(b,W,.7)
    return c
def fills():
    """13 + 1 liquids, 64 x 10 each: calm light on top, dark foot, and a few big marks"""
    col=dict(r=('8e1433','c42242','e63a55','ff7c88'),e=('7a1a1a','b8301a','e2561c','ffa53a'),h=('a85e0c','d88a14','f4b52a','ffe27a'),b=('a83a78','d85a98','f57fb4','ffc0da'),s=('2e1a80','5a34c4','8a5cf0','c4a0ff'),p=None,w=('1a3ca0','2a62d0','4a90f4','96ccff'),t=('0c5a78','1488a0','2ab8c0','9af0e4'),f=('3c78b8','6aaee0','a4dcf8','ffffff'),m=('1a1e60','30389c','4c58cc','8a98f0'),v=('341880','5c2cc0','8648ee','c49cff'),c=('140c48','2c1f90','5432b8','a85ad8'),d=('220a16','40101e','5c1a28','843444'),g=('2c6a24','459a30','68c040','b4f078')); out=[]; rb=['e8435a','f0782a','f2bd2e','8fce4a','3fc28a','38bcd0','3f8df0','7a6bf0','b85fe0','f06ab0']
    for key in 'rehbspwtfmvcdg':
        o=P(64,10); C_=col[key]
        for x in range(64):
            if C_ is None: f=x/64*10; i=int(f)%10; b_=H(rb[i]); q=ramp(b_); c4=(q[1],mix(b_,q[1],.4),b_,q[3])
            else: c4=[H(z) for z in C_]
            wv=round(1.1*math.sin(x*TAU_/64*2)+.6*math.sin(x*TAU_/64*3+1))
            for y in range(10): o.p(x,y,c4[3] if y==1 else c4[2] if y<5+wv else c4[1] if y<8 else c4[0]); 
            o.p(x,0,mix(c4[3],c4[2],.45))
        A_=(lambda *z:None) if not MARKS else lambda rows,pl,xs,y: [o.art(rows,{k:H(z) for k,z in pl.items()},x if x+len(rows[0])<=64 else x-64,y) or (o.art(rows,{k:H(z) for k,z in pl.items()},x-64,y) if x+len(rows[0])>64 else None) for x in xs]
        if key in 'rwg': A_([".a.","a.a",".a."],dict(a=mixh(C_[3],'ffffff',.3)),(8,40),3); A_(["a"],dict(a='ffffff'),(23,55),4); A_(["aa","aa"],dict(a=C_[3]),(30,),5)
        if key=='e': A_(["..a...",".aba..","abbcba",".abba.","..a..."],dict(a='ffa53a',b='ffd860',c='fff6c0'),(5,27,48),3); A_(["ab.",".ab"],dict(a='ffa53a',b='ffd860'),(17,40),6)
        if key=='h': A_([".aa.","a..a","a..a",".aa."],dict(a='b8700e'),range(2,64,8),3); A_(["aa.","aa.","a.."],dict(a='fff0a8'),(12,45),1)
        if key=='b': A_([".a.a.","aabaa",".bcb.","aabaa",".a.a."],dict(a='ffe6f0',b='ffc2da',c='ffd84a'),(7,39),3); A_(["ab","b."],dict(a='ffe6f0',b='ffc2da'),(22,28,54),4)
        if key in 'sc': A_(["..a..","..a..","aabaa","..a..","..a.."],dict(a='f4e6ff' if key!='p' else 'ffffff',b='ffffff'),(9,41),3); A_(["a"],dict(a='ffffff'),(3,20,26,33,52,58),5 if key!='c' else 4)
        if key=='p':                                    # light through crystal: slanted facets, soft hues that run into each other
            for x in range(64):
                for y in range(10): o.p(x,y,facets(x,y))
            A_(["..a..",".bab.","aaaaa",".bab.","..a.."],dict(a='ffffff',b='ffe9fb'),(12,44),3); A_(["a"],dict(a='ffffff'),(3,25,34,57),6)
        if key=='c': A_([".aab.","abbcb",".cc.."],dict(a='ff9ade',b='d066e0',c='8a48d0'),(18,50),5)
        if key=='t': A_(["..aaa...",".ab.ba..","ab...b.a","........"],dict(a='e8fffa',b='9af0e4'),range(0,64,16),3)
        if key=='f': A_(["a.a.a",".aaa.","aabaa",".aaa.","a.a.a"],dict(a='ffffff',b='6ab4e8'),(8,40),3); A_(["a"],dict(a='ffffff'),(24,30,56),5)
        if key=='m': A_([".aa","ab.","ab.","ab.",".aa"],dict(a='fff0b8',b='e8c070'),(8,40),3); A_(["a"],dict(a='fff3c4'),(20,28,53,60),4)
        if key=='v': A_([".aa","ab.","aaa",".b.","b.."],dict(a='fff6a0',b='ffd23e'),(7,29,49),3)
        if key=='d': A_(["a..",".a.",".aa","..a"],dict(a='14060c'),(6,26,45),3)
        out.append(o)
    return out
TAU_=2*math.pi
def liquids():
    o=P(512,140)
    for i,f in enumerate(fills()): o.a[i*10:i*10+10]=np.tile(f.a,(1,8,1))
    return o.up()
def star():
    n=40; mid=n/2; y,x=np.mgrid[0:n,0:n]; x=x+.5; y=y+.5; R_=18.6
    def petal(s,a): return (a<=1)&(s<=np.where(a<=.36,.36,.43*(1-np.clip((a-.36)/.64,0,1)**1.7)))
    ins=lambda k:petal(np.abs(x-mid)/R_/k,np.abs(y-mid)/R_/k)|petal(np.abs(y-mid)/R_/k,np.abs(x-mid)/R_/k)
    m=ins(1); d=edt(np.pad(m,1))[1:-1,1:-1]; S=C(400,400); q=dict(O=H('10181f'),a=H('d8b04a'),b=H('6fd0d6'),c=W,e=H('ff7fb4'))
    for f in range(25):
        k=f/24; g=ins(max(k,.001))&(d>2.5) if f else np.zeros_like(m); o=P(n,n); ge=edt(np.pad(g,1))[1:-1,1:-1]
        for j in range(n):
            for i in range(n):
                if not m[j,i]: continue
                dx,dy=i+.5-mid,j+.5-mid; lit=(dx<0) if abs(dy)>abs(dx) else (dy<0); up=dx+dy<0
                c=q['O'] if d[j,i]<=1 else mix(H('7ab8bc'),H('ffe48a'),k) if d[j,i]<=2 and up else mix(H('3f7c84'),H('c8942e'),k) if d[j,i]<=2 else (H('f8ffd0') if ge[j,i]<=1 and f<24 else H('b0ec5c') if lit else H('6cba38')) if g[j,i] else H('2e2438') if lit else H('231b2c')
                o.p(i,j,c)
        for a,b in((18,0),(18,36),(0,18),(36,18)): o.art([".OO.","OcaO","OabO" if f<24 else "OaeO",".OO."],q,a,b)
        S.paste(o.up(),f%5*80,f//5*80)
    return S
# ---- quest book
PA,PB,PC,PD=H('f3e3c0'),H('e6cfa2'),H('cfae7c'),H('a97f55')
def paper(name,right):
    o=P(48,48); ink=mix(PC,mix(THEMES[name]['fr'],H('8a5a40'),.45),.3)
    for y in range(48):
        for x in range(48):
            sp=x if right else 47-x; ou=47-sp; d=min(ou,y,43-y); u,v=x%24,y%24; c=PA
            if (u,v) in((5,7),(6,7),(5,8),(16,18),(17,18),(17,19)): c=mix(PA,PB,.6)
            if d==0: c=PC
            elif d==1: c=PB
            if (d==4 and sp>12) or (d>4 and min(y,43-y)==4): c=mix(PA,ink,.7)
            if sp<8 and y<44: c=mix(c,H('6a4334'),(.55,.40,.30,.22,.15,.11,.07,.04)[sp])
            if y>=44: c=(PC,PB,PD,PB)[y-44]
            o.p(x,y,c)
    for a,b in((6,6),(6,35)):
        rows=["iii","i.i","ii."] if b==6 else ["ii.","i.i","iii"]; X=a if not right else 47-a-2; o.art(rows,dict(i=ink),X,b,mx=right)
    return o.up()
def cover(name):
    q=pal(name); t=q['t']; base=mix(t['fr'],t['fd'],.42) if name!='storybook' else H('8f3f34'); r=ramp(base); o=P(48,48); d,dx,dy=ringd(48,48,3)
    for y in range(48):
        for x in range(48):
            D=d[y,x]
            if D<0: continue
            up=(y<24 and dy[y,x]<=dx[y,x]) or (x<24 and dx[y,x]<dy[y,x]); s=dx[y,x]+dy[y,x]
            c=q['O'] if D==0 or s==3 else r[3] if D==1 and up else r[1] if D==1 else q['m'] if D==3 and (x+y)%6<3 else base
            if s<14 and D>0: c=q['O'] if s==13 else q['W'] if D==1 and up else q['k'] if s==12 else q['M'] if s<8 else q['m']
            o.p(x,y,c)
    for a,b in((3,3),(41,3),(3,41),(41,41)): o.art([".OO.","OGgO","OgqO",".OO."],q,a,b)
    return o.up()
def tab(name,on):
    q=pal(name); t=q['t']; b=mix(t['fr'],H('c98a5a'),.25) if on else mix(mix(t['fr'],t['fd'],.35),H('8a5a40'),.2); r=ramp(b); o=P(24,20); top=0 if on else 3
    for y in range(top,20):
        for x in range(24):
            dx=min(x,23-x); dy=y-top
            if dx+dy<3: continue
            ed=dx==0 or dy==0 or dx+dy==3; c=q['O'] if ed else (q['W'] if on else q['m']) if dy==1 or dx+dy==4 else (q['M'] if x<12 else q['k']) if dx==1 else mix(b,r[3],.4) if dy==2 else b if on or y<17 else mix(b,q['O'],.35)
            o.p(x,y,c)
    return o.up()
def flag(col):
    o=P(26,17); r=ramp(H(col)); O=mix(H(col)*.25,SH,.35)
    for y in range(1,16):
        e=25-max(0,4-abs(y-8)//1) if abs(y-8)<4 else 25
        for x in range(e+1): ed=y in(1,15) or x==e; o.p(x,y,O if ed else r[1] if x<3 else r[3] if y==2 else r[1] if y==14 else mix(H(col),H('ffe6a0'),.5) if y in(4,12) else H(col))
    return o.up()
def strip(hot,sel):
    o=P(24,20); b=mix(PB,PC,.30); b=mix(b,W,.35) if hot else b; ink=H('d2553f') if sel else mix(PC,PD,.5)
    for y in range(20):
        for x in range(24):
            dx,dy=min(x,23-x),min(y,19-y)
            if dx+dy<1: continue
            c=ink if dx==0 or dy==0 else mix(b,W,.4) if y==1 else mix(b,PD,.25) if y==18 else b
            if sel and dx+dy<5 and not(dx==0 or dy==0): c=H('f0785a') if dx+dy<4 else H('b83a2a')
            o.p(x,y,c)
    return o.up()
def banner(name):
    q=pal(name); b=mix(THEMES[name]['fr'],H('b8483c'),.15); r=ramp(b); o=P(32,14); L=(2,1,0,0,1,1,2,1,0,0,1,1,0,1)
    for y in range(1,13):
        for x in range(L[y],32-L[13-y]): o.p(x,y,q['O'] if y in(1,12) else q['m'] if y==2 else q['k'] if y==11 else mix(b,r[3],.3) if y==3 else mix(b,r[1],.35) if y>8 else b)
    return o.up()
def seal(name):
    o=P(64,24); ink=mix(PC,mix(THEMES[name]['fr'],H('8a5a40'),.4),.6)
    for s in(0,1):
        X=(lambda x:63-x) if s else (lambda x:x); [o.p(X(x),12,ink) for x in range(2,20)]
        for cx,r in((7,3),(14,2)): [o.p(X(cx+a),12+b,ink if abs(a)+abs(b)==r else PA) for a in range(-r,r+1) for b in range(-r,r+1) if abs(a)+abs(b)<=r]
    A=o.up(); A.paste(medal(name,48,'ecd7ac'),40,0); return A
def tipframes():
    o=P(128,32); g=[np.full(3,float(v)) for v in(22,86,140,196,248)]
    for i in range(4):
        d,dx,dy=ringd(32,32,2); th=(3,4,5,5)[i]
        for y in range(32):
            for x in range(32):
                D=d[y,x]
                if D<0 or D>=th: continue
                if dx[y,x]+dy[y,x]==2: D=0
                hor=dy[y,x]<=dx[y,x]; up=(y<16 and hor) or (x<16 and not hor); u=((x if hor else y)-10)%12
                c=g[0] if D in(0,th-1) else g[4 if up else 2] if D==1 else (g[1 if up else 3] if i==1 else (g[3] if (u+D)%4<2 else g[1]) if i==2 else (g[4] if u in(5,6) and D==2 else g[2] if u in(4,5,6,7) else g[1] if D==2 else g[2 if up else 3]))
                o.p(i*32+x,y,c)
    return o.up()
MINI=dict(CHECK=[".........",".......OO","......OaO",".OO..OaO.","OaaOOaO..",".OaabO...","..ObO....","...O.....","........."],LOCK=["..OOOO..",".OccccO.",".Oc..cO.","OOOOOOOO","OyyyyyxO","OyyOOyxO","OyyOOyxO","OxxxxxxO","OOOOOOOO"],MENU=["....O....","...OyO...","...OyO...","OOOOyOOOO","OyyywyyxO",".OyyyyxO.",".OyyOyxO.","OyxO.OxxO","OOO...OOO"],CLOSE=["OOO...OOO","OrrO.OrRO",".OrrOrRO.","..OrrRO..","..OrrRO..",".OrrRrRO.","OrrO.OrRO","OOO...OOO","........."],QUESTS=[".OOOOOOO.","OPppppppO","OPppyppPO","OPpywypPO","OPppyppPO","OPppppppO","OPPPPPPPO","OcccccccO",".OOOOOOO."],RECIPES=["OOOO.OOOO","OcccOcccO","OcdcOcdcO","OcccOcccO","OcdcOcdcO","OcccOcccO","OccdOdccO",".OOdddOO.","...OOO..."],TRAVEL=["..OOOOO..",".OyyyyyO.","OycccrcyO","OyccrrcyO","OycOOOcyO","OycbbccyO","OycbcccyO",".OxxxxxO.","..OOOOO.."],CHARACTER=["..OOOOO..",".OdddddO.",".OdsssdO.",".OsOsOsO.",".OsssssO.","OObbbbbOO","OsbbbbbsO","OsbbbbbsO","OOOOOOOOO"])
MINI['FLOWER']=['..OO.OO..','.OffOffO.','OfFfOfFfO','OfffyfffO','.OOyYyOO.','OfffyfffO','OfFfOfFfO','.OffOffO.','..OO.OO..']
MP={k:H(v) for k,v in dict(O='1e1420',a='8ee05a',b='4a9a34',c='fbeedd',y='ffd24a',x='c88a1e',w='ffffff',f='ff8dbb',F='ffc6dc',Y='ffb02e',r='ff6a5a',R='b82a34',P='b5486f',p='e87aac',d='8a5a34',s='e8bc92').items()}; MP2=dict(MP,b=H('4a8ff0'))
def minis():
    o=P(90,10)
    for i,(k,r) in enumerate(MINI.items()): o.art(r,MP2 if k in('TRAVEL','CHARACTER') else MP,i*10+(9-len(r[0]))//2,0)
    return o.up()
for f_ in('frame','slot','soft','button','plate','medal','barframe','boss'): setattr(T_,f_,globals()[f_])
if __name__=='__main__':
    for n in THEMES:
        a=T_.atlas(n).img(); a.save(f'out/{n}.png')
        B=C(256,256); B.paste(cover(n),0,0); B.paste(paper(n,False),96,0); B.paste(paper(n,True),0,96); B.paste(tab(n,False),124,96); B.paste(tab(n,True),172,96); B.paste(strip(0,0),124,140); B.paste(strip(1,0),172,140); B.paste(strip(1,1),124,180); [B.paste(flag(c),i*52,222) for i,c in enumerate(('c23a3a','3a78c4','5a9a3a','8a45a8'))]; B.paste(banner(n),192,8); B.img().save(f'out/book_{n}.png')
    S=C(256,336); [S.paste(seal(n),i%2*128,i//2*48) for i,n in enumerate(THEMES)]; S.img().save('out/seals.png'); tipframes().img().save('out/tipframe.png'); liquids().img().save('out/liquids.png'); star().img().save('out/star.png'); minis().img().save('out/minis.png')
    # hearts, drops, small ones, emblems
    from vitals import *; import vitals as V; src=open('sheet.py').read(); g={}; exec(src.split("if __name__")[0],g); A=C(512,512)
    for j,(L,m) in enumerate(((V.HEARTS,V.HM),(V.DROPS,V.DM))):
        for i,o in enumerate([f() for f in L]+[V.dead(m)]): A.paste(o,128+i*32,j*32)
    for i,o in enumerate(g['minis']()): A.paste(o,128+i%8*20,64+i//8*20)
    for i,(k,(f,p)) in enumerate(g['EMB'].items()): A.paste(sculpt(draw(30,28,f),{a:H(b) for a,b in p.items()},.1),128+i%8*32,112)
    A.img().save('out/vitals.png')
    ns=list(THEMES); im=Image.new('RGB',(4*304,3*216),'#5f86bd'); LQ=Image.open('out/liquids.png'); VT=Image.open('out/vitals.png')
    for i,n in enumerate(['blossom','gold','crystal','storybook','ocean','amethyst','honey','ember','night','dragon','superior','meadow']):
        a=Image.open(f'out/{n}.png'); c=Image.new('RGBA',(300,212)); c.alpha_composite(nine(a,290,150,0,0,96,96,24),(5,56)); [c.alpha_composite(a.crop((j*32,144,j*32+32,176)),xy) for j,xy in enumerate(((3,54),(265,54),(3,176),(265,176)))]; c.alpha_composite(a.crop((128,144,192,168)),(118,190)); c.alpha_composite(nine(a,150,32,192,48,64,32,20),(75,46))
        for k in range(5): c.alpha_composite(a.crop((132,0,176,44) if k!=1 else (176,0,220,44)),(28+k*49,84))
        c.alpha_composite(nine(a,118,34,96,48,48,40,8),(28,138)); c.alpha_composite(nine(a,118,34,144,48,48,40,8),(152,138)); c.alpha_composite(LQ.crop((0,(i%12)*20,170,(i%12)*20+20)),(24,12)); b=a.crop((0,96,108,136)); c.alpha_composite(b.crop((0,0,40,40)),(8,2)); [c.alpha_composite(b.crop((40,0,56,40)),(48+16*z,2)) for z in range(9)]; c.alpha_composite(b.crop((56,0,108,40)),(192,2)); c.alpha_composite(VT.crop((128+i%6*32,i//6*32,160+i%6*32,i//6*32+32)),(202,8 if i<6 else 6)); im.paste(c,(i%4*304,i//4*216),c)
    im.resize((1824,972),0).save('/home/claude/n3.png'); im.crop((0,0,608,216)).resize((1824,648),0).save('/home/claude/n3a.png')
