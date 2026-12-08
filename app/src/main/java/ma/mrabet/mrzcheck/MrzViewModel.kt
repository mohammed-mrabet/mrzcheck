package ma.mrabet.mrzcheck

import androidx.lifecycle.ViewModel
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ma.mrabet.mrzcheck.core.MrzReport
import ma.mrabet.mrzcheck.core.MrzValidator

data class MrzUiState(
    val input: String = "",
    val report: MrzReport? = null,
    /** REQ-11 : le numéro du document est masqué tant que l'utilisateur ne demande pas à le voir. */
    val revealNumber: Boolean = false,
)

/**
 * État de l'écran. La validation est synchrone et pure : pas de coroutine, pas de stockage.
 * La date du jour est injectée pour que les tests soient déterministes.
 */
class MrzViewModel(
    private val validator: MrzValidator = MrzValidator(),
    private val today: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    private val _state = MutableStateFlow(MrzUiState())
    val state: StateFlow<MrzUiState> = _state.asStateFlow()

    fun onInputChange(text: String) = _state.update { it.copy(input = text, report = null, revealNumber = false) }

    fun onSample(sample: Sample) = onInputChange(sample.mrz)

    fun onVerify() = _state.update { it.copy(report = validator.validate(it.input, today()), revealNumber = false) }

    fun onClear() = _state.update { MrzUiState() }

    fun onToggleReveal() = _state.update { it.copy(revealNumber = !it.revealNumber) }
}
