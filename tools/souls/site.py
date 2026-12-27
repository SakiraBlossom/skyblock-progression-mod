"""Puts the checked soul lists into the website's tree-data.js. usage: site.py <tree-data.js> <site checklist json>"""
import json,re,sys
p,q=sys.argv[1:3]; s=open(p).read(); new=json.load(open(q))
i=s.index('const SUB_CHECKLISTS='); a=s.index('{',i); old,n=json.JSONDecoder().raw_decode(s[a:]); old.update(new)
s=s[:a]+json.dumps(old,ensure_ascii=False,separators=(',',':'))+s[a+n:]
def step(id_,t,note):
    global s
    a=s.index('"id":"%s"'%id_)-1; o,n=json.JSONDecoder().raw_decode(s[a:]); o['t']=t; o['note']=note; s=s[:a]+json.dumps(o,ensure_ascii=False,separators=(',',':'))+s[a+n:]
TIA='Bring every 5 souls to Tia the Fairy (119.5, 65, 147.5) in the Hub. You get: +10 SkyBlock XP for every 5 souls, and backpack slots at some of the trades.'
step('hub:fairy-souls-hub','Fairy Souls: Hub (81 souls)','1. Find all 81 souls of the Hub with the checklist below (bring a Grappling Hook or an Aspect of the End for the high ones). 2. '+TIA)
step('hub:fairy-souls-farming','Fairy Souls: Farming Islands (22 souls)','1. Find the 20 souls on The Farming Islands with the checklist below. 2. Two more come from your Garden: finish the first order of Tia and of Bruuh when they visit. 3. '+TIA)
step('hub:fairy-souls-mining','Fairy Souls: Mining Islands (53 souls)','1. Find 15 souls in Golemforge, 22 in the Deep Caverns, 15 in the Dwarven Mines and 1 in a Glacite Mineshaft with the checklist below. 2. '+TIA)
step('hub:fairy-souls-combat','Fairy Souls: Combat Islands (60 souls)',"1. Find 19 souls in the Spider's Den, 12 in The End and 29 on the Crimson Isle with the checklist below. 2. "+TIA)
step('hub:fairy-souls-wild','Fairy Souls: Park, Galatea & Bayou (52 souls)','1. Find 12 souls in The Park, 13 in Moonglade Marsh, 12 in Torrhus Canyon, 4 in the Critter Safari, 5 in Backwater Bayou and 6 on Lotus Atoll with the checklist below. 2. '+TIA)
step('hub:fairy-souls-misc',"Fairy Souls: Dungeons, Jerry, Fishing & Rift (27 souls)","1. Find 7 souls in the Dungeon Hub and 5 in Jerry's Workshop (open in Late Winter) with the checklist below. 2. The others have no fixed place: 5 from fishing, 8 in the rooms of the Catacombs, 1 in the Rift and 1 Placeable Fairy Soul. 3. "+TIA)
open(p,'w').write(s); print('ok')
