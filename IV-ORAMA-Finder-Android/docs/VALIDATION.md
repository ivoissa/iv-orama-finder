# Rapport de validation — V1.0.1

Date : 28 décembre 2026.

## Contrôle effectué

Environnement de création : Linux, Java 21 avec module compilateur embarqué, pas de binaire javac, sans Gradle ni SDK Android détectés. Le module compilateur embarqué a été invoqué directement ; le mode --release 17 était indisponible (pas de ct.sym approprié), donc compilation des sources du moteur avec -source 17 -target 17, suivie de l'exécution sur Java 21. Cela vérifie la syntaxe Java 17 et le bytecode ciblé 17, mais ne remplace pas un test sur un JDK 17 complet.

Résultat mesuré :

```
PASS catalogue des 8 références
PASS indices et hexadécimal
PASS RSSI, limites et seuils
PASS mémoire bornée, filtre, transports
PASS historique borné et RSSI absent
PASS export CSV, échappement, injection
PASS statistiques descriptives RSSI
7 groupes de tests réussis.
```

## Non vérifié dans cet environnement

- Build Gradle/Android, compilation de MainActivity et BluetoothEngine contre android.jar, D8, lint, packaging APK.
- Exécution des adaptateurs JUnit par Gradle (les mêmes tests ont été exécutés directement).
- Installation, affichage et ergonomie réelle sur Fold 5, gestion réelle des permissions et des callbacks.
- Émission effective et signatures des AirPods 3/4/4 ANC, en toutes configurations.
- Tests avec JDK 17 complet via scripts fournis.
- Aucun APK ni wrapper binaire précompilé n'est inclus.

Il s'agit d'une version source de diagnostic à tester sur matériel réel, pas d'une application validée en production.
