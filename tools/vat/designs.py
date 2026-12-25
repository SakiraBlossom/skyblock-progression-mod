# Three whole holders for the mana vat, each drawn afresh with the kit. Ideas for the build came from pendants, lanterns and orb holders
# looked up on Pinterest (a ring to hang from, a collar on top of the glass, a rim, flowing side pieces, a tip below); no shape is copied.
import sys; sys.path.insert(0,'/home/claude/redo')
from kit import *
def bail(v,y,r=3.4,hole=1.5):
    """the ring it hangs from, with a short neck down to the collar"""
    v.metal(v.box(-1,y+r-1,1,y+r+2)); m=v.metal(v.ring(0,y,hole,r),spec=[(-2,y-2)]); return m
def stud(v,x,y):
    v.metal(v.disc(x,y,1.45),spec=[(x-.5,y-.5)])
def pendant():
    """a classic pendant: ring, a collar with the gem, the rim, a stud left and right, a drop below"""
    v=Vat(41,60,20,34)
    # two small leaves that grow out of the collar and lie on the rim
    for sgn in (-1,1):
        v.metal(v.stroke([(sgn*4,-15.8,2.4),(sgn*7.6,-14.6,2.6),(sgn*10.4,-12.6,2.0),(sgn*12.2,-10.6,1.3)]),spec=[(-7,-15)] if sgn<0 else [])
    v.metal(v.box(-5,-17,5,-15)|v.box(-3,-18,3,-18),spec=[(-4,-17)])
    v.gem(-1,-18,[".H.","GGh","gGh",".g."])
    bail(v,-24)
    stud(v,-15.4,0); stud(v,15.4,0)
    v.metal(v.box(-3,15,3,16),spec=[(-2,15)]); v.metal(v.box(-1,17,1,18)|v.box(0,19,0,20))
    return v.save('vat-pendant.json',hook=20)
def cradle():
    """the first design's idea, drawn afresh: a band over the upper left with the gem in it, and a scroll at its lower end"""
    v=Vat(47,60,26,34)
    v.metal(v.stroke([(0,-16.0,2.4),(-5.0,-15.4,3.2),(-9.8,-13.0,4.6),(-13.0,-9.4,4.8),(-15.2,-4.6,3.6),(-16.2,.4,2.6),(-17.0,4.4,2.0)]),spec=[(-5,-16),(-8,-15)])
    v.metal(v.stroke([(-17.0,4.4,2.0),(-18.6,7.2,2.0),(-21.4,8.0,2.1),(-23.6,6.2,2.0),(-23.4,3.6,1.7),(-21.6,3.0,1.5)]))
    v.metal(v.disc(-20.9,4.6,1.3))
    v.gem(-14,-14,[".GH.","GHGh","gGGh",".gg."])
    v.metal(v.stroke([(0,-16.0,2.4),(4.6,-15.6,2.4),(8.4,-13.8,1.8),(10.6,-11.6,1.2)]))
    v.metal(v.box(-3,-18,3,-16),spec=[(-2,-18)])
    bail(v,-23)
    return v.save('vat-cradle.json',hook=26)
def plain():
    """as little as possible: ring, a small collar with a gem, the rim"""
    v=Vat(41,60,20,34)
    v.metal(v.box(-4,-17,4,-15)|v.box(-5,-15,5,-14),spec=[(-3,-17)])
    v.gem(-1,-17,["GHG","gGh"])
    bail(v,-23,r=3.4)
    return v.save('vat-plain.json',hook=20)
def final():
    """The user's pick, put together from the exact parts of the designs above: the plain design's top (ring, neck, small collar with the gem)
    and rim, and the pendant's studs at the sides and its tip below. Nothing is redrawn: the same calls as in plain() and pendant()."""
    v=Vat(41,62,20,34)
    v.metal(v.box(-4,-17,4,-15)|v.box(-5,-15,5,-14),spec=[(-3,-17)])
    v.gem(-1,-17,["GHG","gGh"])
    bail(v,-23,r=3.4)
    stud(v,-15.4,0); stud(v,15.4,0)
    v.metal(v.box(-3,15,3,16),spec=[(-2,15)]); v.metal(v.box(-1,17,1,18)|v.box(0,19,0,20))
    return v.save('vat-final.json')
def final2():
    """The same shapes as final(), pixel for pixel, with light and color worked over by the help sheets: every part lit as what it is."""
    v=Vat(41,62,20,34); v.look=2; v.relight_rim()
    v.band(v.box(-4,-17,4,-15)|v.box(-5,-15,5,-14),-5,5)                       # collar
    v.gem(-1,-17,["HGg","Ggg"])
    v.band(v.box(-1,-23+3.4-1,1,-23+3.4+2),-1,1); v.torus(0,-23,1.5,3.4)         # neck and ring
    v.ball(-15.4,0,1.45); v.ball(15.4,0,1.45)                                   # studs
    v.band(v.box(-3,15,3,16),-3,3)                                              # the small collar under the rim
    m=v.box(-1,17,1,18)|v.box(0,19,0,20); v.outline(m)                          # the drop: a cone, light on its left, dark on its right, darkest at the tip
    for y in range(v.h):
        for x in range(v.w):
            if m[y,x]: v.k[y,x]='L' if v.dx[y,x]<0 else 'D' if v.dx[y,x]>0 else ('M' if v.dy[y,x]<19 else 'D' if v.dy[y,x]<20 else 'd')
    v.selout()
    return v.save('vat-final2.json')
if __name__=='__main__':
    for f in (pendant,cradle,plain,final,final2):
        V=f(); print(f.__name__,V['w'],V['h'],V['cx'],V['cy'])
        if len(sys.argv)>1: print('\n'.join(V['rows']))
