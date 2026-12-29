# Validation 1.1.1 — 29 décembre 2026

## Exécuté dans l'environnement de travail
- Suite CoreChecks : 9 groupes réussis (8 groupes existants + nouveau groupe associations, ordre, filtres, favoris, capacité, normalisation et absence d'association).
- Compilation Java du moteur avec compilateur OpenJDK 21, options -source 17 -target 17 : le JDK installé ne contient pas ct.sym ; --release 17 n'est pas disponible ici. Pas de validation sur un runtime Java 17 natif. Les scripts livrés conservent --release 17 pour un JDK complet.
- Scénarios synthétiques limités aux tests, pas à l'acquisition normale.
- 5 groupes de tests desktop réussis (import, sessions, statistiques, protocole d'association et protocole radio).
- JAR régénéré, démarrage headless et analyse d'un CSV synthétique réussis ; 24 classes de version 61 (Java 17).
- WinRT/PowerShell et interface Swing non testés sur Windows réel ; la consultation des associations reste expérimentale.

## Protocole physique à exécuter
1. Associer un appareil Bluetooth personnel au téléphone ou au PC ; vérifier sa présence dans les paramètres système.
2. Scanner : si l'adresse associée est aussi observée, la ligne apparaît en tête, en vert, avec son nom si fourni. Sans correspondance exacte, aucune mention « Associé » ne doit apparaître.
3. Détecter un appareil non associé et le placer en favori. Vérifier son rang, le retirer puis réajouter. Redémarrer l'application et vérifier que l'étoile revient si la même adresse est revue.
4. Mettre un appareil associé hors de portée : aucune mesure actuelle ne doit être fabriquée ; les anciennes observations restent signalées.
5. Avec les AirPods fermés, comparer au comportement de la 1.1.0. Sur Android sélectionner l'annonce correcte, activer les bips et tester rapprochement/éloignement, arrêt du scan et passage en arrière-plan.
6. Refuser/retirer les permissions ou désactiver Bluetooth : pas de faux badge ni plantage ; le système peut empêcher le scan.
7. Sur ordinateur hors Windows, importer un CSV : aucune association du téléphone n'est inventée. Vérifier aussi l'export et la compatibilité des CSV historiques.
