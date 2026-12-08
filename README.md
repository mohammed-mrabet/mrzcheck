# MrzCheck

[![CI](https://github.com/mohammed-mrabet/mrzcheck/actions/workflows/ci.yml/badge.svg)](https://github.com/mohammed-mrabet/mrzcheck/actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Appium](https://img.shields.io/badge/Appium-UiAutomator2-662D91?logo=appium&logoColor=white)
![Licence MIT](https://img.shields.io/badge/licence-MIT-green)

**Application Android en Kotlin qui lit et vérifie la zone lisible par machine (MRZ) des passeports et des cartes d'identité, selon la norme OACI Doc 9303. Le projet sert surtout de vitrine d'automatisation des tests : unitaires, différentiels, interface Compose et bout en bout avec Appium, reliés aux exigences et exécutés en CI sur émulateur.**

Données de démonstration : uniquement des spécimens publiés par l'OACI (pays fictif « UTO ») et des MRZ fictives. L'application ne demande aucune permission réseau et n'enregistre rien.

## Ce que fait l'application

Elle reçoit les 2 ou 3 lignes de la MRZ (collées, tapées ou issues d'un OCR) et rend un verdict : **document valide**, **document expiré** ou **MRZ invalide**, avec le détail de chaque contrôle.

| Contrôle | Détail |
|---|---|
| Format | carte **TD1** (3 × 30) ou passeport **TD3** (2 × 44) ; sinon, les longueurs lues sont indiquées |
| Alphabet | `A-Z`, `0-9`, `<` ; un caractère interdit est situé (ligne, position) |
| Chiffres de contrôle | pondération 7-3-1 sur le numéro, la naissance, l'expiration, le numéro personnel et le composite ; le message donne le chiffre attendu et le chiffre lu |
| Dates | dates impossibles refusées (31 février, mois 13), siècle déduit ; expiration comparée à la date du jour |
| Erreurs d'OCR | `O`, `I`, `Z`, `S`, `B` dans une zone numérique corrigés en `0`, `1`, `2`, `5`, `8`, **toujours signalés** |
| Numéro long | numéro de carte de plus de 9 caractères lu dans les données facultatives, comme le prévoit la norme |
| Vie privée | numéro du document masqué à l'écran (`Z9•••••32`) jusqu'à une action explicite |

## Architecture

```
core/   Kotlin pur (JVM) : normalisation, lecture TD1 / TD3, contrôles. Aucune dépendance Android.
app/    Android, Jetpack Compose (Material 3), ViewModel + StateFlow. Date du jour injectée.
tools/  oracle Python indépendant qui génère les cas de test (tests différentiels)
tests/  tests de bout en bout Appium (pytest, patron Page Object)
docs/   exigences (EARS), plan de test, matrice de traçabilité générée
```

La logique métier est isolée dans `core` : elle se teste en quelques secondes sur la JVM, sans émulateur. L'interface ne contient pas de règle métier.

## Stratégie de test

| Niveau | Outil | Tests | Ce qu'ils vérifient |
|---|---|---|---|
| Unitaire (cœur) | JUnit 5, Kover | 31 | règles de la norme, cas limites, messages d'erreur |
| Différentiel | JUnit 5 + oracle Python | 16 cas | même verdict qu'une implémentation indépendante |
| Unitaire (app) | JUnit 4 | 4 | logique de l'écran : exemples, masquage, remise à zéro |
| Interface | Compose UI Test (émulateur) | 9 | parcours à l'écran, permissions et sauvegarde de l'APK installé |
| Bout en bout | Appium UiAutomator2 + pytest | 8 | parcours utilisateur sur l'APK, comme un testeur |

Les points qui font la différence :

- **Exigences → tests.** Les 14 exigences de [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md) sont rédigées au format EARS. Chaque test cite l'exigence qu'il vérifie, et `scripts/traceability.py` produit la [matrice de traçabilité](docs/TRACEABILITY.md). **La CI échoue si une exigence n'a aucun test.**
- **Oracle indépendant.** `tools/mrz_oracle.py` réimplémente la norme en Python et génère les cas : deux implémentations écrites séparément doivent rendre le même verdict. Il retrouve exactement les chiffres de contrôle des spécimens publiés par l'OACI.
- **Les tests attrapent vraiment les bugs.** Des erreurs ont été introduites volontairement dans le code (poids 7-3-1 inversés, test d'expiration inversé, composite incomplet, correction OCR silencieuse) : chacune fait échouer entre 2 et 24 tests ([plan de test](docs/TEST_PLAN.md#3-techniques-de-conception-des-cas)).
- **Sélecteurs stables.** Les éléments sont trouvés par `testTag` dans les tests Compose et par resource-id dans Appium (`testTagsAsResourceId`), jamais par leur texte ou leur position.
- **Tests déterministes.** La date du jour est un paramètre : aucun test ne dépend du jour où il s'exécute. Pas de `sleep` dans les tests Appium, seulement des attentes explicites.
- **Preuves en cas d'échec.** Capture d'écran automatique, rapport HTML pytest, journal Appium, rapports JUnit et couverture publiés par la CI.

## Lancer le projet

Prérequis : Android Studio (Ladybug ou plus récent), JDK 17, Python 3.10+.

```bash
./gradlew :core:test                     # tests du cœur (JVM)
./gradlew :core:koverHtmlReport          # couverture : core/build/reports/kover/html
./gradlew :app:testDebugUnitTest         # tests du ViewModel
./gradlew :app:lintDebug                 # lint Android
./gradlew :app:installDebug              # installer sur un émulateur ou un téléphone
./gradlew :app:connectedDebugAndroidTest # tests d'interface Compose (émulateur démarré)
python tools/mrz_oracle.py               # régénérer les cas de l'oracle
python scripts/traceability.py           # régénérer la matrice de traçabilité
```

Tests Appium (émulateur démarré, APK construit) :

```bash
npm install -g appium
appium driver install uiautomator2
pip install -r tests/e2e/requirements.txt
bash scripts/run-e2e.sh                  # rapport : tests/e2e/reports/e2e-report.html
```

Sous Windows sans Bash : lancer `appium` dans un terminal, puis `cd tests/e2e` et `python -m pytest` dans un autre.

## Intégration continue

`.github/workflows/ci.yml` enchaîne deux jobs :

1. **Sans émulateur** : oracle à jour, matrice de traçabilité, tests unitaires, couverture du cœur ≥ 90 % (Kover), lint Android, construction de l'APK.
2. **Sur émulateur** (API 30, KVM) : tests d'interface Compose, puis tests Appium sur l'APK installé.

Tous les rapports sont publiés comme artefacts du workflow.

## Limites

- Pas de lecture par caméra : la MRZ est saisie ou collée. Une suite naturelle serait ML Kit ou Tesseract, testés sur un banc d'images fictives.
- Format TD2 et documents de voyage spéciaux non pris en charge.
- Les codes pays ne sont pas comparés à la liste officielle de l'OACI.
- La vérification de la MRZ ne prouve pas l'authenticité d'un document : elle détecte les erreurs de saisie ou de lecture, pas les faux bien faits.

## Données et confidentialité

Aucune donnée réelle dans le dépôt. L'application n'a pas de permission Internet, désactive la sauvegarde Android (`allowBackup=false`) et garde la saisie en mémoire seulement. Ces deux points sont vérifiés sur l'APK installé par `PrivacyTest`.

---

Une partie du code a été écrite avec l'aide d'un assistant IA (Claude, Anthropic). Licence MIT.
