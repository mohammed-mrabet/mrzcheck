"""Page Object de l'écran principal.

Les éléments sont trouvés par leur resource-id, issu des testTag Compose
(`testTagsAsResourceId = true`) : les tests ne dépendent ni des textes ni de la mise en page.
"""

from __future__ import annotations

from appium.webdriver.common.appiumby import AppiumBy
from selenium.common.exceptions import TimeoutException
from selenium.webdriver.support import expected_conditions as ec
from selenium.webdriver.support.ui import WebDriverWait

SAMPLES = {
    "passport": "sample_passport_specimen",
    "id_card": "sample_id_card_valid",
    "error": "sample_wrong_check_digit",
}


class MrzPage:
    TIMEOUT = 15

    def __init__(self, driver):
        self.driver = driver
        self.wait = WebDriverWait(driver, self.TIMEOUT)

    # --- localisation -----------------------------------------------------------------------

    @staticmethod
    def _scrolled(resource_id: str):
        # UiScrollable fait défiler l'écran jusqu'à l'élément quand il est hors de vue.
        return AppiumBy.ANDROID_UIAUTOMATOR, (
            "new UiScrollable(new UiSelector().scrollable(true))"
            f'.scrollIntoView(new UiSelector().resourceId("{resource_id}"))'
        )

    @staticmethod
    def _plain(resource_id: str):
        return AppiumBy.ANDROID_UIAUTOMATOR, f'new UiSelector().resourceId("{resource_id}")'

    def _find(self, resource_id: str):
        # L'écran ne défile que si son contenu dépasse : on tente d'abord le défilement,
        # puis la recherche simple quand aucune zone défilante n'existe.
        try:
            return WebDriverWait(self.driver, 4).until(ec.presence_of_element_located(self._scrolled(resource_id)))
        except TimeoutException:
            return self.wait.until(ec.presence_of_element_located(self._plain(resource_id)))

    # --- actions ----------------------------------------------------------------------------

    def choose_sample(self, name: str) -> "MrzPage":
        self._find(SAMPLES[name]).click()
        return self

    def enter_mrz(self, text: str) -> "MrzPage":
        field = self._find("mrz_input")
        field.clear()
        field.send_keys(text)
        return self

    def verify(self) -> "MrzPage":
        self._find("verify_button").click()
        return self

    def toggle_reveal(self) -> "MrzPage":
        self._find("reveal_toggle").click()
        return self

    # --- lecture ----------------------------------------------------------------------------

    def status(self) -> str:
        return self._find("result_status").text

    def document_number(self) -> str:
        return self._find("field_document_number").text

    def check_line(self, field: str) -> str:
        return self._find(f"check_{field}").text

    def first_issue(self) -> str:
        return self._find("issue_0").text

    def verify_enabled(self) -> bool:
        return self._find("verify_button").is_enabled()
