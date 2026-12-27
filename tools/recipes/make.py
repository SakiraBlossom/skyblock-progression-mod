"""Makes gui/src/main/resources/recipes.json.gz: every SkyBlock item with every way to get it that the community's list knows.
Source: the NotEnoughUpdates repository (https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO, MIT licence, Copyright (c) 2020 Moulberry); its licence goes into the
same folder. usage: make.py <NotEnoughUpdates-REPO> <resources folder>
  items: [id, name, base item, own picture (Hypixel's resource pack) or "", head texture or "", leather color or -1, glint 0/1, text lines joined by \n, wiki page, what you need first]
  ways:  id -> list of
     ["c", [9 x "id:count" or ""], count]   ["f", ["id:count"...], count, seconds]   ["s", seller, ["id:count"...], count]   ["t", ["id:count"...], count]
     ["k", pet before, ["id:count"...], coins, seconds]   ["d", mob, chance text]   ["b", id of the book one level lower]   ["w", words from the item's own text]
  people: name -> [island, x, y, z]   mobs: name -> [island, level]"""
import sys,json,glob,re,gzip,collections,base64
R,OUT=sys.argv[1],sys.argv[2]
ISL={'hub':'Hub','farming_1':'The Farming Islands','foraging_1':'The Park','foraging_2':'Galatea','foraging_3':'Galatea','combat_1':"Spider's Den",'combat_2':'Blazing Fortress','combat_3':'The End','crimson_isle':'Crimson Isle','mining_1':'Gold Mine','mining_2':'Deep Caverns','mining_3':'Dwarven Mines','crystal_hollows':'Crystal Hollows','mineshaft':'Glacite Mineshafts','garden':'Garden','rift':'The Rift','dungeon_hub':'Dungeon Hub','dungeon':'Dungeons','winter':"Jerry's Workshop",'lotus_atoll':'Lotus Atoll','fishing_1':'Backwater Bayou','dynamic':'Private Island','kuudra':'Kuudra','dark_auction':'Dark Auction'}
plain=lambda s:re.sub('§.','',s)
J={}
for f in glob.glob(R+'/items/*.json'): j=json.load(open(f)); J[j['internalname']]=j
who=re.compile(r' \((NPC|Monster|Boss|Miniboss|Mini-Boss|Mythological Creature|Sea Creature|Animal|Rift NPC)\)$')
npc=lambda k:bool(re.search(r'_(NPC|MONSTER|BOSS|MINIBOSS|ANIMAL|SC|CREATURE)$',k)) or bool(who.search(plain(J[k]['displayname'])))
def amount(s):                                             # "ID:12.0" -> "ID:12"
    m=re.match(r'^(.*):(\d+(?:\.\d+)?)$',s)
    return s+':1' if not m else m[1]+':'+('%d'%float(m[2]) if float(m[2])==int(float(m[2])) else m[2])
ident=lambda s:amount(s).rsplit(':',1)[0]
PETS=json.load(open(R+'/constants/petnums.json')); ways=collections.defaultdict(list); people={}; mobs={}
def add(k,w):
    if w not in ways[k]: ways[k].append(w)
def grid(r): return [amount(r.get(a+b)) if r.get(a+b) else '' for a in 'ABC' for b in '123']
islands=collections.Counter()
for k in sorted(J):
    j=J[k]; name=who.sub('',plain(j['displayname'])).strip()
    if j.get('recipe') and any(j['recipe'].get(a+b) for a in 'ABC' for b in '123'): add(k,['c',grid(j['recipe']),int(j['recipe'].get('count',1) or 1)])
    for r in j.get('recipes') or []:
        t=r['type']
        if t=='crafting': add(r.get('overrideOutputId',k),['c',grid(r),int(r.get('count',1) or 1)])
        elif t=='forge': add(r.get('overrideOutputId',k),['f',[amount(x) for x in r['inputs']],int(r.get('count',1) or 1),int(r.get('duration',0) or 0)])
        elif t=='npc_shop':
            a=amount(r['result']); add(ident(r['result']),['s',name,[amount(x) for x in r['cost']],int(float(a.rsplit(':',1)[1]))])
            if 'x' in j: people[name]=[ISL.get(j.get('island'),''),j['x'],j['y'],j['z']]; islands[j.get('island')]+=1
        elif t=='trade': a=amount(r['result']); add(ident(r['result']),['t',[amount(r['cost'])],int(float(a.rsplit(':',1)[1]))])
        elif t=='katgrade': add(r['output'],['k',r['input'],[amount(x) for x in r.get('items') or []],int(r.get('coins',0)),int(r.get('time',0))])
        elif t=='drops':
            mob=plain(r.get('name') or name).strip(); mobs[mob]=[ISL.get(r.get('panorama'),''),int(r.get('level',0) or 0)]; islands[r.get('panorama')]+=1
            for d in r['drops']: add(ident(d['id']) if re.search(r':\d+(\.\d+)?$',d['id']) else d['id'],['d',mob,str(d.get('chance') or '')])
BASE={'skull':'player_head','deadbush':'dead_bush','reeds':'sugar_cane','snow_layer':'snow','web':'cobweb','waterlily':'lily_pad','noteblock':'note_block','brick_block':'bricks','wooden_door':'oak_door','fence':'oak_fence','sign':'oak_sign','bed':'red_bed','boat':'oak_boat','log':'oak_log','log2':'acacia_log','planks':'oak_planks','sapling':'oak_sapling','leaves':'oak_leaves','leaves2':'acacia_leaves','wool':'white_wool','carpet':'white_carpet','dye':'ink_sac','fish':'cod','cooked_fish':'cooked_cod','stained_glass':'white_stained_glass','stained_glass_pane':'white_stained_glass_pane','stained_hardened_clay':'white_terracotta','hardened_clay':'terracotta','melon_block':'melon','speckled_melon':'glistering_melon_slice','netherbrick':'nether_brick','fireworks':'firework_rocket','firework_charge':'firework_star','record_cat':'music_disc_cat','spawn_egg':'pig_spawn_egg','tallgrass':'short_grass','red_flower':'poppy','yellow_flower':'dandelion','double_plant':'sunflower','golden_rail':'powered_rail','slime':'slime_block','lit_pumpkin':'jack_o_lantern','stonebrick':'stone_bricks','monster_egg':'infested_stone','wooden_slab':'oak_slab','stone_slab':'smooth_stone_slab','wooden_pressure_plate':'oak_pressure_plate','wooden_button':'oak_button','trapdoor':'oak_trapdoor','fence_gate':'oak_fence_gate','quartz_ore':'nether_quartz_ore','nether_brick':'nether_bricks','end_bricks':'end_stone_bricks','mob_spawner':'spawner','potion':'potion','map':'filled_map','banner':'white_banner','command_block':'command_block','grass':'grass_block','lit_furnace':'furnace','lit_redstone_lamp':'redstone_lamp','magma':'magma_block','snow':'snow_block','piston_head':'piston','unlit_redstone_torch':'redstone_torch','brown_mushroom_block':'brown_mushroom_block','coal':'coal'}
items=[]; words=0; books=0; src=0
for k in sorted(J):
    if npc(k): continue
    j=J[k]; n=j['nbttag']; name=j['displayname']; lore=[l for l in j['lore']]
    m=re.search(r'ItemModel:"([^"]+)"',n); own=''; base=j['itemid'].replace('minecraft:',''); base=BASE.get(base,base)
    if m and m[1].startswith('minecraft:'): base=m[1][10:]
    elif m: own=m[1]
    head=''
    t=re.search(r'Value:"([A-Za-z0-9+/=]{40,})"',n)
    if t:
        try: u=re.search(r'texture/([0-9a-f]{30,70})',base64.b64decode(t[1]+'===').decode('utf8','ignore')); head=u[1] if u else ''
        except Exception: pass
    c=re.search(r'display:\{[^}]*?color:(\d+)',n) or re.search(r'[{,]color:(\d+)',n); color=int(c[1]) if c and base.startswith('leather_') else -1
    glint=int(bool(re.search(r'[{,]ench:\[',n)) or base=='enchanted_book' and False)
    text=[plain(l) for l in lore]
    # an enchanted book is called after its enchantment; and its own text names where it comes from
    if plain(name)=='Enchanted Book':
        t=[l for l in lore if re.match(r'^(§.)+[A-Z]',l) and re.search(r' (I|II|III|IV|V|VI|VII|VIII|IX|X)$',plain(l))]
        if t: name='§9'+plain(t[0])
        b=k.split(';')
        if len(b)==2 and b[1].isdigit() and int(b[1])>1 and b[0]+';'+str(int(b[1])-1) in J and any('Combinable in Anvil' in l for l in text): add(k,['b',b[0]+';'+str(int(b[1])-1)]); books+=1
    if 'Sources:' in text:
        for l in text[text.index('Sources:')+1:]:
            if not l.strip().startswith('- '): break
            add(k,['w',l.strip()[2:]]); src+=1
    # "Obtained from ..." and the like, in the item's own words
    joined=re.sub(r'\s+',' ',' '.join(l if l.strip() else '|' for l in text)); m=re.search(r'(?:^|\| ?|\. )((?:Can be )?(?:Obtained|Dropped|Found|Earned|Rewarded|Awarded|Purchased|Bought|Given)\b[^|.!]{6,150})',joined)
    if m and not [w for w in ways[k] if w[0]!='w']: add(k,['w',m[1].strip()]); words+=1
    info=[u for u in j.get('info') or [] if 'wiki' in u]; page=next((u for u in info if 'minecraft.wiki' in u),next(iter(info),'')); page=page.rsplit('/w/',1)[-1].rsplit('/wiki/',1)[-1]
    need=j.get('crafttext') or (', '.join('Slayer '+j['slayer_req'].replace('_',' ').title() for _ in [0]) if j.get('slayer_req') else '')
    # a pet: its text at level 100
    if '{LVL}' in name:
        name=re.sub(r'^§7\[Lvl \{LVL\}\] ','',name)+' Pet'; p,t=k.split(';'); q=(PETS.get(p,{}).get(dict(enumerate(('COMMON','UNCOMMON','RARE','EPIC','LEGENDARY','MYTHIC'))).get(int(t))) or {}).get('100') or {}
        num=lambda v:('%g'%round(float(v),2))
        lore=[re.sub(r'\{(\w+)\}',lambda m:'100' if m[1]=='LVL' else num(q['otherNums'][int(m[1])]) if m[1].isdigit() and int(m[1])<len(q.get('otherNums',[])) else num(q['statNums'][m[1]]) if m[1] in q.get('statNums',{}) else '?',l) for l in lore]; lore=lore[:1]+['§8At level 100']+lore[1:]
    items.append([k,name,base,own,head,color,glint,'\n'.join(lore),page,re.sub('^Requires: ?','',need).strip()])
known={i[0] for i in items}; ways={k:v for k,v in ways.items() if k in known}
E={'v':1,'items':items,'ways':ways,'people':{k:v for k,v in people.items()},'mobs':mobs}
raw=json.dumps(E,ensure_ascii=False,separators=(',',':')).encode(); z=gzip.compress(raw,9,mtime=0); open(OUT+'/recipes.json.gz','wb').write(z)
open(OUT+'/recipes-licence.txt','w').write('The list of items and recipes (recipes.json.gz) is made from the NotEnoughUpdates repository,\nhttps://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO\n\n'+open(R+'/LICENSE').read())
kinds=collections.Counter(w[0] for v in ways.values() for w in v)
print(len(items),'items,',len(ways),'with a way,',dict(kinds),'| anvil',books,'sources',src,'own words',words,'|',len(raw)//1024,'KB raw',len(z)//1024,'KB packed'); print('heads',sum(bool(i[4]) for i in items),'bases',len({i[2] for i in items})); print('islands',[i for i in islands if i not in ISL])
