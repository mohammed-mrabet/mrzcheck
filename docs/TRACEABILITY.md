# Matrice de traçabilité

Fichier généré par `python scripts/traceability.py` (lancé en CI) : ne pas modifier à la main.

**14 exigences sur 14** vérifiées par au moins un test.

| Exigence | Unitaire (cœur) | Unitaire (app) | UI Compose (émulateur) | Bout en bout (Appium) |
|---|---|---|---|---|
| **REQ-01** Quand une MRZ est soumise, l'application doit reconnaître le format… | MrzValidatorTest, OracleCasesTest | – | MrzScreenTest | test_mrz_e2e |
| **REQ-02** Si le nombre de lignes ou leur longueur ne correspond à aucun forma… | MrzValidatorTest, OracleCasesTest | – | MrzScreenTest | test_mrz_e2e |
| **REQ-03** L'application doit normaliser la saisie : majuscules, espaces ignor… | MrzNormalizerTest | – | MrzScreenTest | test_mrz_e2e |
| **REQ-04** Si un caractère n'appartient pas à l'alphabet MRZ `[A-Z0-9<]`, l'ap… | CheckDigitTest, MrzValidatorTest, OracleCasesTest | – | – | – |
| **REQ-05** L'application doit vérifier chaque chiffre de contrôle (pondération… | CheckDigitTest, OracleCasesTest | – | – | test_mrz_e2e |
| **REQ-06** Si un chiffre de contrôle est faux, l'application doit signaler `CH… | MrzValidatorTest, OracleCasesTest | – | MrzScreenTest | test_mrz_e2e |
| **REQ-07** L'application doit extraire le type de document, l'État émetteur, l… | MrzValidatorTest | – | – | – |
| **REQ-08** Si une date n'existe pas dans le calendrier (31 février, mois 13…),… | MrzValidatorTest, OracleCasesTest | – | – | – |
| **REQ-09** Quand tous les contrôles réussissent et que la date d'expiration es… | MrzValidatorTest, OracleCasesTest | – | MrzScreenTest | test_mrz_e2e |
| **REQ-10** Lorsqu'un champ numérique contient une lettre souvent confondue par… | MrzValidatorTest, OracleCasesTest | – | – | – |
| **REQ-11** L'application doit masquer le numéro du document par défaut et ne l… | MrzValidatorTest | MrzViewModelTest | MrzScreenTest | test_mrz_e2e |
| **REQ-12** L'application ne doit demander aucune permission réseau et ne doit … | – | – | PrivacyTest | – |
| **REQ-13** Lorsqu'un numéro de document TD1 dépasse 9 caractères, l'applicatio… | MrzValidatorTest, OracleCasesTest | – | – | – |
| **REQ-14** Quand l'utilisateur choisit un exemple, l'application doit remplir … | – | MrzViewModelTest | MrzScreenTest | test_mrz_e2e |
