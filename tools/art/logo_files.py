"""Writes the logo files: PNGs for Google and others, favicon.svg and apple-touch-icon.png for the website."""
import sys; sys.path.insert(0,'.')
from logo2 import *
W3='/home/claude/web3/'; F='/home/claude/final6/'; o=draw(PAL['Twilight']); i=im(o); a=np.asarray(i)
i.resize((120,120),0).save(F+'skyblock-progression-logo-120.png'); i.resize((800,800),0).save(F+'skyblock-progression-logo-large.png')
ap=Image.new('RGB',(180,180),(38,32,82)); b=i.resize((160,160),0); ap.paste(b,(10,10),b); ap.save(W3+'apple-touch-icon.png')
rows={}
for y in range(G):
    x=0
    while x<G:
        if a[y,x,3]==0: x+=1; continue
        x0=x; c=tuple(a[y,x,:3])
        while x<G and a[y,x,3] and tuple(a[y,x,:3])==c: x+=1
        rows.setdefault(c,[]).append('M%d %dh%dv1h-%dz'%(x0,y,x-x0,x-x0))
s='<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 40 40"><title>Skyblock Progression</title>'+''.join('<path fill="#{0:02x}{1:02x}{2:02x}" stroke="#{0:02x}{1:02x}{2:02x}" stroke-width=".06" d="{3}"/>'.format(*c,''.join(d)) for c,d in sorted(rows.items(),key=lambda t:-len(t[1])))+'</svg>\n'
open(W3+'favicon.svg','w').write(s); print(len(s),'bytes')
