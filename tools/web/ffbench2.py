"""Firefox: short drag, long drag (the border runs out), zoom; average, 95% and worst frame. usage: ffbench2.py <folder> [w h]"""
import sys
src=open('/home/claude/bench/ffbench.py').read().split("for k,name in")[0]
exec(src)
LONG='''async(k)=>{const m=document.getElementById('map'),r=m.getBoundingClientRect(),cx=r.left+r.width/2,cy=r.top+r.height/2;const ev=(t,x,y,b)=>new MouseEvent(t,{bubbles:true,cancelable:true,view:window,clientX:x,clientY:y,button:0,buttons:b});
 const T=[];let l;m.dispatchEvent(ev('mousedown',cx,cy,1));for(let i=0;i<120;i++){await new Promise(r=>requestAnimationFrame(r));const n=performance.now();if(i>1)T.push(n-l);l=n;const a=i/120*Math.PI*2;window.dispatchEvent(ev('mousemove',Math.round(cx+Math.sin(a)*1500),Math.round(cy+Math.sin(a*2)*500),1))}
 window.dispatchEvent(ev('mouseup',cx,cy,0));T.sort((a,b)=>a-b);return {avg:+(T.reduce((a,b)=>a+b,0)/T.length).toFixed(1),p95:+T[Math.floor(T.length*.95)].toFixed(1),worst:+T[T.length-1].toFixed(1),over16:T.filter(x=>x>16).length}}'''
for k,name in ((1.0,'near'),(0.42,'middle'),(0.2,'far'),(0.09,'overview')):
    r=[d.execute_async_script("const cb=arguments[arguments.length-1];("+JS+")([arguments[0],arguments[1]]).then(cb,e=>cb({err:String(e)}))",k,q) for q in ('zoom','pan')]
    x=d.execute_async_script("const cb=arguments[arguments.length-1];("+LONG+")(arguments[0]).then(cb,e=>cb({err:String(e)}))",k)
    print(f"{name:9} drag {r[1].get('avg',r[1])} (95% {r[1].get('p95')})  long drag {x}  zoom {r[0].get('avg',r[0])} (95% {r[0].get('p95')})",flush=True)
d.quit()
