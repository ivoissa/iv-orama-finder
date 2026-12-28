# IV-ORAMA Finder — Java Desktop 1.0.1

Application Java 17 de bureau (Swing), destinée à accompagner Android sur le Galaxy Z Fold 5. Deux voies : capturer les annonces BLE sous Windows via le système WinRT **ou** importer les observations CSV Android (Windows, Linux, macOS). Aucun serveur, aucune donnée fictive dans l'exécution normale.

## Lancer maintenant

Le JAR exécutable est inclus à la racine. Installe Java 17 ou supérieur avec environnement graphique (JRE/JDK contenant java.desktop), puis :

- Sous Windows : double-cliquer sur `launch-windows.bat` ou lancer dans PowerShell depuis le dossier décompressé : `java -jar finder-desktop.jar`.
- Linux/macOS : `java -jar finder-desktop.jar`.
- Si pas d'interface graphique : `java -jar finder-desktop.jar --analyse capture.csv`.

L'interface sombre colorée comporte le tableau triable des appareils, le détail radio, une courbe RSSI, la médiane, la moyenne, le minimum, le maximum et le nombre de mesures. Les observations sont groupées exclusivement par session, transport et adresse (pas de fusion de sessions ni d'identification permanente). Les nouvelles captures et importations ne créent pas de mesures artificielles.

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
- Le filtre Apple/AirPods agit uniquement sur les séries affichées ; une série est candidate si au moins une de ses observations avait un indice. Cliquer sur une série pour consulter **la dernière mesure**, le détail brut et la courbe des 60 derniers RSSI valides. Une ancienne valeur est marquée comme telle ; elle ne signifie pas que l'appareil est présent.
- Exporter les données avec **Exporter CSV**. Les adresses radio sont privées, éviter leur diffusion. Le stockage est en mémoire (100 000 mesures au maximum ; les nouvelles sont refusées au-delà). Le CSV est compatible avec celui d'Android. Les champs neutralisés contre les formules CSV restent neutralisés lors de l'import.

### Termes mathématiques

- **RSSI** (dBm) : puissance radio reçue, échelle logarithmique ; -40 est plus fort que -80.
- **Moyenne** : somme des valeurs divisée par leur nombre.
- **Médiane** : valeur centrale des données triées, ou moyenne des deux données centrales ; souvent plus robuste que la moyenne face aux valeurs extrêmes.
- **Minimum / maximum** : les deux extrêmes des observations.
- Ces statistiques décrivent les 60 valeurs récentes valides, pas une distance physique. Des obstacles, l'orientation ou le boîtier modifient le signal.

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
