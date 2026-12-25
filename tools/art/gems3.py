# A light and color scheme of its own for each of the 12 heart and drop gems (shapes and motifs unchanged).
# Rules from the color theory sheets (technique only): shade with a different hue, not with black (hue shifting); pick the shadow and
# light colors by a scheme (complementary, analogous, split, triadic); few colors per ramp. Mood: the theme-color-per-creature idea of
# Dandadan's color design (one strong main color, a cool dark for shadows, one small accent of the opposite color). No art is copied.
import colorsys, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
T='/home/claude/skyblock-progression-mod/gui/src/main/resources/assets/skyblock-progression-gui/textures/gui/'
SRC='/home/claude/redo/tex2/orbs-before-unique.png'          # the gems before this pass, so the tool can be run again
hx=lambda s:np.array([int(s[i:i+2],16) for i in (0,2,4)],float)
mixc=lambda a,b,k:a*(1-k)+b*k
#        ramp: deep, shadow, mid, base, light, high        second light        light field, weight   scheme
G=[dict(ramp='4A1458 9A1B55 D4203F F23D4E FF7A6B FFD9B0', rim='38D6D0', field='key',   w=.35, hue=.97, wide=.10, name='complementary'),
   dict(ramp='5A1038 A3202F E5551E FF8A1F FFC93A FFF3A6', rim='6A5BFF', field='top',   w=.40, hue=.06, wide=.15, name='fire from above'),
   dict(ramp='4A1F3D 8C4A1F D9901E FFC531 FFE873 FFFBD6', rim='B79CFF', field='key',   w=.20, hue=.12, wide=.10, name='gold and violet'),
   dict(ramp='5B2A86 B3409F EC5FA9 FF8BC0 FFB8CF FFE9E0', rim='7CF0C0', field='key',   w=.20, main=True, bias=-.10, hue=.92, wide=.10, name='pink and mint'),
   dict(ramp='141A5C 3B2AA8 7446E0 9A6BFF C59BFF F3D0FF', glow='FFD98A', field='key',  w=.15, bias=-.08, hue=.72, wide=.10, name='star glow'),
   dict(prism=True, name='prism'),
   dict(ramp='2A1A6E 2F3BB8 2F6FE0 4AA0FF 7FD8FF D9FFFA', rim='FF8A5C', field='liquid',w=.35, hue=.59, wide=.10, name='blue and coral'),
   dict(ramp='152060 1B5C9E 1A9FBB 3CCFC4 8FF2C8 E6FFE0', rim='FF9A7A', field='liquid',w=.25, hue=.53, wide=.10, name='deep sea'),
   dict(ramp='3A3F9E 5C86E0 8FC6FF B9EFFF E3FFFD FFFFFF', rim='FF9BD0', field='back',  w=.35, bias=-.10, hue=.55, wide=.14, name='backlit ice'),
   dict(ramp='15124A 2A2A8E 3F47C4 5B6CE8 8FA2FF D1DCFF', glow='FFD98A', field='key',  w=.15, hue=.68, wide=.09, name='moonlight'),
   dict(ramp='1A1466 3A22A8 6430E0 8A4DFF B47CFF E3BFFF', bias=-.14, glow='FFF7A8', glowmix=.3, rim='5AF0FF', field='key', w=.15, hue=.74, wide=.10, name='flash'),
   dict(ramp='16104A 3B1F9E 8A35D6 E04FC0 FF9FB0 FFE3C8', rim='6CF0B4', field='planet',w=.45, bias=-.10, hue=.74, wide=.10, name='planet shadow')]
def hsv(c): return colorsys.rgb_to_hsv(*(c[:3]/255.))
def hd(a,b): return abs(((a-b+.5)%1)-.5)
def erode(m):
    p=np.pad(m,1); return m&p[:-2,1:-1]&p[2:,1:-1]&p[1:-1,:-2]&p[1:-1,2:]
def comps(m):
    lab=np.zeros(m.shape,int); n=0
    for y,x in zip(*np.nonzero(m)):
        if lab[y,x]: continue
        n+=1; st=[(y,x)]; lab[y,x]=n
        while st:
            j,i=st.pop()
            for dj,di in ((1,0),(-1,0),(0,1),(0,-1)):
                q,r=j+dj,i+di
                if 0<=q<m.shape[0] and 0<=r<m.shape[1] and m[q,r] and not lab[q,r]: lab[q,r]=n; st.append((q,r))
    return lab,n
def relight(cell,g,rim=True,ref=None,ret=False):
    """ref: the dark and light ends of the biggest drawing of this gem, so smaller and brighter drawings of it keep their own brightness"""
    c=cell.astype(float); a=cell[...,3]>0; out=c.copy(); H=np.zeros(a.shape); S=H.copy(); V=H.copy()
    for y,x in zip(*np.nonzero(a)): H[y,x],S[y,x],V[y,x]=hsv(c[y,x])
    lum=(c[...,:3]*[.3,.59,.11]).sum(-1)/255
    ring=a&~erode(a); line=a&((V<.215)|(ring&(V<.45))); body=a&~line
    if g.get('prism'):
        for y,x in zip(*np.nonzero(body)):
            h,s,v=H[y,x],S[y,x],V[y,x]
            if s<.06: continue
            dark=max(0,(.95-v)/.5); h2=h+((.70-h+.5)%1-.5)*.45*dark
            out[y,x,:3]=np.array(colorsys.hsv_to_rgb(h2%1,min(1,s*1.7+.08),min(1,v*1.02)))*255
        return (out.astype(np.uint8),ref) if ret else out.astype(np.uint8)
    ramp=[hx(s) for s in g['ramp'].split()]
    lab,n=comps(body); sizes=[(lab==k).sum() for k in range(1,n+1)]; main=1+int(np.argmax(sizes))
    glint=body&(S<.22)&(V>.93)
    base=body&~glint&(hd(H,g['hue'])<g['wide'])&(S>=.2)
    if g.get('main'): base&=(lab==main)
    motif=body&~base&~glint
    big=np.zeros_like(a); alab,an=comps(a)
    asz=[(alab==k).sum() for k in range(1,an+1)]
    for k in range(1,an+1):
        if asz[k-1]>=40 or asz[k-1]==max(asz): big|=(alab==k)
    ys,xs=np.nonzero(big); cy,cx=ys.mean(),xs.mean(); R=max(np.ptp(xs),np.ptp(ys))/2+.5
    if not base.any(): return (cell,ref) if ret else cell
    lo,hi=ref if ref else (np.percentile(lum[base],3),np.percentile(lum[base],97))
    for y,x in zip(*np.nonzero(base)):
        t=min(1,max(0,(lum[y,x]-lo)/max(.01,hi-lo))); nx,ny=(x-cx)/R,(y-cy)/R
        f=g['field']
        L={'key':.5-.42*(nx+ny),'top':.5-.6*ny,'liquid':.55-.5*ny-.15*nx,'back':.15+.8*(nx*nx+ny*ny)**.5,'planet':1.0 if (nx+ny)<.18 else (.35 if (nx+ny)<.5 else 0.)}[f]
        t=min(1,max(0,t+g.get('bias',0)+g['w']*(L-.5)*2*(.5 if f!='planet' else .6)))
        out[y,x,:3]=ramp[min(5,int(np.searchsorted([.14,.34,.56,.78,.93],t)))]
    def near(mask,y,x,r):
        return mask[max(0,y-r):y+r+1,max(0,x-r):x+r+1].any()
    if 'glow' in g and motif.any() and R>=5:
        gl=hx(g['glow']); big=np.zeros_like(motif); mlab,mn=comps(motif&(hd(H,.13)<.09))
        for k in range(1,mn+1):
            if (mlab==k).sum()>=8: big|=(mlab==k)
        for y,x in zip(*np.nonzero(base)):
            if near(big,y,x,1): out[y,x,:3]=mixc(out[y,x,:3],gl,g.get('glowmix',.45))
    if rim and 'rim' in g and R>=5:
        rc=hx(g['rim']); outer=ring&line
        for y,x in zip(*np.nonzero(base)):
            nx,ny=(x-cx)/R,(y-cy)/R
            if nx+ny<(.25 if R>=7 else .45): continue
            if (y+1<a.shape[0] and outer[y+1,x]) or (x+1<a.shape[1] and outer[y,x+1]):
                out[y,x,:3]=mixc(out[y,x,:3],rc,.8 if nx+ny>.45 else .5)
    deep=ramp[0]
    for y,x in zip(*np.nonzero(line)):
        nx,ny=(x-cx)/R,(y-cy)/R
        if near(motif,y,x,1) and not near(base,y,x,1): continue      # the motif keeps its own line
        out[y,x,:3]=mixc(deep,np.zeros(3),.38 if nx+ny<0 else .58)
    out=out.clip(0,255).astype(np.uint8)
    return (out,(lo,hi)) if ret else out
def build(rim=True):
    O=np.asarray(Image.open(SRC).convert('RGBA')).copy()
    for i in range(12):
        u,v=i%6*40,i//6*40; O[v:v+40,u:u+40]=np.repeat(np.repeat(relight(O[v:v+40:2,u:u+40:2],G[i],rim),2,0),2,1)
    return Image.fromarray(O)
if __name__=='__main__':
    S=3; F=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',22); f2=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',14)
    rows=[('In the game now',Image.open(SRC).convert('RGBA')),('A: own colors for each gem',build(False)),('B: own colors and a second light',build(True))]
    sheet=Image.new('RGB',(240*S+24,len(rows)*(80*S+62)+10),(143,170,230)); d=ImageDraw.Draw(sheet); y=6
    for label,im in rows:
        d.text((12,y),label,font=F,fill=(30,30,50)); y+=30
        for r in range(2):
            t=im.crop((0,r*40,240,r*40+40)).resize((240*S,40*S),Image.NEAREST); sheet.paste(t,(12,y),t); y+=40*S
            if im is rows[-1][1]:
                for k in range(6): d.text((12+k*40*S+60-d.textlength(G[r*6+k]['name'],font=f2)/2,y-2),G[r*6+k]['name'],font=f2,fill=(40,40,70))
            y+=16
    sheet.save('/home/claude/final6/hearts-color-theory.png'); build(True).save('/home/claude/redo/tex2/orbs-unique.png'); build(False).save('/home/claude/redo/tex2/orbs-unique-norim.png'); print(sheet.size)
