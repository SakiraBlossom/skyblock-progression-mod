# The slim defense bar as built into the mod (Bars.defense), drawn offline for a row of defense values: end pieces, strip color per hundred, a pip per thousand.
import sys, os, json
sys.path[:0]=['/home/claude/redo','/home/claude/vat']; os.chdir('/home/claude/vat')
from PIL import Image, ImageDraw, ImageFont
T='/home/claude/skyblock-progression-mod/gui/src/main/resources/assets/skyblock-progression-gui/textures/gui/'
BF=Image.open(T+'barframes.png').convert('RGBA')
COL=[0x6E7686,0xE8ECF2,0x5BE36B,0x5B7CFF,0xB45CF0,0xFFB52E,0xFF6FE0,0x5AF0FF,0xFF5555,0xC62B2B]
L=[".....#","....#L","...#LM","..#LMM",".#LMMM","#WLMgM","#LMMgD",".#MMDD","..#MDD","...#DD","....#d",".....#"]
R=["#.....","M#....","MM#...","MMM#..","MMMM#.","MgMMM#","DgMDD#","DDDD#.","DDD#..","Dd#...","d#....","#....."]
rgb=lambda c:((c>>16)&255,(c>>8)&255,c&255,255)
mix=lambda a,b,k:tuple(round(a[i]*(1-k)+b[i]*k) for i in range(3))+(255,)
def bar(defense,skin=0,pieces=7):
    M=json.load(open('metals.json')); names=list(M) if isinstance(M,dict) else None
    m=[rgb(int(v,16)) for v in M[skin][1]]
    met={'#':m[0],'d':m[1],'D':m[2],'M':m[3],'L':m[4],'W':m[5]}
    w=pieces*8; im=Image.new('RGBA',(w+16,12),(0,0,0,0)); x=8
    u=skin%2*108+40; v=skin//2*52
    top=BF.crop((u,v+8,u+16,v+16)).resize((8,4),Image.NEAREST); bot=BF.crop((u,v+36,u+16,v+44)).resize((8,4),Image.NEAREST)
    for i in range(pieces): im.alpha_composite(top,(x+i*8,0)); im.alpha_composite(bot,(x+i*8,8))
    d=ImageDraw.Draw(im); d.rectangle((x,4,x+w-1,7),fill=(0x14,0x0E,0x1A,255))
    c=rgb(COL[defense//100%10]); f=max(1,round(w*defense/(defense+100)))
    for row,colr in enumerate((mix(c,rgb(0x1B1438),.22),mix(c,(255,255,255),.5),c,mix(c,rgb(0x1B1438),.5))): d.rectangle((x,4+row,x+f-1,4+row),fill=colr)
    for i in range(min(defense//1000,(w-4)//5)): d.rectangle((x+2+i*5,1,x+5+i*5,2),fill=m[0]); d.rectangle((x+3+i*5,1,x+4+i*5,2),fill=(255,255,255,255))
    d.rectangle((x-1,0,x-1,11),fill=m[0]); d.rectangle((x+w,0,x+w,11),fill=m[0])
    for rows,ox in ((L,x-7),(R,x+w+1)):
        for j,r in enumerate(rows):
            for i,k in enumerate(r):
                if k!='.': im.putpixel((ox+i,j),c if k=='g' else met[k])
    return im
if __name__=='__main__':
    vals=[40,150,280,390,450,520,640,760,880,990,1200,2350,3139,5600]; S=7
    F=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',26)
    sheet=Image.new('RGB',(2*(72*S+150)+30,(len(vals)+1)//2*(12*S+22)+20),(143,170,230)); dr=ImageDraw.Draw(sheet)
    for n,vv in enumerate(vals):
        b=bar(vv); b=b.resize((b.width*S,b.height*S),Image.NEAREST); cx=15+(n%2)*(72*S+150); cy=14+(n//2)*(12*S+22)
        dr.text((cx,cy+24),format(vv,','),font=F,fill=(30,30,50)); sheet.paste(b,(cx+110,cy),b)
    sheet.save('/home/claude/final6/defense-bar-colors.png'); print(sheet.size)
