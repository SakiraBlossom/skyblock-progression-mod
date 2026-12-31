"""Posts ONE message with the bot: the file named in NEXT, into the channel its name starts with. Pings nobody. Does nothing when the channel already has it.
AT: wait until this time (UTC) before posting, or ''. IF_RELEASE: (tag, other file) takes the other file when that release is out on GitHub by then, or None."""
import os,sys,time,datetime,urllib.request
HERE=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,HERE)
from setup import call,TOKEN,NAME
NEXT='news-newyear.txt'; MARK='Happy New Year from Skyblock Progression'      # MARK: what only this message has in it
AT='2026-12-31T23:00:00'; IF_RELEASE=('beta-2.1','news-newyear-beta21.txt')
if not TOKEN: sys.exit('There is no DISCORD_BOT_TOKEN.')
def load(name):
    t=open(os.path.join(HERE,'posts',name),encoding='utf8').read().strip(); assert MARK in t and len(t)<=2000; return t
text=load(NEXT); other=load(IF_RELEASE[1]) if IF_RELEASE else ''
def out(tag):
    try:
        q=urllib.request.Request('https://api.github.com/repos/%s/releases/tags/%s'%(os.environ.get('GITHUB_REPOSITORY',''),tag),headers={'Authorization':'Bearer '+os.environ.get('GH_TOKEN',''),'User-Agent':'skyblock-progression'})
        with urllib.request.urlopen(q,timeout=20) as r: return r.status==200
    except Exception as e: print('release',tag,'not found:',e); return False
gs=call('GET','/users/@me/guilds'); g=[x for x in gs if x['name'].lower()==NAME.lower()] or (gs if len(gs)==1 else [])
if not g: sys.exit('The bot is not in a server called "%s".'%NAME)
want=NEXT.split('-')[0]; ch=[c for c in call('GET','/guilds/%s/channels'%g[0]['id']) if c['name']==want and c['type'] in(0,5)]
if len(ch)!=1: sys.exit('There are %d channels called #%s. Nothing was posted.'%(len(ch),want))
if AT:
    left=(datetime.datetime.fromisoformat(AT+'+00:00')-datetime.datetime.now(datetime.timezone.utc)).total_seconds(); print('waiting %d minutes'%max(0,left/60),flush=True)
    if left>0: time.sleep(left)
if IF_RELEASE and out(IF_RELEASE[0]): text=other; print('with the release',IF_RELEASE[0])
got=call('GET','/channels/%s/messages?limit=50'%ch[0]['id'])
if any(MARK in m['content'] for m in got): print('ALREADY THERE, nothing was posted.'); sys.exit()
m=call('POST','/channels/%s/messages'%ch[0]['id'],dict(content=text,allowed_mentions=dict(parse=[]),nonce=NEXT[:25],enforce_nonce=True),reason='Post from posts/'+NEXT)
print('POSTED in #%s'%want,m['timestamp'],'same text:',m['content']==text,'pings:',len(m['mentions'])+len(m['mention_roles'])+int(m['mention_everyone']))
time.sleep(6); m=call('GET','/channels/%s/messages/%s'%(ch[0]['id'],m['id'])); print('PREVIEW:',[(e.get('type'),e.get('title')) for e in m['embeds']])
