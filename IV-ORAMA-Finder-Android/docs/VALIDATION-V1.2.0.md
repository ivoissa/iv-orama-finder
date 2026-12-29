# V1.2.0 — Historique des associés et validation

## Architecture et décisions
- Fonction explicite, désactivée par défaut, portée Android uniquement. Le récepteur système ACL est désactivé avant opt-in et désactivable en pause. Le récepteur est réservé aux expéditeurs disposant de la permission privilégiée Bluetooth ; l'application ne demande pas cette permission. Vérification réelle BOND_BONDED + correspondance exacte des adresses avec le système. Échec de permission = aucune collecte. Aucun rapprochement de noms ni d'adresses tournantes. Connexion ACL ne garantit pas une connexion audio A2DP ; date = réception de l'événement.
- Aucune nouvelle minuterie, aucun service permanent, aucun scan automatique, aucune activation du GPS ou abonnement aux positions. getLastKnownLocation uniquement sur événement accepté, avec âge monotone <= 120 s et précision disponible ; positions simulées exclues. Une position postérieure à l'événement est rejetée. Localisation arrière-plan facultative, séparée des autorisations scan.
- Pendant le scan manuel, la liste système des associés déjà disponible filtre avant soumission asynchrone, puis nouvelle vérification exacte du bond. Échantillonnage au plus toutes les 60 s par adresse. Un appareil associé découvert avant le chargement des métadonnées peut ne pas être enregistré ; il n'y a pas de rétroactivité.
- Journal versionné borné à 200 adresses ; les trois dernières dates par appareil et le dernier lieu valable avec sa propre date. Stockage local SharedPreferences MODE_PRIVATE, allowBackup=false existant ; aucun export dans le CSV ni appel réseau. Les événements en attente sont invalidés lors d'un effacement ou d'une pause via génération de stockage. La pause ne supprime pas l'historique.
- Carte externe ouverte uniquement par action explicite. Les coordonnées désignent le téléphone, pas un relevé de position de l'accessoire. Précision indiquée par Android. Cache ancien/inexistant ou autorisation absente = date seule.
- Android peut retarder ou ne pas livrer de diffusions, notamment arrêt forcé, permissions révoquées, restriction constructeur ou désactivation du Bluetooth avant vérification de l'association. Une déconnexion due à l'arrêt Bluetooth peut donc manquer. Ne pas considérer le journal comme exhaustif. Aucun gain énergétique chiffré sans mesure physique.

## Résultats effectivement exécutés
- 16 groupes de tests Java purs passés : les 15 historiques (V1.1.4) et un nouveau groupe pour l'historique. Cas non associé, identifiant invalide, déduplication et ordre événementiel, throttle 60 s, position ancienne ou future, absence de position, conservation du dernier lieu, précision/coordonnées invalides, round-trip codec, corruption, plafond 200 et effacement.
- Syntaxe 19 sources principales Android valides Java 17. XML manifest validé ; configuration récepteur et absence de requêtes GPS actives vérifiées. Sources centrales V1.1.4 inchangées ; BluetoothEngine byte-identique, updateSearch/feedback/testBip identiques. Aucune modification du Desktop.
- JVM JDK21, niveau source/cible Java17. Pas de SDK Android/Gradle ni appareil réel dans l'environnement : APK non construit ; réception effective des événements en arrière-plan, autorisations, affichage, consommation et audio non vérifiés sur téléphone.

## Validation manuelle Samsung
1. Installer avec même signature sans effacer les données. Vérifier scanner, limite 10, radar et test bip.
2. Historique des associés : vide et désactivé au départ. Activer, autoriser Bluetooth. Connecter/déconnecter un appareil réellement associé (ex. montre ou écouteurs). Vérifier que les dates s'affichent ; un autre appareil détecté ou favori non associé ne doit pas être inscrit.
3. Autoriser la position au premier plan ; si une position récente existe en cache, répéter l'événement et vérifier date, précision et carte ; sinon « Position indisponible » est attendu.
4. Si souhaité, autoriser séparément « Toujours autoriser » pour les événements hors écran. Refaire un test écran éteint ; vérifier les dates après retour. Tester aussi hors écran sans cette autorisation (dates seules).
5. Désactiver Bluetooth : consulter l'historique ; les dates et positions précédemment mémorisées doivent rester accessibles. Mettre en pause, connecter/déconnecter et vérifier absence de nouvelle entrée ; effacer l'historique et confirmer que favoris et mesures restent intacts.

## Références officielles
- https://developer.android.com/develop/background-work/background-tasks/broadcasts/broadcast-exceptions
- https://developer.android.com/reference/android/bluetooth/BluetoothDevice
- https://developer.android.com/reference/android/location/LocationManager
- https://developer.android.com/develop/sensors-and-location/location/permissions/background
