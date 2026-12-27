"""Compares the old and the new map: pictures at rest and in the middle of a drag, clicks, search, spacing, resize, phone."""
import sys, threading, http.server, functools, asyncio, io
import numpy as np
from PIL import Image
from playwright.async_api import async_playwright
class Q(http.server.SimpleHTTPRequestHandler):
    def log_message(s,*a): pass
def serve(d):
    s=http.server.ThreadingHTTPServer(('127.0.0.1',0),functools.partial(Q,directory=d)); threading.Thread(target=s.serve_forever,daemon=True).start(); return s.server_port
GO='''async([k,cx0,cy0])=>{const m=document.getElementById('map'),r=m.getBoundingClientRect(),cx=r.left+r.width/2,cy=r.top+r.height/2;const ev=(t,x,y,b)=>new MouseEvent(t,{bubbles:true,cancelable:true,view:window,clientX:x,clientY:y,button:0,buttons:b});
 m.dispatchEvent(new WheelEvent('wheel',{bubbles:true,cancelable:true,view:window,clientX:cx,clientY:cy,deltaY:-Math.log2(k/m.__zoom.k)/0.002}));await new Promise(r=>setTimeout(r,300));
 const t=m.__zoom,dx=Math.round(r.width/2-(t.x+cx0*t.k)),dy=Math.round(r.height/2-(t.y+cy0*t.k));m.dispatchEvent(ev('mousedown',cx,cy,1));window.dispatchEvent(ev('mousemove',cx+dx,cy+dy,1));window.dispatchEvent(ev('mouseup',cx+dx,cy+dy,0));await new Promise(r=>setTimeout(r,900));return [m.__zoom.k,m.__zoom.x,m.__zoom.y]}'''
async def shot(pg,n):
    b=await pg.screenshot(); im=Image.open(io.BytesIO(b)).convert('RGB'); im.save(f'/tmp/s-{n}.png'); return np.asarray(im).astype(int)
async def main():
    ports=[serve('/home/claude/bench/before'),serve(sys.argv[1])]
    async with async_playwright() as p:
        b=await p.chromium.launch(); 
        for W,H,mob in ((1600,900,False),(390,780,True)):
            pgs=[]
            for port in ports:
                ctx=await b.new_context(viewport={'width':W,'height':H},has_touch=mob,is_mobile=mob); pg=await ctx.new_page(); pg.errs=[]
                await pg.route('**/*',lambda r: r.continue_() if '127.0.0.1' in r.request.url or r.request.url.startswith('data:') else r.abort()); pg.on('pageerror',lambda e,pg=pg:pg.errs.append(str(e)))
                await pg.goto(f'http://127.0.0.1:{port}/index.html'); await pg.wait_for_timeout(2500); pgs.append(pg)
            async def cmp(name):
                a,c=[await shot(pg,f'{name}-{i}') for i,pg in enumerate(pgs)]; d=np.abs(a-c).max(-1); print(f'{W:5} {name:16} different pixels {(d>24).mean()*100:6.3f}%  strongest {d.max()}')
            await cmp('start'+str(W))
            for k,x,y,n in ((1,0,-200,'near'),(.42,300,-400,'middle'),(.2,900,900,'far'),(.09,0,0,'overview'),(1.7,-300,0,'close')):
                z=[await pg.evaluate(GO,[k,x,y]) for pg in pgs]
                if max(abs(z[0][i]-z[1][i]) for i in range(3))>.6: print('   position differs',z)
                await cmp(n+str(W))
            if not mob:
                # in the middle of a drag: old and new must show the same place
                for pg in pgs: await pg.evaluate(GO,[.6,0,-200]); await pg.mouse.move(700,500); await pg.mouse.down(); await pg.mouse.move(820,560,steps=4); await pg.mouse.move(990,430,steps=6)
                await cmp('mid-drag'); 
                for pg in pgs: await pg.mouse.up(); await pg.wait_for_timeout(500)
                await cmp('after-drag')
                for pg in pgs:
                    await pg.evaluate(GO,[1,0,-200]); r=await pg.evaluate('''()=>{const g=[...document.querySelectorAll('g.nd')].find(g=>{const r=g.querySelector('.bg').getBoundingClientRect();const e=r.width&&document.elementFromPoint(r.x+r.width/2,r.y+r.height/2);return e&&g.contains(e)&&!g.classList.contains('sel')});const r=g.querySelector('.bg').getBoundingClientRect();return [r.x+r.width/2,r.y+r.height/2,g.dataset.node]}''')
                    await pg.mouse.click(r[0],r[1]); await pg.wait_for_timeout(1200); s=await pg.evaluate("()=>[...document.querySelectorAll('g.nd.sel')].map(g=>g.dataset.node).join()+' | '+location.hash+' | '+(document.querySelector('.side h2,.side h3')||{}).textContent"); print('   click',r[2],'-> selected',s)
                await cmp('selected')
                for pg in pgs: await pg.fill('#q','hyperion'); await pg.wait_for_timeout(1500); await pg.press('#q','Enter'); await pg.wait_for_timeout(1500)
                await cmp('search')
                for pg in pgs: await pg.fill('#q',''); await pg.wait_for_timeout(300); await pg.click('#spup'); await pg.wait_for_timeout(1500)
                await cmp('spacing')
                for pg in pgs: await pg.click('#allJump'); await pg.wait_for_timeout(1500)
                await cmp('focus-on')
                for pg in pgs: await pg.click('#allJump'); await pg.wait_for_timeout(1500); await pg.set_viewport_size({'width':1200,'height':700}); await pg.wait_for_timeout(900)
                await cmp('resized')
                for pg in pgs: await pg.click('#fit'); await pg.wait_for_timeout(1500)
                await cmp('fit')
            print('  errors',[pg.errs[:2] for pg in pgs])
        await b.close()
asyncio.run(main())
