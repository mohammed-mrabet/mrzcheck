"""Oracle de test indépendant pour MrzCheck (OACI Doc 9303).

Implémentation volontairement minimale et écrite séparément du code Kotlin : elle sert à
fabriquer des MRZ fictives et à calculer les résultats attendus. Les tests Kotlin lisent ces
cas dans core/src/test/resources/mrz_cases.csv (tests différentiels : deux implémentations
indépendantes doivent donner le même verdict).

    python tools/mrz_oracle.py            # régénère le fichier de cas
    python tools/mrz_oracle.py --check    # vérifie que le fichier est à jour (CI)
"""

from __future__ import annotations

import csv
import io
import sys
from datetime import date
from pathlib import Path

OUT = Path(__file__).resolve().parents[1] / "core/src/test/resources/mrz_cases.csv"
TODAY = date(2026, 12, 8)  # date fixe : les tests ne dépendent pas du jour d'exécution


def value(c: str) -> int:
    if c.isdigit():
        return int(c)
    if "A" <= c <= "Z":
        return ord(c) - ord("A") + 10
    if c == "<":
        return 0
    raise ValueError(c)


def check(s: str) -> str:
    return str(sum(value(c) * (7, 3, 1)[i % 3] for i, c in enumerate(s)) % 10)


def pad(s: str, n: int) -> str:
    assert len(s) <= n, (s, n)
    return s + "<" * (n - len(s))


def td3(doc_type, state, surname, given, number, nationality, birth, sex, expiry, personal=""):
    l1 = pad(f"{doc_type:<2}".replace(" ", "<") + state + surname + "<<" + given.replace(" ", "<"), 44)
    num = pad(number, 9)
    pers = pad(personal, 14)
    pers_cd = "<" if personal == "" else check(pers)
    body = num + check(num) + nationality + birth + check(birth) + sex + expiry + check(expiry) + pers + pers_cd
    comp = check(body[0:10] + body[13:20] + body[21:43])
    return [l1, body + comp]


def td1(doc_type, state, number, birth, sex, expiry, nationality, surname, given, opt1="", opt2=""):
    if len(number) <= 9:
        l1 = pad(f"{doc_type:<2}".replace(" ", "<") + state + pad(number, 9) + check(pad(number, 9)) + opt1, 30)
    else:  # numéro long : 9 premiers caractères, '<' à la place du chiffre, suite + chiffre dans opt1
        head, tail = number[:9], number[9:]
        l1 = pad(f"{doc_type:<2}".replace(" ", "<") + state + head + "<" + tail + check(number), 30)
    l2 = birth + check(birth) + sex + expiry + check(expiry) + nationality + pad(opt2, 11)
    comp = check(l1[5:30] + l2[0:7] + l2[8:15] + l2[18:29])
    l3 = pad(surname + "<<" + given.replace(" ", "<"), 30)
    return [l1, l2 + comp, l3]


def replace(s: str, i: int, c: str) -> str:
    return s[:i] + c + s[i + 1:]


def cases():
    # 1. spécimens de la norme OACI (expirés en 2012)
    yield "icao_td3_specimen", ["P<UTOERIKSSON<<ANNA<MARIA<<<<<<<<<<<<<<<<<<<",
                                "L898902C36UTO7408122F1204159ZE184226B<<<<<10"], "EXPIRED", ""
    yield "icao_td1_specimen", ["I<UTOD231458907<<<<<<<<<<<<<<<", "7408122F1204159UTO<<<<<<<<<<<6",
                                "ERIKSSON<<ANNA<MARIA<<<<<<<<<<"], "EXPIRED", ""
    # 2. MRZ fictives valides (pays fictif UTO, expiration future)
    yield "td3_valid", td3("P", "UTO", "MARTIN", "SARA", "X12345678", "UTO", "950314", "F", "340101"), "VALID", ""
    yield "td3_valid_personal", td3("P", "UTO", "BENALI", "YOUSSEF", "AB1234567", "UTO", "011231", "M", "330630",
                                    "UTO123456789"), "VALID", ""
    yield "td1_valid", td1("ID", "UTO", "Z98765432", "880229", "M", "340115", "UTO", "HADDAD", "OMAR"), "VALID", ""
    yield "td1_valid_sex_x", td1("I", "UTO", "K00000001", "000101", "X", "350101", "UTO", "LEE", "SAM"), "VALID", ""
    yield "td1_long_number", td1("I", "UTO", "D23145890734", "740812", "F", "340415", "UTO", "ERIKSSON",
                                 "ANNA MARIA"), "VALID", ""
    # 3. erreurs de chiffre de contrôle
    v = td3("P", "UTO", "MARTIN", "SARA", "X12345678", "UTO", "950314", "F", "340101")
    yield "td3_bad_number_cd", [v[0], replace(v[1], 9, str((int(v[1][9]) + 1) % 10))], "INVALID", \
        "CHECK_DIGIT_MISMATCH:DOCUMENT_NUMBER CHECK_DIGIT_MISMATCH:COMPOSITE"
    yield "td3_bad_composite", [v[0], replace(v[1], 43, str((int(v[1][43]) + 1) % 10))], "INVALID", \
        "CHECK_DIGIT_MISMATCH:COMPOSITE"
    t = td1("ID", "UTO", "Z98765432", "880229", "M", "340115", "UTO", "HADDAD", "OMAR")
    yield "td1_bad_birth_cd", [t[0], replace(t[1], 6, str((int(t[1][6]) + 1) % 10)), t[2]], "INVALID", \
        "CHECK_DIGIT_MISMATCH:BIRTH_DATE CHECK_DIGIT_MISMATCH:COMPOSITE"
    # 4. dates impossibles avec chiffres de contrôle cohérents
    yield "td3_invalid_birth_date", td3("P", "UTO", "MARTIN", "SARA", "X12345678", "UTO", "951314", "F",
                                        "340101"), "INVALID", "INVALID_DATE:BIRTH_DATE"
    yield "td1_feb_30_expiry", td1("ID", "UTO", "Z98765432", "880228", "M", "340230", "UTO", "HADDAD",
                                   "OMAR"), "INVALID", "INVALID_DATE:EXPIRY_DATE"
    # 5. caractère interdit, formats inconnus
    yield "td3_invalid_char", [v[0], replace(v[1], 11, "#")], "INVALID", "INVALID_CHARACTER"
    yield "unknown_two_short_lines", ["P<UTOMARTIN<<SARA", "X12345678"], "INVALID", "UNKNOWN_FORMAT"
    yield "unknown_single_line", ["ABC"], "INVALID", "UNKNOWN_FORMAT"
    # 6. correction OCR signalée (O à la place de 0 dans une date)
    yield "td3_ocr_O_in_birth", [v[0], v[1][:13] + v[1][13:19].replace("0", "O") + v[1][19:]], "VALID", \
        "OCR_CORRECTION"


def render() -> str:
    buf = io.StringIO()
    w = csv.writer(buf, lineterminator="\n")
    w.writerow(["id", "lines", "today", "status", "codes"])
    for cid, lines, status, codes in cases():
        w.writerow([cid, "|".join(lines), TODAY.isoformat(), status, codes])
    return buf.getvalue()


if __name__ == "__main__":
    text = render()
    if "--check" in sys.argv:
        if not OUT.is_file() or OUT.read_text(encoding="utf-8") != text:
            sys.exit("mrz_cases.csv n'est pas à jour : lancer python tools/mrz_oracle.py")
        print("mrz_cases.csv à jour")
    else:
        OUT.write_text(text, encoding="utf-8")
        print(f"{text.count(chr(10)) - 1} cas écrits dans {OUT}")
