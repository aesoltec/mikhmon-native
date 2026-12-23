#!/usr/bin/env python3
"""Convertit les fichiers de langue PHP de Mikhmon en JSON pour l'application Android.

Usage: python tools/convert_langs.py [dossier_source_php] [dossier_sortie_res_raw] [codes]
  codes: liste séparée par des virgules (ex. tr) pour ne convertir que certaines langues.
Par défaut: ../Mikhmon v7135/lang et app/src/main/res/raw.

Le parseur évalue le sous-ensemble PHP utilisé par Mikhmon : affectations
`$_cle = "texte";`, chaînes simples/doubles, concaténations avec `.` et
variables `$_autre` (les chaînes d'aide multi-lignes en dépendent).
"""
import io
import json
import os
import re
import sys

DEFAULT_SRC = os.path.join(os.path.dirname(__file__), "..", "..", "Mikhmon v7135", "lang")
DEFAULT_OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "raw")

ASSIGN = re.compile(r"^\s*\$(\w+)\s*=\s*(.*)$")

ESCAPES = {
    "n": "\n", "r": "\r", "t": "\t", "v": "\v", "f": "\f",
    "\\": "\\", '"': '"', "$": "$",
}


def php_unescape(value: str) -> str:
    out = []
    i = 0
    while i < len(value):
        ch = value[i]
        if ch == "\\" and i + 1 < len(value):
            nxt = value[i + 1]
            out.append(ESCAPES.get(nxt, "\\" + nxt))
            i += 2
        else:
            out.append(ch)
            i += 1
    return "".join(out)


def interpolate(value: str, env: dict) -> str:
    return re.sub(r"\$(\w+)", lambda m: env.get(m.group(1), ""), value)


def statement_complete(text: str) -> bool:
    """Vrai si le point-virgule final est hors chaîne."""
    quote = None
    escaped = False
    for ch in text:
        if quote:
            if escaped:
                escaped = False
            elif ch == "\\":
                escaped = True
            elif ch == quote:
                quote = None
        elif ch in "'\"":
            quote = ch
    stripped = text.rstrip()
    return quote is None and stripped.endswith(";")


def eval_expr(expr: str, env: dict) -> str:
    out = []
    i = 0
    while i < len(expr):
        ch = expr[i]
        if ch == "'":
            i += 1
            buf = []
            while i < len(expr):
                c = expr[i]
                if c == "\\" and i + 1 < len(expr):
                    nxt = expr[i + 1]
                    buf.append(nxt if nxt in ("'", "\\") else "\\" + nxt)
                    i += 2
                    continue
                if c == "'":
                    i += 1
                    break
                buf.append(c)
                i += 1
            out.append("".join(buf))
        elif ch == '"':
            i += 1
            buf = []
            while i < len(expr):
                c = expr[i]
                if c == "\\" and i + 1 < len(expr):
                    buf.append(c + expr[i + 1])
                    i += 2
                    continue
                if c == '"':
                    i += 1
                    break
                buf.append(c)
                i += 1
            out.append(interpolate(php_unescape("".join(buf)), env))
        elif ch == "$":
            match = re.match(r"\$(\w+)", expr[i:])
            if match:
                out.append(env.get(match.group(1), ""))
                i += match.end()
            else:
                i += 1
        else:
            i += 1
    return "".join(out)


def convert(path: str) -> dict:
    text = io.open(path, encoding="utf-8", errors="replace").read()
    lines = text.splitlines()
    result = {}
    i = 0
    while i < len(lines):
        match = ASSIGN.match(lines[i])
        if not match:
            i += 1
            continue
        key, statement = match.group(1), match.group(2)
        while not statement_complete(statement) and i + 1 < len(lines):
            i += 1
            statement += "\n" + lines[i]
        result[key] = eval_expr(statement, result)
        i += 1
    return result


def main() -> int:
    src = sys.argv[1] if len(sys.argv) > 1 else DEFAULT_SRC
    out = sys.argv[2] if len(sys.argv) > 2 else DEFAULT_OUT
    only = set(sys.argv[3].split(",")) if len(sys.argv) > 3 else None
    os.makedirs(out, exist_ok=True)
    converted = 0
    for name in sorted(os.listdir(src)):
        if not name.endswith(".php") or name == "isocodelang.php":
            continue
        code = name[:-4]
        if only is not None and code not in only:
            continue
        data = convert(os.path.join(src, name))
        target = os.path.join(out, f"lang_{code}.json")
        with io.open(target, "w", encoding="utf-8") as handle:
            json.dump(data, handle, ensure_ascii=False, indent=1, sort_keys=True)
        print(f"{code}: {len(data)} chaînes -> {target}")
        converted += 1
    return 0 if converted else 1


if __name__ == "__main__":
    raise SystemExit(main())
