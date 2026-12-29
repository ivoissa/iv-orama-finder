# V1.2.1 — Historique des favoris et contrôle compilation

## Correction
Le compilateur a reproduit la défaillance V1.2.0 : lastFix(Context,long,long,boolean,long) appelé avec quatre paramètres. La signature de lastFix a été ramenée à quatre paramètres ; le contrôle de génération reste dans record, où il est utile. Avec les mêmes doubles API, les 19 sources principales V1.2.1 sont compilées avec succès.

## Fonctionnalité
Le consentement de chaque favori est stocké séparément, sans migration automatique des anciens favoris. L'historique général (opt-in) doit être actif. À la réception d'une observation BLE d'un scan manuel, la liste des favoris autorisés permet de traiter une adresse exacte sans interrogation supplémentaire des associations si cet appareil n'est pas associé. Une seconde vérification du consentement persistant et de la génération a lieu avant toute écriture. Un favori ne peut jamais autoriser un événement ACL ; les dates de connexion/déconnexion exigent un bond confirmé. Le journal reste au format V1, compatible avec les entrées V1.2.0. Aucun nouveau scan, GPS, permission, service ou minuterie. Décocher ou retirer révoque les futures écritures du favori ; la pause et l'effacement invalident également les écritures en attente. Un favori associé peut encore être mémorisé par la règle d'association. Un ancien lieu peut rester consultable après révocation tant que le journal n'est pas effacé.

## Tests exécutés
- 17 groupes de tests Java pur réussis, dont 16 historiques et un nouveau groupe sur les favoris : refus non autorisé, refus d'événements ACL pour un favori même autorisé, consentement par adresse, cadence, révocation, persistance, compatibilité anciennes méthodes.
- Compiler javac du JDK21, niveau source/cible 17, compilation effective des 19 sources principales contre des doubles API Android isolés : succès. Comparaison avec V1.2.0 : l'erreur de signature lastFix reproduite à l'identique, échec attendu.
- Test d'intégration du stockage avec un double de SharedPreferences : master désactivé, opt-in individuel, génération, rejet ACL/non-autorisé/autre adresse, intervalle 60s, révocation, effacement, pause, pas de lecture de localisation sans permission : succès.
- BluetoothEngine, AssociatedHistoryReceiver, manifest, calculs de portée, ProximityFeedback, DirectoryLimit, SessionStore, FavoriteBook, IdentityEngine, CsvExport identiques à V1.2.0. Méthodes updateSearch, feedback, testBip, capturePoint inchangées.
- Le SDK Android et Gradle ne sont pas présents ici. Les doubles API sont des types minimaux manuels non officiels et ne valident ni la conformité exhaustive aux SDK ni l'APK. Ils sont isolés dans scripts/qa, hors des sources Gradle. Aucune mesure physique de batterie ni test radio/audio/permissions sur Samsung.

## Répéter
- bash scripts/test-core.sh (JDK17+)
- bash scripts/check-android-types-with-doubles.sh (JDK17+, Python3 ; contrôle interne uniquement)
- Sous Windows, utiliser dans PowerShell scripts/check-android-types.ps1 avec éventuellement -SdkRoot vers le SDK Android 35 installé. Ce script n'a pas été exécuté ici, faute de SDK/PowerShell.
- Ensuite compiler l'APK dans Android Studio (Gradle, D8) et, sur le téléphone, tester un vrai associé puis un favori autorisé et un favori non autorisé. Vérifier qu'un favori non associé ne reçoit que des dates BLE de scan manuel ; arrêter le scan, consulter l'historique Bluetooth coupé ; décocher le favori et vérifier qu'une nouvelle détection ne le met plus à jour (sauf association confirmée). Tester le bip comme en V1.1.4.
