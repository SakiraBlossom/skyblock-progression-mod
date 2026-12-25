# The holder the user picked: their own ornament turned 45 degrees (vat-turned.json, made by rotate.py),
# with the straight spike on top bent into a curl: up, over to the left and down again, ending in a knob,
# the same build as the curl at the lower left. Writes vat45.json, which ManaVat.java's ROWS are copied from.
import json
V=json.load(open('vat-turned.json')); rows=[list(r) for r in V['rows']]; W=V['w']
UP=5                                                   # the curl needs five more rows above
rows=[['.']*W for _ in range(UP)]+rows
# It turns to the LEFT, back over the holder, and is built like the holder's other curl (lower left): a band two pixels thick with a knob at its end.
CURL={-5:(24,"####"),
      -4:(23,"#LWLM#"),
      -3:(22,"#LLMMMM#"),
      -2:(22,"#LM###M#"),
      -1:(21,"##M#..#M#"),
       0:(21,"#LMM#.#M#"),
       1:(21,"#MDD#.#D#"),
       2:(22,"###..#D#"),
       3:(27,"#d#")}
for y in range(-UP,3):                                 # clear the old spike first
    for x in range(26,W):
        if rows[y+UP][x] in '#DMLWd': rows[y+UP][x]='.'
for y,(x0,s) in CURL.items():
    for i,c in enumerate(s):
        if c!='.' or rows[y+UP][x0+i]!='.': rows[y+UP][x0+i]=c
V.update(rows=[''.join(r) for r in rows],h=V['h']+UP,cy=V['cy']+UP,hook=26)
json.dump(V,open('vat45.json','w'),indent=0)
for i,r in enumerate(V['rows'][:14]): print('%2d'%i,r)
print(V['w'],V['h'],V['cx'],V['cy'])
