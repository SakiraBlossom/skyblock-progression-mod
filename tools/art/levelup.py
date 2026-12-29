"""The level-up show (ribbon, seal, small sign): every part for all 14 themes in one picture, levelup.png, and the soft lights in levelup_light.png. One art pixel = one interface pixel.
References: ribbons and rank banners on Pinterest (flat body, darker folds, forked tails), soft round emblems; the seal is the mod's own (lo.medal)."""
import sys, os; sys.path[:0]=[os.path.dirname(os.path.abspath(__file__)),'/home/claude/art3']
import lo, math, numpy as np
from lo import *
from PIL import Image
ALL={}
def save(p,n): ALL[n]=Image.fromarray(np.clip(p.a,0,255).astype('uint8'),'RGBA')
# the cloth of the ribbon: a calm, deep shade that carries the theme
TH=dict(wood='8f3b2e',blossom='b4507a',gold='8e2a38',crystal='2f8fa0',storybook='a8403c',meadow='4a7d38',ocean='2c62a0',frost='4f86b8',amethyst='7446b0',honey='a8621c',ember='a83c22',night='4a4490',dragon='8e2436',superior='8c6a30')
def cloth(col):
    b=H(col); sh=np.array([42,18,58.]); hi=np.array([255,226,190.])                  # shadows go to violet, lights to warm (hue shifting, from the color theory sheets)
    return [mix(b,sh,.62),mix(b,sh,.42),mix(b,sh,.2),b,mix(b,hi,.16),mix(b,hi,.34),mix(b,hi,.55)]
def ribbon(name):
    q=pal(name); c=cloth(TH[name]); O=mix(c[0],np.array([16,8,24.]),.55); hgt=21
    def col(y,shade=0):
        k=[4,4,4,4,4,3,3,3,3,3,3,2,2][min(12,max(0,y-4))]-shade
        return c[max(0,k)]
    # body: 1 column wide would do, 8 give the cloth a little life
    o=P(8,hgt)
    for x in range(8):
        for y in range(hgt):
            v=O if y in(0,hgt-1) else c[5] if y==1 else q['M'] if y==2 else mix(q['k'],c[1],.35) if y==3 else q['m'] if y==hgt-4 else mix(q['K'],c[0],.4) if y==hgt-3 else c[2] if y==hgt-2 else col(y)
            o.p(x,y,v)
    save(o,name+'-body')
    # the end of the body: rounds away into the shade, then an edge
    o=P(6,hgt)
    for x in range(6):
        for y in range(hgt):
            s=[0,0,1,1,2,2][x]
            v=O if y in(0,hgt-1) or x==5 else c[max(0,5-s)] if y==1 else mix(q['M'],c[0],s*.16) if y==2 else mix(q['k'],c[0],.35+s*.12) if y==3 else mix(q['m'],c[0],s*.18) if y==hgt-4 else mix(q['K'],c[0],.4+s*.1) if y==hgt-3 else c[max(0,2-s)] if y==hgt-2 else col(y,s)
            o.p(x,y,v)
    save(o,name+'-end')
    # tail: hangs 5 lower and behind, with a notch; the part under the body lies in its shadow
    w=26; o=P(w,hgt)
    for x in range(w):
        for y in range(hgt):
            n=8-abs(y-10)*.8                                                          # the notch
            if x>=w-max(0,n): continue
            edge=x>=w-max(0,n)-1.01 or y in(0,hgt-1)
            wave=1 if 13<=x<=17 else 0
            s=2 if x<5 else 1 if x<8 else wave
            v=O if edge else c[max(0,3-s)] if y==1 else mix(q['m'],c[0],.2+s*.16) if y==2 else mix(q['m'],c[0],.35+s*.14) if y==hgt-4 else c[max(0,(2 if y<12 else 1)-s+(0 if x<8 else 1))]
            o.p(x,y,v)
    save(o,name+'-tail')
    # the fold between body and tail
    o=P(9,6)
    for y in range(6):
        for x in range(9):
            if x<=8-y*1.6: o.p(x,y,O if x>7-y*1.6 or y==0 else c[0])
    save(o,name+'-fold')
def seal(name):
    m=lo.medal(name,72,hole='43355a'); a=m.a[::2,::2]; o=P(36,36); o.a=a.copy(); y,x=np.mgrid[0:36,0:36]; r=np.hypot(x-17.5,y-17.5)
    hole=r<11.9; warm=H('b39cc0'); k=np.clip(1-np.hypot(x-17.5,y-20)/14,0,1)[...,None]                       # a soft light behind the picture
    o.a[...,:3]=np.where(hole[...,None]&(r<11.9)[...,None],mix(o.a[...,:3],warm,np.round(k*6)/6*.85),o.a[...,:3]); save(o,name+'-seal')
def side(name):                                                                        # ornament line beside the seal, runs out to nothing
    q=pal(name); o=P(46,9)
    for x in range(46): o.p(x,4,q['m'] if x>2 else q['M'],int(235*(1-x/46)**.8))
    def dia(cx,r,al):
        for y in range(9):
            for x in range(46):
                d=abs(x-cx)+abs(y-4)
                if d<=r: o.p(x,y,q['O'] if d==r else q['G'] if y<4 else q['g'],al)
    dia(9,4,255); dia(20,2,210); save(o,name+'-side')
def bits(name):                                                                        # what drifts by: petals, leaves, splinters, sparks
    petal=(["..aa.","abbba","abbc.",".cc.."],[".ab.","abbc",".cc."],["ab","bc"]); leaf=(["...ab","..abb",".abbc","abbc.","bcc.."],["..ab",".abc","abc.","c..."],["ab","bc"])
    splinter=(["..a..",".aba.",".abc.",".bbc.","..c.."],[".a.","abc",".c."],["a","c"]); spark=(["..a.",".ab.","abbc",".bc."],[".a.","abc",".c."],["ab","bc"]); star=(["..a..","..b..","abcba","..b..","..a.."],[".b.","bab",".b."],["a"]); drop=(["..a..",".ab..",".abb.","abbbc",".bcc."],[".a.","abc","bcc"],["a","c"])
    art,p={'blossom':(petal,'fff0f6 ffb3d1 e8709f'),'wood':(leaf,'dff0a0 8fc75a 4a8a3e'),'crystal':(splinter,'ffffff a6f4ee 4fb8c4'),'dragon':(spark,'ffe9a0 ff9a4a d8453a'),'gold':(star,'fffbe0 ffd968 d89a2a'),'storybook':(leaf,'ffe2a0 f0a050 c05a38'),
      'meadow':(leaf,'f0ffb0 a8d860 5a9a3c'),'ocean':(drop,'ffffff 9ad8ff 4a96d8'),'frost':(star,'ffffff d8f4ff 9ad0f0'),'amethyst':(splinter,'fbeaff d8a6ff 9558d8'),'honey':(drop,'fff6c0 ffc83c d88a1e'),'ember':(spark,'fff0a8 ffa040 e0502a'),
      'night':(petal,'fff0fa ffb0e0 a878d8'),'superior':(star,'ffffff fff0b0 e0b850')}[name]; D=dict(zip('abc',[H(v) for v in p.split()]))
    for i,r in enumerate(art): o=P(max(map(len,r)),len(r)); o.art(r,D,0,0); save(o,f'{name}-bit{i}')
def sweep():                                                                           # the soft shine that runs over the ribbon, leaning like a stroke of light
    o=P(40,21); y,x=np.mgrid[0:21,0:40]; d=np.abs(x+(y-10)*.45-19.5); o.a[...,:3]=[255,250,235]; o.a[...,3]=np.clip(1-d/13,0,1)**1.4*105; save(o,'sweep')
def light():
    n=120; y,x=np.mgrid[0:n,0:n]; r=np.hypot(x-n/2+.5,y-n/2+.5)/(n/2); a=np.clip(1-r,0,1)**1.8; o=P(n,n); o.a[...,:3]=255; o.a[...,3]=np.round(a*18)/18*255; save(o,'glow')
    n=180; y,x=np.mgrid[0:n,0:n]; X,Y=x-n/2+.5,y-n/2+.5; r=np.hypot(X,Y)/(n/2); th=np.arctan2(Y,X); k=np.zeros((n,n))
    for i in range(9): w=.12+.05*(i%3); d=np.abs((th-i*2*math.pi/9+math.pi)%(2*math.pi)-math.pi); k=np.maximum(k,np.clip(1-d/w,0,1)**.7*(1 if i%2 else .7))
    a=k*np.clip((1-r)/.75,0,1)**1.4*np.clip((r-.12)/.15,0,1); o=P(n,n); o.a[...,:3]=255; o.a[...,3]=a*255; save(o,'rays')
    n=128; y,x=np.mgrid[0:n,0:n]; r=np.hypot(x-n/2+.5,y-n/2+.5); a=np.clip(1-np.abs(r-61)/1.6,0,1); o=P(n,n); o.a[...,:3]=255; o.a[...,3]=a*255; save(o,'ring')
def card(name):                                                                        # the small sign for the quietest version
    q=pal(name); t=q['t']; w,h=148,36; o=P(w,h)
    for y in range(h):
        for x in range(w):
            d=min(x,y,w-1-x,h-1-y); c=(x<2 or x>w-3) and (y<2 or y>h-3)
            if c and min(x,w-1-x)+min(y,h-1-y)<2: continue
            o.p(x,y,q['O'] if d==0 or min(x,w-1-x)+min(y,h-1-y)==2 else (q['M'] if y<h/2 else q['m']) if d==1 else q['O'] if d==2 else mix(t['inn'],t['in2'],1-y/h),255 if d<3 else 236)
    for x,y in((1,1),(w-5,1),(1,h-5),(w-5,h-5)): o.art([".OO.","OGgO","OgqO",".OO."],q,x,y)
    save(o,name+'-card')
ORDER='wood blossom gold crystal storybook meadow ocean frost amethyst honey ember night dragon superior'.split()            # as in Skin.java
AT=dict(seal=(0,0),side=(36,0),body=(36,10),end=(45,10),tail=(52,10),fold=(79,10),bit0=(79,17),bit1=(85,17),bit2=(90,17),card=(94,0))          # one theme is 244 x 36
if __name__=='__main__':
    out=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../gui/src/main/resources/assets/skyblock-progression-gui/textures/gui/'); A=Image.new('RGBA',(512,256))
    for n,t in enumerate(ORDER):
        ribbon(t); seal(t); side(t); bits(t); card(t)
        for part,(x,y) in AT.items(): A.paste(ALL[t+'-'+part],(n%2*248+x,n//2*36+y))
    A.save(out+'levelup.png'); light(); sweep(); L=Image.new('RGBA',(512,192),(255,255,255,0))
    for part,at in dict(rays=(0,0),ring=(184,0),glow=(316,0),sweep=(440,0)).items(): L.paste(ALL[part],at)
    L.save(out+'levelup_light.png')
    if len(sys.argv)>1: W=Image.new('RGBA',(512,256),(110,140,190,255)); W.alpha_composite(A); W.resize((1536,768),0).convert('RGB').save(sys.argv[1])
