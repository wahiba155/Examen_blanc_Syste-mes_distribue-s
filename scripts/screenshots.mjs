// Captures de pages réelles : aucun mock, aucune injection de données métier.
import { createRequire } from 'node:module';
import { readFile, writeFile } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
const require=createRequire(path.join(root,'frontend/package.json'));
const {chromium}=require('playwright');
const browser=await chromium.launch({headless:true});
const page=await browser.newPage({viewport:{width:1440,height:1000},deviceScaleFactor:1});
const errors=[];
page.on('pageerror',error=>errors.push(error.message));
const capture=async(name)=>{await page.screenshot({path:path.join(root,'docs/screenshots',name+'.png'),fullPage:true});console.log('Capture réelle : '+name);};
// Vues cadrées pour que les tableaux restent lisibles dans le rapport A4.
if(process.argv.includes('--report')) {
  try {
    await page.setViewportSize({width:1050,height:1000});
    await page.goto('http://localhost:4200/login');
    await page.locator('.login').screenshot({path:path.join(root,'docs/screenshots/angular-login-focus.png')});
    const password=process.env.DEMO_PASSWORD || (await readFile(path.join(root,'.local/demo-password.txt'),'utf8')).trim();
    await page.getByLabel('Identifiant').fill('admin');
    await page.getByLabel('Mot de passe',{exact:true}).fill(password);
    await page.getByRole('button',{name:'Se connecter',exact:true}).click();
    await page.waitForURL('**/customers');
    await page.locator('tbody tr').filter({hasText:'Wahiba'}).waitFor();
    await page.locator('.table-wrap').screenshot({path:path.join(root,'docs/screenshots/angular-customers-focus.png')});
    const jwt=await page.evaluate(()=>sessionStorage.getItem('orders-token'));
    const ids=JSON.parse(await readFile(path.join(root,'.local/test-ids.json'),'utf8'));
    const apiPage=await browser.newPage({viewport:{width:1050,height:650},extraHTTPHeaders:{Authorization:'Bearer '+jwt,Accept:'application/json'}});
    for(const [name,endpoint] of [['customer','customers/'+ids.customer],['inventory','products/'+ids.product],['order','orders/'+ids.order]]) {
      const response=await apiPage.goto('http://localhost:8080/api/'+endpoint);
      if(response.status()!==200)throw new Error('API '+name+' : HTTP '+response.status());
      await writeFile(path.join(root,'docs/screenshots','api-'+name+'.json'),await response.text());
      await apiPage.locator('pre').screenshot({path:path.join(root,'docs/screenshots','api-'+name+'.png')});
    }
    await apiPage.close();
    await page.getByRole('link',{name:'Catalogue',exact:true}).click();
    await page.locator('tbody tr').filter({hasText:'Clavier'}).waitFor();
    await page.locator('.table-wrap').screenshot({path:path.join(root,'docs/screenshots/angular-inventory-focus.png')});
    await page.setViewportSize({width:960,height:1000});
    await page.getByRole('link',{name:'Commandes',exact:true}).click();
    await page.locator('tbody tr').filter({hasText:'order-demo-1'}).getByRole('button',{name:'Détails'}).click();
    await page.locator('.details').screenshot({path:path.join(root,'docs/screenshots/angular-order-detail.png')});
    await page.getByRole('link',{name:'Statistiques',exact:true}).click();
    await page.locator('tbody tr').filter({hasText:'481.50'}).first().waitFor({timeout:90000});
    await page.locator('.table-wrap').screenshot({path:path.join(root,'docs/screenshots/angular-analytics-windows.png')});
    console.log('Cinq vues Angular et trois réponses API cadrées pour le rapport (lecture seule).');
  } finally {await browser.close();}
  process.exit(0);
}
try {
  // La console Axon interroge le serveur en continu : networkidle n'est pas adapté.
  await page.goto('http://localhost:8024',{waitUntil:'domcontentloaded'});
  await page.waitForFunction(()=>document.body.innerText.includes('default'));
  await capture('axon-server');
  await page.goto('http://localhost:8761',{waitUntil:'networkidle'});
  await capture('eureka');
  await page.goto('http://localhost:4200/customers');
  await page.waitForURL('**/login');
  console.log('OK : protection Angular redirige vers la connexion.');
  await capture('angular-login');
  const password=process.env.DEMO_PASSWORD || (await readFile(path.join(root,'.local/demo-password.txt'),'utf8')).trim();
  await page.getByLabel('Identifiant').fill('admin');
  await page.getByLabel('Mot de passe',{exact:true}).fill(password);
  await page.getByRole('button',{name:'Se connecter',exact:true}).click();
  await page.waitForURL('**/customers');
  await page.locator('tbody tr').filter({hasText:'Wahiba'}).waitFor();
  await capture('angular-customers');
  const jwt=await page.evaluate(()=>sessionStorage.getItem('orders-token'));
  const ids=JSON.parse(await readFile(path.join(root,'.local/test-ids.json'),'utf8'));
  const apiPage=await browser.newPage({viewport:{width:1050,height:650},extraHTTPHeaders:{Authorization:'Bearer '+jwt,Accept:'application/json'}});
  for(const [name,endpoint] of [['customer','customers/'+ids.customer],['inventory','products/'+ids.product],['order','orders/'+ids.order]]) {
    const response=await apiPage.goto('http://localhost:8080/api/'+endpoint);
    if(response.status()!==200)throw new Error('API '+name+' : HTTP '+response.status());
    await writeFile(path.join(root,'docs/screenshots','api-'+name+'.json'),await response.text());
    await apiPage.locator('pre').screenshot({path:path.join(root,'docs/screenshots','api-'+name+'.png')});
    console.log('Capture réelle : API '+name+' via Gateway, HTTP 200.');
  }
  await apiPage.close();
  // Test d'écriture depuis le vrai formulaire Angular.
  await page.getByLabel('Nom',{exact:true}).fill('Client interface '+Date.now().toString().slice(-6));
  await page.getByLabel('Adresse',{exact:true}).fill('ENSET Mohammedia');
  await page.getByLabel('Email',{exact:true}).fill('interface@example.test');
  await page.getByLabel('Téléphone',{exact:true}).fill('0600000088');
  await page.getByRole('button',{name:'Enregistrer',exact:true}).click();
  await page.locator('tbody tr').filter({hasText:'interface@example.test'}).first().waitFor();
  console.log('OK : ajout client depuis Angular, projection visible.');
  await capture('angular-customer-create');
  await page.getByRole('link',{name:'Catalogue',exact:true}).click();
  await page.locator('tbody tr').filter({hasText:'Clavier'}).waitFor();
  await capture('angular-inventory');
  await page.getByRole('link',{name:'Commandes',exact:true}).click();
  await page.locator('tbody tr').filter({hasText:'order-demo-1'}).waitFor();
  await page.locator('tbody tr').filter({hasText:'order-demo-1'}).getByRole('button',{name:'Détails'}).click();
  await page.getByRole('heading',{name:'Détails de la commande',exact:true}).waitFor();
  await capture('angular-orders');
  await page.getByRole('link',{name:'Statistiques',exact:true}).click();
  await page.getByRole('heading',{name:'Fenêtres de commandes'}).waitFor();
  await page.locator('tbody tr').filter({hasText:'481.50'}).first().waitFor();
  await capture('angular-analytics');
  console.log('OK : statistiques Kafka Streams visibles dans Angular.');
  await page.getByRole('button',{name:'Déconnexion',exact:true}).click();
  await page.waitForURL('**/login');
  console.log('OK : déconnexion.');
  if(errors.length)throw new Error(errors.join('\n'));
  await writeFile(path.join(root,'docs/screenshots/browser-results.json'),JSON.stringify({success:true,executedAt:new Date().toISOString(),checks:['protection des routes','connexion JWT via Gateway','liste clients','création client par formulaire','catalogue chargé','détail commande chargé','fenêtres Kafka Streams affichées','déconnexion'],pageErrors:errors},null,2));
} finally {await browser.close();}
