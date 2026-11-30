import { createRequire } from 'node:module';
import { readFile, writeFile } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
const require=createRequire(path.join(root,'frontend/package.json'));
const {chromium}=require('playwright');
const browser=await chromium.launch({headless:true});
const page=await browser.newPage({viewport:{width:1800,height:1600},deviceScaleFactor:1.5});
// Mise en page fixe de l'architecture pour rester lisible sur une page A4 portrait.
const shapes=[];
const box=(x,y,w,h,title,lines=[],fill='#edf4fc')=>shapes.push(`<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="9" fill="${fill}" stroke="#527fa7"/><text x="${x+w/2}" y="${y+28}" text-anchor="middle" font-size="19" font-weight="bold">${title}</text>${lines.map((line,i)=>`<text x="${x+w/2}" y="${y+54+i*23}" text-anchor="middle" font-size="16">${line}</text>`).join('')}`);
const arrow=(d,label='',x=0,y=0,dashed=false)=>shapes.push(`<path d="${d}" fill="none" stroke="#527fa7" stroke-width="2" ${dashed?'stroke-dasharray="6,4"':''} marker-end="url(#arrow)"/>${label?`<text x="${x}" y="${y}" font-size="15" fill="#3b6487">${label}</text>`:''}`);
shapes.push('<text x="500" y="28" text-anchor="middle" font-size="25" font-weight="bold">Gestion des commandes — architecture technique</text>');
box(355,50,290,70,'Frontend Angular :4200',['Interface de gestion']);
box(355,165,290,85,'Gateway :8080',['Routage HTTP + validation JWT']);
arrow('M500 120 V165','HTTP /api + JWT',515,147);
box(35,165,265,70,'Eureka :8761',['Découverte des applications']);
box(35,245,265,70,'Config :8888',['Fichiers locaux config-repo']);
arrow('M355 190 H300','découverte',304,181,true);
arrow('M300 270 H330 V230 H355','',0,0,true);
box(700,165,265,110,'Auth :8081',['Login + BCrypt','JWT RSA / JWKS public']);
arrow('M645 195 H700','login',656,184);
arrow('M700 245 H645','JWKS',654,270,true);
shapes.push('<text x="500" y="279" text-anchor="middle" font-size="14">GET → Query ; POST / PUT → Command</text><text x="500" y="301" text-anchor="middle" font-size="14">Validation JWT dans chaque API</text>');
for(const [x,name,cp,qp,schema] of [[35,'Customer Service',8082,8083,'customer_query'],[365,'Inventory Service',8084,8085,'inventory_query'],[695,'Order Service',8086,8087,'order_query']]) {
  shapes.push(`<rect x="${x}" y="335" width="270" height="580" rx="12" fill="#fafcfe" stroke="#b6c9da"/><text x="${x+135}" y="364" text-anchor="middle" font-size="21" font-weight="bold">${name}</text>`);
  box(x+12,385,246,100,'Command Side :'+cp,['Command Controller','Commands / Aggregate']);
  box(x+12,690,246,115,'Query Side :'+qp,['Query Controller / Handlers','Event Handlers / Projection','Spring Data JPA']);
  box(x+12,840,246,60,'MySQL',[schema]);
  arrow(`M${x+135} 485 V535`,'événements',x+145,514);
  arrow(`M${x+135} 625 V690`,'projections',x+145,662);
  arrow(`M${x+135} 805 V840`);
}
arrow('M500 250 V258 H660 V325 H170 V335');arrow('M500 325 V335');arrow('M660 325 H830 V335');
box(47,535,906,90,'Axon Server :8124 — journal persistant Event Sourcing',['Bus de commandes / requêtes ; diffusion des événements aux Query Sides','Order vérifie client et produit (QueryGateway), puis réserve le stock (CommandGateway)'],'#dcecfb');
box(680,935,285,65,'MySQL order_command',['Token de publication suivi']);
arrow('M953 435 H985 V967 H965');
box(690,1030,275,90,'Kafka Broker :9092',['Topic order-activated','OrderActivated → OrderSale']);
arrow('M985 967 V1075 H965');
box(355,1030,285,120,'Analytics Service :8088',['Kafka Streams / EOS v2','Dédoublonnage orderId','Tumbling Window = 5 s']);
arrow('M355 240 H325 V325 H15 V1005 H495 V1030','GET /api/analytics/windows + JWT',150,996,true);
arrow('M690 1075 H640');
box(35,1030,270,120,'Stores persistants',['seen-orders / order-windows','Restauration par changelogs','Consultation REST via Gateway']);
arrow('M355 1090 H305');
shapes.push('<text x="500" y="1190" text-anchor="middle" font-size="16">Réseau Docker privé ; volumes Axon, Kafka, MySQL, clés RSA et état Kafka Streams.</text>');
const architecture=`<svg xmlns="http://www.w3.org/2000/svg" width="1000" height="1220" viewBox="0 0 1000 1220"><defs><marker id="arrow" markerWidth="10" markerHeight="10" refX="9" refY="3" orient="auto"><path d="M0,0 L0,6 L9,3 z" fill="#527fa7"/></marker></defs><rect width="1000" height="1220" fill="white"/><g font-family="Arial, sans-serif" fill="#183b62">${shapes.join('')}</g></svg>`;
await writeFile(path.join(root,'docs/diagrams/architecture.svg'),architecture);
await page.setContent(architecture);
await page.locator('svg').screenshot({path:path.join(root,'docs/diagrams/architecture.png')});
console.log('Diagramme généré : architecture (mise en page A4)');
for(const name of ['class-diagram']) {
  const source=await readFile(path.join(root,'docs/diagrams',name+'.mmd'),'utf8');
  await page.setContent('<html><body style="margin:24px;background:white"><div id="diagram"></div></body></html>');
  await page.addScriptTag({path:path.join(root,'frontend/node_modules/mermaid/dist/mermaid.min.js')});
  await page.evaluate(async source=>{
    mermaid.initialize({startOnLoad:false,securityLevel:'strict',theme:'base',themeVariables:{primaryColor:'#edf4fc',primaryBorderColor:'#416f9d',primaryTextColor:'#183b62',lineColor:'#6984a0',fontFamily:'Arial',fontSize:'16px'},flowchart:{htmlLabels:false,curve:'linear'},class:{htmlLabels:false}});
    const {svg}=await mermaid.render('rendered',source);
    document.querySelector('#diagram').innerHTML=svg;
    const node=document.querySelector('svg');node.style.maxWidth='none';node.style.width=node.viewBox.baseVal.width+'px';
  },source);
  const diagram=page.locator('#diagram svg');
  await writeFile(path.join(root,'docs/diagrams',name+'.svg'),await diagram.evaluate(e=>e.outerHTML));
  await diagram.screenshot({path:path.join(root,'docs/diagrams',name+'.png')});
  console.log('Diagramme généré : '+name);
}
await browser.close();
