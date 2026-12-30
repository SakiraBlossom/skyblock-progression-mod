"""Only the bot's own texts in a few channels, from plan.py. Edits what the bot wrote there before: no new messages, no roles, no channels, no rights."""
import os,sys,re,urllib.request
HERE=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,HERE)
from setup import call,TOKEN,NAME,MESSAGES
ONLY=['welcome','downloads']
if not TOKEN: sys.exit('There is no DISCORD_BOT_TOKEN.')
me=call('GET','/users/@me'); gs=call('GET','/users/@me/guilds'); g=[x for x in gs if x['name'].lower()==NAME.lower()] or (gs if len(gs)==1 else [])
if not g: sys.exit('The bot is not in a server called "%s".'%NAME)
ch={c['name']:c['id'] for c in call('GET','/guilds/%s/channels'%g[0]['id']) if c['type'] in(0,5,15)}
def fill(v):
    if isinstance(v,str): return re.sub(r'\{#([\w-]+)\}',lambda m:'<#%s>'%ch[m[1]],v)
    if isinstance(v,list): return [fill(x) for x in v]
    if isinstance(v,dict): return {k:fill(x) for k,x in v.items()}
    return v
todo=[]
for n in ONLY:
    ms=dict(MESSAGES)[n]; got=call('GET','/channels/%s/messages?limit=50'%ch[n]); mine=[m for m in reversed(got) if m['author']['id']==me['id'] and m['type']==0]
    if len(mine)!=len(ms): sys.exit('#%s has %d texts of the bot, the plan has %d. Nothing was changed.'%(n,len(mine),len(ms)))
    print('#%s: %d by the bot, %d by others'%(n,len(mine),len(got)-len(mine))); todo+=[(n,o,fill(m)) for o,m in zip(mine,ms)]
for u in sorted({b['url'] for _,_,m in todo for x in m.get('buttons',[]) for b in x['components'] if b['url'].endswith('.zip')}):      # every download works for everybody
    with urllib.request.urlopen(urllib.request.Request(u,headers={'User-Agent':'Mozilla/5.0'}),timeout=60) as r: d=r.read()
    print('LINK',r.status,u.rsplit('/',1)[1],len(d),'bytes, zip:',d[:2]==b'PK')
    if d[:2]!=b'PK': sys.exit('That is no zip. Nothing was changed.')
for n,o,m in todo:
    fs=[(f+'.png',open(os.path.join(HERE,'art',f+'.png'),'rb').read()) for f in m.get('files',[])]
    r=call('PATCH','/channels/%s/messages/%s'%(ch[n],o['id']),dict(embeds=m['embeds'],components=m.get('buttons',[]),allowed_mentions=dict(parse=[]),attachments=[dict(id=k,filename=f[0]) for k,f in enumerate(fs)]),fs,reason='New texts from plan.py')
    e=r['embeds'][0]; print('EDITED #%s'%n,r['edited_timestamp'],'|',e['title'],'|',e['description'][:90],'| picture:',bool(e.get('image')),'| buttons:',[b['label'] for x in r.get('components',[]) for b in x['components']])
print('Done.')
