"""Builds the Discord server from plan.py with an own bot (its token comes from the environment, never from a file). Safe to run again: it edits what it made before.
It only touches one server: the one with the name from the plan, or the only one the bot is in."""
import os,sys,json,time,uuid,csv,io,re,base64,urllib.request,urllib.error
HERE=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,HERE)
from plan import *
API=os.environ.get('DISCORD_API','https://discord.com/api/v10'); TOKEN=os.environ.get('DISCORD_BOT_TOKEN','').strip()
KIND=dict(text=0,voice=2,category=4,news=5,forum=15)
VIEW,SEND,REACT,THREADS_SEND,THREAD_PUB,THREAD_PRIV,EVERYONE,ATTACH,CONNECT,SPEAK=1<<10,1<<11,1<<6,1<<38,1<<35,1<<36,1<<17,1<<15,1<<20,1<<21
notes=[]
class Bad(Exception): pass
def call(method,path,body=None,files=None,reason='Setup from plan.py',ok404=False):
    data=None; head={'Authorization':'Bot '+TOKEN,'User-Agent':'DiscordBot (https://github.com/SakiraBlossom/skyblock-progression-mod, 1.0)','X-Audit-Log-Reason':reason}
    if files:
        b=uuid.uuid4().hex; parts=[('--%s\r\nContent-Disposition: form-data; name="payload_json"\r\nContent-Type: application/json\r\n\r\n'%b).encode()+json.dumps(body).encode()+b'\r\n']
        for n,(name,raw) in enumerate(files): parts.append(('--%s\r\nContent-Disposition: form-data; name="files[%d]"; filename="%s"\r\nContent-Type: image/png\r\n\r\n'%(b,n,name)).encode()+raw+b'\r\n')
        data=b''.join(parts)+('--%s--\r\n'%b).encode(); head['Content-Type']='multipart/form-data; boundary='+b
    elif body is not None: data=json.dumps(body).encode(); head['Content-Type']='application/json'
    for _ in range(8):
        try:
            with urllib.request.urlopen(urllib.request.Request(API+path,data=data,method=method,headers=head),timeout=40) as r: t=r.read(); return json.loads(t) if t else None
        except urllib.error.HTTPError as e:
            t=e.read().decode('utf8','replace')
            if e.code==429:
                try: w=float(json.loads(t).get('retry_after',2))
                except ValueError: w=5
                time.sleep(min(w,60)+.3); continue
            if e.code>=500: time.sleep(2); continue
            if e.code==404 and ok404: return None
            raise Bad('%s %s: %d %s'%(method,path,e.code,t[:600]))
    raise Bad('%s %s: Discord did not answer'%(method,path))
def soft(what,f):
    """Things that are nice to have: if Discord says no, the rest goes on."""
    try: return f()
    except Bad as e: notes.append('%s: %s'%(what,e)); return None
def taken():
    """Who already has a role, from the published list."""
    try:
        t=urllib.request.urlopen(urllib.request.Request(SHEET.replace('pubhtml','pub')+'?gid=1364293659&single=true&output=csv',headers={'User-Agent':'Mozilla/5.0'}),timeout=30).read().decode()
        r=list(csv.reader(io.StringIO(t))); a,b=r[0].index('Character'),r[0].index('Voice by'); l=['**%s** is %s'%(x[a],x[b]) for x in r[1:] if len(x)>b and x[b].strip()]
    except Exception as e: notes.append('The list could not be read: %s'%type(e).__name__); l=[]
    return '\n'.join(l)[:3900] or 'Nobody yet. Be the first: {#how-to-join}'
def main():
    if not TOKEN: sys.exit('There is no DISCORD_BOT_TOKEN. Put it into the GitHub secrets of this repository.')
    me=call('GET','/users/@me'); gs=call('GET','/users/@me/guilds'); g=[x for x in gs if x['name'].lower()==NAME.lower()] or (gs if len(gs)==1 else [])
    if not g: sys.exit('The bot %s is in %d servers and none is called "%s". Invite it: https://discord.com/oauth2/authorize?client_id=%s&scope=bot&permissions=8'%(me['username'],len(gs),NAME,me['id']))
    G='/guilds/'+g[0]['id']; guild=call('GET',G); gid=guild['id']; print('Server:',guild['name'])
    # ---- roles, from the top one down
    have={r['name']:r for r in call('GET',G+'/roles')}; role={}
    for n,c,apart,_ in ROLES:
        b=dict(name=n,color=c,hoist=apart,mentionable=False,permissions='0'); r=have.get(n); r=call('PATCH',G+'/roles/'+r['id'],b) if r else call('POST',G+'/roles',b); role[n]=r['id']
    # everyone: no pings for the whole server, no private threads
    ev=have['@everyone']; call('PATCH',G+'/roles/'+ev['id'],dict(permissions=str(int(ev['permissions'])&~(EVERYONE|THREAD_PRIV))))
    soft('Owner role',lambda:call('PUT',G+'/members/%s/roles/%s'%(guild['owner_id'],role['Owner'])))
    # ---- channels
    allow=lambda i,t,a=0,d=0: dict(id=i,type=t,allow=str(a),deny=str(d))
    def rights(who):
        if who==OPEN: return []
        full=VIEW|SEND|THREADS_SEND|THREAD_PUB; o=[allow(role['Owner'],0,full),allow(me['id'],1,full)]
        return [allow(gid,0,0,VIEW if who==HIDDEN else SEND|THREADS_SEND|THREAD_PUB)]+o
    old=call('GET',G+'/channels'); byname={(c['type'],c['name']):c for c in old}; ch={}; fresh=not any(c['name']=='how-to-join' for c in old)
    def channel(name,kind,who,topic,tags,parent):
        t=KIND[kind]; c=byname.get((t,name)) or (byname.get((0,name)) if kind=='news' else None)
        if fresh and not c and name=='chat': c=byname.get((0,'general'))                      # the two that every new server starts with
        if fresh and not c and name=='Recording room': c=byname.get((2,'General'))
        b=dict(name=name,permission_overwrites=rights(who),parent_id=parent)
        if topic: b['topic']=topic
        if kind=='news': b['type']=5
        if kind=='forum':
            was={x['name']:x['id'] for x in (c or {}).get('available_tags',[])}; b.update(available_tags=[dict({'name':x,'moderated':x in('Planned','Done','Fixed','Chosen')},**({'id':was[x]} if x in was else {})) for x in tags],default_sort_order=0,default_forum_layout=1,default_reaction_emoji=dict(emoji_id=None,emoji_name='🎙️' if name=='auditions' else '👍'))
        if c: c=call('PATCH','/channels/'+c['id'],b)
        else: b['type']=t; c=call('POST',G+'/channels',b)
        ch[name]=c['id']
    cat={}
    for n,_ in CHANNELS:
        c=byname.get((4,n)) or call('POST',G+'/channels',dict(name=n,type=4,permission_overwrites=rights(HIDDEN) if n=='Staff' else [])); cat[n]=c['id']
    flat=[(n,k,w,t,g_,p) for p,l in CHANNELS for n,k,w,t,g_ in l]
    for n,k,w,t,g_,p in flat:
        if n in('rules','staff'): channel(n,k,w,t,g_,cat[p])                                    # the community switch needs these two
    base=dict(verification_level=2,explicit_content_filter=2,default_message_notifications=1)
    call('PATCH',G,dict(base,features=sorted(set(guild['features'])|{'COMMUNITY'}),rules_channel_id=ch['rules'],public_updates_channel_id=ch['staff'],preferred_locale='en-US'))
    soft('Description',lambda:call('PATCH',G,dict(description=ABOUT[:120])))
    for n,k,w,t,g_,p in flat:
        if n not in ch: channel(n,k,w,t,g_,cat[p])
    call('PATCH',G+'/channels',[dict(id=cat[n],position=i) for i,(n,_) in enumerate(CHANNELS)]); 
    call('PATCH',G+'/channels',[dict(id=ch[x[0]],position=i) for i,x in enumerate(flat)])
    if fresh:                                                                                    # the empty headings of a new server
        for c in old:
            if c['type']==4 and c['name'] in('Text Channels','Voice Channels'): soft('Old heading',lambda:call('DELETE','/channels/'+c['id'],ok404=True))
    raw=lambda f:open(os.path.join(HERE,'art',f+'.png'),'rb').read()
    soft('Icon',lambda:call('PATCH',G,dict(name=NAME,system_channel_id=ch['chat'],system_channel_flags=4,icon='data:image/png;base64,'+base64.b64encode(raw('icon')).decode())))
    if not me.get('avatar'): soft('Picture of the bot',lambda:call('PATCH','/users/@me',dict(avatar='data:image/png;base64,'+base64.b64encode(raw('icon')).decode())))
    # ---- texts
    who=taken()
    def fill(v):
        if isinstance(v,str): v=v.replace('{taken}',who); return re.sub(r'\{#([\w-]+)\}',lambda m:'<#%s>'%ch[m[1]],v)
        if isinstance(v,list): return [fill(x) for x in v]
        if isinstance(v,dict): return {k:fill(x) for k,x in v.items()}
        return v
    for n,ms in MESSAGES:
        mine=[m for m in reversed(call('GET','/channels/%s/messages?limit=50'%ch[n])) if m['author']['id']==me['id'] and m['type']==0]
        if n=='news' and mine: continue                                                         # news stay as they were
        for i,m in enumerate(ms):
            fs=[(f+'.png',raw(f)) for f in m.get('files',[])]; b=dict(embeds=fill(m['embeds']),components=m.get('buttons',[]),allowed_mentions=dict(parse=[]),attachments=[dict(id=k,filename=f[0]) for k,f in enumerate(fs)])
            if i<len(mine): call('PATCH','/channels/%s/messages/%s'%(ch[n],mine[i]['id']),b,fs)
            else: call('POST','/channels/%s/messages'%ch[n],b,fs)
    # ---- helpers against spam
    def automod():
        have={r['name']:r['id'] for r in call('GET',G+'/auto-moderation/rules')}; ex=dict(exempt_roles=[role['Owner']],enabled=True,event_type=1)
        block=[dict(type=1,metadata=dict(custom_message='That is not allowed here, see the rules.')),dict(type=2,metadata=dict(channel_id=ch['staff']))]      # stop the message and tell the owner in #staff
        for r in (dict(name='No invites to other servers',trigger_type=1,trigger_metadata=dict(regex_patterns=[r'(?i)discord(?:\.gg|(?:app)?\.com/invite)/\w+']),actions=block),
                  dict(name='No slurs, nothing sexual',trigger_type=4,trigger_metadata=dict(presets=[2,3]),actions=block),
                  dict(name='No spam',trigger_type=3,actions=block),
                  dict(name='No mass pings',trigger_type=5,trigger_metadata=dict(mention_total_limit=5,mention_raid_protection_enabled=True),actions=block)):
            n=r['name']; b=dict(r,**ex)
            if n in have: b.pop('trigger_type'); soft('Filter "%s"'%n,lambda:call('PATCH',G+'/auto-moderation/rules/'+have[n],b))
            else: soft('Filter "%s"'%n,lambda:call('POST',G+'/auto-moderation/rules',b))
    soft('Filters',automod)
    # ---- the question when somebody joins
    every=[ch[x[0]] for x in flat if x[2]!=HIDDEN and x[1]!='voice']
    def onboarding():
        was=(call('GET',G+'/onboarding') or {}).get('prompts') or []; p=was[0] if was else {}; o=p.get('options') or []
        call('PUT',G+'/onboarding',dict(enabled=True,mode=0,default_channel_ids=every,prompts=[dict(id=p.get('id','0'),type=0,title=QUESTION['title'],single_select=False,required=False,in_onboarding=True,
            options=[dict({'title':t,'description':d,'emoji_name':e,'role_ids':[role[r]],'channel_ids':[ch[x] for x in c]},**({'id':o[i]['id']} if i<len(o) else {})) for i,(t,d,e,r,c) in enumerate(QUESTION['options'])])]))
    soft('Question for new people',onboarding)
    # ---- one link that never ends
    inv=[i for i in soft('Invites',lambda:call('GET',G+'/invites')) or [] if i.get('max_age')==0 and i.get('inviter',{}).get('id')==me['id']]
    i=inv[0] if inv else soft('Invite',lambda:call('POST','/channels/%s/invites'%ch['welcome'],dict(max_age=0,max_uses=0,unique=True)))
    if i: print('INVITE: https://discord.gg/'+i['code'])
    extra=[c['name'] for c in old if c['name'] not in ch and c['id'] not in ch.values() and c['type']!=4]
    if extra: print('Channels that were there before and are not in the plan:',', '.join(extra))
    for n in notes: print('NOTE',n)
    print('Done:',len(role),'roles,',len(ch),'channels,',sum(len(m) for _,m in MESSAGES),'texts')
if __name__=='__main__':
    try: main()
    except Bad as e: sys.exit('Discord said no. '+str(e))
