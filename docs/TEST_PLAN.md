# Plan de test de MrzCheck

## 1. Objet et périmètre

MrzCheck lit et vérifie la zone lisible par machine (MRZ) des passeports TD3 et des cartes d'identité TD1 selon l'OACI Doc 9303. Le plan couvre les 14 exigences de [REQUIREMENTS.md](REQUIREMENTS.md).

Hors périmètre : lecture par caméra (OCR), format TD2, contrôle de la liste officielle des codes pays, lecture de la puce sans contact.

## 2. Stratégie : la pyramide de tests

| Niveau | Outil | Où | Ce qu'il vérifie | Durée |
|---|---|---|---|---|
| Unitaire (cœur) | JUnit 5, Kover | JVM, sans Android | règles de la norme : chiffres de contrôle, formats, dates, OCR, masquage | quelques secondes |
| Différentiel | JUnit 5 + oracle Python | JVM | même verdict que `tools/mrz_oracle.py`, une implémentation indépendante, sur 16 cas générés | quelques secondes |
| Unitaire (app) | JUnit 4 | JVM | logique de l'écran (ViewModel) : exemples, masquage, remise à zéro | quelques secondes |
| UI | Compose UI Test | émulateur | parcours à l'écran par `testTag`, permissions et sauvegarde de l'APK installé | quelques minutes |
| Bout en bout | Appium (UiAutomator2) + pytest | émulateur | parcours utilisateur sur l'APK, comme un testeur manuel | quelques minutes |

La majorité des cas est testée au niveau le plus bas et le plus rapide. Les niveaux UI et Appium ne vérifient que les parcours, pas toutes les règles.

## 3. Techniques de conception des cas

- **Partitions d'équivalence** : TD1 / TD3 / format inconnu ; statut valide / expiré / invalide.
- **Valeurs limites** : jour même de l'expiration (encore valide) et lendemain (expiré) ; numéro de 9 caractères et numéro long (REQ-13) ; 29 février.
- **Cas d'erreur** : chiffre faux sur chaque champ, caractère interdit, date impossible, code sexe inconnu.
- **Oracle indépendant** : les cas générés par Python servent de référence (tests différentiels).
- **Test de mutation manuel** : des erreurs ont été introduites volontairement dans le code ; chacune doit faire échouer au moins un test.

| Mutation introduite | Tests en échec |
|---|---|
| Poids 7-3-1 remplacés par 7-1-3 | 24 |
| Expiration : `isBefore` remplacé par `isAfter` | 12 |
| Chiffre composite TD3 calculé sans le numéro personnel | 6 |
| Correction OCR non signalée | 2 |

## 4. Critères

- **Entrée** : l'APK se construit, le lint ne remonte aucune erreur.
- **Sortie** : tous les tests passent ; couverture des lignes du cœur ≥ 90 % (mesurée à 97,6 % avec JaCoCo pendant le développement) (Kover, vérifié en CI) ; chaque exigence est couverte par au moins un test (`scripts/traceability.py`).

## 5. Environnements

- JVM 17 (tests unitaires) : poste du développeur et CI.
- Émulateur Android API 30 x86_64 (Google APIs) dans GitHub Actions, animations désactivées.
- Appium 2+ avec le pilote UiAutomator2 ; les éléments sont trouvés par resource-id grâce à `testTagsAsResourceId`, jamais par leur texte ou leur position.

## 6. Données de test

Uniquement des **spécimens publiés par l'OACI** (pays fictif « UTO ») et des MRZ **fictives** produites par `tools/mrz_oracle.py`. Aucune donnée réelle, ni dans le code ni dans les rapports d'anomalie.

## 7. Anomalies

Une anomalie est ouverte avec le modèle `.github/ISSUE_TEMPLATE/bug_report.md` : exigence concernée, sévérité, étapes, résultat attendu et obtenu, preuves. En cas d'échec, les tests Appium enregistrent une capture d'écran dans `tests/e2e/reports/`.

## 8. Rapports

La CI publie : rapports JUnit et HTML, couverture Kover, lint Android, rapports des tests sur émulateur, rapport HTML pytest avec captures et journal Appium, matrice de traçabilité.
