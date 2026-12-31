"""Posts ONE message with the bot: the file named in NEXT, into the channel its name starts with. Pings nobody. Does nothing when the channel already has it."""
import os,sys
HERE=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,HERE)
from setup import call,TOKEN,NAME
NEXT='news-video.txt'; MARK='sY5tUhZ9BME'                                          # MARK: what only this message has in it
if not TOKEN: sys.exit('There is no DISCORD_BOT_TOKEN.')
text=open(os.path.join(HERE,'posts',NEXT),encoding='utf8').read().strip(); assert MARK in text and len(text)<=2000
gs=call('GET','/users/@me/guilds'); g=[x for x in gs if x['name'].lower()==NAME.lower()] or (gs if len(gs)==1 else [])
if not g: sys.exit('The bot is not in a server called "%s".'%NAME)
want=NEXT.split('-')[0]; ch=[c for c in call('GET','/guilds/%s/channels'%g[0]['id']) if c['name']==want and c['type'] in(0,5)]
if len(ch)!=1: sys.exit('There are %d channels called #%s. Nothing was posted.'%(len(ch),want))
got=call('GET','/channels/%s/messages?limit=50'%ch[0]['id'])
if any(MARK in m['content'] for m in got): print('ALREADY THERE, nothing was posted.'); sys.exit()
m=call('POST','/channels/%s/messages'%ch[0]['id'],dict(content=text,allowed_mentions=dict(parse=[]),nonce=MARK,enforce_nonce=True),reason='Post from posts/'+NEXT)
print('POSTED in #%s'%want,m['timestamp'],'same text:',m['content']==text,'pings:',len(m['mentions'])+len(m['mention_roles'])+int(m['mention_everyone']))
import time; time.sleep(6); m=call('GET','/channels/%s/messages/%s'%(ch[0]['id'],m['id'])); print('PREVIEW:',[(e.get('type'),e.get('title')) for e in m['embeds']])
