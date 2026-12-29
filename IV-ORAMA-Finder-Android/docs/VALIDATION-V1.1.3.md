# Validation V1.1.3 — 29 décembre 2026

## Résultats exécutés
- Référence V1.1.2 Desktop : 11 groupes noyau + 5 Desktop, tous réussis.
- V1.1.3 : 13 groupes noyau sur chacun des deux projets (11 anciens, 2 nouveaux) ; 5 groupes Desktop réussis.
- Les 14 sources principales Android sont syntaxiquement analysables en Java 17. Pas de SDK Android/Gradle dans l'environnement : APK et compilation Android complète non validés.
- Compilation et exécution JVM avec JDK 21 en niveau source/cible 17 (pas de JDK17 complet ni ct.sym). JAR au format classe Java 17 ; runtime Java 17 réel non testé. Pas d'interface graphique ni radio Windows/Android testable.
- Comparaison V1.1.2/V1.1.3 sur les données : empreinte SHA-256 identique des séries Desktop, historiques, statistiques RSSI et estimations avec calibration générique, c2bfd779d21921494e564e48ccd7ad205f6fe4f832b6bbddbdf8ddf2cf44c037. La routine Android updateSearch, RangeModel, SignalStats, SessionStore, FavoriteBook, DeviceDirectory, CsvExport et le pont scanner Windows sont inchangés.

## Rejeu réel
Deux CSV fournis ont la même empreinte SHA-256 ; une seule capture distincte de 5000 mesures, 36 adresses distinctes, 59 séries Desktop par session/transport/adresse, deux sessions. Aucun contenu privé distribué dans l'archive.
- 1002 annonces au format Apple (20,04 %), 723 Samsung, 693 Microsoft, 29 HP, 1 ID non répertorié. 2447 mesures (48,94 %) avec un ID présent dans le nouveau catalogue ; il s'agit d'une couverture des formats déclarés, pas d'un taux d'identification du matériel.
- 401 observations avec indices concordants ; 2661 avec indices seuls ; 1938 inconnues ; 0 divergentes et 0 incompatibilités non réconciliées sur ce fichier (les divergences et contradictions sont couvertes par les tests synthétiques).
- 330 observations contenaient des champs 0xFF de même ID concaténés dans les données structurées ; le regroupement exact des segments bruts permet de les corroborer.
- 33 structures de type Find My avant et après. Impossible de valider la marque physique à partir du CSV.
- 1002 candidats Apple historiques, inchangé ; aller-retour export/import : égalité exacte des 5000 observations (les libellés calculés changent volontairement).

Rejouer dans le projet Desktop après scripts/build.sh :
`java -cp build/classes:build/test-classes fr.ivorama.finder.desktop.ReplayChecks chemin.csv`
Sous Windows utiliser le séparateur de classpath point-virgule.
