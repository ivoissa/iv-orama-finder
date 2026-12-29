# V1.1.4 — Validation

## Analyse de la V1.1.3
Le chemin de proximité et de bip était identique à V1.1.2. L'absence de bip observée sur matériel n'a donc pas été reproduite ici et aucune cause matérielle unique n'est démontrée. Conditions fragiles : le bip dépendait d'une estimation avec au moins 3 RSSI valides récents ; les erreurs de ToneGenerator et son retour booléen n'étaient pas exploités ; durée 70 ms et niveau interne 40 %. La nouvelle logique sépare le retour de proximité de l'estimation de distance et permet un test audio indépendant du scan. Elle ne modifie pas le volume système ni la route audio. Si un casque est connecté, vérifier la sortie média.

## Tests exécutés
- 15 groupes noyau Android Java pur : tous réussis (13 précédents + 2 nouveaux).
- 15 groupes noyau Desktop et 5 groupes spécifiques Desktop : tous réussis.
- Cas limite : adresses différentes portant le même nom, deux transports pour une adresse, priorité associée/favori, cible sélectionnée hors top, historique, mémorisé non observé, limites 5/10/Tous ; mesures et séries intactes.
- Retour de proximité : un RSSI suffit, filtré à partir de trois mesures, signal plus fort = cadence plus courte, exclusion des mesures invalides/anciennes/futures et d'un scan inactif, gate réinitialisée, horloge monotone.
- Rejeu de 5000 mesures réelles (36 adresses, 59 séries Desktop) : limites 5 / 10 / 20 / 30 / 50 / 100 / Tous donnent 5 / 10 / 20 / 30 / 36 / 36 / 36 adresses. Pour tous les réglages, 5000 mesures et 59 séries sont conservées. Export/import exact, classification identique à V1.1.3.
- Empreinte du calcul historique RSSI et estimation : c2bfd779d21921494e564e48ccd7ad205f6fe4f832b6bbddbdf8ddf2cf44c037, identique V1.1.2/V1.1.3.
- Toutes les classes centrales préexistantes inchangées ; scan radio Android et scanner Windows inchangés. Nouveaux modules DirectoryLimit et ProximityFeedback.
- Syntaxe de 16 sources Android vérifiée via analyseur Java 17. Compilation JVM via JDK 21 niveau source/cible 17 ; JDK17 complet, SDK Android et Gradle absents. Aucune compilation APK, validation matérielle Bluetooth/audio ou interface graphique Windows effectuée.

## Vérification utilisateur du son
1. Ouvrir Android, appuyer sur Tester le bip sans scanner. Monter le volume média si nécessaire ; vérifier la sortie audio Samsung.
2. Scanner BLE, sélectionner une cible détectée et activer Bips téléphone.
3. Vérifier que le bip commence dès une observation RSSI fraîche (la distance peut rester en acquisition).
4. Approcher la cible : la cadence augmente si le signal se renforce. Arrêter le scan : plus de bips de recherche.
5. Modifier la limite pendant un scan ; la cible sélectionnée reste disponible, le scan et les mesures continuent.
