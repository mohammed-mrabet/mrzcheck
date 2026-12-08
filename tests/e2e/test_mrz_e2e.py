"""Parcours de bout en bout sur l'APK installé, via Appium (UiAutomator2).

Chaque test porte l'exigence qu'il vérifie (marqueur req), reprise dans la matrice de
traçabilité. Les données sont fictives (spécimens OACI, pays « UTO »).
"""

import pytest

VALID, EXPIRED, INVALID = "Document valide", "Document expiré", "MRZ invalide"


@pytest.mark.smoke
@pytest.mark.req("REQ-14")
@pytest.mark.req("REQ-09")
def test_specimen_passeport_affiche_expire(page):
    # REQ-14 REQ-09
    assert page.choose_sample("passport").verify().status() == EXPIRED


@pytest.mark.smoke
@pytest.mark.req("REQ-01")
def test_carte_fictive_valide(page):
    # REQ-01
    assert page.choose_sample("id_card").verify().status() == VALID


@pytest.mark.req("REQ-06")
def test_chiffre_de_controle_faux(page):
    # REQ-06
    page.choose_sample("error").verify()
    assert page.status() == INVALID
    assert "attendu 5" in page.check_line("document_number")


@pytest.mark.req("REQ-03")
def test_saisie_clavier_en_minuscules_sur_une_ligne(page):
    # REQ-03
    mrz = "iduto z987654321<<<<<<<<<<<<<<<8802299m3401158uto<<<<<<<<<<<0haddad<<omar<<<<<<<<<<<<<<<<<<"
    assert page.enter_mrz(mrz).verify().status() == VALID


@pytest.mark.req("REQ-02")
def test_format_inconnu_explique(page):
    # REQ-02
    page.enter_mrz("ABC").verify()
    assert page.status() == INVALID
    assert "Format non reconnu" in page.first_issue()


@pytest.mark.req("REQ-11")
def test_numero_masque_puis_affiche(page):
    # REQ-11
    page.choose_sample("id_card").verify()
    assert page.document_number() == "Z9•••••32"
    assert page.toggle_reveal().document_number() == "Z98765432"


@pytest.mark.parametrize(
    ("mrz", "expected"),
    [
        ("P<UTOMARTIN<<SARA<<<<<<<<<<<<<<<<<<<<<<<<<<<\nX123456785UTO9503146F3401011<<<<<<<<<<<<<<<4", VALID),
        ("P<UTOMARTIN<<SARA<<<<<<<<<<<<<<<<<<<<<<<<<<<\nX123456785UTO9503146F3401011<<<<<<<<<<<<<<<5", INVALID),
    ],
    ids=["passeport_fictif_valide", "composite_faux"],
)
@pytest.mark.req("REQ-05")
def test_controles_sur_saisie_clavier(page, mrz, expected):
    # REQ-05
    assert page.enter_mrz(mrz).verify().status() == expected
