"""Tests REST réels, sans JUnit. Nécessite les services démarrés et les secrets locaux."""
from pathlib import Path
from urllib.request import Request, urlopen
from urllib.error import HTTPError
from concurrent.futures import ThreadPoolExecutor
from datetime import date, timedelta, datetime, timezone
from decimal import Decimal
import json
import os
import time
import uuid

ROOT=Path(__file__).resolve().parents[1]
BASE=os.environ.get('API_URL','http://localhost:8080')
OUT=ROOT/'docs/screenshots'
OUT.mkdir(parents=True,exist_ok=True)
results=[]
token=''

class ApiFailure(AssertionError):
    def __init__(self,status,message): super().__init__(message); self.status=status

def call(method,path,data=None,expected=200,auth=True,base=BASE):
    headers={'Content-Type':'application/json'}
    if auth and token: headers['Authorization']='Bearer '+token
    request=Request(base+path,data=json.dumps(data).encode() if data is not None else None,headers=headers,method=method)
    try:
        with urlopen(request,timeout=45) as response: status=response.status; body=response.read().decode()
    except HTTPError as error:
        status=error.code; body=error.read().decode()
    parsed=json.loads(body) if body else None
    if status!=expected: raise ApiFailure(status,f'{method} {path}: attendu {expected}, obtenu {status}: {body[:800]}')
    return parsed

def check(name,condition,details=None):
    results.append({'test':name,'success':bool(condition),'details':details})
    print(('OK ' if condition else 'ECHEC ')+name,flush=True)
    if not condition: raise AssertionError(name)

def eventually(path,predicate):
    deadline=time.monotonic()+35
    last=None
    while time.monotonic()<deadline:
        try: last=call('GET',path)
        except ApiFailure as error:
            if error.status not in (404,503): raise
            time.sleep(.25); continue
        if predicate(last): return last
        time.sleep(.25)
    raise AssertionError(f'Projection non convergée : {path} : {last}')

def main():
    global token
    password=os.environ.get('DEMO_PASSWORD') or (ROOT/'.local/demo-password.txt').read_text().strip()
    call('POST','/api/auth/token',{'username':'admin','password':'incorrect'},expected=401,auth=False)
    check('JWT : mot de passe incorrect refusé (401)',True)
    auth=call('POST','/api/auth/token',{'username':'admin','password':password},auth=False)
    token=auth['access_token']
    check('JWT : authentification réussie, token Bearer',auth['token_type']=='Bearer')
    call('GET','/api/customers',expected=401,auth=False)
    check('Gateway : accès sans token refusé (401)',True)
    valid=token; token='invalid.token.signature'
    call('GET','/api/customers',expected=401)
    check('Gateway : token invalide refusé (401)',True)
    token=valid
    for port,path in [(8082,'/api/customers'),(8083,'/api/customers'),(8084,'/api/products'),(8085,'/api/products'),(8086,'/api/orders'),(8087,'/api/orders'),(8088,'/api/analytics/windows')]:
        try: call('GET',path,expected=401,auth=False,base=f'http://localhost:{port}')
        except OSError:
            if os.environ.get('DIRECT_SERVICES')=='false': continue
            raise
        check(f'Sécurité directe : port {port} protégé sans JWT',True)

    suffix=uuid.uuid4().hex[:8]
    client={'name':'Client test '+suffix,'address':'Mohammedia','email':suffix+'@example.test','phone':'0600000099'}
    cid=call('POST','/api/customers',client,201)['id']
    row=eventually('/api/customers',lambda rows:any(c['id']==cid for c in rows))
    check('Customer : commande → événement → projection MySQL',True,next(c for c in row if c['id']==cid))
    client['address']='Casablanca'
    call('PUT','/api/customers/'+cid,client)
    row=eventually('/api/customers/'+cid,lambda c:c['address']=='Casablanca')
    check('Customer : modification projetée',True,row)
    category=call('POST','/api/categories',{'name':'Tests '+suffix,'description':'Catégorie de validation'},201)['id']
    eventually('/api/categories',lambda rows:any(c['id']==category for c in rows))
    product={'name':'Produit A '+suffix,'price':100,'stockQuantity':20,'status':'AVAILABLE','categoryId':category}
    pid=call('POST','/api/products',product,201)['id']
    product2={**product,'name':'Produit B '+suffix,'price':60.50}
    pid2=call('POST','/api/products',product2,201)['id']
    eventually('/api/products',lambda rows:any(p['id']==pid2 for p in rows))
    product['name']='Produit A modifié '+suffix
    call('PUT','/api/products/'+pid,product)
    row=eventually('/api/products/'+pid,lambda p:p['name']==product['name'])
    check('Inventory : catégorie, création et modification produit',True,row)
    call('POST','/api/products',{**product,'price':-1},400)
    call('PUT','/api/products/'+pid,{**product,'price':100.001},400)
    call('POST','/api/products',{**product,'categoryId':'missing'},409)
    call('PUT','/api/products/'+pid+'/stock',{'quantity':-1},400)
    call('PUT','/api/products/'+pid+'/stock',{'quantity':15.5},400)
    check('Inventory : prix, catégorie existante et stock négatif contrôlés',True)
    for status in ['IN_PRODUCTION','ABANDONED','AVAILABLE']:
        call('PUT','/api/products/'+pid,{**product,'status':status})
        eventually('/api/products/'+pid,lambda p:p['status']==status)
    check('Inventory : gestion des états du produit',True)
    call('PUT','/api/products/'+pid+'/stock',{'quantity':0})
    eventually('/api/products/'+pid,lambda p:p['stockQuantity']==0 and p['status']=='OUT_OF_STOCK')
    call('PUT','/api/products/'+pid+'/stock',{'quantity':20})
    eventually('/api/products/'+pid,lambda p:p['stockQuantity']==20 and p['status']=='AVAILABLE')
    check('Inventory : rupture puis réapprovisionnement',True)
    delivery=(date.today()+timedelta(days=7)).isoformat()
    order={'customerId':cid,'deliveryDate':delivery,'deliveryAddress':'ENSET Mohammedia'}
    call('POST','/api/orders',{**order,'customerId':'missing'},409)
    oid=call('POST','/api/orders',order,201)['id']
    eventually('/api/orders',lambda rows:any(o['id']==oid for o in rows))
    call('PUT','/api/orders/'+oid+'/status',{'status':'ACTIVATED'},409)
    call('POST','/api/orders/'+oid+'/items',{'productId':'missing','quantity':1,'discount':0},409)
    call('POST','/api/orders/'+oid+'/items',{'productId':pid,'quantity':0,'discount':0},400)
    call('POST','/api/orders/'+oid+'/items',{'productId':pid,'quantity':1.5,'discount':0},400)
    call('POST','/api/orders/'+oid+'/items',{'productId':pid,'quantity':1,'discount':1.1},400)
    call('POST','/api/orders/'+oid+'/items',{'productId':pid,'quantity':1,'discount':.1234567},400)
    check('Order : client, produit, quantité, remise et commande vide contrôlés',True)
    call('POST','/api/orders/'+oid+'/items',{'productId':pid,'quantity':2,'discount':.1},201)
    call('POST','/api/orders/'+oid+'/items',{'productId':pid2,'quantity':3,'discount':0},201)
    row=eventually('/api/orders/'+oid,lambda o:len(o['items'])==2)
    check('Order : deux lignes et total BigDecimal = 361.50',Decimal(str(row['total']))==Decimal('361.50'),row)
    call('PUT','/api/orders/'+oid+'/status',{'status':'ACTIVATED'})
    row=eventually('/api/orders/'+oid,lambda o:o['status']=='ACTIVATED')
    eventually('/api/products/'+pid,lambda p:p['stockQuantity']==18)
    eventually('/api/products/'+pid2,lambda p:p['stockQuantity']==17)
    call('PUT','/api/orders/'+oid+'/status',{'status':'ACTIVATED'})
    check('Order : activation répétée idempotente, stock décrémenté une seule fois',call('GET','/api/products/'+pid)['stockQuantity']==18,row)
    for status in ['PREPARING','SHIPPED','DELIVERED']:
        call('PUT','/api/orders/'+oid+'/status',{'status':status})
        eventually('/api/orders/'+oid,lambda o:o['status']==status)
    call('PUT','/api/orders/'+oid+'/status',{'status':'CREATED'},409)
    call('POST','/api/orders/'+oid+'/items',{'productId':pid,'quantity':1,'discount':0},409)
    check('Order : cycle de livraison et transitions interdites',True)
    over=call('POST','/api/orders',order,201)['id']
    call('POST','/api/orders/'+over+'/items',{'productId':pid,'quantity':999,'discount':0},201)
    call('PUT','/api/orders/'+over+'/status',{'status':'ACTIVATED'},409)
    call('PUT','/api/orders/'+over+'/status',{'status':'ABANDONED'})
    check('Order : stock insuffisant refusé à l’activation',True)
    rollback=call('POST','/api/orders',order,201)['id']
    call('POST','/api/orders/'+rollback+'/items',{'productId':pid,'quantity':1,'discount':0},201)
    call('POST','/api/orders/'+rollback+'/items',{'productId':pid2,'quantity':999,'discount':0},201)
    call('PUT','/api/orders/'+rollback+'/status',{'status':'ACTIVATED'},409)
    eventually('/api/products/'+pid,lambda p:p['stockQuantity']==18)
    check('Order : compensation du premier produit si le second manque',True)
    call('PUT','/api/orders/'+rollback+'/status',{'status':'ABANDONED'})

    batch=[]
    for _ in range(3):
        bid=call('POST','/api/orders',order,201)['id']
        call('POST','/api/orders/'+bid+'/items',{'productId':pid,'quantity':1,'discount':0},201)
        call('POST','/api/orders/'+bid+'/items',{'productId':pid2,'quantity':1,'discount':0},201)
        batch.append(bid)
    time.sleep(5-time.time()%5+.2)
    start=int(time.time()*1000)//5000*5000
    with ThreadPoolExecutor(max_workers=3) as pool:
        list(pool.map(lambda bid:call('PUT','/api/orders/'+bid+'/status',{'status':'ACTIVATED'}),batch))
    elapsed=int(time.time()*1000)-start
    check('Kafka Streams : trois activations dans une même fenêtre de 5 s',elapsed<5000,{'windowStart':start,'elapsedMs':elapsed,'orderIds':batch})
    rows=eventually('/api/analytics/windows',lambda rows:any(w['start']==start and w['count']==3 for w in rows))
    window=next(w for w in rows if w['start']==start)
    check('Kafka Streams : fenêtre fixe, nombre=3 et total=481.50',window['end']-window['start']==5000 and Decimal(str(window['total']))==Decimal('481.50'),window)
    for bid in batch: call('PUT','/api/orders/'+bid+'/status',{'status':'PREPARING'})
    time.sleep(1)
    after=call('GET','/api/analytics/windows')
    check('Kafka Streams : aucun double comptage après changement de statut',next(w for w in after if w['start']==start)['count']==3)
    (OUT/'analytics-result.json').write_text(json.dumps({'window':window,'orders':batch,'expectedTotal':'481.50','expectedCount':3},ensure_ascii=False,indent=2),encoding='utf-8')
    (ROOT/'.local/test-ids.json').write_text(json.dumps({'customer':cid,'product':pid,'order':oid,'batch':batch,'window':start}),encoding='utf-8')

if __name__=='__main__':
    success=False
    try:
        main(); success=True
    finally:
        (OUT/'api-results.json').write_text(json.dumps({'executedAt':datetime.now(timezone.utc).isoformat(),'baseUrl':BASE,'success':success,'tests':results},ensure_ascii=False,indent=2),encoding='utf-8')
    print(f'{len(results)} vérifications réussies. Résultats : docs/screenshots/api-results.json')
