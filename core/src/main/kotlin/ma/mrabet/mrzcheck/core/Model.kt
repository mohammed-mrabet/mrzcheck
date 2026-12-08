package ma.mrabet.mrzcheck.core

import java.time.LocalDate

enum class MrzFormat(val lines: Int, val length: Int) {
    TD1(3, 30),
    TD3(2, 44),
}

/** Champs protégés par un chiffre de contrôle. */
enum class CheckedField(val label: String) {
    DOCUMENT_NUMBER("Numéro du document"),
    BIRTH_DATE("Date de naissance"),
    EXPIRY_DATE("Date d'expiration"),
    PERSONAL_NUMBER("Numéro personnel"),
    COMPOSITE("Contrôle composite"),
}

enum class Severity { ERROR, WARNING }

enum class IssueCode {
    UNKNOWN_FORMAT,
    INVALID_CHARACTER,
    CHECK_DIGIT_MISMATCH,
    INVALID_DATE,
    INVALID_SEX,
    OCR_CORRECTION,
}

/**
 * Un constat sur la MRZ. [line] et [position] commencent à 1, comme on les lit à l'écran.
 * [field] précise le champ concerné quand il y en a un.
 */
data class Issue(
    val code: IssueCode,
    val severity: Severity,
    val message: String,
    val field: CheckedField? = null,
    val line: Int? = null,
    val position: Int? = null,
) {
    /** Forme courte utilisée par les tests : `CODE` ou `CODE:CHAMP`. */
    val key: String
        get() = this.field?.let { "${code.name}:${it.name}" } ?: code.name
}

/**
 * Résultat d'un chiffre de contrôle. [ok] n'est pas déduit de [found] : la norme accepte un
 * remplissage `<` à la place du chiffre quand le champ protégé est entièrement vide.
 */
data class CheckResult(
    val field: CheckedField,
    val expected: Int,
    val found: Char,
    val ok: Boolean,
)

enum class Status { VALID, EXPIRED, INVALID }

enum class Sex { MALE, FEMALE, UNSPECIFIED }

data class MrzData(
    val format: MrzFormat,
    val documentType: String,
    val issuingState: String,
    val surname: String,
    val givenNames: String,
    val documentNumber: String,
    val nationality: String,
    val birthDate: LocalDate?,
    val sex: Sex?,
    val expiryDate: LocalDate?,
    val optionalData: String,
) {
    /** Numéro masqué pour l'affichage : seuls les deux premiers et les deux derniers caractères restent visibles. */
    val maskedDocumentNumber: String
        get() = if (documentNumber.length <= 4) "•".repeat(documentNumber.length)
        else documentNumber.take(2) + "•".repeat(documentNumber.length - 4) + documentNumber.takeLast(2)
}

data class MrzReport(
    val status: Status,
    val data: MrzData?,
    val checks: List<CheckResult>,
    val issues: List<Issue>,
    /** Lignes après normalisation et corrections OCR signalées. */
    val lines: List<String>,
) {
    val errors: List<Issue> get() = issues.filter { it.severity == Severity.ERROR }
    val warnings: List<Issue> get() = issues.filter { it.severity == Severity.WARNING }
}
