# IV-ORAMA Finder — V1.2.1

## V1.2.1 — Historique des favoris autorisés et compilation corrigée

- Les associations réelles restent enregistrées comme dans V1.2.0, après activation de l'historique général.
- Dans Ajouter/Modifier le favori (☆/✎), cocher « Mémoriser la dernière position connue » pour autoriser individuellement les détections BLE. Les anciens favoris restent désactivés pour l'historique jusqu'à accord explicite. L'appareil doit être reconnu par son adresse exacte. L'historique général doit aussi être activé.
- Favori non associé : seulement pendant un scan BLE manuel déjà lancé, une écriture au maximum par minute et par adresse. Pas de connexions/déconnexions supposées, pas de scan hors écran, pas de GPS permanent ni nouvelle permission. Si aucun cache de localisation récent n'est disponible, date seule.
- Décocher ou retirer un favori révoque ses futures mémorisations en tant que favori ; les anciens lieux restent consultables jusqu'à effacement. Un appareil réellement associé peut rester suivi par l'historique des associés. La pause générale arrête toutes les nouvelles écritures.
- Signature lastFix corrigée (4 paramètres). Contrôle de compilation Java sur les 19 sources avec doubles API isolés, en complément des tests Java purs. Aucun vrai SDK Android disponible ici : APK non compilé. Sur Windows, scripts/check-android-types.ps1 permet de compiler contre le SDK Android 35 installé ; Build APK dans Android Studio valide ensuite le projet complet.
- VersionCode 9 ; aucune modification du moteur radio, des bips, des limites d'affichage, du CSV ni de la calibration. Voir docs/VALIDATION-V1.2.1.md.


## V1.2.0 — Dernière connexion et position connue (Android)

Dans « Mes appareils », ouvrir **Historique des associés** et activer l'enregistrement. Il est désactivé à l'installation et peut être mis en pause ou effacé indépendamment des favoris et des CSV.

Le récepteur système ACL enregistre les événements reçus de connexion et déconnexion, exclusivement pour les adresses dont Android confirme l'association. Pendant un scan BLE manuel déjà lancé, une détection d'un associé est mémorisée au plus une fois par minute. Aucune connexion, recherche ou localisation active n'est déclenchée par l'historique.

La position est celle du téléphone, uniquement si Android dispose d'une position en cache datant d'au plus 2 minutes et que l'autorisation de localisation applicable est accordée. Le bouton facultatif « Autoriser la position hors écran » ouvre la procédure d'autorisation séparée. En l'absence de position, l'événement reste enregistré sans coordonnées ; le dernier lieu antérieur valable est conservé avec sa propre date/heure. Une carte externe n'est ouverte qu'à la demande.

Les données sont privées à l'application (stockage local, sans transfert ni compte, maximum 200 adresses historiques). L'historique est consultable même si Bluetooth est désactivé. Les signaux anonymes, les simples favoris et les appareils seulement connectés GATT mais non associés ne font pas partie du journal. Un ancien appareil peut rester consultable après dissociation, mais n'est plus enregistré.

Les limitations Android/OEM et l'arrêt forcé peuvent empêcher la réception d'événements en arrière-plan ; le journal ne reconstitue pas le passé. VersionCode 8. Bips, calibration, favoris, mesures et limite d'affichage inchangés. Voir docs/VALIDATION-V1.2.0.md.


## V1.1.4 — Liste limitée et retour sonore

- Dans la liste, choix mémorisé : 5, 10 (défaut), 20, 30, 50, 100 ou Tous. La limite concerne les adresses observées distinctes, dans l'ordre des sections puis de la priorité existante. Les appareils mémorisés sans observation restent visibles en supplément ; en mode expert, les séries de la même adresse restent distinctes. Une cible sélectionnée réserve sa place, même hors du classement courant.
- Aucun changement des limites d'acquisition, mesures, favoris, formats CSV ou calculs d'estimation.
- Bouton Tester le bip, utilisable même sans scan ni cible. Vérifier le volume média et la sortie audio (haut-parleur ou casque). Le flux média est contrôlé avec les touches du téléphone ; le niveau interne du générateur passe de 40 à 70 %, sans modifier automatiquement le volume système. Le retour signale volume nul, refus de démarrer ou exception Android. « Bip envoyé » ne garantit pas que le son est audible.
- Le retour sonore et haptique peut démarrer à la première mesure RSSI valide de la cible, récente de moins de 5 s et issue du scan courant. La distance conserve le minimum de trois mesures, et le bip utilise ensuite le RSSI filtré. La cadence est inchangée (400–1800 ms nominal), calculée sur l'horloge monotone. Le bip dure jusqu'à 120 ms (anciennement 70 ms), le test jusqu'à 180 ms. Pas de bip de recherche en arrière-plan, après arrêt ou sur historique.
- VersionCode 7, applicationId et stockage des favoris inchangés. Pour conserver les données, installer en mise à jour avec la même signature.
- Voir [Validation V1.1.4](docs/VALIDATION-V1.1.4.md).


## V1.1.3 — Identification générique et prudente

- Tous les appareils visibles par défaut : indices Apple, Samsung, Microsoft, autres formats, noms, services Bluetooth standards et signaux non classés. Le filtre Apple reste facultatif et conserve son comportement antérieur.
- Catalogue local de 79 identifiants constructeur et 59 services standards (sous-ensemble Bluetooth SIG, extensible dans SigCatalog.java).
- Indices concordants / indices divergents / données incohérentes / identité inconnue. Une structure compatible Find My n'est ni une preuve de marque ni un modèle.
- Les favoris et leurs noms existants sont préservés ; aucune fusion entre adresses différentes. Les noms personnalisés et les informations du système ne sont pas des preuves d'identité radio.
- Le scan, les données brutes, la calibration et le moteur de proximité restent inchangés. Le CSV a les mêmes colonnes ; seul le texte calculé de la colonne evidence évolue.
- Android : section « Associés / connectés » repliable, données du système lues sans bloquer l'écran, adresse exacte uniquement. Les associations Android et connexions GATT accessibles sont indépendantes de la présence radio. Les profils audio Classic ne sont pas tous énumérés. VersionCode 6 ; mise à jour par APK signé avec la même clé, sans désinstaller.
- Voir [Identification](docs/IDENTIFICATION-V1.1.3.md) et [Validation](docs/VALIDATION-V1.1.3.md) pour les résultats et limites.


## V1.1.2 — Mode simple et favoris personnalisés

- L'application démarre en **mode simple** avec trois sections : **Appareils associés**, **Mes favoris**, **Autres appareils détectés**. Une adresse à la fois est présentée en mode simple (sauf une série déjà sélectionnée qu'il faut conserver). En mode expert, les différentes séries restent accessibles sans fusion de données.
- Les appareils associés et favoris sont visibles même lorsque le scan n'a reçu aucune annonce correspondante. Une ligne « Non détecté » n'a pas de RSSI fictif. Une ancienne observation est distinguée d'une détection actuelle.
- Un favori associé est affiché dans la section Appareils associés, avec son étoile, et non une seconde fois dans Mes favoris.
- ☆ permet de nommer une adresse favorite ; ✎/Modifier permet de la renommer ou de la retirer. Le nom est facultatif, limité à 48 caractères Unicode. Le nom personnalisé prévaut sur le nom système et le nom de l'annonce. Effacer le nom rétablit le nom automatique.
- Les favoris V1.1.1 sont relus sans migration destructrice ; les alias sont des préférences locales. Ils ne modifient pas les mesures ni le CSV. Le stockage est conservé si l'application est mise à jour sans effacer ses données. Les alias ne synchronisent pas le téléphone et l'ordinateur.
- La correspondance reste strictement par adresse exacte ; une adresse BLE tournante ne peut pas être identifiée de manière certaine par son nom ou par un ancien favori.

### Utilisation Android

1. Appuyer sur l'unique **Scanner BLE** en haut de l'écran. **Arrêter** arrête le scan BLE ou Classic.
2. Appuyer sur **Voir mes appareils**, puis choisir une ligne. Pour lire les associations sans scan, utiliser **Lire les associations** si l'autorisation Bluetooth manque. Une cible mémorisée sans signal attend une annonce de même adresse ; le radar ne prétend pas disposer d'une mesure.
3. Activer les bips et/ou vibrations. Le calcul du RSSI filtré, la cadence des bips, la vibration et la calibration sont conservés. Une mesure de session précédente n'alimente pas le radar de la recherche actuelle.
4. Activer **Mode expert** sous les commandes principales pour accéder au scan Classic, à la situation, au modèle déclaré, à la calibration, au graphique RSSI, aux statistiques, aux données hexadécimales, à l'export CSV et à l'effacement de session.
5. Pour installer une mise à jour, conserver le même applicationId, la même signature et les données de l'application ; la V1.1.2 portait le versionCode 5 ; la V1.1.3 porte le versionCode 6.


## Historique V1.1.1 — Retrouver plus vite ses appareils

- Classement automatique : adresses réellement associées au système en premier, favoris ensuite, autres observations enfin. Dans chaque groupe, mesures de moins de 10 s puis RSSI décroissant ; signal inconnu en dernier à fraîcheur égale.
- Repère vert **Associé** uniquement si l'adresse MAC de l'observation correspond exactement à une adresse fournie par le système. Nom mémorisé par le système si disponible. Un nom identique, la marque Apple ou la proximité ne sont jamais des preuves.
- Étoile : mémoriser/retirer une adresse favorite (200 maximum), en stockage local persistant. Les favoris sont aussi inclus dans le filtre visuel activé par défaut avec les indices Apple et les appareils associés ; désactiver ce filtre pour afficher tous les appareils observés. Ni les favoris ni le filtre ne changent les mesures ou le CSV.
- Les appareils associés mais non observés ne sont pas ajoutés artificiellement à la liste radio. Une adresse BLE peut changer, notamment avec un boîtier fermé. Une adresse mémorisée n'est pas une identité permanente ; aucun rapprochement automatique entre adresses différentes.
- Aucun changement des formules, du moteur radio, des limites d'acquisition ou du format CSV.

Android : la liste des associations est rafraîchie au plus toutes les 5 s au premier plan et lors d'un nouveau scan/reprise. Le bouton Appareils associés reste disponible. Les bips, vibrations, radar et calibration sont conservés. Appuyer sur l'étoile sans sélectionner le signal ; toucher la ligne pour revenir au radar. En cas d'autorisation manquante ou de Bluetooth désactivé, le classement par association est indisponible, sans bloquer l'affichage des observations précédentes.



## V1.1.0 — Mode recherche

1. Lance Scanner BLE, puis descends aux appareils observés et sélectionne un candidat. L'écran revient au radar. Le bouton Appareils associés permet de cibler une adresse exacte, sans fusionner avec une adresse BLE différente.
2. Le radar montre une intensité relative et le RSSI filtré. Les bips du téléphone et les vibrations sont facultatifs. Ils s'arrêtent en l'absence de signal récent ou quand le scan s'arrête.
3. La distance avant calibration est une simulation indicative avec A = -59 dBm et n = 3. Calibre la cible immobile : bouton Mesurer un point, 0,5 m, 1 m, 2 m, 5 m ; attends 6 s à chaque distance. Au moins 5 mesures valides sont exigées par point, puis 3 distances distinctes pour le calcul. Garde le même boîtier (ouvert/fermé), la même orientation et le même environnement. La calibration est en mémoire et réinitialisée si la cible ou le scénario change.
4. Le mode expert révèle les données hexadécimales. Le CSV brut reste compatible avec 1.0.1. Les observations anciennes sont signalées ; le radar n'affiche pas de distance actuelle après l'arrêt du scan.
5. Le scan BLE est continu tant que l'écran est au premier plan ; il s'arrête hors écran, à la demande ou en cas d'erreur. Le Classic reste limité à 30 s. La sélection seule ne prouve pas l'identité des AirPods.

**Diagnostic Bluetooth local, en Java 17 — Samsung Galaxy Z Fold 5.**

Cette première version cherche les signaux réellement reçus par Android. Elle ne contient ni mode de démonstration ni données radio simulées. Les références AirPods ci-dessous constituent un catalogue documentaire et une annotation manuelle de l'expérience, **pas** des signatures radio validées.

## Historique : diagnostic 1.0.1

Statistiques descriptives (médiane, moyenne, minimum, maximum, nombre de mesures) sur les 60 valeurs récentes ; indication de signal ancien après 10 s et barre neutralisée ; gestion de révocation des permissions BLE. Les CSV restent compatibles avec IV-ORAMA Finder Java Desktop.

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

Pas de GPS, carte, position à distance, réveil des AirPods, sonnerie du boîtier, récupération de clés Apple, accès au réseau Localiser, décodage complet de protocoles Apple privés ou identification permanente. Même un fabricant Apple annoncé est seulement une indication. Un signal peut être altéré/usurpé. L'appareil peut ne rien émettre en boîte fermée.

## 2. Prérequis

- Android Studio compatible avec Android Gradle Plugin 8.7.3.
- JDK 17 complet (Gradle JDK : 17 ; pas uniquement un JRE).
- Android SDK Platform 35, outils de compilation 35 disponibles.
- Gradle 8.9.
- Samsung Galaxy Z Fold 5 ou Galaxy S22 avec Android 13 / API 33 minimum.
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
- Appuyer sur **Scanner BLE**. Le scan BLE est continu au premier plan ; appuie sur Arrêter après 30 secondes pour ce protocole. Il s'arrête lorsque l'application quitte l'écran. Ne pas enchaîner les démarrages à répétition (Android peut les limiter).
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

Seuils illustratifs de V1.0 : signal très fort >= -50 dBm ; fort >= -65 ; faible >= -80 ; très faible en dessous. La barre applique un simple changement d'échelle linéaire entre -100 et -30 dBm, borné à 0–100 %. Ce n'est pas un pourcentage de proximité. Le nouveau modèle de distance est distinct de cette barre d'intensité. Une ancienne valeur ne prouve pas que l'appareil est encore présent.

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

Groupes historiques : catalogue, indices et hex, RSSI, limites et filtres, historique, export CSV et neutralisation des formules, statistiques descriptives. Les entrées artificielles sont strictement confinées aux tests ; aucun résultat fictif en production.

Voir [protocole d'essais](docs/PROTOCOLE-TEST.md), [format CSV](docs/CSV.md), [feuille de route](docs/ROADMAP.md) et [rapport de validation](docs/VALIDATION.md).

## 8. Confidentialité et sources

Aucune permission INTERNET ou localisation arrière-plan ; aucun serveur, aucune connexion Apple. Le scan peut observer les appareils des alentours. Les CSV contiennent leurs adresses et données radio, parfois sensibles. Ne pas les diffuser publiquement. Effacer les fichiers exportés devenus inutiles.

Documentation consultée :
- Apple — Identifier vos AirPods : https://support.apple.com/fr-fr/109525
- Android — Autorisations Bluetooth : https://developer.android.com/develop/connectivity/bluetooth/bt-permissions
- Android — Découverte d'appareils : https://developer.android.com/develop/connectivity/bluetooth/find-bluetooth-devices
- Android — AGP 8.7 : https://developer.android.com/build/releases/agp-8-7-0-release-notes
- Gradle — Wrapper : https://docs.gradle.org/current/userguide/gradle_wrapper.html
