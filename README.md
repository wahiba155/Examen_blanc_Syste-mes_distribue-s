# Gestion des commandes distribuée — ENSET GLSID

Projet académique de Wahiba MOUSSAOUI : clients, catégories, produits, commandes et statistiques, avec CQRS et Event Sourcing.

## Technologies et architecture

Java 21, Maven 3.9.9, Spring Boot 3.5.13, Spring Cloud 2025.0.3, JPA/MySQL, Axon 4.12.3 (connecteur Java 2024.2.5) / Axon Server 2025.2.6, Kafka Broker 3.9.1 (clients/Streams 3.9.2), Spring Security/JWT RSA, Angular 21 et Docker Compose.

Angular → Gateway → six applications métier indépendantes (`command-side` / `query-side`). Axon conserve les événements ; MySQL contient les projections et les tokens de suivi. Eureka assure la découverte, Config la configuration et Auth émet les JWT. `common-events` ne contient que les contrats de messages et les données échangées.

Remise : taux entre **0 et 1**, avec au plus six décimales (0,10 = 10 %). Prix : deux décimales au maximum. Total BigDecimal = Σ quantité × prix figé × (1 − remise), arrondi HALF_UP à deux décimales. L'interface saisit la remise en pourcentage. Une commande est comptée à sa **première activation**, par `orderId`, dans une fenêtre fixe de **5 secondes**. Les fenêtres vides ne sont pas émises. Le store de dédoublonnage est persistant, sans expiration ; les fenêtres sont conservées 24 h. Une seule instance Analytics est prévue.

## Prérequis et lancement

Docker Engine/Desktop fonctionnel et Compose v2 (environ 10 Go de mémoire disponibles). Pour compiler hors Docker : JDK 21 avec `JAVA_HOME` configuré, Node.js 24 et npm. Python 3 et `bcrypt` peuvent servir à générer le hash du mot de passe de démonstration.

```powershell
Copy-Item .env.example .env
python -m pip install bcrypt
python -c "import bcrypt, getpass; print(bcrypt.hashpw(getpass.getpass('Mot de passe admin : ').encode(), bcrypt.gensalt()).decode())"
```

Dans `.env`, remplacer `MYSQL_ROOT_PASSWORD` et `MYSQL_PASSWORD` par deux mots de passe forts distincts, puis renseigner `DEMO_PASSWORD_HASH` avec le hash généré. Garder le hash entre apostrophes pour que Compose n'interprète pas les caractères `$`.

```powershell
docker compose config
docker compose up -d --build
docker compose ps
```

Accès : **http://localhost:4200**. Compte de démonstration : **admin**, avec le mot de passe choisi lors de la génération du hash. `.env` et les clés privées ne sont jamais versionnés. Auth Service ne reçoit que le hash BCrypt du mot de passe. Les clés RSA sont persistées dans un volume. Cette configuration HTTP sur réseau privé est pédagogique, pas une configuration de production.

Compilation hors Docker :

```powershell
.\mvnw.cmd clean package
cd frontend
npm.cmd ci
npm.cmd run build
npm.cmd start
```

Pour exécuter les services Java hors Docker, lancer leurs JAR avec les variables d'environnement adaptées et les infrastructures Axon, Kafka et MySQL disponibles. Config utilise `config-repo/`. Le profil `dev` active les données de démonstration ; avec Compose, définir `APP_PROFILE=dev` dans `.env`.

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
