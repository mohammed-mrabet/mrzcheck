package ma.mrabet.mrzcheck

import java.time.LocalDate
import ma.mrabet.mrzcheck.core.Status
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Logique de l'écran, sans émulateur : date du jour fixée pour des résultats déterministes. */
class MrzViewModelTest {

    private fun viewModel() = MrzViewModel(today = { LocalDate.of(2026, 12, 8) })

    @Test
    fun `REQ-14 chaque exemple donne le statut attendu`() {
        val expected = mapOf(
            Sample.PASSPORT_SPECIMEN to Status.EXPIRED,
            Sample.ID_CARD_VALID to Status.VALID,
            Sample.WRONG_CHECK_DIGIT to Status.INVALID,
        )
        expected.forEach { (sample, status) ->
            val vm = viewModel()
            vm.onSample(sample)
            vm.onVerify()
            assertEquals(sample.name, status, vm.state.value.report?.status)
        }
    }

    @Test
    fun `modifier la saisie efface le résultat précédent`() {
        val vm = viewModel()
        vm.onSample(Sample.ID_CARD_VALID)
        vm.onVerify()
        vm.onInputChange("autre chose")
        assertNull(vm.state.value.report)
    }

    @Test
    fun `REQ-11 le numéro est masqué par défaut et après chaque nouvelle vérification`() {
        val vm = viewModel()
        vm.onSample(Sample.ID_CARD_VALID)
        vm.onVerify()
        assertFalse(vm.state.value.revealNumber)
        vm.onToggleReveal()
        assertTrue(vm.state.value.revealNumber)
        vm.onVerify()
        assertFalse(vm.state.value.revealNumber)
    }

    @Test
    fun `effacer remet l'écran à zéro`() {
        val vm = viewModel()
        vm.onSample(Sample.PASSPORT_SPECIMEN)
        vm.onVerify()
        vm.onClear()
        assertEquals(MrzUiState(), vm.state.value)
    }
}
