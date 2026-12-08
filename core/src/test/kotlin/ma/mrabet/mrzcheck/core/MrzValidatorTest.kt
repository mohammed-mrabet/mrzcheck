package ma.mrabet.mrzcheck.core

import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Tests ciblés : chaque test vérifie une exigence précise sur un exemple lisible. */
class MrzValidatorTest {

    private val validator = MrzValidator()
    private val today = LocalDate.of(2026, 12, 8)

    private val td3 = "P<UTOERIKSSON<<ANNA<MARIA<<<<<<<<<<<<<<<<<<<\nL898902C36UTO7408122F1204159ZE184226B<<<<<10"
    private val td1 = "I<UTOD231458907<<<<<<<<<<<<<<<\n7408122F1204159UTO<<<<<<<<<<<6\nERIKSSON<<ANNA<MARIA<<<<<<<<<<"

    @Test
    fun `REQ-01 REQ-07 lit le spécimen de passeport TD3`() {
        val report = validator.validate(td3, today)
        assertNotNull(report.data)
        val data = report.data!!
        assertEquals(MrzFormat.TD3, data.format)
        assertEquals("P", data.documentType)
        assertEquals("UTO", data.issuingState)
        assertEquals("ERIKSSON", data.surname)
        assertEquals("ANNA MARIA", data.givenNames)
        assertEquals("L898902C3", data.documentNumber)
        assertEquals("UTO", data.nationality)
        assertEquals(LocalDate.of(1974, 8, 12), data.birthDate)
        assertEquals(Sex.FEMALE, data.sex)
        assertEquals(LocalDate.of(2012, 4, 15), data.expiryDate)
        assertEquals("ZE184226B", data.optionalData)
        assertEquals(5, report.checks.size)
        assertTrue(report.checks.all { it.ok })
    }

    @Test
    fun `REQ-01 REQ-07 lit le spécimen de carte TD1`() {
        val data = validator.validate(td1, today).data!!
        assertEquals(MrzFormat.TD1, data.format)
        assertEquals("I", data.documentType)
        assertEquals("D23145890", data.documentNumber)
        assertEquals("ERIKSSON", data.surname)
        assertEquals(LocalDate.of(1974, 8, 12), data.birthDate)
    }

    @Test
    fun `REQ-09 un document correct mais expiré a le statut EXPIRED, pas INVALID`() {
        assertEquals(Status.EXPIRED, validator.validate(td3, today).status)
        assertEquals(Status.VALID, validator.validate(td3, LocalDate.of(2010, 1, 1)).status)
    }

    @Test
    fun `REQ-09 le jour même de l'expiration, le document est encore valide`() {
        assertEquals(Status.VALID, validator.validate(td3, LocalDate.of(2012, 4, 15)).status)
        assertEquals(Status.EXPIRED, validator.validate(td3, LocalDate.of(2012, 4, 16)).status)
    }

    @Test
    fun `REQ-06 nomme le champ, le chiffre attendu et le chiffre lu`() {
        val bad = td3.replace("L898902C36", "L898902C35")
        val report = validator.validate(bad, today)
        assertEquals(Status.INVALID, report.status)
        val issue = report.errors.first { it.field == CheckedField.DOCUMENT_NUMBER }
        assertEquals(IssueCode.CHECK_DIGIT_MISMATCH, issue.code)
        assertTrue("attendu 6" in issue.message && "« 5 »" in issue.message, issue.message)
    }

    @Test
    fun `REQ-04 situe le caractère interdit et n'extrait aucune donnée`() {
        val report = validator.validate(td3.replace("ZE184", "ZE#84"), today)
        val issue = report.errors.single()
        assertEquals(IssueCode.INVALID_CHARACTER, issue.code)
        assertEquals(2, issue.line)
        assertEquals(31, issue.position)
        assertNull(report.data)
    }

    @Test
    fun `REQ-02 indique les longueurs lues quand le format est inconnu`() {
        val report = validator.validate("P<UTOERIKSSON\nL898902C3", today)
        val issue = report.errors.single()
        assertEquals(IssueCode.UNKNOWN_FORMAT, issue.code)
        assertTrue("13, 9" in issue.message, issue.message)
        assertEquals(IssueCode.UNKNOWN_FORMAT, validator.validate("", today).errors.single().code)
    }

    @Test
    fun `REQ-10 corrige un O en 0 dans une date et le signale`() {
        val report = validator.validate(td3.replace("7408122F", "74O8122F"), today)
        assertEquals(Status.EXPIRED, report.status)
        val warning = report.warnings.single()
        assertEquals(IssueCode.OCR_CORRECTION, warning.code)
        assertEquals(2, warning.line)
        assertEquals(16, warning.position)
        assertEquals(LocalDate.of(1974, 8, 12), report.data!!.birthDate)
    }

    @Test
    fun `REQ-10 ne corrige jamais le numéro du document, qui peut contenir des lettres`() {
        val report = validator.validate(td3, today)
        assertTrue(report.warnings.isEmpty())
        assertEquals("L898902C3", report.data!!.documentNumber)
    }

    @Test
    fun `REQ-08 refuse une date de naissance non numérique`() {
        val report = validator.validate(td3.replace("7408122F", "74081<2F"), today)
        assertEquals(Status.INVALID, report.status)
        assertTrue(report.errors.any { it.code == IssueCode.INVALID_DATE && it.field == CheckedField.BIRTH_DATE })
        assertNull(report.data!!.birthDate)
    }

    @Test
    fun `refuse un code sexe inconnu`() {
        val report = validator.validate(td3.replace("7408122F", "7408122Q"), today)
        assertTrue(report.errors.any { it.code == IssueCode.INVALID_SEX })
        assertFalse(report.status == Status.VALID)
    }

    @Test
    fun `REQ-11 masque le numéro du document`() {
        val data = validator.validate(td3, today).data!!
        assertEquals("L8•••••C3", data.maskedDocumentNumber)
        assertEquals(data.documentNumber.length, data.maskedDocumentNumber.length)
    }

    @Test
    fun `REQ-13 lit un numéro de carte de plus de 9 caractères`() {
        val long = "I<UTOD23145890<7349<<<<<<<<<<<\n7408122F1204159UTO<<<<<<<<<<<6\nERIKSSON<<ANNA<MARIA<<<<<<<<<<"
        val report = validator.validate(long, LocalDate.of(2010, 1, 1))
        assertEquals(Status.VALID, report.status)
        assertEquals("D23145890734", report.data!!.documentNumber)
    }

    @Test
    fun `une date de naissance future bascule au siècle précédent`() {
        val report = validator.validate(td3, LocalDate.of(1990, 1, 1))
        assertEquals(LocalDate.of(1974, 8, 12), report.data!!.birthDate)
    }
}
