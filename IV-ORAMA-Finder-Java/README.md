# IV-ORAMA Finder — Java Desktop 1.1.4

## V1.1.4 — Liste limitée et retour sonore

- Dans la liste, choix mémorisé : 5, 10 (défaut), 20, 30, 50, 100 ou Tous. La limite concerne les adresses observées distinctes, dans l'ordre des sections puis de la priorité existante. Les appareils mémorisés sans observation restent visibles en supplément ; en mode expert, les séries de la même adresse restent distinctes. Une cible sélectionnée réserve sa place, même hors du classement courant.
- Aucun changement des limites d'acquisition, mesures, favoris, formats CSV ou calculs d'estimation.
- Le Desktop conserve son rôle d'analyse ; le bip de proximité reste spécifique à Android. Le JAR et les CLI --analyse/--audit sont inclus.
- Voir [Validation V1.1.4](docs/VALIDATION-V1.1.4.md).


## V1.1.3 — Identification générique et prudente

- Tous les appareils visibles par défaut : indices Apple, Samsung, Microsoft, autres formats, noms, services Bluetooth standards et signaux non classés. Le filtre Apple reste facultatif et conserve son comportement antérieur.
- Catalogue local de 79 identifiants constructeur et 59 services standards (sous-ensemble Bluetooth SIG, extensible dans SigCatalog.java).
- Indices concordants / indices divergents / données incohérentes / identité inconnue. Une structure compatible Find My n'est ni une preuve de marque ni un modèle.
- Les favoris et leurs noms existants sont préservés ; aucune fusion entre adresses différentes. Les noms personnalisés et les informations du système ne sont pas des preuves d'identité radio.
- Le scan, les données brutes, la calibration et le moteur de proximité restent inchangés. Le CSV a les mêmes colonnes ; seul le texte calculé de la colonne evidence évolue.
- Desktop : colonne Indices visible en mode simple, explication détaillée en mode expert. Le scanner WinRT reste identique ; --analyse conserve son filtre historique, --audit affiche toutes les séries.
- Voir [Identification](docs/IDENTIFICATION-V1.1.3.md) et [Validation](docs/VALIDATION-V1.1.3.md) pour les résultats et limites.


## V1.1.2 — Mode simple et favoris personnalisés

- L'application démarre en **mode simple** avec trois sections : **Appareils associés**, **Mes favoris**, **Autres appareils détectés**. Une adresse à la fois est présentée en mode simple (sauf une série déjà sélectionnée qu'il faut conserver). En mode expert, les différentes séries restent accessibles sans fusion de données.
- Les appareils associés et favoris sont visibles même lorsque le scan n'a reçu aucune annonce correspondante. Une ligne « Non détecté » n'a pas de RSSI fictif. Une ancienne observation est distinguée d'une détection actuelle.
- Un favori associé est affiché dans la section Appareils associés, avec son étoile, et non une seconde fois dans Mes favoris.
- ☆ permet de nommer une adresse favorite ; ✎/Modifier permet de la renommer ou de la retirer. Le nom est facultatif, limité à 48 caractères Unicode. Le nom personnalisé prévaut sur le nom système et le nom de l'annonce. Effacer le nom rétablit le nom automatique.
- Les favoris V1.1.1 sont relus sans migration destructrice ; les alias sont des préférences locales. Ils ne modifient pas les mesures ni le CSV. Le stockage est conservé si l'application est mise à jour sans effacer ses données. Les alias ne synchronisent pas le téléphone et l'ordinateur.
- La correspondance reste strictement par adresse exacte ; une adresse BLE tournante ne peut pas être identifiée de manière certaine par son nom ou par un ancien favori.

### Utilisation Desktop

- **Scanner BLE Windows** reste la seule commande de scan. Le tableau est regroupé en sections et conserve la sélection exacte ; les en-têtes de section ne sont pas des appareils. Sélectionner une ligne puis **Ajouter aux favoris** ou **Modifier le favori**.
- L'import CSV reste accessible dans les deux modes, notamment sur Linux/macOS, où il est la seule acquisition possible. Une capture importée est historique et ne contient pas les associations Android. Les associations Windows sont récupérées lorsque le scan WinRT est lancé (si le système fournit les adresses).
- **Mode expert** affiche les paramètres de capture, la calibration par séries, les statistiques, la courbe, les adresses, les sessions, l'export et l'effacement. Le tri manuel des colonnes est remplacé par le regroupement automatique pour conserver les trois sections. Les séries historiques restent analysables.
- Le radar sonore et les vibrations restent propres à la version Android, comme auparavant.


## Historique V1.1.1 — Retrouver plus vite ses appareils

- Classement automatique : adresses réellement associées au système en premier, favoris ensuite, autres observations enfin. Dans chaque groupe, mesures de moins de 10 s puis RSSI décroissant ; signal inconnu en dernier à fraîcheur égale.
- Repère vert **Associé** uniquement si l'adresse MAC de l'observation correspond exactement à une adresse fournie par le système. Nom mémorisé par le système si disponible. Un nom identique, la marque Apple ou la proximité ne sont jamais des preuves.
- Étoile : mémoriser/retirer une adresse favorite (200 maximum), en stockage local persistant. Les favoris sont aussi inclus dans le filtre visuel activé par défaut avec les indices Apple et les appareils associés ; désactiver ce filtre pour afficher tous les appareils observés. Ni les favoris ni le filtre ne changent les mesures ou le CSV.
- Les appareils associés mais non observés ne sont pas ajoutés artificiellement à la liste radio. Une adresse BLE peut changer, notamment avec un boîtier fermé. Une adresse mémorisée n'est pas une identité permanente ; aucun rapprochement automatique entre adresses différentes.
- Aucun changement des formules, du moteur radio, des limites d'acquisition ou du format CSV.

Bureau : lors du scan Windows, le pont WinRT tente de lire les associations BLE et Classic du PC avant le scan (deux requêtes avec un maximum de 2,5 s chacune ; mode dégradé si échec). Il ne lit pas les associations Android. Un CSV importé ne contient pas les associations du téléphone : seules les adresses favorites peuvent être reconnues sans scan Windows. Le tri par priorité est le défaut ; cliquer sur un en-tête du tableau permet toujours un tri manuel. Un nouveau scan ou import rétablit le tri par défaut. Sélectionner une ligne puis ★ Favori pour mémoriser l'adresse. Les bips et vibrations restent spécifiques à Android.



## V1.1.0 — Estimation et calibration

Sélectionne une série : le panneau montre RSSI filtré, intensité, distance indicative et intervalle empirique. Une valeur ancienne est étiquetée historique. Pour calibrer, réalise des captures séparées à distance fixe et connue (0,5 / 1 / 2 / 5 m) sur le même appareil et le même scénario. Sélectionne chacune à son tour et clique Calibrer série ; au moins 5 mesures par série et 3 distances distinctes sont nécessaires. La calibration est en mémoire. Les scans Windows restent limités à 30 s ; l'import CSV permet aussi d'étudier les mesures Android. Le radar et les bips/vibrations sont réservés à Android.

Application Java 17 de bureau (Swing), destinée à accompagner Android sur le Galaxy Z Fold 5. Deux voies : capturer les annonces BLE sous Windows via le système WinRT **ou** importer les observations CSV Android (Windows, Linux, macOS). Aucun serveur, aucune donnée fictive dans l'exécution normale.

## Lancer maintenant

Le JAR exécutable est inclus à la racine. Installe Java 17 ou supérieur avec environnement graphique (JRE/JDK contenant java.desktop), puis :

- Sous Windows : double-cliquer sur `launch-windows.bat` ou lancer dans PowerShell depuis le dossier décompressé : `java -jar finder-desktop.jar`.
- Linux/macOS : `java -jar finder-desktop.jar`.
- Si pas d'interface graphique : `java -jar finder-desktop.jar --analyse capture.csv`.

L'interface sombre colorée comporte le tableau groupé des appareils, le détail radio, une courbe RSSI, la médiane, la moyenne, le minimum, le maximum et le nombre de mesures. Les observations sont groupées exclusivement par session, transport et adresse (pas de fusion de sessions ni d'identification permanente). Les nouvelles captures et importations ne créent pas de mesures artificielles.

## Scanner sous Windows 10/11

1. Vérifier que le PC possède un adaptateur BLE actif et que Windows autorise le scan Bluetooth.
2. Choisir le scénario et éventuellement le modèle déclaré à la main. Le catalogue est le même qu'Android (AirPods 3, 4, 4 ANC).
3. Cliquer **Scanner BLE Windows**. Java lance Windows PowerShell 5.1 avec le script fourni dans le JAR, qui utilise BluetoothLEAdvertisementWatcher de WinRT. Il traite les événements réellement remis par Windows, pendant 30 secondes maximum ; un watchdog de 45 s protège contre un blocage.
4. Si Windows interdit le script, n'a pas d'adaptateur compatible, ou si le watcher échoue, l'application affiche l'erreur. Ne pas changer les politiques de sécurité d'un PC d'entreprise ; utiliser plutôt l'import CSV Android.
5. Pour comparer une paire de ses propres AirPods, suivre le protocole fourni avec Android. Ne pas utiliser les données d'autres personnes pour les suivre.

**Limites :** la version bureau n'a pas de scanner Classic : elle sait importer les mesures Classic Android. Le scanner WinRT récupère le RSSI, le nom annoncé, les octets constructeur et la puissance annoncée lorsque disponible. Le scan record brut complet et UUID des services ne sont pas fournis dans ce pont ; ces champs restent vides dans ses CSV. Les annonces anonymes sans adresse exploitable ne sont pas groupées. L'intégration Windows n'a pas pu être testée sur matériel ici : elle est expérimentale et peut varier selon pilote, politique PowerShell ou permissions. L'import CSV et le moteur sont testés indépendamment. L'application n'accède pas au réseau Apple Localiser et ne peut pas faire sonner les AirPods. Un identifiant Apple ou un nom ne prouve pas l'identité ni le modèle.

## Importer puis analyser

- Exporter un fichier CSV depuis IV-ORAMA Finder Android.
- Cliquer **Importer CSV**, choisir le CSV d'origine. En cas de succès il remplace la capture courante. L'import est limité à 64 Mio et 100 000 mesures.
- Le filtre agit uniquement sur les séries affichées : indices Apple/AirPods, adresses associées connues ou favorites. Une série est candidate Apple si au moins une de ses observations avait un indice. Cliquer sur une série pour consulter **la dernière mesure**, le détail brut et la courbe des 60 derniers RSSI valides. Une ancienne valeur est marquée comme telle ; elle ne signifie pas que l'appareil est présent.
- Exporter les données avec **Exporter CSV**. Les adresses radio sont privées, éviter leur diffusion. Le stockage est en mémoire (100 000 mesures au maximum ; les nouvelles sont refusées au-delà). Le CSV est compatible avec celui d'Android. Les champs neutralisés contre les formules CSV restent neutralisés lors de l'import.

### Termes mathématiques

- **RSSI** (dBm) : puissance radio reçue, échelle logarithmique ; -40 est plus fort que -80.
- **Moyenne** : somme des valeurs divisée par leur nombre.
- **Médiane** : valeur centrale des données triées, ou moyenne des deux données centrales ; souvent plus robuste que la moyenne face aux valeurs extrêmes.
- **Minimum / maximum** : les deux extrêmes des observations.
- Ces statistiques décrivent les 60 valeurs récentes valides, pas une distance mesurée directement. Des obstacles, l'orientation ou le boîtier modifient le signal.

## Recompiler avec JDK 17

Aucune dépendance externe Java de bureau. Un JDK complet est requis pour recompiler, contrairement au lancement du JAR.

- Windows : `powershell -NoProfile -File scripts/build.ps1`
- Linux/macOS : `bash scripts/build.sh`
- Alternative Gradle 8.9 installé : `gradle check jar` ; configuration incluse.
- Les scripts compilent les sources, exécutent les tests, puis produisent `build/finder-desktop.jar`.

Arborescence :
- `src/main/java/fr/ivorama/finder/core` : moteur identique à Android, sans dépendance Android.
- `src/main/java/fr/ivorama/finder/desktop` : interface Swing, import CSV, acquisition Windows.
- `src/main/resources/windows-ble.ps1` : pont BLE WinRT.
- `src/test/java` : tests hors matériel.

Documentation WinRT :
- https://learn.microsoft.com/en-us/uwp/api/windows.devices.bluetooth.advertisement.bluetoothleadvertisementwatcher
- https://learn.microsoft.com/en-us/uwp/api/windows.devices.bluetooth.advertisement.bluetoothleadvertisementreceivedeventargs
- https://learn.microsoft.com/en-us/powershell/module/microsoft.powershell.utility/wait-event

Voir docs/VALIDATION.md pour la preuve de compilation et les limites.
