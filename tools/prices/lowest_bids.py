"""Reads Hypixel's own public list of all auctions and writes the lowest Buy It Now price of every item into one small file.

The list needs no key. It has some 46 pages of 1,000 auctions, about 56 MB in all; too much for a game to load again and again, so this runs
once an hour on GitHub (.github/workflows/prices.yml) and the QOL mod only loads the small result. Nothing about players is kept: just item and price.

usage: lowest_bids.py <file to write>
"""
import base64, gzip, json, struct, sys, time, urllib.request

LIST = 'https://api.hypixel.net/v2/skyblock/auctions?page=%d'
# one name for many different things, so one price would mean nothing (or the Bazaar sells them)
SKIP = {'ENCHANTED_BOOK', 'POTION', 'RUNE', 'UNIQUE_RUNE', 'NEW_YEAR_CAKE', 'ATTRIBUTE_SHARD'}


def page(n):
    for wait in (2, 5, 15, 0):
        try:
            ask = urllib.request.Request(LIST % n, headers={'User-Agent': 'Skyblock-Progression-price-list', 'Accept-Encoding': 'gzip'})
            with urllib.request.urlopen(ask, timeout=40) as got:
                raw = got.read()
                if got.headers.get('Content-Encoding') == 'gzip': raw = gzip.decompress(raw)
            out = json.loads(raw)
            if out.get('success'): return out
        except Exception as e: print('page', n, 'failed:', e, file=sys.stderr)
        time.sleep(wait)
    return None


class Nbt:
    """Just enough of the game's data format to read an item."""
    def __init__(s, raw): s.b, s.i = raw, 0
    def num(s, f): v = struct.unpack_from('>' + f, s.b, s.i)[0]; s.i += struct.calcsize(f); return v
    def text(s): n = s.num('H'); v = s.b[s.i:s.i + n].decode('utf-8', 'replace'); s.i += n; return v
    def value(s, t):
        if t in (1, 2, 3, 4, 5, 6): return s.num(' bhiqfd'[t])
        if t in (7, 11, 12): n = s.num('i'); s.i += n * {7: 1, 11: 4, 12: 8}[t]; return None
        if t == 8: return s.text()
        if t == 9: k = s.num('b'); n = s.num('i'); return [s.value(k) for _ in range(n)]
        if t == 10:
            out = {}
            while True:
                k = s.num('b')
                if k == 0: return out
                name = s.text(); out[name] = s.value(k)
        raise ValueError('tag %d' % t)
    def root(s): s.num('b'); s.text(); return s.value(10)


def item(data):
    """The name an item has in Hypixel's data and how many there are. A pet's price hangs on its kind and rarity: PET:TYPE:TIER."""
    one = Nbt(gzip.decompress(base64.b64decode(data))).root()['i'][0]
    extra = one['tag']['ExtraAttributes']; name = extra['id']
    if name == 'PET': p = json.loads(extra['petInfo']); name = 'PET:%s:%s' % (p['type'], p['tier'])
    return name, max(1, one.get('Count', 1))


def main(to):
    first = page(0)
    if not first: sys.exit('Hypixel did not answer')
    low, seen, bad, lost, pages = {}, 0, 0, 0, first['totalPages']
    for n in range(pages):
        got = first if n == 0 else page(n)
        if not got: lost += 1; continue
        for a in got['auctions']:
            if not a.get('bin') or a.get('claimed'): continue
            seen += 1
            try:
                data = a['item_bytes']; name, count = item(data['data'] if isinstance(data, dict) else data)
            except Exception: bad += 1; continue
            if name in SKIP: continue
            each = a['starting_bid'] / count
            if name not in low or each < low[name]: low[name] = each
    print('%d pages (%d lost), %d Buy It Now auctions, %d unreadable, %d items' % (pages, lost, seen, bad, len(low)))
    if lost > pages // 10 or bad > seen // 10 or len(low) < 500: sys.exit('Too much is missing; the old list stays')
    with open(to, 'w') as f: json.dump({'about': "Lowest Buy It Now price of every item, from Hypixel's public auction list", 'at': first['lastUpdated'], 'bids': {k: round(low[k], 1) if low[k] < 100 else round(low[k]) for k in sorted(low)}}, f, separators=(',', ':'))


if __name__ == '__main__': main(sys.argv[1])
