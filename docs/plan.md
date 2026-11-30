# Périmètre et décisions

Sujet lu intégralement : `Examen blanc systèmes distribués.pdf` (une page, onze questions).

1. Architecture événementielle : six applications métier indépendantes (command/query), Axon Server comme journal et bus de commandes/requêtes, MySQL pour les projections.
2. UML : Customer, Category, Product, Order et OrderItem ; références interservices par identifiants.
3. Axon Server et Kafka : configuration Docker et, lorsque possible, vérification locale.
4–6. Clients, catalogue et commandes par agrégats Axon ; projections transactionnelles.
7. Eureka, Config natif local et Gateway.
8. Kafka Streams : commandes activées, dédoublonnage persistant et fenêtres fixes de 5 s.
9. Angular : connexion, clients, catalogue, commandes et statistiques.
10. Spring Security/JWT : signature RSA, validation Gateway et services ; mot de passe BCrypt fourni par environnement.
11. Compose : réseau privé, schémas distincts, volumes et contrôles de santé.

Versions retenues après validation : Java 21, Spring Boot 3.5.13, Spring Cloud 2025.0.3, Axon Framework 4.12.3 et connecteur Java 2024.2.5 explicitement aligné, Angular 21. Les versions de Kafka client/Streams sont alignées par le BOM Spring Boot. L'essai initial Axon 4.13 a révélé un connecteur transitoire incompatible ; il a été corrigé avant validation métier.

Remise : taux décimal entre 0 et 1 inclus (0,10 = 10 %). Total = somme quantité × prix unitaire × (1 − remise), arrondi à deux décimales. Les prix sont figés à l'ajout d'une ligne.

Une commande est comptée une seule fois, lors de sa première activation, par son identifiant. Les changements de statut ultérieurs ne créent pas de nouvelle vente. Réservation de stock idempotente par identifiant de commande dans chaque agrégat produit, compensée en cas d'échec d'activation ; pas de transaction distribuée globale.

Les données de développement ont des identifiants fixes et passent par les commandes, uniquement sous profil `dev`. Aucun résultat de déploiement ne sera affirmé sans exécution.
