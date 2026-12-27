"""Makes the fairy soul checklists for the chart mod (souls.json) and for the website (SUB_CHECKLISTS).

The places come from the NotEnoughUpdates repository (constants/fairy_souls.json, MIT licence, (c) 2020 Moulberry and the NEU contributors); the words
"near ..." are made here from our own map: the person who stands closest. The souls without a place of their own are described from the wiki.
usage: make.py <NEU repository> <maps.json> <souls.json to write> [<site checklist json to write>]
"""
import json, math, sys, re
neu, maps, out = sys.argv[1:4]
S = json.load(open(neu + '/constants/fairy_souls.json')); M = {m['id']: m for m in json.load(open(maps))}
NPC = lambda ids: [n for i in ids for n in M[i]['npcs']]
# key in the list, name, the names Hypixel's player list may use for it, our maps, the quest it belongs to
ISLES = [('hub', 'Hub', ['Hub'], ['hub'], 'hub'), ('farming_1', 'The Farming Islands', ['The Farming Islands', 'The Barn', 'Mushroom Desert'], ['barn', 'desert'], 'farming'),
 ('mining_1', 'Golemforge', ['Golemforge', 'Gold Mine'], ['gold'], 'mining'), ('mining_2', 'Deep Caverns', ['Deep Caverns'], ['deep'], 'mining'), ('mining_3', 'Dwarven Mines', ['Dwarven Mines'], ['mines'], 'mining'),
 ('combat_1', "Spider's Den", ["Spider's Den"], ['spider'], 'combat'), ('combat_3', 'The End', ['The End'], ['end'], 'combat'), ('crimson_isle', 'Crimson Isle', ['Crimson Isle'], ['crimson'], 'combat'),
 ('foraging_1', 'The Park', ['The Park'], ['park'], 'wild'), ('foraging_2', 'Moonglade Marsh', ['Moonglade Marsh', 'Galatea'], ['galatea'], 'wild'), ('foraging_3', 'Torrhus Canyon', ['Torrhus Canyon', 'Galatea'], ['galatea'], 'wild'),
 ('safari', 'Critter Safari', ['Safari', 'Critter Safari'], [], 'wild'), ('fishing_1', 'Backwater Bayou', ['Backwater Bayou'], ['bayou'], 'wild'), ('lotus_atoll', 'Lotus Atoll', ['Lotus Atoll'], ['lotus'], 'wild'),
 ('dungeon_hub', 'Dungeon Hub', ['Dungeon Hub'], ['dhub'], 'misc'), ('winter', "Jerry's Workshop", ["Jerry's Workshop"], ['jerry'], 'misc')]
EXTRA = {'farming': ('The Garden', ["Garden: finish the first order Tia the Fairy gives you when she visits", "Garden: finish the first order Bruuh gives you when he visits"]),
 'mining': ('Glacite Mineshafts', ["In a Fairy Mineshaft, near the Vanguard corpse"]),
 'misc': ('Without a fixed place', ["Fishing: your 2nd treasure catch", "Fishing: your 9th treasure catch", "Fishing: your 24th treasure catch", "Fishing in a Fairy Grotto (0.5% chance), first", "Fishing in a Fairy Grotto (0.5% chance), second"]
  + ["Catacombs: a soul in one of the rooms, %d of 8" % i for i in range(1, 9)] + ["One in the Rift", "The Placeable Fairy Soul on somebody's Private Island"])}
isles, site = [], {}
for key, name, areas, ids, quest in ISLES:
    souls = []
    for s in S[key]:
        x, y, z = (int(float(v)) for v in s.replace(':', ',').split(',')[:3])
        near = sorted((math.dist((x, y, z), n[1:4]), n[0]) for n in NPC(ids))
        d, who = near[0] if near else (99, '')
        souls.append([x, y, z, 'near ' + who if d <= 22 else ''])
    isles.append({'id': key, 'name': name, 'areas': areas, 'quest': 'hub:fairy-souls-' + quest, 'souls': souls})
    site.setdefault('hub:fairy-souls-' + quest, []).append({'title': '%s (%d souls)' % (name, len(souls)), 'items': ['%s #%d (%d, %d, %d)%s' % (name, i + 1, x, y, z, ' ' + h if h else '') for i, (x, y, z, h) in enumerate(souls)]})
for quest, (name, items) in EXTRA.items():
    isles.append({'id': 'x-' + quest, 'name': name, 'areas': [], 'quest': 'hub:fairy-souls-' + quest, 'souls': [], 'extra': items})
    site['hub:fairy-souls-' + quest].append({'title': '%s (%d soul%s)' % (name, len(items), '' if len(items) == 1 else 's'), 'items': items})
# the way Hypixel's own lists go: a page per quest, islands as above
order = {q: i for i, q in enumerate(('hub', 'farming', 'mining', 'combat', 'wild', 'misc'))}
isles.sort(key=lambda i: order[i['quest'].rsplit('-', 1)[1]])
json.dump(isles, open(out, 'w'), ensure_ascii=False, separators=(',', ':'))
if len(sys.argv) > 4: json.dump(site, open(sys.argv[4], 'w'), ensure_ascii=False)
total = sum(len(i['souls']) + len(i.get('extra', [])) for i in isles)
print(total, 'souls;', {q.rsplit('-', 1)[1]: sum(len(x['items']) for x in v) for q, v in site.items()}, 'with "near":', sum(1 for i in isles for s in i['souls'] if s[3]))
assert total == 295
