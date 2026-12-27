import sys, threading, http.server, functools, asyncio
from playwright.async_api import async_playwright
class Q(http.server.SimpleHTTPRequestHandler):
    def log_message(s,*a): pass
async def main():
    async with async_playwright() as p:
        b=await p.chromium.launch()
        for d in sys.argv[1:]:
            s=http.server.ThreadingHTTPServer(('127.0.0.1',0),functools.partial(Q,directory=d)); threading.Thread(target=s.serve_forever,daemon=True).start()
            pg=await b.new_page(viewport={'width':1920,'height':1000}); await pg.route('**/*',lambda r: r.continue_() if '127.0.0.1' in r.request.url or r.request.url.startswith('data:') else r.abort())
            c=await pg.context.new_cdp_session(pg); await c.send('Performance.enable'); met=lambda:c.send('Performance.getMetrics')
            await pg.goto(f'http://127.0.0.1:{s.server_port}/index.html'); await pg.wait_for_timeout(2500); m={x['name']:x['value'] for x in (await met())['metrics']}; print(d.split('/')[-1],'start: script %.0f style %.0f layout %.0f task %.0f ms'%tuple(1000*m[k] for k in('ScriptDuration','RecalcStyleDuration','LayoutDuration','TaskDuration')))
            await c.send('Profiler.enable'); await c.send('Profiler.setSamplingInterval',{'interval':200})
            async def tm(name,js):
                await c.send('Profiler.start'); r=await pg.evaluate('''async(js)=>{const f=eval(js);const o=[];for(let i=0;i<4;i++){const t=performance.now();await f(i);const s=performance.now()-t;await new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(r)));o.push(Math.round(s)+'/'+Math.round(performance.now()-t));await new Promise(r=>setTimeout(r,700))}return o.join('  ')}''',js); pr=(await c.send('Profiler.stop'))['profile']
                self={}; dt=pr['timeDeltas']; idx={n['id']:n for n in pr['nodes']}
                for sid,t in zip(pr['samples'],dt): f=idx[sid]['callFrame']; k=f['functionName']+':'+str(f['lineNumber']+1); self[k]=self.get(k,0)+t/1000
                print('  ',name.ljust(16),'code/until drawn ms:',r,'| top',', '.join('%s %.0f'%x for x in sorted(((k,v) for k,v in self.items() if not k.startswith(('(idle','(program'))),key=lambda x:-x[1])[:7]))
            await tm('typing',"i=>{const q=document.getElementById('q');q.value='hyp'.slice(0,i%4);q.dispatchEvent(new Event('input',{bubbles:true}))}")
            await tm('click a node',"i=>{const g=document.querySelectorAll('g.nd')[20+i*7];g.dispatchEvent(new MouseEvent('click',{bubbles:true}))}")
            await tm('tick',"i=>{const b=document.querySelector('.side .obj-check input,.side .obj-check');b&&b.click();return !!b}")
            await tm('spacing',"i=>{document.getElementById(i%2?'spdn':'spup').click();return new Promise(r=>setTimeout(r,450))}")
            await pg.close()
        await b.close()
asyncio.run(main())
