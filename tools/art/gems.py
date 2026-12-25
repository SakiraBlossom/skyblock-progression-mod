# The heart and the drop in the round window, worked over by the rules of the help sheets (shapes unchanged, pixel for pixel):
# one light from the upper left; shadows shift a little toward cooler color and lights toward warmer (hue shifting); a thin lighter edge of the gem's
# own color on the far side (no foreign color: the user's rule); one white glint on the lit side; the dark line takes a little of the gem's color.
import sys, colorsys
import numpy as np
from PIL import Image
T='../../gui/src/main/resources/assets/skyblock-progression-gui/textures/gui/'
def relight(cell):
    """cell: 20x20 RGBA array (one interface pixel per entry)"""
    a=cell[...,3]>0; out=cell.copy().astype(float)
    if a.sum()<20: return cell
    ys,xs=np.nonzero(a); cx,cy=xs.mean(),ys.mean(); R=max(xs.max()-xs.min(),ys.max()-ys.min())/2+.5
    rgb=cell[...,:3].astype(float)/255; lum=(rgb*[.3,.59,.11]).sum(-1)
    line=a&(lum<.16)                                    # the dark line round and inside the gem
    body=a&~line
    if body.sum()<10: return cell
    base=np.median(rgb[body],axis=0); dark=np.percentile(rgb[body],12,axis=0)
    for y,x in zip(*np.nonzero(body)):
        p=((x-cx)+(y-cy))/(1.6*R); r,g,b=rgb[y,x]; h,s,v=colorsys.rgb_to_hsv(r,g,b)
        v=min(1,max(0,v*(1-.16*p)))                     # a little lighter toward the light, darker away from it
        shade=max(0,.55-v)+max(0,p)*.25; lit=max(0,v-.75)
        h=(h+.045*shade-.03*lit)%1; s=min(1,s*(1+.25*shade-.3*lit))
        out[y,x,:3]=np.array(colorsys.hsv_to_rgb(h,s,v))*255
    inner=body.copy()
    for y,x in zip(*np.nonzero(body)):                  # the far edge: body pixels whose lower or right neighbour is the line or outside
        far=(x-cx)+(y-cy)>.35*R
        nb=[(y+1,x),(y,x+1)]
        if far and any(not (0<=j<20 and 0<=i<20 and body[j,i]) for j,i in nb):
            light=np.minimum(1,base*1.25+.12)*255; out[y,x,:3]=out[y,x,:3]*.62+light*.38
    lit_px=[(lum[y,x]-.04*((x-cx)+(y-cy)),y,x) for y,x in zip(*np.nonzero(body)) if (x-cx)+(y-cy)<-.5*R]
    if lit_px:
        _,y,x=max(lit_px); out[y,x,:3]=out[y,x,:3]*.25+np.array([255,255,255])*.75
    for y,x in zip(*np.nonzero(line)): out[y,x,:3]=out[y,x,:3]*.7+dark*255*.3*.6
    return out.clip(0,255).astype(np.uint8)
def build(src):
    O=np.asarray(Image.open(src).convert('RGBA')).copy()
    for i in range(12):
        u,v=i%6*40,i//6*40; cell=O[v:v+40:2,u:u+40:2]; new=relight(cell); O[v:v+40,u:u+40]=np.repeat(np.repeat(new,2,0),2,1)
    return Image.fromarray(O)
if __name__=='__main__':
    old=Image.open(T+'orbs.png').convert('RGBA'); new=build(T+'orbs.png'); new.save('out/orbs-gems.png')
    S=4; sheet=Image.new('RGB',(240*S+24,80*S*2+60),(143,170,230))
    for k,im in enumerate((old,new)):
        t=im.crop((0,0,240,80)).resize((240*S,80*S),Image.NEAREST); sheet.paste(t,(12,12+k*(80*S+24)),t)
    sheet.save('out/gems.png'); print(sheet.size)
