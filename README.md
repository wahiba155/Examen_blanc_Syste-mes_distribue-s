# Gestion des commandes distribuée — ENSET GLSID

Projet académique de Wahiba MOUSSAOUI : clients, catégories, produits, commandes et statistiques, avec CQRS et Event Sourcing.

## Technologies et architecture

Java 21, Maven 3.9.9, Spring Boot 3.5.13, Spring Cloud 2025.0.3, JPA/MySQL, Axon 4.12.3 (connecteur Java 2024.2.5) / Axon Server 2025.2.6, Kafka Broker 3.9.1 (clients/Streams 3.9.2), Spring Security/JWT RSA, Angular 21 et Docker Compose.

Angular → Gateway → six applications métier indépendantes (`command-side` / `query-side`). Axon conserve les événements ; MySQL contient les projections et les tokens de suivi. Eureka assure la découverte, Config la configuration et Auth émet les JWT. `common-events` ne contient que les contrats de messages et les données échangées. Diagrammes : `docs/diagrams/`.

Remise : taux entre **0 et 1**, avec au plus six décimales (0,10 = 10 %). Prix : deux décimales au maximum. Total BigDecimal = Σ quantité × prix figé × (1 − remise), arrondi HALF_UP à deux décimales. L'interface saisit la remise en pourcentage. Une commande est comptée à sa **première activation**, par `orderId`, dans une fenêtre fixe de **5 secondes**. Les fenêtres vides ne sont pas émises. Le store de dédoublonnage est persistant, sans expiration ; les fenêtres sont conservées 24 h. Une seule instance Analytics est prévue.

## Prérequis et lancement

Docker Engine/Desktop fonctionnel et Compose v2 (environ 10 Go de mémoire disponibles). Pour compiler hors Docker : JDK 21 avec `JAVA_HOME` configuré, Node.js 24 et npm. Python 3 et `bcrypt` servent uniquement à initialiser les secrets ; les autres dépendances de `scripts/requirements.txt` servent au rapport.

```powershell
python -m pip install -r scripts/requirements.txt
python scripts/init-env.py
docker compose config
docker compose up -d --build
docker compose ps
```

Accès : **http://localhost:4200**. Compte de démonstration : **admin** ; mot de passe généré dans **`.local/demo-password.txt`**. `.env` et les clés privées ne sont jamais versionnés. Auth Service ne reçoit que le hash BCrypt du mot de passe. Les clés RSA sont persistées dans un volume. Cette configuration HTTP sur réseau privé est pédagogique, pas une configuration de production.

Compilation et exécution locale (Axon, Kafka et les quatre schémas MySQL doivent déjà être disponibles, avec l'utilisateur `orders_app`) :

```powershell
powershell -ExecutionPolicy Bypass -File scripts/stop-local.ps1
.\mvnw.cmd clean package
cd frontend
npm.cmd ci
npm.cmd run build
npm.cmd start
```

Dans un autre terminal à la racine : `powershell -ExecutionPolicy Bypass -File scripts/start-local.ps1 -Dev`. Config utilise `config-repo/`. Définir `MYSQL_PORT` dans `.env` si nécessaire (13306 sur la machine de validation). Arrêt des applications Java locales : `scripts/stop-local.ps1`.

## Ports

| Service | Port interne / local |
|---|---:|
| Frontend / Gateway / Auth | 4200 / 8080 / 8081 |
| Customer Command / Query | 8082 / 8083 |
| Inventory Command / Query | 8084 / 8085 |
| Order Command / Query | 8086 / 8087 |
| Analytics | 8088 |
| Eureka / Config | 8761 / 8888 |
| Axon HTTP / gRPC | 8024 / 8124 |
| Kafka / MySQL | 9092 / 3306 |

Compose ne publie que Frontend, Gateway et les consoles Axon/Eureka sur **127.0.0.1**. Config, bases, brokers et API métier restent dans le réseau Docker. Chaque API métier valide aussi le JWT.

## Principaux endpoints (Gateway :8080)

| Méthode | Chemin |
|---|---|
| POST | `/api/auth/token` (`username`, `password`) |
| GET, POST | `/api/customers` |
| GET, PUT | `/api/customers/{id}` |
| GET, POST | `/api/categories` |
| GET, POST | `/api/products` |
| GET, PUT | `/api/products/{id}` |
| PUT | `/api/products/{id}/stock` (`quantity`) |
| GET, POST | `/api/orders` |
| GET | `/api/orders/{id}` |
| POST | `/api/orders/{id}/items` (`productId`, `quantity`, `discount`) |
| PUT | `/api/orders/{id}/status` (`status`) |
| GET | `/api/analytics/windows` |

Envoyer `Authorization: Bearer <token>` hors connexion. Les projections sont éventuellement cohérentes : utiliser **Actualiser** si une modification n'apparaît pas immédiatement. Le stock est réservé atomiquement par produit à l'activation. Les échecs synchrones sont compensés ; une panne entre réservation et événement d'activation nécessite une reprise de la commande. Ce projet n'implémente pas de saga de reprise automatique.

## Données et tests

Profil normal : aucun peuplement. Pour les runners idempotents : mettre `APP_PROFILE=dev` dans `.env`, puis `docker compose up -d` ; en local, utiliser `start-local.ps1 -Dev`. Trois clients, deux catégories, trois produits et deux commandes de deux lignes sont créés par les commandes Axon, avec des identifiants fixes.

Tests réels : `python scripts/test-api.py` (services locaux), ou `$env:DIRECT_SERVICES='false'; python scripts/test-api.py` sous Compose. Le script vérifie les règles métier, les JWT, les projections et trois activations dans une fenêtre de 5 s. Avec les données `dev` et Chromium installé : `node scripts/test-frontend.mjs` vérifie les formulaires Angular. Le profil **test** d'Analytics republie un événement réel et contrôle le dédoublonnage : `docker compose run --rm --no-deps -e SPRING_PROFILES_ACTIVE=test analytics-service` **après avoir arrêté l'instance Analytics**, pour éviter deux accès au même store. Résultats : `docs/screenshots/`.

## Rapport

`docs/Rapport_Examen_Systemes_Distribues.docx`. Source UML : `docs/diagrams/class-diagram.mmd` ; architecture : SVG et `scripts/render-diagrams.mjs`. Régénération : `node scripts/render-diagrams.mjs`, puis `python scripts/build-report.py` et `python scripts/verify-report.py` (après installation des dépendances et de Chromium avec `cd frontend; npx.cmd playwright install chromium`). Les limites des tests Docker sont indiquées dans le rapport.
