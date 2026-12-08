package ma.mrabet.mrzcheck.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

@DisplayName("REQ-05 Chiffre de contrôle 7-3-1")
class CheckDigitTest {

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(
        // valeurs publiées dans les spécimens de l'OACI Doc 9303
        "L898902C3, 6",
        "740812, 2",
        "120415, 9",
        "ZE184226B<<<<<, 1",
        "D23145890, 7",
        "D23145890734, 9",
        // cas limites
        "<<<<<<<<<, 0",
        "000000, 0",
        "A, 0",
        "Z, 5",
    )
    fun `calcule le chiffre de contrôle publié par la norme`(data: String, expected: Int) {
        assertEquals(expected, CheckDigit.compute(data))
    }

    @Test
    fun `valeurs des caractères selon la norme`() {
        assertEquals(0, CheckDigit.valueOf('<'))
        assertEquals(9, CheckDigit.valueOf('9'))
        assertEquals(10, CheckDigit.valueOf('A'))
        assertEquals(35, CheckDigit.valueOf('Z'))
    }

    @Test
    fun `REQ-04 refuse un caractère hors alphabet`() {
        assertThrows(IllegalArgumentException::class.java) { CheckDigit.compute("AB#1") }
        assertThrows(IllegalArgumentException::class.java) { CheckDigit.compute("abc") }
    }
}
