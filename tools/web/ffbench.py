"""Same as bench.py but in a real Firefox. usage: ffbench.py <folder> [w h] [profile.json]"""
import sys,os,json,threading,http.server,functools,time
from selenium import webdriver
from selenium.webdriver.firefox.service import Service
folder=sys.argv[1]; W,H=(int(sys.argv[2]),int(sys.argv[3])) if len(sys.argv)>3 else (1920,1000); prof=sys.argv[4] if len(sys.argv)>4 else None
class Q(http.server.SimpleHTTPRequestHandler):
    def log_message(s,*a): pass
srv=http.server.ThreadingHTTPServer(('127.0.0.1',0),functools.partial(Q,directory=folder)); threading.Thread(target=srv.serve_forever,daemon=True).start()
o=webdriver.FirefoxOptions(); o.add_argument('-headless'); o.binary_location='/home/claude/ff/root/envs/f/bin/firefox'
for k,v in {'layout.frame_rate':1000,'gfx.webrender.software':True,'privacy.reduceTimerPrecision':False,'network.proxy.type':0,'dom.events.testing.asyncClipboard':False}.items(): o.set_preference(k,v)
env=dict(os.environ); env.update(MOZ_HEADLESS_WIDTH=str(W),MOZ_HEADLESS_HEIGHT=str(H+85))
if prof: env.update(MOZ_PROFILER_STARTUP='1',MOZ_PROFILER_SHUTDOWN=prof,MOZ_PROFILER_STARTUP_FEATURES='js,stackwalk,cpu,threads',MOZ_PROFILER_STARTUP_FILTERS='GeckoMain,Compositor,Renderer,SwComposite,WRSceneBuilder,WRWorker',MOZ_PROFILER_STARTUP_ENTRIES='30000000')
d=webdriver.Firefox(options=o,service=Service('/home/claude/ff/root/envs/f/bin/geckodriver',env=env)); d.set_window_size(W,H+85); d.set_script_timeout(120)
src=open('/home/claude/bench/bench.py').read(); JS=src.split("JS='''")[1].split("'''")[0]
JS=JS.replace("const N=kind==='pan'?40:30","const N=kind==='pan'?(window.__N||40):30")
d.get(f'http://127.0.0.1:{srv.server_port}/index.html'); time.sleep(5)
print('window',d.execute_script("return [innerWidth,innerHeight,devicePixelRatio,document.getElementById('map').getBoundingClientRect().width]"))
for k,name in ((1.0,'near'),(0.42,'middle'),(0.2,'far'),(0.09,'overview')):
    for kind in ('pan','zoom'):
        r=d.execute_async_script("const cb=arguments[arguments.length-1];("+JS+")([arguments[0],arguments[1]]).then(cb,e=>cb({err:String(e)}))",k,kind)
        print(f"{name:9}{kind:5}",r,flush=True)
d.quit()
