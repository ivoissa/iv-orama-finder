# Feuille de route IV-ORAMA Finder

| Version | Livrable | Critère de validation |
|---|---|---|
| V1.0 | Acquisition BLE/Classic, données brutes, RSSI, graphique, export | Tests Java + protocole Fold 5 documenté ; mesures réelles à collecter |
| V1.1 | Catalogue de signatures observées, reconnaissance probabiliste et association volontaire d'une paire | Captures annotées de chaque modèle et témoins négatifs ; mesurer précision, rappel et faux positifs ; résultat Inconnu si ambigu |
| V1.2 | Moteur mathématique : calibration, moyenne glissante/médiane, EMA et Kalman, estimation distance avec incertitude | Mesures à distances connues, erreur médiane et 90e percentile ; comparer filtres sur les mêmes séries |
| V1.3 | Recherche guidée chaud/froid, alertes sonores et vibrations optionnelles | Rechercher une paire dans différentes pièces, mesurer taux de réussite et délai ; pas de flèche de direction sans mesure angulaire |
| V1.4 | Historique local SQLite/Room, dernière position connue du téléphone, carte et suppression/retention | Autorisation GPS distincte ; position accompagnée de date/précision ; aucun suivi caché |
| V1.5 | Multilatération à partir de positions de mesure connues et analyse d'incertitude | Trois positions non colinéaires au minimum en 2D ; validation sur positions réelles, affichage zone d'incertitude et mode indisponible |

## Concepts mathématiques futurs

**Propagation logarithmique :** RSSI(d) ≈ R0 − 10n log10(d/d0). Ici d0 vaut 1 m, R0 doit être mesuré et n dépend du lieu. Inversion : d ≈ d0 × 10^((R0−RSSI)/(10n)). Ce modèle n'est pas une garantie de distance : les ondes se réfléchissent, les émissions varient.

**Moyenne exponentielle (EMA) :** s(t)=αx(t)+(1−α)s(t−1). α grand réagit vite ; α petit atténue les fluctuations. Une médiane peut limiter l'effet des valeurs atypiques.

**Kalman :** estimation dynamique d'un état (par ex. RSSI latent), alternant une prédiction et une correction par la mesure. Q règle l'incertitude de l'évolution, R celle des mesures. Un filtre stabilise ; il ne rend pas une mesure intrinsèquement précise.

**Erreur de distance :** comparer à une distance mesurée physiquement. Enregistrer MAE = moyenne de |estimation−vérité|, quantile 90 et taux de mesures invalides. Une erreur doit être affichée avec la distance.

**Multilatération :** rechercher une position compatible avec plusieurs distances mesurées depuis des points connus. Un téléphone qui se déplace peut fournir des points de mesure si sa trajectoire est suffisamment précise. RSSI seul, depuis une position unique, ne donne pas une direction.

## Garde-fous

- Les résultats non concluants restent « Inconnu » ; pas de reconnaissance de personnes ou de tiers par corrélation des adresses.
- Les adresses tournantes ne sont pas des identifiants permanents. Pas de récupération de clés, contournement d'Apple Localiser ou déchiffrement non autorisé.
- Chaque V1.x doit disposer de tests reproductibles. Ne pas annoncer une fonctionnalité avant validation sur téléphone et paire réelle.
