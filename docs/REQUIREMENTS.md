# Exigences de MrzCheck

Exigences rédigées au format **EARS** (*Easy Approach to Requirements Syntax*). Chaque exigence porte un identifiant `REQ-xx` repris dans le nom ou le commentaire des tests qui la vérifient ; `scripts/traceability.py` construit la matrice [TRACEABILITY.md](TRACEABILITY.md) et fait échouer la CI si une exigence n'est couverte par aucun test.

Référence : OACI Doc 9303, 8ᵉ édition, parties 3 (chiffres de contrôle), 4 (TD3) et 5 (TD1).

| ID | Exigence | Priorité |
|---|---|---|
| REQ-01 | Quand une MRZ est soumise, l'application doit reconnaître le format **TD1** (3 lignes de 30 caractères) ou **TD3** (2 lignes de 44 caractères). | Haute |
| REQ-02 | Si le nombre de lignes ou leur longueur ne correspond à aucun format, l'application doit signaler `UNKNOWN_FORMAT` en indiquant les longueurs lues. | Haute |
| REQ-03 | L'application doit normaliser la saisie : majuscules, espaces ignorés, fins de ligne Windows ou Unix, MRZ collée sur une seule ligne. | Moyenne |
| REQ-04 | Si un caractère n'appartient pas à l'alphabet MRZ `[A-Z0-9<]`, l'application doit signaler `INVALID_CHARACTER` avec la ligne et la position. | Haute |
| REQ-05 | L'application doit vérifier chaque chiffre de contrôle (pondération 7-3-1) : numéro du document, date de naissance, date d'expiration, numéro personnel (TD3) et chiffre composite. | Haute |
| REQ-06 | Si un chiffre de contrôle est faux, l'application doit signaler `CHECK_DIGIT_MISMATCH` en nommant le champ, le chiffre attendu et le chiffre lu. | Haute |
| REQ-07 | L'application doit extraire le type de document, l'État émetteur, le nom, les prénoms, le numéro, la nationalité, la date de naissance, le sexe et la date d'expiration. | Haute |
| REQ-08 | Si une date n'existe pas dans le calendrier (31 février, mois 13…), l'application doit signaler `INVALID_DATE`. | Haute |
| REQ-09 | Quand tous les contrôles réussissent et que la date d'expiration est passée, l'application doit afficher le statut **expiré**, distinct du statut **invalide**. | Haute |
| REQ-10 | Lorsqu'un champ numérique contient une lettre souvent confondue par l'OCR (O, I, Z, S, B), l'application doit la corriger **et** signaler `OCR_CORRECTION` ; aucune correction n'est silencieuse. | Moyenne |
| REQ-11 | L'application doit masquer le numéro du document par défaut et ne l'afficher en entier qu'après une action explicite de l'utilisateur. | Moyenne |
| REQ-12 | L'application ne doit demander aucune permission réseau et ne doit pas autoriser la sauvegarde de ses données (`allowBackup=false`). | Haute |
| REQ-13 | Lorsqu'un numéro de document TD1 dépasse 9 caractères, l'application doit lire sa suite dans les données facultatives, comme le prévoit la norme. | Basse |
| REQ-14 | Quand l'utilisateur choisit un exemple, l'application doit remplir la saisie avec une MRZ fictive ou un spécimen OACI, jamais avec des données réelles. | Basse |
