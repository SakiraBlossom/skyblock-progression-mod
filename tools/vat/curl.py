# The holder the user picked: their own ornament turned 45 degrees (vat-turned.json, made by rotate.py),
# with the straight spike on top bent into a curl: up, over to the left and back in, ending in a small ball,
# the same kind of curl as the one at the lower left. Writes vat45.json, which ManaVat.java's ROWS are copied from.
import json
V=json.load(open('vat-turned.json')); rows=[list(r) for r in V['rows']]; W=V['w']
UP=4                                                   # the curl needs four more rows above
rows=[['.']*W for _ in range(UP)]+rows
CURL={-4:(24,"####"),                                 # it curls to the LEFT, back over the holder (the user's wish; first it went right)
      -3:(23,"#LWLL#"),
      -2:(22,"#LL##LM#"),
      -1:(22,"#L#..#M#"),
       0:(22,"#M##.#M#"),
       1:(22,"#MD#.#M#"),
       2:(22,".##..#M#"),
       3:(27,"#D#")}
for y in range(-4,3):                                  # clear the old spike first
    for x in range(26,W): 
        if y+UP<UP+3 and rows[y+UP][x] in '#DMLWd' and y<3: rows[y+UP][x]='.'
for y,(x0,s) in CURL.items():
    for i,c in enumerate(s):
        if c!='.' or rows[y+UP][x0+i]!='.': rows[y+UP][x0+i]=c
V.update(rows=[''.join(r) for r in rows],h=V['h']+UP,cy=V['cy']+UP,hook=26)
json.dump(V,open('vat45.json','w'),indent=0)
for i,r in enumerate(V['rows'][:14]): print('%2d'%i,r)
print(V['w'],V['h'],V['cx'],V['cy'])
