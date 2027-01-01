"""Only reads, changes nothing: who joined and who is gone. The answer is locked for the owner, so that no name stands in this public log."""
import os,sys,json,subprocess,datetime,tempfile
HERE=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,HERE)
from setup import call,TOKEN,NAME
CERT="""-----BEGIN CERTIFICATE-----
MIID/zCCAmegAwIBAgIUc6fPnDtTtt7EHX/iksZISk2qXOAwDQYJKoZIhvcNAQEL
BQAwDzENMAsGA1UEAwwEbG9vazAeFw0yNzAxMDEwMDU4MjlaFw0yNzAxMDMwMDU4
MjlaMA8xDTALBgNVBAMMBGxvb2swggGiMA0GCSqGSIb3DQEBAQUAA4IBjwAwggGK
AoIBgQCPlaIwzXvfooN9Xoj7wnzt1HzGEv0HrY1++/Pffne8/DyKCJwRjPQiHQcZ
J2aTAo3277u5fyjvwCzd7ZadXj3mdpL7yomn0N//lVqzBmzvpON3Da/TSeK5YRmU
Fvca8jAE4OH0x6ed+avNGskt9dEyWJyKh6g/O2Wu0LrhOpt5erlZiyd00vy5OnSO
/MI+pFAluVd0a0TuxrNgE5WlQtKVASX4N3h6NYIiXHxzGfYLf0eEOfPT0a8UM5Qn
r/61vPg6/kBWMsJvqPTC1NEqLsF3sqobJyoyMoRwpYvk/NNY6HTEuwKV+1X14ykU
SR9yv4t9vMPfk3dyvbBamCzWm6J1wLTsv2MmyNejf8JVPs9XcQXIsQ5NiTolqBNM
0sjcW+ogv7LzmgBthVsPzhg2klgTXJttk0vBzQLtzkrek7gRoHwok4IvTC2oqo+D
oCP2ePGboF2TweqwpOM1nOWbeSutiznt9LjXs/s8x09ZdOUBgzobGRDkehJ69g51
ij4yeacCAwEAAaNTMFEwHQYDVR0OBBYEFLMj8aOo8xNHqJR3wKxKFATiQ6m6MB8G
A1UdIwQYMBaAFLMj8aOo8xNHqJR3wKxKFATiQ6m6MA8GA1UdEwEB/wQFMAMBAf8w
DQYJKoZIhvcNAQELBQADggGBAE/+SIr/wVVEmJmNpKiXzAMBe6zB09c5bJe8pTj7
TokOYWVPKM8+wOZpnP/CM+fELNFJ0Ib/yw6Nar9tuRcIybf+Rdx4WzrOdazjomyp
y3HAzMNhmSp7BsPdkCBZRbPNmLfHqqgmEf39/snNYWDeeRbi5rC/XRH4C7GvCOIt
FcvwLqN+6qYpVT3P0bPM0S/mSAlt4Nylg1KGT9QPAGqqN7JD/cZapXSc6/znEQrh
LX7ny1L39ijictK5fAQ0zwmcpuOH6sFoBoyswrrkVcu/VBctGuP2pdH9PbdHyG5q
W9THASmYNZxs5kNxcDPvEnIxLJ0zQVOhNLKXhzZmVmq5doaTNsx6K7286+7EW2ai
1Ouz4L31614YYlLcmNqSJbExwlRWYuADwUC8YfwDhGKRoRf5ZMIgTVI6RDVW0z5J
ERkr3bH1pyKlWXtNlK5utZ+UL4juRxiaTsPLxPxgPTxRaDvCDEqeWjJaC7EHQ3hI
F3LDa/gAkkx7ayHhRr01doxEXg==
-----END CERTIFICATE-----
"""
o=dict(errors=[])
def get(path,ok404=False):
    try: return call('GET',path,ok404=ok404)
    except BaseException as e: o['errors'].append(str(e)[:300]); return None
def when(i): return ((int(i)>>22)+1420070400000)/1000
def name(u): return [u['id'],u.get('global_name') or u['username'],u['username'],bool(u.get('bot'))]
try:
    g=[x for x in get('/users/@me/guilds') if x['name'].lower()==NAME.lower()][0]['id']; G='/guilds/'+g
    i=get(G+'?with_counts=true') or {}; o['count']=i.get('approximate_member_count'); o['system']=i.get('system_channel_id')
    ms=get(G+'/members?limit=1000'); o['members']=None if ms is None else [name(m['user'])+[m['joined_at']] for m in ms]
    joins=[]; last=''
    for _ in range(30):
        l=get('/channels/%s/messages?limit=100%s'%(o['system'],last)) or []
        joins+=[name(m['author'])+[m['timestamp']] for m in l if m['type']==7]
        if len(l)<100: break
        last='&before='+l[-1]['id']
    o['joins']=joins
    if ms is None: o['here']={u:(get(G+'/members/'+u,True) or {}).get('joined_at') for u in {j[0] for j in joins}}
    for what,n in(('kicked',20),('banned',22),('pruned',21),('bot_added',28)):
        a=get(G+'/audit-logs?action_type=%d&limit=50'%n); o[what]=None if a is None else [[e.get('target_id'),when(e['id']),[name(u) for u in a['users'] if u['id']==e.get('target_id')]] for e in a['audit_log_entries']]
except BaseException as e: o['errors'].append(type(e).__name__+' '+str(e)[:200])
with tempfile.NamedTemporaryFile('w',suffix='.pem',delete=False) as f: f.write(CERT)
r=subprocess.run(['openssl','cms','-encrypt','-binary','-aes256','-outform','PEM',f.name],input=json.dumps(o).encode(),capture_output=True)
print(r.stdout.decode() if r.returncode==0 else 'could not lock the answer'); print('Done.')
