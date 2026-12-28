# IV-ORAMA Finder — V1.0.1

**Diagnostic Bluetooth local, en Java 17 — Samsung Galaxy Z Fold 5.**

Cette première version cherche les signaux réellement reçus par Android. Elle ne contient ni mode de démonstration ni données radio simulées. Les références AirPods ci-dessous constituent un catalogue documentaire et une annotation manuelle de l'expérience, **pas** des signatures radio validées.

## Nouveautés 1.0.1

Statistiques descriptives (médiane, moyenne, minimum, maximum, nombre de mesures) sur les 60 valeurs récentes ; indication de signal ancien après 10 s et barre neutralisée ; gestion de révocation des permissions BLE. Les CSV restent compatibles avec IV-ORAMA Finder Java Desktop 1.0.1.

## 1. Objectif et périmètre

| Famille visée | Références Apple | Résultat espéré, à vérifier sur appareil |
|---|---|---|
| AirPods 3 (2021) | A2564, A2565 | Annonces BLE / découverte Classic si disponibles |
| AirPods 4 (2024) | A3050, A3053, A3054 | Annonces BLE / découverte Classic si disponibles |
| AirPods 4 ANC (2024) | A3055, A3056, A3057 | Même diagnostic ; tester notamment le boîtier fermé |

L'application ne permet pas de choisir arbitrairement un modèle comme résultat de détection. La liste de modèles de l'écran indique uniquement le **modèle déclaré par l'expérimentateur**. Si tu ne connais pas celui de tes écouteurs, laisse « Inconnu ». Les références ont été vérifiées dans la documentation Apple.

### Inclus

- Scan BLE non filtré côté système : capture du scan record, des données constructeur et des UUID de services. Le filtre visuel peut être désactivé.
- Découverte Bluetooth Classic séparée, avec RSSI lorsqu'Android fournit la mesure et liste des associations du téléphone.
- Indices lisibles : identifiant Apple 0x004C ; nom contenant AirPods ; les deux ; ou appareil non identifié.
- Signal RSSI, barre d'intensité illustrative, courbe des 60 dernières mesures valides de l'adresse sélectionnée.
- Tri des appareils par dernière mesure ; heure de réception et âge du signal sélectionné.
- Annotation du scénario (boîtier ouvert, fermé, etc.) et modèle déclaré.
- CSV détaillé via le sélecteur Android, sans permission d'accès global aux fichiers.
- Interface native sombre avec codes colorés, adaptable au Fold 5 (écran ouvert/fermé).
- Tests Java sans Android et mêmes vérifications dans un module JUnit.
- Sans réseau, connexion aux écouteurs, compte, service permanent ni collecte distante.

### Hors périmètre

Pas de GPS, carte, position à distance, réveil des AirPods, sonnerie du boîtier, récupération de clés Apple, accès au réseau Localiser, décodage de protocoles Apple privés, identification permanente ou estimation de distance en mètres. Même un fabricant Apple annoncé est seulement une indication. Un signal peut être altéré/usurpé. L'appareil peut ne rien émettre en boîte fermée.

## 2. Prérequis

- Android Studio compatible avec Android Gradle Plugin 8.7.3.
- JDK 17 complet (Gradle JDK : 17 ; pas uniquement un JRE).
- Android SDK Platform 35, outils de compilation 35 disponibles.
- Gradle 8.9.
- Samsung Galaxy Z Fold 5, Android 13 / API 33 minimum.
- Internet lors de la première synchronisation Gradle (dépôts Google et Maven Central). L'application installée n'en a pas besoin.

Paramètres : compileSdk 35, targetSdk 34 (installation de développement locale, sans publication Play Store), minSdk 33. Native Android, sans AndroidX ni bibliothèque runtime tierce.

## 3. Compiler et installer

1. Décompresser l'archive dans un dossier de travail, par exemple `C:\\dev\\IV-ORAMA-Finder`.
2. Dans Android Studio, choisir **Open** et ouvrir le dossier contenant `settings.gradle`.
3. Dans Settings > Build, Execution, Deployment > Build Tools > Gradle, choisir un JDK 17 et une distribution Gradle 8.9. Dans SDK Manager, installer Android 15 (API 35).
4. Cette archive source ne contient pas le binaire du Gradle Wrapper : si Android Studio demande un wrapper, installer la distribution officielle Gradle 8.9, puis lancer au niveau racine :

   Windows PowerShell :
   ```powershell
   gradle wrapper --gradle-version 8.9 --distribution-type bin
   .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
   ```

   Linux/macOS :
   ```bash
   gradle wrapper --gradle-version 8.9 --distribution-type bin
   ./gradlew :app:assembleDebug :app:testDebugUnitTest
   ```

   Autre possibilité : exécuter directement `gradle :app:assembleDebug :app:testDebugUnitTest` avec Gradle 8.9 installé. L'APK de débogage sera dans `app/build/outputs/apk/debug/app-debug.apk` si la compilation réussit.
5. Sur le Samsung, activer les options développeur (Paramètres > À propos du téléphone > Informations sur le logiciel > toucher 7 fois Numéro de version), puis le débogage USB.
6. Connecter le Fold 5, accepter la demande de débogage **sur ton ordinateur de confiance**, sélectionner le téléphone dans Android Studio et cliquer Run ▶. Alternative : `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
7. Au premier scan, accepter « Appareils à proximité » et « position précise » pendant l'utilisation. Celle-ci est demandée car le projet vise la proximité physique ; il n'accède pas au GPS. Si le système ne retourne aucun résultat, vérifier Bluetooth, les autorisations et, si nécessaire, le réglage de localisation du téléphone.
8. Désactiver le débogage USB après utilisation.

Aucun APK n'est fourni dans cette livraison : la compilation Android exige un SDK/Gradle qui ne sont pas présents dans l'environnement de création.

## 4. Utiliser l'application

- Sélectionner la situation de test et éventuellement le modèle **manuellement**.
- Appuyer sur **Scanner BLE**. Le scan est limité à 30 secondes, et s'arrête lorsque l'application quitte l'écran. Ne pas enchaîner les démarrages à répétition (Android peut les limiter).
- Sous « Appareils observés », désactiver le filtre si besoin. Celui-ci n'altère pas les données collectées.
- Sélectionner un appareil pour obtenir ses valeurs, sa courbe et ses octets hexadécimaux. Une mesure n'est pas actualisée tant qu'aucune nouvelle annonce n'est reçue.
- Tester **Scanner Classic** séparément ; le système termine normalement la découverte de lui-même. Éviter la découverte Classic en pleine écoute musicale ou communication Bluetooth.
- **Appareils associés** montre les appareils mémorisés dans le système, même en leur absence : ce n'est pas un scan.
- **Exporter CSV** arrête le scan, demande confirmation et ouvre le sélecteur de fichiers. Choisir un endroit privé.
- **Effacer session** supprime les mesures en mémoire. Elle n'efface pas un fichier CSV déjà enregistré.

Les observations restent temporairement dans le processus : 5 000 mesures récentes, 200 adresses/transport et 60 valeurs RSSI valides par courbe. Un redémarrage du processus peut perdre les données. Les anciennes mesures sont écartées au-delà de la capacité (compteur visible). L'affichage montre les 40 premiers résultats du filtre. Les mesures de chaque scan possèdent un identifiant de session distinct.

## 5. Les termes techniques et mathématiques

| Terme | Définition simple |
|---|---|
| BLE | Bluetooth Low Energy : transmission intermittente de petites annonces radio, souvent sans connexion. |
| Bluetooth Classic | Radio Bluetooth historique ; la découverte ne trouve que les appareils qui se rendent découvrables. |
| RSSI | Received Signal Strength Indicator : estimation de la puissance reçue, en dBm. Plus la valeur est grande (moins négative), plus le signal est fort. |
| dBm | Unité logarithmique : P(dBm) = 10 log10(P en mW). 0 dBm = 1 mW. |
| Tx Power | Puissance d'émission annoncée dans l'annonce, si connue ; ce n'est pas une calibration à 1 m. |
| Adresse | Identifiant radio observé, potentiellement éphémère. Deux adresses ne prouvent pas deux objets différents ; une adresse ne prouve pas une identité durable. |
| Manufacturer ID | Identifiant d'entreprise annoncé. 0x004C est celui d'Apple ; d'autres appareils Apple peuvent l'utiliser. |
| Payload / hex | Octets du message ; deux chiffres hexadécimaux représentent un octet (00–FF). |
| UUID | Identifiant d'un service Bluetooth annoncé. Son absence ne signifie pas que le service n'existe pas. |

Exemple : -50 dBm est 30 dB au-dessus de -80 dBm, soit un rapport de puissance reçue de 10^(30/10) = 1000. Cela ne signifie **pas** mille fois plus proche : obstacles, orientation, puissance d'émission, réflexions et radio ont un effet.

Seuils illustratifs de V1.0 : signal très fort >= -50 dBm ; fort >= -65 ; faible >= -80 ; très faible en dessous. La barre applique un simple changement d'échelle linéaire entre -100 et -30 dBm, borné à 0–100 %. Ce n'est pas un pourcentage de proximité. Pas de modèle de distance à ce stade. Une ancienne valeur ne prouve pas que l'appareil est encore présent.

## 6. Architecture

```text
MainActivity (interface native + autorisations + export SAF)
    └── BluetoothEngine (callbacks BLE / receiver Classic)
          └── Observation (mesure immutable, UTC et contexte)
                ├── Diagnostics (indices et RSSI)
                ├── SessionStore (stockage et courbes bornés)
                └── CsvExport (export UTF-8)
```

La logique pure est dans `app/src/main/java/fr/ivorama/finder/core`. Les callbacks BLE sont remis sur le thread principal, les observations sont traitées dans ce même thread. L'export est effectué hors thread UI sur un instantané immutable. Rotation/changement de taille standard : l'activité gère les changements de configuration déclarés. Le fonctionnement réel ouvert/fermé reste à vérifier.

## 7. Tester le moteur

Sans Android Studio, avec un JDK 17 complet :
- Linux/macOS : `bash scripts/test-core.sh`
- Windows PowerShell : `powershell -ExecutionPolicy Bypass -File scripts/test-core.ps1` (ou lancer le script selon ta politique habituelle)
- Avec Gradle : `gradle :app:testDebugUnitTest`

Sept groupes : catalogue, indices et hex, RSSI, limites et filtres, historique, export CSV et neutralisation des formules, statistiques descriptives. Les entrées artificielles sont strictement confinées aux tests ; aucun résultat fictif en production.

Voir [protocole d'essais](docs/PROTOCOLE-TEST.md), [format CSV](docs/CSV.md), [feuille de route](docs/ROADMAP.md) et [rapport de validation](docs/VALIDATION.md).

## 8. Confidentialité et sources

Aucune permission INTERNET ou localisation arrière-plan ; aucun serveur, aucune connexion Apple. Le scan peut observer les appareils des alentours. Les CSV contiennent leurs adresses et données radio, parfois sensibles. Ne pas les diffuser publiquement. Effacer les fichiers exportés devenus inutiles.

Documentation consultée :
- Apple — Identifier vos AirPods : https://support.apple.com/fr-fr/109525
- Android — Autorisations Bluetooth : https://developer.android.com/develop/connectivity/bluetooth/bt-permissions
- Android — Découverte d'appareils : https://developer.android.com/develop/connectivity/bluetooth/find-bluetooth-devices
- Android — AGP 8.7 : https://developer.android.com/build/releases/agp-8-7-0-release-notes
- Gradle — Wrapper : https://docs.gradle.org/current/userguide/gradle_wrapper.html
