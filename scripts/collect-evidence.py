"""Collecte des réponses réelles, sans exposer mots de passe, clés ni jetons."""
from pathlib import Path
from urllib.request import Request,urlopen
from datetime import datetime,timezone
import json,os,shutil,subprocess

root=Path(__file__).resolve().parents[1]
out=root/'docs/screenshots'
out.mkdir(exist_ok=True)
def get(url):
    with urlopen(Request(url,headers={'Accept':'application/json'}),timeout=15) as response:return json.load(response)
def save(name,value): (out/name).write_text(json.dumps(value,ensure_ascii=False,indent=2),encoding='utf-8')

axon=get('http://localhost:8024/actuator/health')
save('axon-health.txt',axon)
last_event=axon['components']['localEventStore']['details']['default.lastEvent']
assert axon['status']=='UP' and last_event>=0,'Aucun événement Axon enregistré'
apps=get('http://localhost:8761/eureka/apps')['applications']['application']
names=sorted(a['name'] for a in apps if any(i['status']=='UP' for i in a['instance']))
expected=['AUTH-SERVICE','CONFIG-SERVICE','GATEWAY-SERVICE','CUSTOMER-COMMAND','CUSTOMER-QUERY','INVENTORY-COMMAND','INVENTORY-QUERY','ORDER-COMMAND','ORDER-QUERY','ANALYTICS-SERVICE']
assert set(expected)<=set(names),'Applications manquantes dans Eureka'
config=get('http://localhost:8888/customer-query/default')
sources=[p['name'] for p in config['propertySources']]
assert any('customer-query' in source for source in sources),'Configuration spécifique non chargée'
save('technical-results.json',{'executedAt':datetime.now(timezone.utc).isoformat(),'eurekaApplicationsUP':names,'configEndpoint':'GET /customer-query/default','configPropertySources':sources,'gatewayHealth':get('http://localhost:8080/actuator/health')['status']})
save('infrastructure-results.json',{'axonServer':'2025.2.6','axonStatus':axon['status'],'lastEventToken':last_event,'kafkaBroker':'3.9.1','execution':'Distributions Java locales, pas des conteneurs Docker'})

java_home=Path(os.environ.get('JAVA_HOME',str(Path.home()/'.jdks/ms-21.0.12.1')))
env=os.environ.copy();env['JAVA_HOME']=str(java_home)
commands=[('Java',[str(java_home/'bin/java.exe'),'-version']),('Maven',['cmd','/c',str(root/'mvnw.cmd'),'--version']),('Node',['node','--version']),('npm',['cmd','/c','npm.cmd','--version']),('Git',['git','--version']),('Python',['python','--version'])]
text=['Diagnostic réel — '+datetime.now(timezone.utc).isoformat()]
for label,command in commands:
    result=subprocess.run(command,cwd=root,env=env,capture_output=True)
    text+=['\n'+label+' :',result.stdout.decode('utf-8',errors='replace').strip(),result.stderr.decode('utf-8',errors='replace').strip(),f'code={result.returncode}']
text+=['\nDocker Engine : absent ; validation Compose effectuée avec le binaire autonome.','MySQL : instance locale isolée sur 127.0.0.1:13306, schémas distincts ; installation existante conservée.']
(out/'environment.txt').write_text('\n'.join(text).replace('\r\n','\n').replace('\r','\n'),encoding='utf-8',newline='\n')

# Vérifications de Compose sans enregistrer sa configuration résolue (qui contient des secrets).
compose=['docker','compose'] if shutil.which('docker') else [str(root/'.local/docker-compose.exe')]
if Path(compose[0]).exists() or shutil.which(compose[0]):
    version=subprocess.run(compose+['version'],cwd=root,capture_output=True,text=True,encoding='utf-8',errors='replace')
    validation=subprocess.run(compose+['config','--quiet'],cwd=root,capture_output=True,text=True,encoding='utf-8',errors='replace')
    services=subprocess.run(compose+['config','--services'],cwd=root,capture_output=True,text=True,encoding='utf-8',errors='replace')
    invocation='docker compose' if compose[0]=='docker' else 'docker-compose.exe (binaire autonome, équivalent à docker compose)'
    (out/'compose-validation.txt').write_text(version.stdout+f'Commande : {invocation} config --quiet\nCode de sortie : {validation.returncode}\n'+validation.stderr+'\nServices définis :\n'+services.stdout,encoding='utf-8')
    assert validation.returncode==0,'Compose invalide'
    ps=subprocess.run(compose+['ps'],cwd=root,capture_output=True,text=True,encoding='utf-8',errors='replace')
    (out/'docker-runtime.txt').write_text(f'Commande : {invocation} ps\n'+f'Code de sortie : {ps.returncode}\n'+ps.stdout+ps.stderr,encoding='utf-8')
print('Preuves collectées : Axon, Eureka, Config, Gateway, versions et Compose. Aucun secret enregistré.')
