# Validation V1.1.2 — 29 décembre 2026

## Résultats exécutés
- 11/11 groupes CoreChecks (les 9 historiques + favoris nommés/migration, répertoire et absence de mesures fictives), sur les deux distributions.
- Cas vérifiés : normalisation des adresses, nom contenant virgule/emoji, 48 caractères Unicode, relecture des alias, édition, retrait, préférence du nom personnalisé, associés/favoris non observés, absence de doublons dans le répertoire compact, dépliage des séries sources, filtre et priorité au scan courant.
- Le moteur RangeModel et les APIs de capture précises sont inchangés par rapport à V1.1.1.
- Compilateur OpenJDK 21, niveau source/cible 17 ; ct.sym est absent dans l'environnement. Les scripts livrés conservent --release 17. Aucun test sur un runtime Java 17 natif.

- 13 sources Java Android vérifiées syntaxiquement ; contrôle du bouton BLE unique, arrêt unique, panneau expert masqué par défaut et bloc de déclenchement sonore identique. SDK Android/Gradle non disponibles : pas de compilation APK ni test physique de l'interface et des bips sur cette révision.

## Recette sur appareil
1. Mettre à jour la V1.1.1 sans désinstaller et vérifier que les étoiles déjà enregistrées sont présentes.
2. Au lancement, vérifier le mode simple ; un associé connu hors de portée doit apparaître dans Appareils associés sans RSSI actuel.
3. Scanner BLE ; sélectionner un appareil. Sur Android, vérifier les bips et la vibration en se rapprochant et s'éloignant, puis arrêter le scan. Aucun signal ancien ne doit déclencher de nouveau bip.
4. Appuyer sur ☆, saisir « Boîtier AirPods », enregistrer. Appuyer sur ✎, renommer, fermer et relancer : le nom doit rester. Retirer depuis le même dialogue ; les mesures ne doivent pas être effacées.
5. Scanner avec le boîtier fermé. Si son adresse change, ne pas afficher un statut associé/favori pour la nouvelle adresse sans confirmation.
6. Basculer le mode expert sans perdre la cible. Vérifier graphique, statistiques, données brutes, calibration et export CSV. Sur Android vérifier le scan Classic, arrêté par le bouton commun.
7. Sur ordinateur, tester un CSV Android et un scan Windows réel : aucune association Android ne doit être inventée par l'import.
