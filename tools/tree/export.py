"""Takes the places of all nodes from the website's own tree, so the tree in the game has exactly the same shape.
   python3 tools/tree/export.py <website folder> chart/src/main/resources/tree.json"""
import http.server, threading, functools, json, sys
from playwright.sync_api import sync_playwright
site, out = sys.argv[1], sys.argv[2]
class S(http.server.SimpleHTTPRequestHandler):
    def log_message(s, *a): pass
srv = http.server.ThreadingHTTPServer(('127.0.0.1', 0), functools.partial(S, directory=site)); threading.Thread(target=srv.serve_forever, daemon=True).start()
U = 'http://127.0.0.1:%d/' % srv.server_port
src = open(site + '/index.html').read()
m = 'const circles=guides.selectAll("circle")'; assert src.count(m) == 1
src = src.replace(m, 'globalThis.__T={H,links,lpath,RADIAL};' + m)
JS = """()=>{const {H,links,lpath,RADIAL}=__T,R=Math.round;
 const st=[],gr=[],sp=[],at=new Map();
 for(const d of H.descendants()){const a=d.data;
  if(a.type==='stage'){at.set(a.id,'s'+st.length);st.push([a.qStage||a.id==='st-quests'?'q:'+a.id:a.n.id,R(d.px),R(d.py),a.qStage?a.qStage.title:RADIAL[a.n.id]?.title||a.n.n,a.isQuest||a.id==='st-quests'?'quests':a.b])}}
 for(const d of H.descendants()){const a=d.data;
  if(a.type==='substage'){at.set(a.id,'g'+gr.length);gr.push([R(d.px),R(d.py),a.label,+at.get(d.parent.data.id).slice(1),a.items.map(i=>i.id)])}}
 for(const d of H.descendants()){const a=d.data;
  if(a.type==='bundle'){const p=at.get(d.parent.data.id),g=p[0]==='g'?+p.slice(1):-1,s=g<0?+p.slice(1):gr[g][3];at.set(a.id,'p'+sp.length);sp.push([a.items.map(i=>i.id),R(d.px),R(d.py),a.shortLabel||a.label,s,g])}}
 const ns='http://www.w3.org/2000/svg',l=[];
 for(const k of links){const a=at.get(k.source.data.id),b=at.get(k.target.data.id);if(!a||!b)continue;
  const e=[a,b,k.kind||'spoke'];
  if(k.kind==='arc'||k.kind==='r1to2'){const p=document.createElementNS(ns,'path');p.setAttribute('d',lpath(k));const n=k.kind==='arc'?6:14,L=p.getTotalLength(),q=[];for(let i=0;i<=n;i++){const o=p.getPointAtLength(L*i/n);q.push(R(o.x),R(o.y))}e.push(q)}
  l.push(e)}
 return {s:st,g:gr,p:sp,l}}"""
with sync_playwright() as p:
    b = p.chromium.launch(); c = b.new_page(viewport={'width': 1600, 'height': 1000})
    c.route(U, lambda r: r.fulfill(body=src, content_type='text/html')); c.goto(U); c.wait_for_timeout(3000)
    r = c.evaluate(JS); b.close()
chart = json.load(open(out.replace('tree.json', 'chart.json')))
known = {s['id'] for t in chart['stages'] for s in t['steps']} | {q['id'] for q in chart['quests']}
stages = {t['id'] for t in chart['stages']}
print(len(r['s']), 'stages', len(r['g']), 'groups', len(r['p']), 'steps', len(r['l']), 'lines')
print('stages the mod does not know:', [s[0] for s in r['s'] if s[0] not in stages and not s[0].startswith('q:')], '| not in the tree:', stages - {s[0] for s in r['s']})
seen = {i for q in r['p'] for i in q[0]}
print('steps the mod does not know:', sorted(seen - known)[:10], len(seen - known), '| not in the tree:', len(known - seen), sorted(known - seen)[:10])
print('several in one node:', sum(len(q[0]) > 1 for q in r['p']), '| twice:', sum(len(q[0]) for q in r['p']) - len(seen))
json.dump(r, open(out, 'w'), separators=(',', ':'), ensure_ascii=False)
