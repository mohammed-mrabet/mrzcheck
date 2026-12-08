package ma.mrabet.mrzcheck.core

/**
 * Chiffre de contrôle OACI Doc 9303, partie 3 : chaque caractère prend une valeur
 * (0-9 pour les chiffres, 10-35 pour A-Z, 0 pour le remplissage `<`), multipliée par les poids
 * 7, 3, 1 répétés ; le chiffre est la somme modulo 10.
 */
object CheckDigit {

    private val WEIGHTS = intArrayOf(7, 3, 1)

    fun valueOf(c: Char): Int = when (c) {
        in '0'..'9' -> c - '0'
        in 'A'..'Z' -> c - 'A' + 10
        '<' -> 0
        else -> throw IllegalArgumentException("Caractère hors alphabet MRZ : '$c'")
    }

    fun compute(data: String): Int =
        data.foldIndexed(0) { i, sum, c -> sum + valueOf(c) * WEIGHTS[i % 3] } % 10
}
