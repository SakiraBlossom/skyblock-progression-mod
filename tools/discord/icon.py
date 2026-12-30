"""Only the picture of the Discord server (art/icon.png, drawn by hand by SakiraBlossom). Touches nothing else on the server."""
import os,sys,base64
HERE=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,HERE)
from setup import call,TOKEN,NAME
if not TOKEN: sys.exit('There is no DISCORD_BOT_TOKEN.')
gs=call('GET','/users/@me/guilds'); g=[x for x in gs if x['name'].lower()==NAME.lower()] or (gs if len(gs)==1 else [])
if not g: sys.exit('The bot is not in a server called "%s".'%NAME)
before=g[0].get('icon')
new=call('PATCH','/guilds/'+g[0]['id'],dict(icon='data:image/png;base64,'+base64.b64encode(open(os.path.join(HERE,'art','icon.png'),'rb').read()).decode()),reason='New logo, drawn by the owner')
print('Server:',new['name'],'| icon before',before,'| now',new['icon']); print('LOOK https://cdn.discordapp.com/icons/%s/%s.png?size=512'%(new['id'],new['icon']))
