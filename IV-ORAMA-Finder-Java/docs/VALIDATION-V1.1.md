# Validation V1.1.0

- Tests du cœur Java : 8 groupes réussis (catalogue, hex, RSSI, mémoire, historique, CSV, statistiques, estimation/calibration/Find My et signaux récents).
- Tests desktop : 4 groupes réussis (CSV, sessions, RSSI, parsing scanner Windows).
- Compilation bytecode Java 17 avec le compilateur JDK 21 intégré, options -source 17 -target 17 ; ct.sym absent, donc pas de vérification --release 17 dans cet environnement. Les scripts livrés utilisent --release 17 sur un JDK complet.
- Bureau : JAR construit, démarrage headless vérifié ; pas de test Swing visuel ou radio Windows dans cet environnement.
- Android : tests du noyau indépendants d'Android réussis. SDK et Gradle absents : compilation APK et intégration Android non vérifiées ici. À compiler et valider sur téléphone, notamment scan continu, permissions, signal périmé, vibrations et calibration.
