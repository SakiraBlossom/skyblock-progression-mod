"""Firefox: does the scrolling map behave? positions during a drag, click, arrow keys, middle click, Tab, list view and back, resize."""
import sys
src=open('/home/claude/bench/ffbench.py').read().split("for k,name in")[0]
exec(src)
from selenium.webdriver.common.action_chains import ActionChains as AC
from selenium.webdriver.common.keys import Keys
from selenium.webdriver.common.actions.mouse_button import MouseButton
ok=lambda n,v,x='':print(('OK   ' if v else 'FAIL ')+n,x,flush=True)
# worst distance between where nodes are on screen and where the zoom says they should be
POS="""const m=document.getElementById('map'),r=m.getBoundingClientRect(),t=m.__zoom;let w=0,n=0;document.querySelectorAll('#mapc g.nd:not([data-away])').forEach(g=>{const d=g.__data__,b=g.querySelector('.bg').getBoundingClientRect();if(!b.width)return;n++;w=Math.max(w,Math.abs(b.x+b.width/2-r.x-(t.x+d.px*t.k)),Math.abs(b.y+b.height/2-r.y-(t.y+d.py*t.k)))});const v=document.getElementById('mapv');return [+w.toFixed(2),n,+t.k.toFixed(3),v.scrollLeft,v.scrollTop]"""
def pos(n,lim=1.01): r=d.execute_script(POS); ok(n,r[0]<=lim and r[1]>0,r); return r
m=d.find_element('id','map'); pos('start')
a=AC(d,duration=30); a.move_to_element_with_offset(m,-100,150).click_and_hold(); a.perform()
for i,(x,y) in enumerate(((60,30),(200,-90),(260,120),(-300,40),(-280,-60),(-200,90))):
    AC(d,duration=60).move_by_offset(x,y).perform(); pos(f'mid drag {i+1}')
AC(d).release().perform(); time.sleep(.6); pos('after drag',.6)
d.execute_script("const m=document.getElementById('map'),r=m.getBoundingClientRect();for(let i=0;i<6;i++)m.dispatchEvent(new WheelEvent('wheel',{bubbles:true,cancelable:true,view:window,clientX:r.x+500,clientY:r.y+400,deltaY:-60}))"); pos('mid zoom',1.5)
# grab right after a zoom step
AC(d,duration=20).move_to_element_with_offset(m,50,150).click_and_hold().move_by_offset(90,40).perform(); pos('zoom then drag'); AC(d).release().perform(); time.sleep(.6); pos('settled',.6)
b4=d.execute_script("return [document.getElementById('mapv').scrollLeft,document.getElementById('mapv').scrollTop,document.getElementById('map').__zoom.x]")
g=d.execute_script("""const g=[...document.querySelectorAll('#mapc g.nd:not([data-away])')].find(g=>{const b=g.querySelector('.bg').getBoundingClientRect();if(!b.width)return;const e=document.elementFromPoint(b.x+b.width/2,b.y+b.height/2);return e&&g.contains(e)&&!g.classList.contains('sel')});const b=g.querySelector('.bg').getBoundingClientRect();return [Math.round(b.x+b.width/2),Math.round(b.y+b.height/2),g.dataset.node]""")
aa=AC(d); aa.w3c_actions.pointer_action.move_to_location(g[0],g[1]).click(); aa.perform(); time.sleep(1.2)
ok('click selects the node',d.execute_script("return document.querySelector('#mapc g.nd.sel')?.dataset.node||''")!='',[g[2],d.execute_script("return document.querySelector('#mapc g.nd.sel')?.dataset.node")]); pos('after click',.6)
z=d.execute_script("return document.getElementById('map').__zoom.x")
AC(d).send_keys(Keys.ARROW_DOWN,Keys.ARROW_DOWN,Keys.ARROW_RIGHT,Keys.PAGE_DOWN,Keys.END).perform(); time.sleep(.8); pos('arrow keys do not shift it',.6)
AC(d).send_keys(*([Keys.TAB]*6)).perform(); time.sleep(.8); print('     focus on',d.execute_script("return document.activeElement.tagName+' '+(document.activeElement.dataset?.node||document.activeElement.id)")); pos('Tab does not shift it',.6)
q=AC(d); q.w3c_actions.pointer_action.move_to_location(700,600).pointer_down(MouseButton.MIDDLE).pointer_up(MouseButton.MIDDLE).move_to_location(700,900); q.perform(); time.sleep(1); pos('middle click does not shift it',.6)
d.execute_script("document.getElementById('listJump').click()"); time.sleep(.8); d.save_screenshot('/tmp/ff-list.png'); d.execute_script("document.getElementById('listJump').click()"); time.sleep(.8); pos('list view and back',.6)
d.set_window_size(1300,800); time.sleep(1); pos('resized',.6); d.set_window_size(1920,1085); time.sleep(1); pos('and back',.6)
d.execute_script("document.getElementById('fit').click()"); time.sleep(1.4); pos('fit',.6)
print('     vertical scrollbar width',d.execute_script("const v=document.getElementById('mapv');return [v.offsetWidth-v.clientWidth,v.offsetHeight-v.clientHeight]"))
d.quit()
