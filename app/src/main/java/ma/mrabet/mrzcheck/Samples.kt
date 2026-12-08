package ma.mrabet.mrzcheck

/**
 * Exemples proposés à l'écran (REQ-14) : spécimens publiés par l'OACI (pays fictif « UTO ») et
 * MRZ fictives produites par tools/mrz_oracle.py. Aucune donnée réelle.
 */
enum class Sample(val label: String, val mrz: String) {
    PASSPORT_SPECIMEN(
        "Passeport (spécimen OACI)",
        "P<UTOERIKSSON<<ANNA<MARIA<<<<<<<<<<<<<<<<<<<\nL898902C36UTO7408122F1204159ZE184226B<<<<<10",
    ),
    ID_CARD_VALID(
        "Carte valide (fictive)",
        "IDUTOZ987654321<<<<<<<<<<<<<<<\n8802299M3401158UTO<<<<<<<<<<<0\nHADDAD<<OMAR<<<<<<<<<<<<<<<<<<",
    ),
    WRONG_CHECK_DIGIT(
        "MRZ avec erreur",
        "P<UTOMARTIN<<SARA<<<<<<<<<<<<<<<<<<<<<<<<<<<\nX123456786UTO9503146F3401011<<<<<<<<<<<<<<<4",
    ),
}
