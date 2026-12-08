"""Matrice de traçabilité exigences -> tests.

Lit les identifiants REQ-xx de docs/REQUIREMENTS.md, cherche leurs mentions dans les quatre
niveaux de tests (REQ-05 dans un nom ou un commentaire, req05_ dans un nom de méthode
Android), écrit docs/TRACEABILITY.md et échoue si une exigence n'est vérifiée par aucun test.

    python scripts/traceability.py
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
LEVELS = {
    "Unitaire (cœur)": ROOT / "core/src/test",
    "Unitaire (app)": ROOT / "app/src/test",
    "UI Compose (émulateur)": ROOT / "app/src/androidTest",
    "Bout en bout (Appium)": ROOT / "tests/e2e",
}
PATTERN = re.compile(r"(?<![A-Za-z])[Rr][Ee][Qq]-?(\d{2})")


def requirements() -> dict[str, str]:
    reqs = {}
    for line in (ROOT / "docs/REQUIREMENTS.md").read_text(encoding="utf-8").splitlines():
        m = re.match(r"\|\s*(REQ-\d{2})\s*\|\s*(.+?)\s*\|", line)
        if m:
            reqs[m.group(1)] = m.group(2)
    return reqs


def coverage() -> dict[str, dict[str, set[str]]]:
    found: dict[str, dict[str, set[str]]] = {}
    for level, folder in LEVELS.items():
        for f in sorted(folder.rglob("*")):
            if f.suffix not in {".kt", ".py"}:
                continue
            for num in PATTERN.findall(f.read_text(encoding="utf-8")):
                found.setdefault(f"REQ-{num}", {}).setdefault(level, set()).add(f.stem)
    return found


def main() -> int:
    reqs, cov = requirements(), coverage()
    head = "| Exigence | " + " | ".join(LEVELS) + " |"
    rows = [head, "|" + "---|" * (len(LEVELS) + 1)]
    missing = []
    for rid, text in reqs.items():
        levels = cov.get(rid, {})
        if not levels:
            missing.append(rid)
        cells = [", ".join(sorted(levels[lv])) if lv in levels else "–" for lv in LEVELS]
        short = text if len(text) <= 70 else text[:67] + "…"
        rows.append(f"| **{rid}** {short} | " + " | ".join(cells) + " |")
    covered = len(reqs) - len(missing)
    out = [
        "# Matrice de traçabilité",
        "",
        "Fichier généré par `python scripts/traceability.py` (lancé en CI) : ne pas modifier à la main.",
        "",
        f"**{covered} exigences sur {len(reqs)}** vérifiées par au moins un test.",
        "",
        *rows,
        "",
    ]
    (ROOT / "docs/TRACEABILITY.md").write_text("\n".join(out), encoding="utf-8")
    print(f"{covered}/{len(reqs)} exigences couvertes")
    if missing:
        print("Exigences sans test : " + ", ".join(missing))
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
