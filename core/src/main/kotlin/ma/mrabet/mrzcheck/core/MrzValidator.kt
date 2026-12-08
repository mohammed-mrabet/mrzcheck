package ma.mrabet.mrzcheck.core

import java.time.DateTimeException
import java.time.LocalDate

/**
 * Lit et vérifie une MRZ TD1 (carte d'identité) ou TD3 (passeport) selon l'OACI Doc 9303.
 *
 * Aucune donnée n'est conservée : la fonction est pure, et la date du jour est un paramètre
 * pour que les tests ne dépendent pas du jour où ils s'exécutent.
 */
class MrzValidator {

    fun validate(raw: String, today: LocalDate): MrzReport {
        val lines = MrzNormalizer.normalize(raw)

        val format = MrzFormat.entries.firstOrNull { f -> lines.size == f.lines && lines.all { it.length == f.length } }
            ?: return invalid(lines, unknownFormat(lines))

        val badChars = lines.flatMapIndexed { li, line ->
            line.mapIndexedNotNull { ci, c ->
                if (c in ALPHABET) null
                else Issue(
                    IssueCode.INVALID_CHARACTER, Severity.ERROR,
                    "Caractère « $c » interdit (ligne ${li + 1}, position ${ci + 1}) : l'alphabet MRZ est A-Z, 0-9 et <.",
                    line = li + 1, position = ci + 1,
                )
            }
        }
        if (badChars.isNotEmpty()) return invalid(lines, badChars)

        val issues = mutableListOf<Issue>()
        val fixed = correctOcr(lines, format, issues)
        val checks = mutableListOf<CheckResult>()
        val data = when (format) {
            MrzFormat.TD3 -> readTd3(fixed, today, checks, issues)
            MrzFormat.TD1 -> readTd1(fixed, today, checks, issues)
        }

        checks.filterNot { it.ok }.forEach { c ->
            issues += Issue(
                IssueCode.CHECK_DIGIT_MISMATCH, Severity.ERROR,
                "${c.field.label} : chiffre de contrôle attendu ${c.expected}, lu « ${c.found} ».",
                field = c.field,
            )
        }

        val status = when {
            issues.any { it.severity == Severity.ERROR } -> Status.INVALID
            data.expiryDate != null && data.expiryDate.isBefore(today) -> Status.EXPIRED
            else -> Status.VALID
        }
        return MrzReport(status, data, checks, issues, fixed)
    }

    // --- TD3 : passeport, 2 lignes de 44 caractères (Doc 9303, partie 4) ----------------------

    private fun readTd3(l: List<String>, today: LocalDate, checks: MutableList<CheckResult>, issues: MutableList<Issue>): MrzData {
        val (l1, l2) = l
        val number = l2.substring(0, 9)
        checks += check(CheckedField.DOCUMENT_NUMBER, number, l2[9])
        checks += check(CheckedField.BIRTH_DATE, l2.substring(13, 19), l2[19])
        checks += check(CheckedField.EXPIRY_DATE, l2.substring(21, 27), l2[27])
        val personal = l2.substring(28, 42)
        checks += check(CheckedField.PERSONAL_NUMBER, personal, l2[42], fillerAllowed = personal.all { it == '<' })
        checks += check(CheckedField.COMPOSITE, l2.substring(0, 10) + l2.substring(13, 20) + l2.substring(21, 43), l2[43])

        val (surname, given) = names(l1.substring(5))
        return MrzData(
            format = MrzFormat.TD3,
            documentType = l1.substring(0, 2).trimFiller(),
            issuingState = l1.substring(2, 5).trimFiller(),
            surname = surname,
            givenNames = given,
            documentNumber = number.trimFiller(),
            nationality = l2.substring(10, 13).trimFiller(),
            birthDate = birthDate(l2.substring(13, 19), today, issues),
            sex = sex(l2[20], issues),
            expiryDate = expiryDate(l2.substring(21, 27), issues),
            optionalData = personal.trimFiller(),
        )
    }

    // --- TD1 : carte, 3 lignes de 30 caractères (Doc 9303, partie 5) -------------------------

    private fun readTd1(l: List<String>, today: LocalDate, checks: MutableList<CheckResult>, issues: MutableList<Issue>): MrzData {
        val (l1, l2, l3) = l
        var number = l1.substring(5, 14)
        var optional1 = l1.substring(15, 30)
        if (l1[14] == '<' && l1[15] != '<') {
            // Numéro de plus de 9 caractères (REQ-13) : la suite et son chiffre de contrôle sont
            // au début des données facultatives, jusqu'au premier '<'.
            val end = optional1.indexOf('<').let { if (it < 0) optional1.length else it }
            val overflow = optional1.substring(0, end)
            number += overflow.dropLast(1)
            checks += check(CheckedField.DOCUMENT_NUMBER, number, overflow.last())
            optional1 = optional1.substring(end)
        } else {
            checks += check(CheckedField.DOCUMENT_NUMBER, number, l1[14])
        }
        checks += check(CheckedField.BIRTH_DATE, l2.substring(0, 6), l2[6])
        checks += check(CheckedField.EXPIRY_DATE, l2.substring(8, 14), l2[14])
        checks += check(
            CheckedField.COMPOSITE,
            l1.substring(5, 30) + l2.substring(0, 7) + l2.substring(8, 15) + l2.substring(18, 29),
            l2[29],
        )

        val (surname, given) = names(l3)
        return MrzData(
            format = MrzFormat.TD1,
            documentType = l1.substring(0, 2).trimFiller(),
            issuingState = l1.substring(2, 5).trimFiller(),
            surname = surname,
            givenNames = given,
            documentNumber = number.trimFiller(),
            nationality = l2.substring(15, 18).trimFiller(),
            birthDate = birthDate(l2.substring(0, 6), today, issues),
            sex = sex(l2[7], issues),
            expiryDate = expiryDate(l2.substring(8, 14), issues),
            optionalData = (optional1 + l2.substring(18, 29)).trimFiller(),
        )
    }

    // --- contrôles communs ------------------------------------------------------------------

    private fun check(field: CheckedField, data: String, found: Char, fillerAllowed: Boolean = false): CheckResult {
        val expected = CheckDigit.compute(data)
        val ok = found == '0' + expected || (fillerAllowed && found == '<')
        return CheckResult(field, expected, found, ok)
    }

    /** Corrige O/I/Z/S/B en chiffres dans les zones purement numériques, en le signalant. (REQ-10) */
    private fun correctOcr(lines: List<String>, format: MrzFormat, issues: MutableList<Issue>): List<String> {
        val out = lines.map { it.toCharArray() }
        for ((line, positions) in DIGIT_ZONES.getValue(format)) {
            for (p in positions) {
                val c = out[line][p]
                val digit = OCR_DIGITS[c] ?: continue
                out[line][p] = digit
                issues += Issue(
                    IssueCode.OCR_CORRECTION, Severity.WARNING,
                    "« $c » lu à la place de « $digit » (ligne ${line + 1}, position ${p + 1}) : corrigé, à vérifier sur le document.",
                    line = line + 1, position = p + 1,
                )
            }
        }
        return out.map { String(it) }
    }

    private fun parseDate(yymmdd: String, field: CheckedField, issues: MutableList<Issue>, century: (Int) -> Int): LocalDate? {
        if (!yymmdd.all { it.isDigit() }) {
            issues += Issue(IssueCode.INVALID_DATE, Severity.ERROR, "${field.label} non numérique : « $yymmdd ».", field = field)
            return null
        }
        val yy = yymmdd.substring(0, 2).toInt()
        val mm = yymmdd.substring(2, 4).toInt()
        val dd = yymmdd.substring(4, 6).toInt()
        return try {
            LocalDate.of(century(yy), mm, dd)
        } catch (e: DateTimeException) {
            issues += Issue(IssueCode.INVALID_DATE, Severity.ERROR, "${field.label} impossible : « $yymmdd ».", field = field)
            null
        }
    }

    /** Naissance : siècle actuel, sauf si la date tomberait dans le futur. */
    private fun birthDate(yymmdd: String, today: LocalDate, issues: MutableList<Issue>): LocalDate? {
        val date = parseDate(yymmdd, CheckedField.BIRTH_DATE, issues) { 2000 + it } ?: return null
        return if (date.isAfter(today)) parseDate(yymmdd, CheckedField.BIRTH_DATE, issues) { 1900 + it } else date
    }

    /** Expiration : 2000-2069, puis 1970-1999 pour les très anciens documents. */
    private fun expiryDate(yymmdd: String, issues: MutableList<Issue>): LocalDate? =
        parseDate(yymmdd, CheckedField.EXPIRY_DATE, issues) { if (it >= 70) 1900 + it else 2000 + it }

    private fun sex(c: Char, issues: MutableList<Issue>): Sex? = when (c) {
        'M' -> Sex.MALE
        'F' -> Sex.FEMALE
        'X', '<' -> Sex.UNSPECIFIED
        else -> {
            issues += Issue(IssueCode.INVALID_SEX, Severity.ERROR, "Sexe « $c » inconnu : attendu M, F, X ou <.")
            null
        }
    }

    private fun names(zone: String): Pair<String, String> {
        val parts = zone.split("<<", limit = 2)
        fun clean(s: String) = s.replace('<', ' ').trim().replace(Regex(" +"), " ")
        return clean(parts[0]) to clean(parts.getOrElse(1) { "" })
    }

    private fun String.trimFiller() = trim('<')

    private fun unknownFormat(lines: List<String>): List<Issue> {
        val lengths = if (lines.isEmpty()) "aucune ligne" else "${lines.size} ligne(s) de ${lines.joinToString(", ") { it.length.toString() }} caractères"
        return listOf(
            Issue(
                IssueCode.UNKNOWN_FORMAT, Severity.ERROR,
                "Format non reconnu : $lengths. Attendu : 3 lignes de 30 (carte TD1) ou 2 lignes de 44 (passeport TD3).",
            ),
        )
    }

    private fun invalid(lines: List<String>, issues: List<Issue>) = MrzReport(Status.INVALID, null, emptyList(), issues, lines)

    private companion object {
        val ALPHABET: Set<Char> = (('A'..'Z') + ('0'..'9') + '<').toSet()
        val OCR_DIGITS = mapOf('O' to '0', 'I' to '1', 'Z' to '2', 'S' to '5', 'B' to '8')

        /** Positions (index de ligne, colonnes) qui ne peuvent contenir que des chiffres. */
        val DIGIT_ZONES: Map<MrzFormat, List<Pair<Int, List<Int>>>> = mapOf(
            MrzFormat.TD3 to listOf(1 to listOf(9) + (13..19) + (21..27) + listOf(43)),
            MrzFormat.TD1 to listOf(1 to (0..6) + (8..14) + listOf(29)),
        )
    }
}
