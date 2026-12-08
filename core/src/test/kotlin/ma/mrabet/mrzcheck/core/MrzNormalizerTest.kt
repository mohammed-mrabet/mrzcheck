package ma.mrabet.mrzcheck.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("REQ-03 Normalisation de la saisie")
class MrzNormalizerTest {

    private val l1 = "P<UTOERIKSSON<<ANNA<MARIA<<<<<<<<<<<<<<<<<<<"
    private val l2 = "L898902C36UTO7408122F1204159ZE184226B<<<<<10"

    @Test
    fun `met en majuscules et retire les espaces`() {
        val raw = "p<uto eriksson<<anna<maria<<<<<<<<<<<<<<<<<<<\n l898902c36uto7408122f1204159ze184226b<<<<<10 "
        assertEquals(listOf(l1, l2), MrzNormalizer.normalize(raw))
    }

    @Test
    fun `accepte les fins de ligne Windows et ignore les lignes vides`() {
        assertEquals(listOf(l1, l2), MrzNormalizer.normalize("\r\n$l1\r\n\r\n$l2\r\n"))
    }

    @Test
    fun `découpe une MRZ TD3 collée sur une seule ligne`() {
        assertEquals(listOf(l1, l2), MrzNormalizer.normalize(l1 + l2))
    }

    @Test
    fun `découpe une MRZ TD1 collée sur une seule ligne`() {
        val td1 = listOf("I<UTOD231458907<<<<<<<<<<<<<<<", "7408122F1204159UTO<<<<<<<<<<<6", "ERIKSSON<<ANNA<MARIA<<<<<<<<<<")
        assertEquals(td1, MrzNormalizer.normalize(td1.joinToString("")))
    }

    @Test
    fun `laisse une ligne de longueur inconnue telle quelle`() {
        assertEquals(listOf("ABC"), MrzNormalizer.normalize("abc"))
    }
}
