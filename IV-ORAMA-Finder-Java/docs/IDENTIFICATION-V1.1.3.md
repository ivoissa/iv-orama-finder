# Identification V1.1.3

## Architecture
Observation conserve intégralement les champs de mesure. IdentityEngine compare les octets constructeur structurés, les champs AD 0xFF de l'annonce brute (little-endian), les noms rapportés et les UUID standards. Une concaténation exacte de champs AD répétés du même ID est acceptée ; les contradictions réellement non réconciliables restent visibles. Le cache est borné à 512 signatures d'entrée et n'influence pas le calcul du signal. SigCatalog fait la correspondance des identifiants standards ; les UUID propriétaires ou ID absents restent explicitement inconnus. Les noms lexicalement reconnus ne sont pas authentifiés. Aucune signature personnalisée liée aux appareils du test n'est implantée.

- UNKNOWN : aucun indice exploitable.
- INDICES : format, nom ou service, sans concordance de marque.
- CONCORDANT : nom et format constructeur reconnus compatibles ; non authentifié.
- DIVERGENT : indices de fournisseurs différents, situation possible et non preuve d'erreur.
- DATA_CONFLICT : champs radio structurés et bruts incompatibles, ou champ construit invalide.

L'indice Find My est une vérification de forme (0x004C, 27 octets commençant par 12 19), non une identification Apple, non une validation du réseau. Les services décrivent une fonctionnalité potentielle et ne démontrent pas un type de matériel. Les UUID non standards ne sont pas interprétés par préfixe.

## Répertoire et limites
Android : lecture facultative et asynchrone de getBondedDevices, getBondState sur les objets réellement observés, getAlias, et getConnectedDevices pour GATT/GATT_SERVER. Les erreurs d'une lecture facultative ne bloquent pas le scan. Les résultats peuvent être partiels et ne comprennent pas toutes les connexions audio Classic. L'absence de correspondance ne prouve pas l'absence de connexion. Windows : mécanisme de lecture des associations déjà existant, non modifié. Une adresse tournante BLE peut être différente de l'adresse associée ; l'application n'accède pas aux clés d'identité et n'effectue aucune fusion automatique. Les favoris nommés restent locaux et liés à leur adresse.

## Références et maintenance
Sous-ensemble embarqué de 79 identifiants société et 59 UUID service, pas le registre complet. Les libellés courts sont issus des Assigned Numbers du Bluetooth SIG. Compléter les tables en vérifiant les identifiants dans la source officielle ; aucun accès réseau à l'exécution, ni dépendance externe du moteur. Le catalogue complet machine-lisible n'a pas pu être téléchargé dans l'environnement de travail. Toute extension doit être identique dans les deux copies du noyau.
- https://www.bluetooth.com/specifications/assigned-numbers/
- https://bitbucket.org/bluetooth-SIG/public/src/main/assigned_numbers/
- https://developer.android.com/reference/android/bluetooth/BluetoothDevice
- https://developer.android.com/reference/android/bluetooth/BluetoothManager

Les noms et adresses peuvent être sensibles ; les captures restent locales.
