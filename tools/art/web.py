"""Website pictures in the same big pixels: every file is drawn at 1x and doubled, the page shows it at 2 screen pixels per drawn pixel."""
import sys; sys.path.insert(0,'/home/claude/art3')
import onepiece
from onepiece import *
O_='/home/claude/web3/skin'
def wbtn(name,hover):
    """clean button: stepped corners, light edge on top, dark foot, no pattern (so it can be any width)"""
    q=pal(name); t=q['t']; w,h=24,20; o=P(w,h); li=name=='storybook'; b=mix(t['btn'],t['fr'],.30 if not li else .05); b=mix(b,W if not li else t['fl'],.18) if hover else b; r=ramp(b); e=ramp(t['sel'] if hover else mix(t['fr'],H(X_[name][0]),.35))
    d,dx,dy=ringd(w,h,3)
    for y in range(h):
        for x in range(w):
            D=d[y,x]; s=dx[y,x]+dy[y,x]
            if D<0: continue
            c=q['O'] if D==0 or s==3 else (e[3] if y<h/2 else e[1]) if D==1 or s==4 else mix(b,r[3],.6) if y==2 else mix(b,r[1],.75) if y>=h-4 and D>=2 else b
            o.p(x,y,c)
    return o
def wring(name,n,r0,r1,lit,gems):
    q=pal(name); o=P(n,n); c0=n/2; dk=0 if lit else .45
    for y in range(n):
        for x in range(n):
            dx,dy=x+.5-c0,y+.5-c0; r=math.hypot(dx,dy)
            if r>r1 or r<r0: continue
            l=-(dx*.52+dy*.66)*-1/max(r,1); l=(-(dx*.6+dy*.75))/max(r,1); k=r1-r
            c=q['O'] if k<1 or r-r0<1 else mix((q['W'] if l>.45 else q['M'] if l>-.3 else q['m']) if k<2 else (q['3'] if l>.2 else q['2'] if l>-.4 else q['1']),K,dk)
            o.p(x,y,c)
    if gems:
        g={k:(mix(v,K,dk) if k in'GgqMk' else v) for k,v in q.items() if k not in('kind','t')}; m=int(c0-3); G=["..OO..",".OGGO.","OGggqO","OgggqO",".OgqO.","..OO.."]
        for X,Y in((m,int(c0-r1-1)),(m,int(c0+r1-5)),(int(c0-r1-1),m),(int(c0+r1-5),m)): o.art(G,g,X,Y)
    return o
def wplank(name):
    t=THEMES[name]; q=pal(name); b=mix(t['fd'],t['fr'],.32) if name!='storybook' else mix(t['fr'],t['fd'],.25); r=ramp(b); o=P(96,48)
    for y in range(48):
        for x in range(96):
            ry=y%16; j=(x+(y//16)*37)%96; c=q['O'] if ry==15 or j==0 else mix(b,r[3],.45) if ry==0 else mix(b,r[1],.5) if ry==14 else b
            if 0<ry<14 and ((ry==5 and 12<j<34) or (ry==9 and 40<j<70) or (ry==4 and 74<j<88) or (ry==11 and 5<j<20)): c=mix(b,r[1],.30)
            o.p(x,y,c)
    return o
for n in THEMES:
    d=f'{O_}/{n}'; A=Image.open(f'/home/claude/art3/out/{n}.png'); t=THEMES[n]; flat=tuple(int(v) for v in mix(t['inn'],t['in2'],.5)); al=252 if n=='storybook' else 246
    f=Image.new('RGBA',(104,104)); f.alpha_composite(A.crop((0,0,96,96)),(4,4)); [f.alpha_composite(A.crop((i*32,144,i*32+32,176)),xy) for i,xy in enumerate(((2,2),(70,2),(2,70),(70,70)))]; f.save(d+'/frame.png')
    A.crop((0,192,48,240)).save(d+'/soft.png'); A.crop((192,48,256,80)).save(d+'/plate.png'); wbtn(n,False).up().img().save(d+'/btn.png'); wbtn(n,True).up().img().save(d+'/btnh.png'); wplank(n).up().img().save(d+'/plank.png')
    for lit in(0,1): wring(n,24,7.6,11.4,lit,False).up().img().save(f'{d}/node{lit}.png'); wring(n,44,15,20,lit,True).up().img().save(f'{d}/big{lit}.png'); wring(n,72,27,33,lit,True).up().img().save(f'{d}/core{lit}.png')
src=open('/home/claude/art/nodes.py').read(); src="w={k:H(v)"+src.split("w={k:H(v)")[1].split("os.makedirs(O_")[0]
def P_(d,c,*p): d.polygon(list(p),fill=ord(c))
def E(d,c,x,y,x2,y2): d.ellipse([x,y,x2,y2],fill=ord(c))
def R(d,c,x,y,x2,y2): d.rectangle([x,y,x2,y2],fill=ord(c))
def LN(d,c,w,*p): d.line(list(p),fill=ord(c),width=w,joint='curve')
g=dict(P=P_,E=E,R=R,LN=LN,H=H); exec(src,g)
for k,f in g['EM'].items(): sculpt(draw(58,58,f),g['w'],.1).img().save(f'{O_}/emblem/{k}.png')
