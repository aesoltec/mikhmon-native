"""Extract reference strings from Mikhmon v7135 PHP without executing PHP.
Usage: python tools/generate_php_script_fixtures.py <Mikhmon source directory>
"""
import json
import re
import sys
from pathlib import Path

root = Path(sys.argv[1])
tag = sys.argv[2] if len(sys.argv) > 2 else ""
if tag not in ("", "V3", "V7112"):
    raise ValueError("Unsupported template tag")
lines = (root / "hotspot/adduserprofile.php").read_text(encoding="utf-8-sig").splitlines()

def expression(line):
    return line.split("=", 1)[1].rsplit(";", 1)[0].strip()

token = re.compile(r"""\s*('(?:\\.|[^'\\])*'|"[^"]*"|\$[A-Za-z_][A-Za-z_0-9]*|\.)""")

def evaluate(expr, variables):
    pos = 0
    result = []
    while pos < len(expr):
        match = token.match(expr, pos)
        if not match:
            raise ValueError("Unsupported PHP expression at " + repr(expr[pos:pos+30]))
        value = match.group(1)
        pos = match.end()
        if value == ".":
            continue
        if value.startswith("'"):
            result.append(re.sub(r"\\([\\'])", r"\1", value[1:-1]))
        elif value.startswith('"'):
            result.append(value[1:-1])
        else:
            result.append(variables[value[1:]])
    return "".join(result)

out = Path("app/src/test/resources/php-scripts" + ("-" + tag if tag else ""))
out.mkdir(parents=True, exist_ok=True)
for lock in ("Enable", "Disable"):
    for mode in ("rem", "ntf", "remc", "ntfc", "0"):
        v = dict(name="Office", price="100", sprice="150", validity="1d",
                 expmode=mode, getlock=lock, lock="")
        if lock == "Enable":
            v["lock"] = evaluate(expression(lines[52]), v)
        v["record"] = evaluate(expression(lines[62]), v)
        if mode == "0":
            script = evaluate(expression(lines[80]), v)
        else:
            script = evaluate(expression(lines[64]), v)
            script += (v["record"] if mode in ("remc", "ntfc") else "") + v["lock"] + "}}"
        (out / ("login-" + mode + "-" + lock + ".txt")).write_text(script, encoding="utf-8")
for mode in ("remove", "set limit-uptime=1s"):
    script = evaluate(expression(lines[85]), dict(name="Office", mode=mode))
    suffix = "remove" if mode == "remove" else "notice"
    (out / ("monitor-" + suffix + ".txt")).write_text(script, encoding="utf-8")

# Generate Kotlin constants from the same PHP expressions.
v = dict(name="@@NAME@@", price="@@PRICE@@", sprice="@@SELLING@@",
         validity="@@VALIDITY@@", expmode="@@MODE@@", getlock="@@LOCKLABEL@@")
templates = {
    "BASE": evaluate(expression(lines[64]), v),
    "RECORD": evaluate(expression(lines[62]), v),
    "LOCK": evaluate(expression(lines[52]), v),
    "NO_EXPIRY": evaluate(expression(lines[80]), dict(v, lock="@@LOCK@@")),
    "MONITOR": evaluate(expression(lines[85]), dict(v, mode="@@ACTION@@")),
}
target = Path("app/src/main/java/com/aesoltec/mikhmon/core/scripts/PhpScriptTemplates" + tag + ".kt")
target.parent.mkdir(parents=True, exist_ok=True)
quote = '"' * 3
content = "package com.aesoltec.mikhmon.core.scripts\n\n// Generated from Mikhmon " + (tag or "v7135") + " adduserprofile.php.\ninternal object PhpScriptTemplates" + tag + " {\n"
for key, value in templates.items():
    content += "    val " + key + " = " + quote + value.replace("$", "«") + quote + ".replace('«', '$')\n"
content += "}\n"
target.write_text(content, encoding="utf-8")
