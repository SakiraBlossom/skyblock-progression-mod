"""Drags and zooms the map of a local copy of the site and measures the time per frame. usage: bench.py <folder> [width height]"""
import sys, json, threading, http.server, functools, asyncio
from playwright.async_api import async_playwright
folder=sys.argv[1]; W,H=(int(sys.argv[2]),int(sys.argv[3])) if len(sys.argv)>3 else (1920,1000)
class Q(http.server.SimpleHTTPRequestHandler):
    def log_message(s,*a): pass
srv=http.server.ThreadingHTTPServer(('127.0.0.1',0),functools.partial(Q,directory=folder)); threading.Thread(target=srv.serve_forever,daemon=True).start()
JS='''async([k,kind])=>{const m=document.getElementById('map'),r=m.getBoundingClientRect(),sv=d3.select(m),cx=r.left+r.width/2,cy=r.top+r.height/2;
 const c=k<0.1?[0,0]:[0,-200];const ev=(t,x,y,b)=>new MouseEvent(t,{bubbles:true,cancelable:true,view:window,clientX:x,clientY:y,button:0,buttons:b});const wh=(d)=>m.dispatchEvent(new WheelEvent('wheel',{bubbles:true,cancelable:true,view:window,clientX:cx,clientY:cy,deltaY:d}));
 wh(-Math.log2(k/m.__zoom.k)/0.002);await new Promise(r=>setTimeout(r,400));const t=m.__zoom,dx=(r.width/2-(t.x+c[0]*t.k)),dy=(r.height/2-(t.y+c[1]*t.k));m.dispatchEvent(ev('mousedown',cx,cy,1));window.dispatchEvent(ev('mousemove',cx+dx,cy+dy,1));window.dispatchEvent(ev('mouseup',cx+dx,cy+dy,0));await new Promise(r=>setTimeout(r,700));
 const T=[];let l=performance.now();const N=kind==='pan'?40:30;
 if(kind==='pan')m.dispatchEvent(ev('mousedown',cx,cy,1));
 for(let i=0;i<N;i++){await new Promise(r=>requestAnimationFrame(r));const n=performance.now();if(i>1)T.push(n-l);l=n;const a=i/N;
  if(kind==='pan')window.dispatchEvent(ev('mousemove',cx+Math.sin(a*12)*260,cy+Math.sin(a*9)*160,1));else m.dispatchEvent(new WheelEvent('wheel',{bubbles:true,cancelable:true,view:window,clientX:cx,clientY:cy,deltaY:i<N/2?14:-14}))}
 if(kind==='pan')window.dispatchEvent(ev('mouseup',cx,cy,0));
 const e0=performance.now();await new Promise(r=>setTimeout(r,170));await new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(r)));const stop=performance.now()-e0-170;
 T.sort((a,b)=>a-b);return {avg:+(T.reduce((a,b)=>a+b,0)/T.length).toFixed(1),p95:+T[Math.floor(T.length*.95)].toFixed(1),stop:+stop.toFixed(0),k:+m.__zoom.k.toFixed(3),x:Math.round(m.__zoom.x)}}'''
async def main():
    async with async_playwright() as p:
        b=await p.chromium.launch(args=['--disable-frame-rate-limit','--disable-gpu-vsync'])
        pg=await b.new_page(viewport={'width':W,'height':H}); await pg.route('**/*',lambda r: r.continue_() if '127.0.0.1' in r.request.url or r.request.url.startswith('data:') else r.abort())
        errs=[]; pg.on('pageerror',lambda e:errs.append(str(e)))
        await pg.goto(f'http://127.0.0.1:{srv.server_port}/index.html'); await pg.wait_for_timeout(3000); c=await pg.context.new_cdp_session(pg); await c.send('Performance.enable')
        async def met(): return {m['name']:m['value'] for m in (await c.send('Performance.getMetrics'))['metrics']}
        for k,name in ((1.0,'near'),(0.42,'middle'),(0.2,'far'),(0.09,'overview')):
            for kind in ('pan','zoom'):
                a=await met(); r=await pg.evaluate(JS,[k,kind]); z=await met(); n=40 if kind=='pan' else 30
                print(f"{name:9}{kind:5} {r['avg']:7.1f} ms/frame  p95 {r['p95']:7.1f}  stop {r['stop']:5.0f} (k {r['k']}) | per frame: style {1000*(z['RecalcStyleDuration']-a['RecalcStyleDuration'])/n:5.1f} layout {1000*(z['LayoutDuration']-a['LayoutDuration'])/n:5.1f} script {1000*(z['ScriptDuration']-a['ScriptDuration'])/n:5.1f}",flush=True)
        if errs: print('ERRORS',errs[:3])
        await b.close()
asyncio.run(main())
