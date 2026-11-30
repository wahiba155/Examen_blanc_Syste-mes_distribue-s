# Preuves d'exécution

Ce dossier contient uniquement des captures de pages réellement ouvertes et les sorties réelles des commandes exécutées. Les limites d'environnement et les tests non exécutés sont précisés dans le rapport. Les diagrammes sont conservés séparément dans `docs/diagrams/`.

- `api-results.json`, `api-tests.txt` : scénario REST via la Gateway, règles métier, JWT et fenêtre Kafka de 5 s.
- `browser-results.json`, `frontend-forms.json` : navigation et formulaires Angular réellement testés.
- `event-sourcing.json`, `kafka-replay.txt`, `analytics-restart.json` : redémarrage, dédoublonnage et restauration vérifiés.
- `validation-boundaries.json` : refus des quantités fractionnaires et des précisions financières invalides.
- `maven-build.txt`, `angular-build.txt`, `technical-results.json`, `environment.txt` : compilations et diagnostics.
- `compose-validation.txt`, `docker-runtime.txt` : configuration valide, mais moteur Docker absent.
- `report-validation.json`, `word-layout.json` : intégrité du DOCX, format A4, figures intégrées et pagination réellement calculée dans Word (liée à l'empreinte du document).
- Les PNG complets montrent le contexte des interfaces ; les vues `*-focus.png`, `angular-order-created.png` et `angular-analytics-windows.png` cadrent les tableaux réels pour leur lisibilité dans le rapport A4. Aucun contenu métier n'a été ajouté aux images.
