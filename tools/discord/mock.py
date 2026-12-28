"""A pretend Discord on this computer, strict about the things that matter, to try setup.py without a real server: python3 mock.py"""
import json,re,os,subprocess,sys,threading,http.server,email
HERE=os.path.dirname(os.path.abspath(__file__)); N=[1000]
def nid(): N[0]+=1; return str(N[0])
GID,OWNER,BOT='1','2','3'; S=dict(guild=dict(id=GID,name='Skyblock Progression',owner_id=OWNER,features=[]),roles=[dict(id=GID,name='@everyone',permissions=str((1<<17)|(1<<36)|(1<<11)|(1<<10))),dict(id='9',name='Blossom Helper',permissions='8',managed=True)],channels=[],messages={},rules=[],onboarding={'prompts':[]},invites=[],members={OWNER:[]}); LOG=[]
tc,vc=nid(),nid(); S['channels']+=[dict(id=tc,name='Text Channels',type=4),dict(id=vc,name='Voice Channels',type=4),dict(id=nid(),name='general',type=0,parent_id=tc),dict(id=nid(),name='General',type=2,parent_id=vc)]
limited=[0]
class H(http.server.BaseHTTPRequestHandler):
    def log_message(s,*a): pass
    def out(s,c,b=None):
        d=json.dumps(b).encode() if b is not None else b''; s.send_response(c); s.send_header('Content-Length',str(len(d))); s.end_headers(); s.wfile.write(d)
    def go(s):
        m=s.command; p=s.path.split('?')[0]; raw=s.rfile.read(int(s.headers.get('Content-Length',0))); files=0
        if s.headers.get('Authorization')!='Bot test': return s.out(401,{'message':'401: Unauthorized'})
        if 'multipart' in s.headers.get('Content-Type',''):
            msg=email.message_from_bytes(b'Content-Type: '+s.headers['Content-Type'].encode()+b'\r\n\r\n'+raw); parts=msg.get_payload(); b=json.loads(parts[0].get_payload(decode=True)); files=len(parts)-1
        else: b=json.loads(raw) if raw else None
        limited[0]+=1
        if limited[0]%17==0: return s.out(429,{'message':'slow down','retry_after':0.05})
        LOG.append(m+' '+p); bad=lambda t:s.out(400,{'message':t})
        if p=='/users/@me': 
            if m=='PATCH': S['avatar']='x'
            return s.out(200,dict(id=BOT,username='Blossom Helper',avatar=S.get('avatar')))
        if p=='/users/@me/guilds': return s.out(200,[dict(id=GID,name=S['guild']['name'])])
        g='/guilds/'+GID
        if p==g:
            if m=='PATCH':
                if 'COMMUNITY' in b.get('features',[]) and not S['guild']['features'] and not(b.get('rules_channel_id') and b.get('public_updates_channel_id') and b.get('verification_level',0)>=1 and b.get('explicit_content_filter')==2): return bad('community needs rules, updates, verification, filter')
                if len(b.get('description') or '')>120: return bad('description')
                S['guild'].update({k:v for k,v in b.items() if k!='icon'})
            return s.out(200,S['guild'])
        if p==g+'/roles':
            if m=='POST': r=dict(b,id=nid()); S['roles'].append(r); return s.out(200,r)
            return s.out(200,S['roles'])
        x=re.fullmatch(g+r'/roles/(\d+)',p)
        if x: r=next(r for r in S['roles'] if r['id']==x[1]); r.update(b); return s.out(200,r)
        x=re.fullmatch(g+r'/members/(\d+)/roles/(\d+)',p)
        if x: S['members'][x[1]].append(x[2]); return s.out(204)
        if p==g+'/channels':
            if m=='POST':
                if b['type'] in(5,15) and 'COMMUNITY' not in S['guild']['features']: return bad('needs community')
                if len(b.get('available_tags',[]))>20 or any(len(t['name'])>20 for t in b.get('available_tags',[])): return bad('tag name longer than 20')
                if len(b.get('topic') or '')>(4096 if b['type']==15 else 1024): return bad('topic')
                c=dict(b,id=nid()); c['available_tags']=[dict(t,id=t.get('id') or nid()) for t in b.get('available_tags',[])]; S['channels'].append(c); return s.out(201,c)
            if m=='PATCH':
                for e in b: next(c for c in S['channels'] if c['id']==e['id'])['position']=e['position']
                return s.out(204)
            return s.out(200,S['channels'])
        x=re.fullmatch(r'/channels/(\d+)',p)
        if x:
            c=next((c for c in S['channels'] if c['id']==x[1]),None)
            if not c: return s.out(404,{'message':'Unknown Channel'})
            if m=='DELETE': S['channels'].remove(c); return s.out(200,c)
            if any(len(t['name'])>20 for t in b.get('available_tags',[])): return bad('tag name')
            c.update(b); c['available_tags']=[dict(t,id=t.get('id') or nid()) for t in b.get('available_tags',c.get('available_tags',[]))]; return s.out(200,c)
        x=re.fullmatch(r'/channels/(\d+)/messages(?:/(\d+))?',p)
        if x:
            l=S['messages'].setdefault(x[1],[])
            if m=='GET': return s.out(200,l[::-1])
            tot=0
            for e in b['embeds']:
                if len(e.get('title',''))>256 or len(e.get('description',''))>4096 or any(len(f['value'])>1024 or len(f['name'])>256 for f in e.get('fields',[])): return bad('embed too long')
                tot+=len(json.dumps(e))
                if 'image' in e and e['image']['url'].split('//')[1] not in [a['filename'] for a in b['attachments']]: return bad('picture is missing')
                for i in re.findall(r'<#(\d+)>',json.dumps(e)):
                    if not any(c['id']==i for c in S['channels']): return bad('link to nowhere')
                if '{' in e.get('description','')+''.join(f['value'] for f in e.get('fields',[])): return bad('a placeholder is left')
            if files!=len(b['attachments']): return bad('files')
            if m=='POST': k=dict(b,id=nid(),type=0,author=dict(id=BOT)); l.append(k); return s.out(200,k)
            k=next(k for k in l if k['id']==x[2]); k.update(b); return s.out(200,k)
        if p==g+'/auto-moderation/rules':
            if m=='POST': b['id']=nid(); S['rules'].append(b); return s.out(200,b)
            return s.out(200,S['rules'])
        if p.startswith(g+'/auto-moderation/rules/'):
            if 'trigger_type' in b or not any(a['type']==2 for a in b['actions']): return bad('rule')
            r=next(r for r in S['rules'] if r['id']==p.split('/')[-1]); r.update(b); return s.out(200,r)
        if p==g+'/onboarding':
            if m=='PUT':
                cs=[next(c for c in S['channels'] if c['id']==i) for i in b['default_channel_ids']]; opened=[c for c in cs if not any(o['id']==GID and int(o['deny'])&(1<<11) for o in c['permission_overwrites'])]
                if len(cs)<7 or len(opened)<5: return bad('at least 7 default channels and 5 open ones: %d %d'%(len(cs),len(opened)))
                S['onboarding']=b; b['prompts'][0]['id']=nid(); [o.setdefault('id',nid()) for o in b['prompts'][0]['options']]
            return s.out(200,S['onboarding'])
        if p==g+'/invites': return s.out(200,S['invites'])
        if re.fullmatch(r'/channels/\d+/invites',p): i=dict(b,code='example',inviter=dict(id=BOT)); S['invites'].append(i); return s.out(200,i)
        return s.out(404,{'message':'unknown '+m+' '+p})
    do_GET=do_POST=do_PATCH=do_PUT=do_DELETE=go
if __name__=='__main__':
    v=http.server.ThreadingHTTPServer(('127.0.0.1',0),H); threading.Thread(target=v.serve_forever,daemon=True).start(); sizes=[]
    for run in (1,2):
        r=subprocess.run([sys.executable,'-B',HERE+'/setup.py'],env=dict(os.environ,DISCORD_API='http://127.0.0.1:%d'%v.server_port,DISCORD_BOT_TOKEN='test',NO_PROXY='127.0.0.1',no_proxy='127.0.0.1'),capture_output=True,text=True); print('RUN',run,r.returncode); print(r.stdout,r.stderr[-1500:]); assert r.returncode==0
        sizes.append((len(S['roles']),len(S['channels']),sum(map(len,S['messages'].values())),len(S['rules']),len(S['invites'])))
    print(sizes); assert sizes[0]==sizes[1],'the second run made things twice'
    names={c['id']:c['name'] for c in S['channels']}
    for c in sorted([c for c in S['channels'] if c['type']==4],key=lambda c:c['position']): print(c['name'],[(k['name'],k['type']) for k in sorted([k for k in S['channels'] if k.get('parent_id')==c['id']],key=lambda k:k['position'])])
