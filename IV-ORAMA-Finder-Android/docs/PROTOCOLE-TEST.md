# Protocole expérimental sur le Samsung Galaxy Z Fold 5

But : identifier les signatures observables lors de tests contrôlés **sur tes propres appareils**. Aucune signature constructeur ne sera déduite d'un seul paquet ou d'un nom. Le premier objectif est la répétabilité, pas l'identification automatique.

## Préparation

- Charger les écouteurs/boîtiers, noter leur nom dans les paramètres Bluetooth si visible.
- Faire les tests sur une paire à la fois, éloigner les autres appareils Apple si possible.
- Donner un pseudonyme privé à chaque paire (Paire A, B) dans le nom du fichier CSV après export. Le champ modèle déclaré peut rester Inconnu.
- Garder le téléphone et le boîtier à des positions fixes pour les essais. Relever les conditions dans le journal.
- Faire une capture témoin sans la paire, puis répéter au moins trois fois chaque observation à 30 secondes. Attendre au moins 30 secondes entre scans en cas de limitation Android. Exporter le résultat de chaque expérience et effacer avant la suivante.

| Test | Configuration | Mesure |
|---|---|---|
| T0 | Paire absente/éloignée | Paquets Apple de référence ambiants |
| T1 | Écouteurs hors boîtier | BLE : annonces, nom, RSSI, données brutes |
| T2 | Même position, boîtier ouvert | BLE : nouvelles adresses et paquets éventuels |
| T3 | Boîtier fermé, écouteurs dedans | BLE : présence ou absence d'annonces |
| T4 | Paire non connectée au téléphone | BLE : comparaison, sans supprimer nécessairement l'association |
| T5 | Mode appairage déclenché selon la procédure Apple de la paire, sans connecter de nouvel appareil | Classic : capacité de découverte et nom |
| T6 | 0,5 m, 1 m, 2 m, 5 m ; à vue ; 30 s par distance | BLE : distribution RSSI, stabilité ; aucune distance n'est encore calculée |
| T7 | Refaire T1 sur écran externe puis intérieur du Fold 5 | Redimensionnement et acquisition |

Pour T6, noter précisément la distance réelle, la présence du boîtier, la position du téléphone et les obstacles. Ne pas comparer des paquets de sources inconnues sur la seule intensité.

## Journal à remplir

| Paire | Test | Heure | Distance mesurée | Mode | Nb paquets candidats | Nom observé | Fichier CSV | Commentaire |
|---|---|---|---|---|---|---|---|---|
| A | T0 | | | BLE | | | | |
| A | T1 | | | BLE | | | | |
| A | T2 | | | BLE | | | | |
| A | T3 | | | BLE | | | | |
| A | T4 | | | BLE | | | | |
| A | T5 | | | Classic | | | | |

## Tests fonctionnels Android à effectuer

- Refuser puis accepter les permissions, vérifier le retour à l'écran.
- Démarrer avec Bluetooth désactivé, activer puis reprendre.
- Démarrer BLE, sélectionner une ligne, suivre RSSI, arrêter ; vérifier que la courbe ne reçoit plus de valeurs.
- Répéter en Classic ; vérifier qu'une association sans découverte ne crée pas de mesure RSSI.
- Replier/déplier, changer l'orientation, passer à l'accueil et revenir, vérifier l'arrêt hors écran.
- Désactiver le filtre : les autres appareils apparaissent ; exporter le CSV et contrôler que leur données y figurent.
- Annuler puis réussir l'export ; ouvrir le fichier avec un éditeur texte ; vérifier l'effacement mémoire.
- Tester la limite des 30 s et la visibilité du statut ; faire un scan sans appareils candidats.
- Tester sur les trois familles quand elles sont disponibles.

**Interprétation :** si un signal disparaît et réapparaît avec la paire au cours de plusieurs répétitions, il constitue un candidat à analyser. Cela ne prouve ni le modèle, ni l'identité stable de l'objet. Une absence peut provenir d'un manque d'émission, du filtrage du système, d'un changement d'adresse ou de la portée. Pour V1.1, conserver les signatures récurrentes et les témoins négatifs, puis étudier les taux de faux positifs.
