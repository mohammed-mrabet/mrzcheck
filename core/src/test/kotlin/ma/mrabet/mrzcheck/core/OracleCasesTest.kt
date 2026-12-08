package ma.mrabet.mrzcheck.core

import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource

/**
 * Tests différentiels : les cas de core/src/test/resources/mrz_cases.csv sont produits par
 * tools/mrz_oracle.py, une implémentation indépendante écrite en Python. Les deux
 * implémentations doivent rendre le même statut et les mêmes constats.
 *
 * Couvre REQ-01, REQ-02, REQ-04, REQ-05, REQ-06, REQ-08, REQ-09, REQ-10 et REQ-13.
 */
@DisplayName("Cas générés par l'oracle Python")
class OracleCasesTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    fun `même verdict que l'oracle`(id: String, lines: String, today: String, status: String, codes: String) {
        val report = MrzValidator().validate(lines.replace('|', '\n'), LocalDate.parse(today))
        assertEquals(Status.valueOf(status), report.status, "statut de $id : ${report.issues}")
        val expected = codes.split(' ').filter { it.isNotBlank() }.toSortedSet()
        val actual = report.issues.map { it.key }.toSortedSet()
        assertEquals(expected, actual, "constats de $id")
    }

    companion object {
        @JvmStatic
        fun cases(): List<Arguments> {
            val text = OracleCasesTest::class.java.getResource("/mrz_cases.csv")!!.readText()
            return text.lines().drop(1).filter { it.isNotBlank() }.map { row ->
                val c = row.split(',')
                Arguments.of(c[0], c[1], c[2], c[3], c.getOrElse(4) { "" })
            }
        }
    }
}
