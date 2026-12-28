# Export des observations — schéma V1.0

CSV UTF-8, séparateur virgule, fins de ligne CRLF, horodatage ISO 8601 UTC. Une ligne = une mesure reçue par Android (pas une moyenne). Le fichier inclut toutes les observations conservées, indépendamment du filtre d'affichage. Aucune donnée GPS. Les mesures les plus anciennes sont évincées si la capacité est dépassée.

| Colonne | Signification |
|---|---|
| utc | Heure de réception dans l'application (horloge du téléphone) |
| session | UUID généré pour chaque lancement de scan |
| transport | BLE ou Classic (observations issues du mode de scan, pas certification de technologie physique) |
| address | Adresse retournée par Android, éventuellement tournante |
| name | Nom de l'annonce ou nom mis en cache par Android ; vide si absent |
| rssi_dbm | RSSI en dBm ; vide si indisponible |
| apple_company | 0x004C si présent ; vide sinon |
| apple_payload_hex | Octets constructeur Apple sans identifiant de société |
| manufacturer_data_hex | Liste ID:payload, séparée par ; |
| scan_record_hex | Octets bruts fournis par ScanRecord Android ; vide en Classic |
| tx_power_dbm | Puissance annoncée, si disponible |
| service_uuids | UUID de services annoncés séparés par ; |
| scenario | Situation choisie à la main au départ du scan |
| declared_model | Modèle déclaré à la main (jamais une détection) |
| evidence | Description textuelle des indices, non-authentifiée |

Les champs textuels sont entre guillemets ; les guillemets intérieurs sont doublés. Les champs textuels pouvant devenir des formules de tableur reçoivent une apostrophe protectrice. Les nombres RSSI/Tx restent des nombres, y compris négatifs. Pour préserver les hexadécimaux et zéros initiaux, importer les colonnes d'octets en texte dans Excel. Les données brutes observées restent des données de diagnostic ; elles ne sont pas une capture radio exhaustive de toutes les trames.
