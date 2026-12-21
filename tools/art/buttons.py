"""All button pictures, drawn pixel by pixel (own art). 16 x 16 each with the outline; icons.png keeps the order of Skin.Icon"""
from lo import *
PL=dict(D='6b4323',B='99683a',N='c08a4e',L='e6bd80', g='a8741a',G='e8ac2a',Y='ffd95a',W='fff6c8', k='4a4f5c',s='7d8594',S='b4bcc8',V='eef2f7', r='8a1f2e',R='d63c46',P='ff8a80', m='a83a74',M='e86aa4',Q='ffb8d6',
 b='234a9a',U='3f86e0',C='8cc8ff', e='2f6b34',E='58a844',F='a6e068', v='5a34a0',X='9a66e6',Z='d4b4ff', p='c9ab7c',q='efdcb4', t='1f7f8c',T='3cc6cc',c='a8f4ee', o='1e1420')
I={}
def add(n,s): r=[l for l in s.split()]; assert all(len(l)==14 for l in r),(n,[l for l in r if len(l)!=14]); assert len(r)<=14,n; I[n]=r
add('STORAGE',".LLLLLLLLLLLL. LNNNNNNNNNNNNB LNBBBBBBBBBBNB LNNNNNNNNNNNNB LNBBBBBBBBBBNB BBBBBSVVSBBBBD ooooosSSsooooo LNNNNsoosNNNNB LNBBBsSSsBBBNB LNNNNNssNNNNNB LNBBBBBBBBBBNB LNNNNNNNNNNNNB BBBBBBBBBBBBBD")
add('ACCESSORY',"....QM..MQ.... ...QMMQQMMm... ....MMMMMm.... ...GYYYYYGg... ....MMMMMm.... ..QMMMMMMMMm.. .QMMMQQMMMMMm. .QMMQYYYGMMMm. QMMMYWYYGgMMMm QMMMYYYGGgMMMm QMMMMYGGgMMMMm mMMMMMggMMMMmm .mMMMMMMMMMmm. ..mmmmmmmmmm..")
add('SACKS',"...N.LNNL.N... ...LNNNNNNB... ....NNNNNB.... ...qppqpppq... ....LNNNNB.... ..LLNNNNNNNB.. .LLNNNNNNNNNB. .LNNNGYGNNNNB. LLNNGYWYGNNNBB LNNNGYYYGNNNBB LNNNNGGGNNNNBB BNNNNNNNNNNBBB .BNNNNNNNNBBB. ..BBBBBBBBBB..")
add('QUIVER',"..RP.RP.RP.... ..RP.RP.RP.... ..rR.rR.rR.... ...L..L..L.... .GYYYYYYYYYG.. .gGGGGGGGGGg.. ..LNNNNNNNB... ..LNBBBBNNB... ..LNBYYBNNB... ..LNBYYBNNB... ..LNBBBBNNB... ..LNNNNNNNB... .gGGGGGGGGGg.. ..BBBBBBBBB...")
add('POTION',".....NLN...... .....BNB...... .....VCV...... ....SVCVS..... .....VCS...... ....VCCCS..... ...VCCCCCS.... ..VXXXXXXXS... ..CZXXZXXXv... .VZXXXXXXXXv.. .CXXXXXZXXXv.. .SXXZXXXXXvv.. ..vXXXXXXvv... ...vvvvvvv....")
add('FISHING',"...........LB. ..........LBV. .........LB.V. ........LB..V. .......LB...V. ......LB....V. .....LB.....V. ....LB......V. ...LBSS....RRR ..LBSkS....RPR .LB.SS.....VVV NB.........SVS DB............ ..............")
add('CRAFTING',"DDDDDDDDDDDDDD DLLLDLLLDLLLND DLNNDLNNDLNNND DDDDDDDDDDDDDD DLLLDLLLDLLLND DLNNDLNNDLNNND DDDDDDDDDDDDDD DLLLDLLLDLLLND DLNNDLNNDLNNND BBBBBBBBBBBBBB DNSVSNNNSVSVND DNkLkNNNkLkNND DNNLNNNNNLNNND DDDDDDDDDDDDDD")
add('QUESTS',"..mmmmmmmmmm.. .mMMMMMMMMMMm. .mMQMMMMMMMMm. .mMMMQYYQMMMm. .mMMQYWYYQMMm. .mMMYWYYGYMMm. .mMMQYYGYQMMm. .mMMMQYYQMMMm. .mMMMMMMMMMMm. .mMQMMMMMMMMm. .mqqqqqqqqqqm. .mVqqqqqqqqpm. ..mmmmmmmmmm..")
add('COLLECTIONS',"LLLLLLLLLLLLLL LBBBBBBBBBBBBN LBCCCCCCCCCCBN LBCCVVCCCYYCBN LBCVVVVCCYYCBN LBCCCCCCCCCCBN LBCCCCFFCCCCBN LBCCFFEEFCCCBN LBFFEEEEEFFCBN LBEEEEEEEEEFBN LBeeEEeeEEEEBN LBBBBBBBBBBBBN NNNNNNNNNNNNNB")
add('SKILLS',"...........ccT ..........cTTT .........cTTt. ........cTTt.. .......cTTt... ......cTTt.... .GG..cTTt..... .gGGcTTt...... ..gGGTt....... ...gGGG....... ..NBgGGG...... .NB..gGg...... YG............ gg............")
add('RECIPES',".EEEE....EEEE. EqqqqEEEEqqqqE EVqqqqeeVqqqqE EVpppqeeVpppqE EVqqqqeeVqqqqE EVppqqeeVppqqE EVqqqqeeVqqqqE EVpppqeeVpppqE EVqqqqeeVqqqqE EVVVVqeeVVVVqE eEEEEEeeEEEEEe .eeeeeeeeeeee.")
add('PETS',"...LLN..LLN... ...LNN..LNN... ...LNN..LNN... LLN.NB..NB.LLN LNN........LNN LNN..QMMM..LNN .NB.QMMMMm.NB. ...QMMMMMMm... ..QMMMMMMMMm.. ..MMMMMMMMMm.. ..MMMMMMMMmm.. ..mMMMmmMMmm.. ...mmm..mmm...")
add('WARDROBE',"..XZZ....ZXX.. .XZXXv..vXXXv. XZXXXXvvXXXXXv XXXXXXXXXXXXXv XXvXXYYYYXXvXv .vvXXYWGgXXvv. ...XXYGGgXX... ...ZXXggXXv... ...ZXXXXXXv... ...GYYYYYYG... ...ZXXXXXXv... ...XXXXXXXv... ...vvXXXXvv...")
add('TRAVEL',"....GYYYYG.... ..GYYVVVVYYG.. .GYVVVVVVVVYg. .YVVVVVVVRRVG. GYVVVVVVRRrVGg YVVVVVVRRrVVVG YVVVVVkkrVVVVG YVVVVUkkVVVVVG YVVVUUbVVVVVVG GYVUUbVVVVVVGg .YVUbVVVVVVVG. .GYVVVVVVVVGg. ..gGGVVVVGGg.. ....gGGGGg....")
add('CALENDAR',"..SS......SS.. RRSkRRRRRRSkRR RPSkPPPPPPSkPr RRRRRRRRRRRRRr rrrrrrrrrrrrrr VVVVVVVVVVVVVq VSSVSSVSSVSSVq VVVVVVVVVVVVVq VSSVSSVRRVSSVq VVVVVVVRRVVVVq VSSVSSVSSVVVVq VVVVVVVVVVVVVq pppppppppppppp")
add('TRADES',".....FFF...... ....FFFEE..... ...FFFFEEE.... ..FFVFFEEEe... ..FVFFFEEEe... ..FVFFFEEEe... ..FFFFFEEEe... ..FFFFFEEEe... ..FFFFFEEee... ..EFFFFEEee... ...EFFEEee.... ....EEEee..... .....eee......")
add('MENU',"......YY...... ......YY...... .....YWWG..... .....YWWG..... ....YWWWWG.... YYYYWWVVWWGGGG .YWWWVVVVWWWG. ..YWWVVVVWWG.. ...GWWVVWWG... ...YWWWWWWG... ..YWWWGGWWWG.. ..YWGG..GGWG.. .YGG......GGg.")
add('COIN',"....GYYYYG.... ..GYYYYYYYYG.. .GYYGGGGGGYYg. .YYGYYYYYYgYG. GYGYYWWYYYYgGg YYGYWYGGYYYgGG YYGYWYGGYYYgGG YYGYYYGGYYYgGG YYGYYYGGYYYgGG GYGYYYYYYYYgGg .YYgYYYYYYgGG. .GYYggggggGGg. ..gGGGGGGGGg.. ....gggggg....")
add('BANK',".....YYYYY.... ....YWWWWYG... ....YYYYYGG... ....GGGGGGg... ....ggggggg... ..YYYYY.YYYYY. .YWWWWYGWWWWYG .YYYYYGGYYYYGG .GGGGGGgGGGGGg .ggggggggggggg")
add('CHARACTER',"...DDDDDDDD... ..DBBBBBBBBD.. ..DBBBBBBBBD.. ..BLLLLLLLLB.. ..LLVbLLVbLN.. ..LLVbLLVbLN.. ..LLLLNNLLLN.. ..NLLRRRRLNN.. ...NNNNNNNN... .CUUUUUUUUUUb. CUUUUUUUUUUUUb CUCUUUUUUUUbUb LNbUUUUUUUUbLN LNbbGYGGGGbbLN")
add('CLOSE',".RR........RR. RPPR......RPPR RPRRR....RPRRr .RPRRR..RPRRr. ..RPRRRRPRRr.. ...RPRRPRRr... ....RRRRRr.... ....RPRRRr.... ...RPRRRRRr... ..RPRRrrRRRr.. .RPRRr..rRRRr. RPRRr....rRRRr rRRr......rRRr .rr........rr.")
add('VANILLA',".....SSSS..... ..SS.SVVS.SS.. .SVVSVVVVSVSs. .SVVVVVVVVVSs. ..SVVSSSSVVs.. SSVVSkkkksVVss SVVSkooookSVSs SVVSkooookSVSs SSVVSkkkksVSss ..SVVssssVSs.. .SVVVVVVVVSSs. .SVSSVVVSsSSs. ..ss.SSSs.ss.. .....ssss.....")
add('CHECK',"............FF ...........FFE ..........FFEe .........FFEe. FF......FFEe.. FFE....FFEe... FFEE..FFEe.... .FEEEFFEe..... ..FEEEEe...... ...FEEe....... ....ee........")
add('LOCK',"....SVVS...... ...VSssSV..... ..VS....Ss.... ..VS....Ss.... ..Vs....ss.... .YYYYYYYYYG... YWWWWWWWWYGg.. YWYYYooYYYGg.. YYYYooooYYGg.. YYYYYooYYYGg.. YYYYYooYYYGg.. YGGGGGGGGGGg.. .ggggggggggg..")
add('NECKLACE',"..YY......YY.. .YG........GY. .Y..........Y. .Y..........G. .YY........GG. ..Y........G.. ..YY......GG.. ...YY....GG... ....YYGGGG.... .....cTTt..... ....cTTTTt.... ....TTTTtt.... .....TTtt..... ......tt......")
add('CLOAK',"....YYYYYY.... ...RRGYYGRR... ..PRRRggRRRr.. ..PRRRRRRRRr.. ..PRRrRRrRRr.. .PRRRrRRrRRRr. .PRRRrRRrRRRr. .PRRRrRRrRRRr. .PRRrRRRrRRRr. PRRRrRRRRrRRRr PRRRrRRRRrRRRr PRRRrRRRRrRRrr RRRrRRrRRRrRrr rr.rrr.rrr.rr.")
add('BELT',"LLLLLYYYYLLLLL NNNNYWWWYGNNNN NBNBYoooYGBNBN NNNNYoooYGNNNN NNNNYYYYYGNNNN BBBBBGGGGBBBBB")
add('GLOVES',"...LN.LN.LN... ...LN.LN.LN.LN ...LN.LN.LN.LN LN.LNNLNNLNNLN LN.LNNNNNNNNNB LNNLNNNNNNNNNB .LNNNNNNNNNNNB .LNNNNNNNNNNNB ..LNNNNNNNNNB. ...LNNNNNNNB.. ...GYYYYYYGg.. ...GYYYYYYGg.. ...LNNNNNNNB.. ...BBBBBBBBB..")
add('SWAP',"........F..... ........FF.... .FFFFFFFFFF... .FEEEEEEEEEE.. .EEEEEEEEEe... ........Ee.... ........e..... .....Y........ ....YY........ ...YYYYYYYYYY. ..GGGGGGGGGGG. ...gGGGGGGGGg. ....gG........ .....g........")
# boss emblems, in the order of BossBars.emblem()
PL['A']='ff9a3a'
BOSS={}
def boss_(n,s): add(n,s); BOSS[n]=I.pop(n)
boss_('crown',"......YY...... ......YY...... YY...YWWG...YY YG...YWYG...YG .Y...YWYG...G. .YY.YYWYGG.YG. .YWYYWWYYGYYG. .YWWWWYYYYYGG. .YWYYYYYYYYGg. .YYCYYRRYYCGg. .YYUYYRrYYUGg. .GYYYYYYYYGGg. .WWWWWWWWYYYG. .GGGGGGGGGGgg.")
boss_('zombie',".FFFFFFFFFFFE. .FEEEEEEEEEEe. .FEeeEEEEeeEe. .FEEEEEEEEEEe. .FEEEEEEEEEEe. .FEooEEEEooEe. .FERoEEEEoREe. .FEEEEeeEEEEe. .FEEEEeeEEEEe. .FEEooooooEEe. .FEEoVoVooEEe. .EEEEEEEEEEee. .eeeeeeeeeeee.")
boss_('skull',"...VVVVVVVV... ..VVVVVVVVVS.. .VVVVVVVVVVSS. .VVVVVVVVVVSS. .VVoooVVoooSS. .VVoRoVVoRoSS. .VVoooVVoooSs. .VVVVVooVVVSs. ..VVVVooVVSs.. ...VVVVVVSs... ...VoVoVoSs... ...VoVoVoSs... ....SSSSSs....")
boss_('wither',"..ssssssssss.. .sSSSSSSSSSsk. .sSsssssssSsk. .ssssssssssek. .ssssssssssskk .scccossoccck. .scVcossocVck. .ssssssssssk.. .sssskkkksssk. ..ssoooooossk. ..ssVoVoVoskk. ...ssssssssk.. ....kkkkkk....".replace('ssssssssssek','sssssssssssk').replace('.ssssssssssskk','.sssssssssssk.').replace('.ssssssssssk..','.sssssssssssk.').replace('..ssoooooossk.','..ssoooooossk.'))
boss_('dragon',"V............V VS..........SV .VS..XXXX..SV. .SVXXZZZZXXVS. ..XXZXXXXXXX.. ..XZXXXXXXXv.. ..XMMXXXXMMv.. ..XMQMXXMQMv.. ..XXXXXXXXvv.. ...XXXXXXXv... ...XXoXXoXv... ....XXXXXv.... ....vVvVvv.... .....vvvv.....")
boss_('spider',".s..........s. ss.s......s.ss s.ss.ssss.ss.s ..s.sSSsss.s.. .sssssSsssssk. s..sssssssk..s s.ssRRssRRsk.s .sssRPssRPssk. s..ssssssssk.s s.ssRssssRsk.s ..s.sVssVs.s.. .ss..V..V..ss. .s..........s.")
boss_('ender',"....vvvvvv.... ..vvXXXXXXvv.. .vXXZXXXXXXXv. .vXZXXooXXXXv. vXXZXooooXXXXv vXXXXooooXXXXv vXXXXooooXXXXv vXXXXooooXXXXv vXXXXooooXXXXv vXXXXXooXXXXXv .vXXXXXXXXXXv. .vvXXXXXXXXvv. ..vvvXXXXvvv.. ....vvvvvv....")
boss_('flame',"......R....... ......RR...... .....RRR..R... ..R..RAR..RR.. ..RR.RAARRRR.. .RRRRAAAARRR.. .RAARAYAAAARR. RRAAAYYYAAAAR. RAAYYYYYYYAARr RAAYooYYooYAAr RAAYYYYYYYYAAr RRAAYoooYYAARr .RRAAYYYYAARr. ..rRRRRRRRRr..")
ORDER='STORAGE ACCESSORY SACKS QUIVER POTION FISHING CRAFTING QUESTS COLLECTIONS SKILLS RECIPES PETS WARDROBE TRAVEL CALENDAR TRADES MENU COIN BANK CHARACTER CLOSE VANILLA CHECK LOCK NECKLACE CLOAK BELT GLOVES SWAP'.split()
def pic(n,src=None):
    r=(src or I)[n]; h=len(r); o=P(16,16); xs=[x for l in r for x,c in enumerate(l) if c!='.']; ox=1+(14-(max(xs)-min(xs)+1))//2-min(xs); oy=1+(14-h)//2; m=np.zeros((16,16),bool); K_=H('1e1420')
    for y,l in enumerate(r):
        for x,c in enumerate(l):
            if c!='.': m[oy+y,ox+x]=True; o.p(ox+x,oy+y,H(PL[c]))
    for y in range(16):
        for x in range(16):
            if not m[y,x] and any(0<=y+b<16 and 0<=x+a<16 and m[y+b,x+a] for a,b in((1,0),(-1,0),(0,1),(0,-1))): o.p(x,y,K_)
    return o
if __name__=='__main__':
    A=C(256,128)
    for i,n in enumerate(ORDER): A.paste(pic(n).up(),i%8*32,i//8*32)
    a=A.img(); a.save('out/icons.png'); S=Image.new('RGB',(8*22,4*22),'#46321f')
    for i in range(29): t=a.crop((i%8*32,i//8*32,i%8*32+32,i//8*32+32)).resize((16,16),0); S.paste(t,(i%8*22+3,i//8*22+3),t)
    for i,n in enumerate(BOSS): t=pic(n,BOSS).up().img().resize((16,16),0); print(n,end=' '); T=globals().setdefault('T_im',Image.new('RGB',(8*22,22),'#2a1220')); T.paste(t,(i*22+3,3),t)
    T_im.resize((T_im.width*9,T_im.height*9),0).save('/home/claude/n31.png')
    S.resize((S.width*9,S.height*9),0).save('/home/claude/n29.png')
