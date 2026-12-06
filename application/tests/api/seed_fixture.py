from pathlib import Path
import os,json,secrets,urllib.request,urllib.error,datetime,concurrent.futures,sys
ROOT=Path(os.environ['SALON_TEST_WORK']).resolve()
(ROOT/'work/secrets').mkdir(parents=True,exist_ok=True)
cfg=json.loads((ROOT/'work/secrets/development.json').read_text(encoding='utf-8'))
opener=urllib.request.build_opener(urllib.request.ProxyHandler({}))
BASE=os.environ.get('SALON_API_URL','http://127.0.0.1:18083')
def req(method,path,body=None,token=None):
 data=None if body is None else json.dumps(body).encode('utf-8')
 headers={'Content-Type':'application/json'}
 if token:headers['Authorization']='Bearer '+token
 request=urllib.request.Request(BASE+path,data=data,headers=headers,method=method)
 try:
  with opener.open(request,timeout=12) as res:return res.status,json.loads(res.read() or b'null')
 except urllib.error.HTTPError as ex:return ex.code,json.loads(ex.read() or b'null')
status,admin=req('POST','/api/auth/login',{'username':cfg['adminUser'],'password':cfg['adminPassword']})
assert status==200,(status,admin)
state={'admin':admin,'accounts':{}}
for username,fullName,phone,role,salon in [('master_engels','Демо-мастер Энгельс','+79990001001','MASTER',1),('master_saratov','Демо-мастер Саратов','+79990001002','MASTER',2),('client_one','Учебный клиент Анна','+79990002001','CLIENT',None),('client_two','Учебный клиент № 2','+79990002002','CLIENT',None)]:
 password=secrets.token_urlsafe(15)
 if role=='MASTER':
  status,body=req('POST','/api/admin/masters',dict(fullName=fullName,specialization='Графика и минимализм' if salon==1 else 'Контур и орнамент',experience=4 if salon==1 else 6,phone=phone,salonId=salon,username=username,password=password),admin['token'])
 else:status,body=req('POST','/api/auth/register',dict(fullName=fullName,phone=phone,email='',username=username,password=password))
 assert status==201,(username,status,body)
 status,auth=req('POST','/api/auth/login',dict(username=username,password=password));assert status==200,(status,auth)
 state['accounts'][username]={'password':password,'auth':auth}
(ROOT/'work/secrets/qa-state.json').write_text(json.dumps(state,ensure_ascii=False,indent=2),encoding='utf-8')
print('Created and authenticated one admin, two masters, two clients. Tokens and random passwords kept in work/secrets only.')
