"""Génère le rapport à partir des diagrammes et des preuves réellement enregistrées."""
from pathlib import Path
from datetime import datetime,timezone
import json
import subprocess
from PIL import Image
from docx import Document
from docx.shared import Cm, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

ROOT=Path(__file__).resolve().parents[1]
PROOFS=ROOT/'docs/screenshots'
doc=Document()
doc.core_properties.author='Wahiba MOUSSAOUI'
doc.core_properties.title='Examen blanc — Systèmes distribués'
doc.core_properties.subject='Gestion des commandes avec CQRS et Event Sourcing'
doc.core_properties.language='fr-FR'
doc.core_properties.created=datetime.now(timezone.utc)
doc.core_properties.modified=datetime.now(timezone.utc)
section=doc.sections[0]
section.page_width=Cm(21);section.page_height=Cm(29.7)
section.top_margin=Cm(1.65);section.bottom_margin=Cm(1.6)
section.left_margin=Cm(1.8);section.right_margin=Cm(1.8)
normal=doc.styles['Normal'];normal.font.name='Calibri';normal.font.size=Pt(10.5)
normal.paragraph_format.space_after=Pt(7)
normal.paragraph_format.line_spacing=1.08
for name,size in [('Title',24),('Heading 1',18),('Heading 2',12)]:
    style=doc.styles[name];style.font.name='Calibri';style.font.size=Pt(size);style.font.color.rgb=RGBColor.from_string('235A8C')
    style.paragraph_format.space_after=Pt(10)
doc.styles['Caption'].font.size=Pt(9)
doc.styles['Caption'].font.color.rgb=RGBColor.from_string('61758A')
header=section.header.paragraphs[0];header.text='ENSET Mohammedia  |  GLSID  |  Systèmes distribués'
header.style='Caption'
footer=section.footer.paragraphs[0];footer.alignment=WD_ALIGN_PARAGRAPH.RIGHT
footer.add_run('Wahiba MOUSSAOUI  ·  ')
field=OxmlElement('w:fldSimple');field.set(qn('w:instr'),'PAGE');footer._p.append(field)

def para(text): return doc.add_paragraph(text)
def heading(text): doc.add_heading(text,2)
def code(text):
    p=doc.add_paragraph();run=p.add_run(text);run.font.name='Consolas';run.font.size=Pt(8)
    p.paragraph_format.line_spacing=1
    return p
figure_number=0
def picture(relative,caption,max_height=12):
    global figure_number
    image=ROOT/relative
    if not image.exists():
        para(f'Capture non disponible : {relative}. Consulter les sorties réelles dans docs/screenshots/.')
        return
    with Image.open(image) as im: ratio=im.width/im.height
    width=min(17.2,max_height*ratio)
    p=doc.add_paragraph();p.alignment=WD_ALIGN_PARAGRAPH.CENTER;p.paragraph_format.keep_with_next=True;p.add_run().add_picture(str(image),width=Cm(width))
    figure_number+=1
    p=doc.add_paragraph(f'Figure {figure_number} — {caption}','Caption');p.alignment=WD_ALIGN_PARAGRAPH.CENTER
def table(headers,rows):
    t=doc.add_table(rows=1, cols=len(headers));t.style='Light Shading Accent 1'
    for c,text in zip(t.rows[0].cells,headers):c.text=str(text)
    for row in rows:
        for c,text in zip(t.add_row().cells,row):c.text=str(text)
def load(name,default=None):
    p=PROOFS/name
    return json.loads(p.read_text(encoding='utf-8-sig')) if p.exists() else default
api=load('api-results.json',{'success':False,'tests':[]})
browser=load('browser-results.json',{'success':False})
analytics=load('analytics-result.json',{})
def matching(fragment): return [r for r in api['tests'] if fragment in r['test'] and r['success']]
def test_result(fragment):
    rows=matching(fragment)
    if rows: para('Résultat exécuté : '+' ; '.join(r['test'] for r in rows)+'.')
    else: para('Ce test n’est pas validé dans les preuves disponibles ; aucun succès n’est présumé.')
def new_section(title):doc.add_page_break();doc.add_heading(title,1)

for text in ['Université Hassan II de Casablanca','ENSET Mohammedia','Filière : GLSID','Module : Systèmes distribués']:
    p=para(text);p.alignment=WD_ALIGN_PARAGRAPH.CENTER
doc.add_paragraph().paragraph_format.space_after=Pt(18)
p=doc.add_paragraph('Examen blanc\nSystèmes distribués','Title');p.alignment=WD_ALIGN_PARAGRAPH.CENTER
p=para('Sujet : Gestion des commandes avec une architecture microservices basée sur CQRS et Event Sourcing.');p.alignment=WD_ALIGN_PARAGRAPH.CENTER;p.runs[0].font.size=Pt(16)
doc.add_paragraph()
table(['Réalisé par','Encadré par'],[['Wahiba MOUSSAOUI','Pr Mohamed YOUSSFI']])
p=para('Année universitaire : 2026-2027');p.alignment=WD_ALIGN_PARAGRAPH.CENTER
para('Rapport de réalisation et de validation — code source, commandes de lancement et preuves joints au projet.')
heading('Périmètre')
para('Les onze questions du sujet sont traitées dans leur ordre. La réalisation reste limitée à la gestion des clients, du catalogue, des commandes, des statistiques et à l’authentification demandée. Les captures proviennent de pages réellement ouvertes ; les sorties de commandes remplacent les captures graphiques lorsqu’elles ne sont pas pertinentes ou possibles.')
heading('Conditions de validation')
para('Validation locale sous Windows : JDK Microsoft 21, Maven 3.9.9, Node.js 24.21.0, MySQL installé 26.7, Axon Server 2025.2.6 et Kafka Broker 3.9.1. Le client Kafka/Streams est aligné par Spring Boot (3.9.2). Le moteur Docker est absent : les conteneurs n’ont pas été démarrés. L’image MySQL prévue dans Compose est 8.4 ; son exécution n’est donc pas certifiée par les tests locaux.')

new_section('1. Architecture technique du projet')
para('Introduction — Le projet sépare les écritures métier des consultations. Customer, Inventory et Order possèdent chacun deux modules Maven exécutables indépendamment. Les agrégats reconstruisent leur état à partir des événements Axon ; les projections MySQL sont alimentées de façon asynchrone par les Event Handlers.')
picture('docs/diagrams/architecture.png','Architecture technique et flux de communication.',18.3)
para('Les accès HTTP passent par la Gateway et portent un JWT. Les services valident également la signature et l’émetteur. Les vérifications interservices utilisent QueryGateway et les réservations utilisent CommandGateway via Axon Server. Le module common-events contient les contrats échangés, sans entité JPA ni service métier.')
para('Vérification : compilation des 13 modules Maven (parent inclus), six exécutables métier distincts et configuration centralisée. Les tests REST de bout en bout sont consignés dans api-results.json.')

new_section('2. Diagramme de classes global')
para('Objectif : représenter uniquement les cinq entités du sujet et leurs relations. Les identifiants distants customerId et productId évitent toute association JPA entre bases de microservices.')
picture('docs/diagrams/class-diagram.png','Modèle métier global, cardinalités et états.',17)
table(['Relation','Réalisation'],[['Customer → Order','1 client par commande ; 0..* commandes par client'],['Category → Product','1 catégorie par produit ; 0..* produits par catégorie'],['Order → OrderItem','Composition ; au moins une ligne à l’activation'],['Product → OrderItem','1 produit par ligne ; 0..* lignes par produit']])
para('Une commande en cours de saisie peut temporairement être vide ; son activation est refusée tant qu’elle n’a aucune ligne. La remise est un taux de 0 à 1. Les prix et les totaux sont des BigDecimal ; le total est arrondi à deux décimales avec HALF_UP.')
para('Résultat : les attributs et les états du PDF sont présents dans les contrats et les projections. Sources conservées : docs/diagrams/*.mmd ; exports PNG et SVG joints.')

new_section('3. Déploiement d’Axon Server et Kafka')
para('Objectif : disposer d’un journal d’événements Axon et d’un broker Kafka séparé pour l’analyse. Les deux services sont définis dans Compose avec volumes persistants et contrôles de santé. En l’absence de moteur Docker, leurs distributions Java ont été lancées localement pour effectuer les tests réels.')
picture('docs/screenshots/axon-server.png','Console réelle d’Axon Server et applications connectées.',10)
heading('Vérifications réelles')
health=load('infrastructure-results.json',{})
if health: code(json.dumps(health,ensure_ascii=False,indent=2))
else:
    p=PROOFS/'axon-health.txt'
    if p.exists(): para('GET http://localhost:8024/actuator/health : '+json.loads(p.read_text(encoding='utf-8-sig'))['status'])
topic_file=PROOFS/'kafka-topics.txt'
if topic_file.exists():
    text=topic_file.read_text(encoding='utf-8-sig',errors='replace')
    code('\n'.join(text.splitlines()[-12:]))
para('Les sorties originales sont conservées dans axon-health.txt et kafka-topics.txt. La disponibilité de Kafka est également vérifiée par les événements réellement publiés et consommés lors du test de la section 8. Aucun démarrage Docker n’est présenté comme réussi.')

new_section('4. Développement de Customer Service')
para('Objectif : ajouter, modifier et consulter les clients. Le Command Side expose POST/PUT et traite CreateCustomer/UpdateCustomer dans CustomerAggregate. CustomerSaved est écrit dans Axon Server ; CustomerProjection applique cet événement dans le schéma customer_query. Le Query Side traite les requêtes de détail et de liste.')
picture('docs/screenshots/api-customer.png','Réponse réelle du Customer Query Side via la Gateway et JWT.',5)
picture('docs/screenshots/angular-customers-focus.png' if (PROOFS/'angular-customers-focus.png').exists() else 'docs/screenshots/angular-customer-create.png','Clients réellement consultés dans Angular après ajout depuis le formulaire.',12)
test_result('Customer :')
para('Le runner dev prépare trois clients avec des identifiants fixes en passant par CommandGateway. Il vérifie le journal Axon avant création, pour ne pas dupliquer les données au redémarrage. Les écritures REST n’enregistrent jamais directement une projection.')
reconstitution=load('event-sourcing.json',{})
if reconstitution.get('success'):
    para(f'Test de redémarrage réellement exécuté : {reconstitution["customerCountBefore"]} clients avant et {reconstitution["customerCountAfter"]} après, sans duplication. Une modification puis sa restauration passent par l’agrégat reconstitué ; le dernier token Axon passe de {reconstitution["axonLastTokenBefore"]} à {reconstitution["axonLastTokenAfter"]}. D’autres essais REST et navigateur ont ensuite ajouté des données de test.')

new_section('5. Développement d’Inventory Service')
para('Objectif : gérer les catégories, produits, états et quantités. CategoryAggregate valide les catégories. ProductAggregate contrôle le prix positif, le stock non négatif et l’existence de la catégorie via QueryGateway. Les états AVAILABLE, OUT_OF_STOCK, IN_PRODUCTION et ABANDONED sont conservés ; la rupture est automatique lorsque le stock disponible atteint zéro.')
picture('docs/screenshots/api-inventory.png','Consultation réelle d’un produit via la Gateway.',4.5)
picture('docs/screenshots/angular-inventory-focus.png' if (PROOFS/'angular-inventory-focus.png').exists() else 'docs/screenshots/angular-inventory.png','Catalogue réel : produits, états et mise à jour du stock.',14)
test_result('Inventory :')
boundaries=load('validation-boundaries.json',{})
if boundaries.get('success'): para('Les quantités fractionnaires sont également refusées avec HTTP 400, sans troncature implicite ; les précisions des prix et remises sont contrôlées. Voir validation-boundaries.json.')
para('Le runner dev crée deux catégories et trois produits. Une attente bornée de la projection des catégories précède les commandes produit. Les réservations de stock, identifiées par commande, sont idempotentes et vérifiées dans l’agrégat produit, non dans une projection potentiellement en retard.')

new_section('6. Développement d’Order Service')
para('Objectif : créer une commande pour un client, ajouter ses lignes, calculer son total et suivre sa livraison. Le client et le produit sont recherchés par identifiants via Axon. Le prix unitaire est figé à l’ajout de la ligne. L’activation contrôle et réserve le stock disponible pour chaque produit.')
picture('docs/screenshots/api-order.png','Détail réel d’une commande : lignes, état et total.',6)
picture('docs/screenshots/angular-order-created.png' if (PROOFS/'angular-order-created.png').exists() else 'docs/screenshots/angular-order-detail.png','Commande saisie dans Angular : lignes, remise et total réels.',8)
heading('Règles et événements')
para('Transitions : CREATED → ACTIVATED → PREPARING → SHIPPED → DELIVERED ; CREATED → ABANDONED. Une commande activée ne reçoit plus de lignes. OrderCreated, OrderItemAdded, OrderActivated et OrderStatusChanged alimentent la projection. Seul OrderActivated est publié dans Kafka, par un processeur suivi dont le token est persisté dans order_command. L’accusé Kafka précède la validation du token ; les erreurs sont propagées pour déclencher une reprise.')
test_result('Order :')
para('Limite volontaire : les échecs synchrones de réservation sont compensés. Il n’y a pas de transaction distribuée globale ni de saga de reprise après une panne au milieu de l’activation ; la commande doit alors être reprise. Les réservations par orderId empêchent une double décrémentation lors d’une répétition.')

new_section('7. Configuration des services techniques')
para('Objectif : centraliser les paramètres et proposer une entrée unique. Eureka découvre les applications, Config Server lit le répertoire natif config-repo et Gateway route les GET vers les Query Sides, les écritures vers les Command Sides. Auth et Analytics possèdent également leurs routes dédiées.')
picture('docs/screenshots/eureka.png','Tableau de bord Eureka réel : applications enregistrées.',11)
tech=load('technical-results.json',{})
if tech: code(json.dumps(tech,ensure_ascii=False,indent=2))
test_result('Gateway :')
para('Toutes les opérations REST du scénario utilisent http://localhost:8080. Les secrets proviennent de l’environnement ; ils ne figurent ni dans config-repo ni dans Git. Les interfaces techniques restent privées dans Compose, sauf les consoles Axon/Eureka exposées uniquement sur 127.0.0.1 pour la démonstration.')

new_section('8. Real Time Data Analytics avec Kafka Streams')
para('Objectif : calculer le nombre et le montant des commandes sur des fenêtres fixes de cinq secondes. L’événement est la première activation d’une commande. Le store persistant seen-orders filtre orderId avant l’agrégation ; son changelog Kafka et exactly_once_v2 protègent la reprise des traitements. Les fenêtres utilisent l’heure métier d’activation et sont exposées par GET /api/analytics/windows.')
picture('docs/screenshots/angular-analytics-windows.png' if (PROOFS/'angular-analytics-windows.png').exists() else 'docs/screenshots/angular-analytics.png','Résultats réellement calculés par Kafka Streams.',10)
if analytics:
    w=analytics['window']; table(['Début (epoch ms)','Fin exclue','Nombre','Total MAD'],[[w['start'],w['end'],w['count'],f"{w['total']:.2f}"]])
test_result('Kafka Streams :')
replay_file=PROOFS/'kafka-replay.txt'
if replay_file.exists():
    heading('Répétition réelle d’un événement')
    code(replay_file.read_text(encoding='utf-8-sig',errors='replace').strip())
if load('analytics-restart.json',{}).get('success'):
    para('Après redémarrage d’Analytics en profil normal, une fenêtre déjà calculée est retrouvée avec le même nombre et le même montant. La preuve de restauration du store est conservée dans analytics-restart.json.')
para('Une seule instance Analytics est prévue pour les requêtes locales de store. Les fenêtres sont conservées 24 heures, les 120 dernières fenêtres non vides sont exposées. Une fenêtre courante est provisoire ; aucune fenêtre vide n’est générée. Le dédoublonnage par commande reste conservé sans expiration dans ce projet pédagogique.')

new_section('9. Développement du frontend Angular')
para('Objectif : offrir les seules pages nécessaires : connexion, clients, catalogue, commandes et statistiques. Angular 21 utilise des composants standalone, des formulaires simples et HttpClient. Un interceptor ajoute le JWT stocké dans sessionStorage ; un guard protège les routes et une réponse 401 déconnecte l’utilisateur.')
picture('docs/screenshots/angular-login-focus.png' if (PROOFS/'angular-login-focus.png').exists() else 'docs/screenshots/angular-login.png','Page de connexion réelle, sans mot de passe affiché.',9)
table(['Page','Fonctions accessibles'],[['Connexion','Authentification simple, sans inscription'],['Clients','Ajout, modification et consultation'],['Catalogue','Catégories, produits, états et stock'],['Commandes','Création, lignes, total et changement d’état'],['Statistiques','Fenêtres Kafka Streams actualisées toutes les 2 secondes']])
para('Résultat navigateur : '+('validé — '+', '.join(browser.get('checks',[]))+'.' if browser.get('success') else 'non validé dans les preuves disponibles.'))
forms=load('frontend-forms.json',{})
if forms.get('success'): para('Parcours des formulaires également validé : création de catégorie et produit, modification du prix, mise à jour du stock, création d’une commande et de deux lignes, remise de 13,37 %, total de 293,43 MAD puis activation. Aucun mock d’API n’est utilisé ; détails dans frontend-forms.json.')
para('Compilation de production Angular exécutée. Les captures des pages Clients, Catalogue et Statistiques figurent dans les sections métier correspondantes. Aucune donnée simulée n’est injectée pour réaliser les captures.')

new_section('10. Sécurisation avec Spring Security et JWT')
para('Objectif : authentifier un compte de démonstration et protéger les accès aux données. Le mot de passe est fourni sous forme BCrypt par l’environnement. Auth signe un JWT RSA valable une heure ; Gateway et chaque application métier valident signature, expiration et émetteur distributed-order-system à l’aide de la clé publique JWKS.')
rows=[(r['test'],'Réussi') for r in api['tests'] if r['success'] and any(k in r['test'] for k in ['JWT','Sécurité directe','Gateway :'])]
if matching('Customer : commande'): rows.insert(2,('Consultation Customer avec un JWT valide via Gateway','HTTP 200'))
table(['Test réellement exécuté','Résultat'],rows or [('Aucune preuve disponible','Non validé')])
heading('Configuration minimale')
para('Seuls POST /api/auth/token, JWKS et les contrôles de santé nécessaires sont publics dans les services concernés. Pas d’inscription, de récupération de mot de passe ni de gestion avancée des rôles. Les applications sont sans session serveur et les endpoints API sont protégés aussi lors d’un accès direct. Le token n’est jamais enregistré dans les preuves versionnées.')
para('Les clés privées sont stockées dans un dossier/volume ignoré par Git. Le générateur crée les secrets dans .env ; le mot de passe de démonstration est remis uniquement dans .local/demo-password.txt. HTTP et les brokers sans TLS ne conviennent qu’au réseau local de démonstration ; un déploiement de production demanderait HTTPS et un durcissement des services techniques.')

new_section('11. Déploiement avec Docker Compose')
para('Objectif : décrire le déploiement complet du système. Compose contient MySQL, Axon Server, Kafka, Discovery, Config, Gateway, Auth, les six applications métier, Analytics et le frontend. Les images Java utilisent une construction Maven multi-stage et Java 21 ; Angular est compilé puis servi par Nginx, qui transmet /api à la Gateway.')
table(['Point','Configuration'],[['Bases','customer_query, inventory_query, order_query et order_command'],['Volumes','MySQL, Axon, Kafka, clés RSA et état Kafka Streams'],['Réseau','Réseau orders ; bases et API métier non publiées'],['Disponibilité','Healthchecks et depends_on service_healthy'],['Secrets','Variables de .env, exclues du dépôt'],['Profil normal','Aucun runner de données activé']])
heading('Résultat réellement obtenu')
validation=PROOFS/'compose-validation.txt'
if validation.exists(): code(validation.read_text(encoding='utf-8-sig',errors='replace').strip())
runtime=PROOFS/'docker-runtime.txt'
if runtime.exists():
    text=runtime.read_text(encoding='utf-8-sig',errors='replace');code('\n'.join(text.splitlines()[:5]))
para('Le binaire Compose a validé le fichier, mais aucun moteur Docker n’écoute sur le pipe Windows docker_engine. docker compose up -d --build n’a donc pas été exécuté. Aucune capture de conteneurs en fonctionnement n’est fournie et aucun succès de construction/déploiement d’image n’est revendiqué. Les tests fonctionnels ont été réalisés avec les distributions locales.')
heading('Commandes de lancement')
code('python scripts/init-env.py\ndocker compose config\ndocker compose up -d --build\ndocker compose ps')
heading('Conclusion')
para(f'Les onze questions sont couvertes par le code et la documentation. {len([r for r in api["tests"] if r["success"]])} vérifications REST sont consignées, ainsi que les tests navigateur et les sorties de compilation. La validation Docker en exécution reste à effectuer sur une machine disposant du moteur. Le README fournit les prérequis, ports, endpoints et commandes reproductibles.')
heading('Traçabilité')
commits=subprocess.check_output(['git','log','--oneline'],cwd=ROOT,text=True,encoding='utf-8').strip()
code(commits)
para('Preuves complètes : docs/screenshots/. Les captures portent sur des exécutions réelles ; les diagrammes sont des documents de conception. Rapport généré le '+datetime.now().strftime('%d/%m/%Y')+'.')
target=ROOT/'docs/Rapport_Examen_Systemes_Distribues.docx'
doc.save(target)
print(target)
print(f'{figure_number} figures intégrées ; toutes les sections sont au format A4.')
