package ma.mrabet.mrzcheck.core

/**
 * Prépare une saisie brute (collée, tapée ou issue d'un OCR) : majuscules, espaces retirés,
 * fins de ligne Windows ou Unix, lignes vides ignorées. Une MRZ collée sur une seule ligne
 * (90 ou 88 caractères) est découpée selon le format correspondant. (REQ-03)
 */
object MrzNormalizer {

    fun normalize(raw: String): List<String> {
        val lines = raw.uppercase()
            .split("\r\n", "\n", "\r")
            .map { line -> line.filterNot { it == ' ' || it == '\t' } }
            .filter { it.isNotEmpty() }
        if (lines.size == 1) {
            val single = lines.first()
            MrzFormat.entries.firstOrNull { single.length == it.lines * it.length }?.let { format ->
                return single.chunked(format.length)
            }
        }
        return lines
    }
}
