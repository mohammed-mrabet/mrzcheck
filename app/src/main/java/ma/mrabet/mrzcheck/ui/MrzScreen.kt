package ma.mrabet.mrzcheck.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import ma.mrabet.mrzcheck.MrzUiState
import ma.mrabet.mrzcheck.MrzViewModel
import ma.mrabet.mrzcheck.Sample
import ma.mrabet.mrzcheck.core.CheckedField
import ma.mrabet.mrzcheck.core.MrzReport
import ma.mrabet.mrzcheck.core.MrzValidator
import ma.mrabet.mrzcheck.core.Severity
import ma.mrabet.mrzcheck.core.Sex
import ma.mrabet.mrzcheck.core.Status

/**
 * Identifiants stables des éléments d'écran. Ils servent aux tests Compose et, grâce à
 * `testTagsAsResourceId`, aux tests Appium (resource-id), sans dépendre des textes affichés.
 */
object Tags {
    const val INPUT = "mrz_input"
    const val VERIFY = "verify_button"
    const val CLEAR = "clear_button"
    const val STATUS = "result_status"
    const val REVEAL = "reveal_toggle"
    const val DOCUMENT_NUMBER = "field_document_number"
    const val SURNAME = "field_surname"
    const val GIVEN_NAMES = "field_given_names"

    fun sample(sample: Sample) = "sample_${sample.name.lowercase()}"
    fun check(field: CheckedField) = "check_${field.name.lowercase()}"
    fun issue(index: Int) = "issue_$index"
}

/** Libellés du statut : le texte porte le sens, la couleur ne fait que le renforcer. */
fun Status.label(): String = when (this) {
    Status.VALID -> "Document valide"
    Status.EXPIRED -> "Document expiré"
    Status.INVALID -> "MRZ invalide"
}

private val DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun MrzScreen(viewModel: MrzViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MrzContent(
        state = state,
        onInputChange = viewModel::onInputChange,
        onSample = viewModel::onSample,
        onVerify = viewModel::onVerify,
        onClear = viewModel::onClear,
        onToggleReveal = viewModel::onToggleReveal,
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun MrzContent(
    state: MrzUiState,
    onInputChange: (String) -> Unit,
    onSample: (Sample) -> Unit,
    onVerify: () -> Unit,
    onClear: () -> Unit,
    onToggleReveal: () -> Unit,
) {
    Scaffold(modifier = Modifier.semantics { testTagsAsResourceId = true }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("MrzCheck", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Vérifie la zone lisible par machine d'un passeport (TD3) ou d'une carte d'identité (TD1), " +
                    "selon l'OACI Doc 9303. Rien n'est envoyé ni enregistré.",
                style = MaterialTheme.typography.bodyMedium,
            )

            Text("Exemples fictifs", style = MaterialTheme.typography.labelLarge)
            Sample.entries.forEach { sample ->
                OutlinedButton(
                    onClick = { onSample(sample) },
                    modifier = Modifier.fillMaxWidth().testTag(Tags.sample(sample)),
                ) { Text(sample.label) }
            }

            OutlinedTextField(
                value = state.input,
                onValueChange = onInputChange,
                label = { Text("MRZ (2 ou 3 lignes)") },
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth().testTag(Tags.INPUT),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onVerify,
                    enabled = state.input.isNotBlank(),
                    modifier = Modifier.testTag(Tags.VERIFY),
                ) { Text("Vérifier") }
                OutlinedButton(onClick = onClear, modifier = Modifier.testTag(Tags.CLEAR)) { Text("Effacer") }
            }

            state.report?.let { ReportCard(it, state.revealNumber, onToggleReveal) }
        }
    }
}

@Composable
private fun ReportCard(report: MrzReport, reveal: Boolean, onToggleReveal: () -> Unit) {
    val color = when (report.status) {
        Status.VALID -> Color(0xFF1B7F3B)
        Status.EXPIRED -> Color(0xFF9A5B00)
        Status.INVALID -> MaterialTheme.colorScheme.error
    }
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                report.status.label(),
                color = color,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .testTag(Tags.STATUS)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )

            report.data?.let { d ->
                Field("Format", if (d.format.name == "TD3") "Passeport (TD3)" else "Carte (TD1)")
                Field("Nom", d.surname, Tags.SURNAME)
                Field("Prénoms", d.givenNames, Tags.GIVEN_NAMES)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Field(
                        "N° du document",
                        if (reveal) d.documentNumber else d.maskedDocumentNumber,
                        Tags.DOCUMENT_NUMBER,
                        Modifier.weight(1f),
                    )
                    TextButton(onClick = onToggleReveal, modifier = Modifier.testTag(Tags.REVEAL)) {
                        Text(if (reveal) "Masquer" else "Afficher")
                    }
                }
                Field("État émetteur", d.issuingState)
                Field("Nationalité", d.nationality)
                Field("Date de naissance", d.birthDate.display())
                Field("Sexe", d.sex.display())
                Field("Date d'expiration", d.expiryDate.display())
            }

            if (report.checks.isNotEmpty()) {
                HorizontalDivider()
                Text("Chiffres de contrôle", style = MaterialTheme.typography.titleSmall)
                report.checks.forEach { c ->
                    Text(
                        if (c.ok) "✓ ${c.field.label}" else "✗ ${c.field.label} : attendu ${c.expected}, lu « ${c.found} »",
                        color = if (c.ok) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag(Tags.check(c.field)),
                    )
                }
            }

            if (report.issues.isNotEmpty()) {
                HorizontalDivider()
                Text("Constats", style = MaterialTheme.typography.titleSmall)
                report.issues.forEachIndexed { i, issue ->
                    val prefix = if (issue.severity == Severity.ERROR) "Erreur" else "Attention"
                    Text("$prefix : ${issue.message}", modifier = Modifier.testTag(Tags.issue(i)))
                }
            }
        }
    }
}

@Composable
private fun Field(label: String, value: String, tag: String? = null, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value.ifBlank { "—" },
            style = MaterialTheme.typography.bodyLarge,
            fontFamily = FontFamily.Monospace,
            modifier = if (tag != null) Modifier.testTag(tag) else Modifier,
        )
    }
}

private fun LocalDate?.display(): String = this?.format(DATE) ?: "—"

private fun Sex?.display(): String = when (this) {
    Sex.MALE -> "M"
    Sex.FEMALE -> "F"
    Sex.UNSPECIFIED -> "Non précisé"
    null -> "—"
}

@Preview(showBackground = true)
@Composable
private fun MrzContentPreview() {
    val mrz = Sample.PASSPORT_SPECIMEN.mrz
    MrzCheckTheme {
        MrzContent(
            state = MrzUiState(input = mrz, report = MrzValidator().validate(mrz, LocalDate.of(2026, 12, 8))),
            onInputChange = {},
            onSample = {},
            onVerify = {},
            onClear = {},
            onToggleReveal = {},
        )
    }
}
