# Validation Java Desktop 1.0.1 — 28/12/2026

Le compilateur intégré au runtime Java 21 de l'environnement a compilé tous les fichiers Java (moteur, Swing, import CSV, pont de processus Windows) avec -source 17 -target 17. Le binaire javac et les symboles --release 17 ne sont pas installés : il ne s'agit pas d'une compilation sur un JDK 17 complet. Les classes incluses dans le JAR ont toutes la version bytecode 61 (Java 17). Aucune dépendance Java tierce.

Résultats effectivement obtenus :

- 7 groupes moteur : catalogue des 8 références ; indices et hexadécimal ; RSSI ; mémoire bornée/filtre/transports ; historique ; export CSV ; statistiques descriptives.
- 4 groupes bureau : import CSV aller-retour, BOM, valeurs manquantes et rejet ; séparation des sessions et historique ; statistiques ; parseur des mesures WinRT (entrées artificielles confinées aux tests).
- JAR exécutable : lancement en mode CLI sur CSV vide avec en-tête valide, 0 mesures / 0 séries ; réponse correcte en mode headless.
- L'environnement de vérification est sans écran, sans adaptateur Bluetooth Windows et sans PowerShell Windows. L'interface Swing n'a pas été visualisée, le script WinRT n'a pas été exécuté, et aucune émission de véritables AirPods n'a été validée.
- Les sources peuvent être recompilées et les tests rejoués sur un JDK 17 avec les scripts fournis. Le JAR a été assemblé avec manifeste et ressource PowerShell depuis les classes compilées, puis lancé. La compatibilité runtime Java 17 est une cible à confirmer sur JDK 17 complet.

Le dossier Android est une livraison distincte ; voir son propre rapport de validation.
