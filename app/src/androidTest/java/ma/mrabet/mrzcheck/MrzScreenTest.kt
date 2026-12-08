package ma.mrabet.mrzcheck

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import ma.mrabet.mrzcheck.core.CheckedField
import ma.mrabet.mrzcheck.core.Status
import ma.mrabet.mrzcheck.ui.Tags
import ma.mrabet.mrzcheck.ui.label
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Tests d'interface Compose, exécutés sur émulateur (connectedDebugAndroidTest). */
@RunWith(AndroidJUnit4::class)
class MrzScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun click(tag: String) = rule.onNodeWithTag(tag).performScrollTo().performClick()

    private fun status() = rule.onNodeWithTag(Tags.STATUS).performScrollTo()

    @Test
    fun req14_req09_specimenPasseportExpire() {
        click(Tags.sample(Sample.PASSPORT_SPECIMEN))
        click(Tags.VERIFY)
        status().assertTextEquals(Status.EXPIRED.label())
        rule.onNodeWithTag(Tags.SURNAME).performScrollTo().assertTextEquals("ERIKSSON")
    }

    @Test
    fun req01_carteValide() {
        click(Tags.sample(Sample.ID_CARD_VALID))
        click(Tags.VERIFY)
        status().assertTextEquals(Status.VALID.label())
    }

    @Test
    fun req06_chiffreFauxSignaleAvecLeChamp() {
        click(Tags.sample(Sample.WRONG_CHECK_DIGIT))
        click(Tags.VERIFY)
        status().assertTextEquals(Status.INVALID.label())
        rule.onNodeWithTag(Tags.check(CheckedField.DOCUMENT_NUMBER)).performScrollTo()
            .assertTextContains("attendu 5", substring = true)
    }

    @Test
    fun req03_saisieManuelleEnMinusculesSurUneLigne() {
        rule.onNodeWithTag(Tags.INPUT).performScrollTo().performTextReplacement(
            "iduto z987654321<<<<<<<<<<<<<<<8802299m3401158uto<<<<<<<<<<<0haddad<<omar<<<<<<<<<<<<<<<<<<",
        )
        click(Tags.VERIFY)
        status().assertTextEquals(Status.VALID.label())
    }

    @Test
    fun req02_formatInconnu() {
        rule.onNodeWithTag(Tags.INPUT).performScrollTo().performTextReplacement("P<UTO\nABC")
        click(Tags.VERIFY)
        status().assertTextEquals(Status.INVALID.label())
        rule.onNodeWithTag(Tags.issue(0)).performScrollTo().assertTextContains("Format non reconnu", substring = true)
    }

    @Test
    fun req11_numeroMasquepuisAffiche() {
        click(Tags.sample(Sample.ID_CARD_VALID))
        click(Tags.VERIFY)
        rule.onNodeWithTag(Tags.DOCUMENT_NUMBER).performScrollTo().assertTextEquals("Z9•••••32")
        click(Tags.REVEAL)
        rule.onNodeWithTag(Tags.DOCUMENT_NUMBER).performScrollTo().assertTextEquals("Z98765432")
    }

    @Test
    fun boutonVerifierDesactiveSansSaisie() {
        rule.onNodeWithTag(Tags.VERIFY).performScrollTo().assertIsNotEnabled()
    }
}
