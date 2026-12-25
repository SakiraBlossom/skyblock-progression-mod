"""The corner pieces and the piece at the bottom of the menu frames, repainted in the clean style (shapes unchanged):
all color is taken out, then the metal is painted again in a few clear steps of light with the dark right next to the light (gold help sheets),
and the gem as a small ball of glass: glint and light at the upper left, its own color, shade at the lower right, a little light coming back
at the far edge (sphere and gem help sheets). The dark line is softer where it runs along lit metal."""
import sys, colorsys; sys.path.insert(0,'.')
from relight import *
from PIL import Image
from scipy.ndimage import label
T='/home/claude/skyblock-progression-mod/gui/src/main/resources/assets/skyblock-progression-gui/textures/gui/'
OLD='/home/claude/redo/tex2/corners-old/'                    # the theme sheets as they were before this pass (from the commit before it)
def cut(name,box): return np.asarray(Image.open(OLD+name+'.png').convert('RGBA').crop(box)).astype(float)[::2,::2]
def hsv_(s):
    h,w=s.shape[:2]; H_=np.zeros((h,w)); S=np.zeros((h,w)); V=np.zeros((h,w))
    for y in range(h):
        for x in range(w):
            if s[y,x,3]>0: H_[y,x],S[y,x],V[y,x]=colorsys.rgb_to_hsv(*(s[y,x,:3]/255))
    return H_,S,V
hd=lambda A,b:np.abs(((A-b+.5)%1)-.5)
def mount(box):
    """where the metal of the mount lies: read from the Gold piece, whose emblem (the ruby) has another color than its metal. All themes share the mount."""
    s=cut('gold',box); H_,S,V=hsv_(s); a=s[...,3]>0; line=a&(V<.32); gem=a&~line&((hd(H_,.97)<.07)&(S>.35))
    return a&~line&~gem,gem
def repaint(name,box,src=None):
    """The metal of the mount is painted again; the emblem in its middle (flower, shell, bee, eye ...) stays as it was drawn. Gold's ruby becomes a small ball of glass."""
    q=pal(name); s=cut(name,box); h,w=s.shape[:2]; a=s[...,3]>0; rgb=s[...,:3]/255; H_,S,V=hsv_(s); line=a&(V<.32)
    gm,gg=mount(box); mh,ms,_=colorsys.rgb_to_hsv(*(np.asarray(q['m'],float)/255))
    like=(hd(H_,mh)<.09)&(S>.12) if ms>=.25 else (S<.42)
    gem=gg&a&~line if name=='gold' else np.zeros((h,w),bool)
    ring=edt(~gg)<=1.5                                       # the ring right around the emblem belongs to the emblem in most themes (the rim of a knot, a shell, an eye)
    metal=a&~line&~gem&gm&like&(~ring if name!='gold' else True)
    o=P(w,h); o.a[...]=s                                     # start from the old piece: whatever is not metal stays
    f=gf(np.pad((a&~gem).astype(float),4),1.15)[4:-4,4:-4]; gy,gx=np.gradient(f); L=(gx*.6+gy*.8)/(np.hypot(gx,gy)+1e-6); edge=edt(np.pad(a,1))[1:-1,1:-1]      # light from the upper left: an edge that faces up or left is lit
    lum=(rgb*[.3,.59,.11]).sum(-1); mlum=lum[metal]; cutoff=np.percentile(mlum,14) if metal.sum()>8 else 0
    N4=lambda m:np.roll(m,1,0)|np.roll(m,-1,0)|np.roll(m,1,1)|np.roll(m,-1,1)
    for y in range(h):
        for x in range(w):
            if not a[y,x]: continue
            if line[y,x]:
                if L[y,x]>.35 and edge[y,x]<=1.01 and N4(metal)[y,x]: o.p(x,y,mix(q['O'],q['K'],.3))
            elif metal[y,x]:
                l=L[y,x]; deep=lum[y,x]<=cutoff                  # the old drawing's own dark places stay dark, so its forms keep their folds
                c=q['W'] if (l>.6 and edge[y,x]<=2.01) else q['M'] if l>.15 else q['m'] if l>-.55 else q['k']     # mostly bright metal; the brightest step only as a thin edge, the dark step only on the far edges
                if deep: c=q['K'] if l<=.2 else q['k']
                o.p(x,y,c)
    if gem.any():
        lab,n=label(gem)
        for k in range(1,n+1):
            m=lab==k; ys,xs=np.nonzero(m); cy,cx=ys.mean(),xs.mean(); r=max(1.,(np.ptp(xs)+np.ptp(ys))/4+.5)
            for y,x in zip(ys,xs):
                u,v=(x-cx)/r,(y-cy)/r; d=u*.6+v*.8; rad=np.hypot(u,v)
                c=q['G'] if d<-.62 else q['g'] if d<.3 else q['q']
                if d>.55 and rad>.75: c=mix(q['q'],q['g'],.55)     # light coming back at the far edge
                o.p(x,y,c)
            if m.sum()>=12:
                gx_,gy_=int(round(cx-r*.45)),int(round(cy-r*.5))
                if m[gy_,gx_]: o.p(gx_,gy_,q['w'])
    return o,int(metal.sum()),int((gm&a&~line).sum())
BOXES=[(0,144,32,176),(32,144,64,176),(64,144,96,176),(96,144,128,176),(128,144,192,168)]
def parts(name): return {b[:2]:repaint(name,b) for b in BOXES}
def sheet_with(name):
    s=Image.open(T+name+'.png').convert('RGBA').copy()
    for (u,v),(p_,_,_) in parts(name).items():
        im=Image.fromarray(np.rint(np.clip(p_.up().a,0,255)).astype(np.uint8)); s.paste(Image.new('RGBA',im.size),(u,v)); s.paste(im,(u,v))
    return s
NAMES='wood blossom gold crystal storybook meadow ocean frost amethyst honey ember night dragon superior'.split()
if __name__=='__main__':
    from PIL import ImageDraw, ImageFont
    F=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',18); S=3
    out=Image.new('RGBA',(192*S+110,14*(2*32*S+16)+8),(143,170,230,255)); d=ImageDraw.Draw(out)
    for i,name in enumerate(NAMES):
        y=6+i*(2*32*S+16); old=Image.open(OLD+name+'.png').convert('RGBA').crop((0,144,192,176)); new=sheet_with(name).crop((0,144,192,176))
        st=[repaint(name,b)[1:] for b in BOXES]; print(name.ljust(10),'metal repainted / mount pixels per piece:',' '.join('%d/%d'%t for t in st))
        d.text((6,y+20),name.capitalize(),font=F,fill=(30,30,50)); d.text((6,y+44),'now',font=F,fill=(60,60,90)); d.text((6,y+32*S+44),'new',font=F,fill=(60,60,90))
        out.alpha_composite(old.resize((192*S,32*S),Image.NEAREST),(104,y)); out.alpha_composite(new.resize((192*S,32*S),Image.NEAREST),(104,y+32*S))
    out.convert('RGB').save('/home/claude/final6/menu-corners-all-themes.png'); print(out.size)
    if len(sys.argv)>1 and sys.argv[1]=='write':
        for name in NAMES: sheet_with(name).save(T+name+'.png')
        print('written',len(NAMES))
