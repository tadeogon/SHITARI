#!/usr/bin/env python3
"""Baja el registro de una corrida de "Probar en emulador" y separa las capturas.
Uso: bajar.py [id-de-la-corrida]   (sin id: la última). Deja todo en capturas/emulador/"""
import base64, json, pathlib, re, subprocess, sys
R = "repos/tadeogon/shitari"
gh = lambda *a: subprocess.run(["gh", "api", *a], capture_output=True, check=True).stdout
rid = sys.argv[1] if len(sys.argv) > 1 else str(json.loads(gh(
    f"{R}/actions/workflows/probar-emulador.yml/runs?per_page=1"))["workflow_runs"][0]["id"])
d = pathlib.Path("capturas/emulador"); d.mkdir(parents=True, exist_ok=True)
texto = []
for j in json.loads(gh(f"{R}/actions/runs/{rid}/jobs"))["jobs"]:
    texto.append(f"@@ {j['name']}: {j['status']} {j['conclusion'] or ''}")
    if j["status"] != "completed":
        continue
    for l in gh(f"{R}/actions/jobs/{j['id']}/logs").decode("utf8", "replace").splitlines():
        l = re.sub(r"^\S+Z ", "", l)
        if l.startswith("@@FOTO "):
            _, n, b = l.split(" ", 2)
            (d / f"{n}.jpg").write_bytes(base64.b64decode(b))
            l = f"@@FOTO {n}"
        texto.append(l)
(d / "registro.txt").write_text("\n".join(texto))
print("\n".join(l for l in texto if l.startswith("@@") or l.startswith("- ") or l.startswith("!!")))
