# Moteur mathématique — Finder 1.1.0

- **RSSI** : puissance reçue en dBm ; 10 dB d'écart correspondent à un facteur 10 de puissance.
- **Modèle** : d = 10^((A − RSSI)/(10n)), en mètres. A est le RSSI à 1 mètre, n le coefficient d'atténuation. Valeurs initiales A = −59 dBm, n = 3 : hypothèses, pas caractéristiques certifiées d'AirPods.
- **Moyenne** : somme / nombre de mesures. **Écart-type** : dispersion en dB (écart-type échantillonnal).
- **Kalman scalaire** : filtre récursif à état RSSI, Q = 2 et R = 16 dB², variance initiale 16. Ce sont des paramètres heuristiques par échantillon, non ajustés au temps entre annonces. Le calcul est refait sur la fenêtre récente pour Android (6 s, maximum 60 valeurs) ou sur les 60 dernières mesures de la série desktop.
- **Tendance** : différence entre dernière valeur filtrée et celle 5 échantillons avant, seuil ±2 dB ; signal croissant/décroissant, pas certitude de déplacement.
- **Régression linéaire** : ajustement de RSSI = A − 10n log10(d) à partir des médianes de 3 ou 4 séries immobiles. Refuse les pentes incohérentes et distances trop similaires. Résidu RMS corrigé des 2 paramètres, indicateur de qualité d'ajustement.
- **Plage indicative** : distance calculée à partir du RSSI filtré ± max(4 dB, racine(écart-type² + résidu²)). Ce n'est PAS un intervalle de confiance statistique ou une garantie de localisation. Le multipath, les obstacles, l'orientation et l'état du boîtier peuvent causer un biais important. Les très courtes et longues distances sont peu fiables.
- **Signature Find My** : identifiant Apple 0x004C, données fabricant de 27 octets commençant par 12 19. Cela indique une forme d'annonce compatible, pas l'identité, le modèle, ni la propriété. Aucune corrélation des adresses tournantes, aucun accès au réseau Apple ou aux clés.

