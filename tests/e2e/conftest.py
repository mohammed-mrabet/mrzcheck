"""Fixtures Appium : une session UiAutomator2 par test, capture d'écran en cas d'échec.

Variables d'environnement :
    APPIUM_URL  (défaut http://127.0.0.1:4723)
    APP_PATH    (défaut app/build/outputs/apk/debug/app-debug.apk)
"""

from __future__ import annotations

import os
from pathlib import Path

import pytest
from appium import webdriver
from appium.options.android import UiAutomator2Options

from pages.mrz_page import MrzPage

ROOT = Path(__file__).resolve().parents[2]
REPORTS = Path(__file__).resolve().parent / "reports"


@pytest.fixture
def driver():
    options = UiAutomator2Options()
    options.app = os.environ.get("APP_PATH", str(ROOT / "app/build/outputs/apk/debug/app-debug.apk"))
    options.app_package = "ma.mrabet.mrzcheck"
    options.app_activity = ".MainActivity"
    options.new_command_timeout = 120
    options.set_capability("appium:disableWindowAnimation", True)
    drv = webdriver.Remote(os.environ.get("APPIUM_URL", "http://127.0.0.1:4723"), options=options)
    drv.implicitly_wait(0)  # attentes explicites uniquement (voir MrzPage)
    yield drv
    drv.quit()


@pytest.fixture
def page(driver) -> MrzPage:
    return MrzPage(driver)


@pytest.hookimpl(hookwrapper=True)
def pytest_runtest_makereport(item, call):
    outcome = yield
    report = outcome.get_result()
    if report.when == "call" and report.failed and "driver" in item.fixturenames:
        REPORTS.mkdir(exist_ok=True)
        item.funcargs["driver"].get_screenshot_as_file(str(REPORTS / f"{item.name}.png"))
