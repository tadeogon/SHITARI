#!/usr/bin/env python3
"""Prueba SHITARI en un emulador de Android: gestos, cierres inesperados y fluidez.

Lo corre .github/workflows/probar-emulador.yml. Uso: probar.py fluidez|recorrido|mono
Los APK se buscan en /tmp/apk: antes.apk (con lo que se compara), debug.apk y personal.apk.
Todo sale por el registro: los números en texto y las capturas como JPEG en base64
(herramientas/emulador/bajar.py las separa).
"""
import base64, io, json, re, statistics, subprocess, sys, time

PAQ = "de.mm20.launcher2.tadeo"
INICIO = f"{PAQ}/de.mm20.launcher2.ui.launcher.LauncherActivity"
AJUSTES = f"{PAQ}/de.mm20.launcher2.ui.settings.SettingsActivity"
W, H = 1080, 2340
fallas = []


def sh(cmd, t=60, binario=False):
    try:
        r = subprocess.run(["adb", "shell" if not binario else "exec-out", cmd],
                           capture_output=True, timeout=t)
    except subprocess.TimeoutExpired:
        print(f"!! sin respuesta: {cmd}", flush=True)
        return b"" if binario else ""
    return r.stdout if binario else (r.stdout + r.stderr).decode("utf8", "replace").strip()


def foto(nombre):
    try:
        from PIL import Image
        im = Image.open(io.BytesIO(sh("screencap -p", binario=True))).convert("RGB")
        im.thumbnail((540, 1200))
        b = io.BytesIO()
        im.save(b, "JPEG", quality=72)
        print(f"@@FOTO {nombre} {base64.b64encode(b.getvalue()).decode()}", flush=True)
    except Exception as e:
        print(f"!! foto {nombre}: {e}", flush=True)


def pantalla():
    from PIL import Image
    return Image.open(io.BytesIO(sh("screencap -p", binario=True))).convert("L").resize((108, 234))


REFERENCIA = None


def marcar_inicio():
    """Guarda cómo se ve el inicio, para saber después si algo se abrió encima."""
    global REFERENCIA
    REFERENCIA = pantalla()


def abierto():
    """True si el centro de la pantalla ya no es el del inicio."""
    from PIL import ImageChops, ImageStat
    caja = (0, 55, 108, 150)
    return ImageStat.Stat(ImageChops.difference(pantalla().crop(caja), REFERENCIA.crop(caja))).mean[0] > 6


def revisar(donde):
    """Anota los cierres y congelamientos de la app desde la última vez."""
    log = sh("logcat -d -b crash,main,system -v brief")
    sh("logcat -c")
    lineas = log.splitlines()
    for i, l in enumerate(lineas):
        if "FATAL EXCEPTION" in l and any(PAQ in x for x in lineas[i:i + 4]):
            pila = "\n".join(lineas[i:i + 45])
            fallas.append((donde, pila))
            print(f"\n@@CIERRE en {donde}\n{pila}\n", flush=True)
        elif f"ANR in {PAQ}" in l:
            fallas.append((donde, l))
            print(f"\n@@CONGELADA en {donde}: " + "\n".join(lineas[i:i + 12]), flush=True)


def inicio():
    sh(f"am start -W -n {INICIO} -a android.intent.action.MAIN -c android.intent.category.HOME")
    time.sleep(1.2)


def deslizar(x1, y1, x2, y2, ms=220):
    sh(f"input swipe {x1} {y1} {x2} {y2} {ms}")


def abajo(ms=220): deslizar(540, 700, 540, 2000, ms)
# Hacia arriba va largo a propósito: el emulador manda muy pocos puntos del dedo y la app no
# llega a medir la velocidad (con puntos normales alcanza uno corto, ver Funciona.kt).
def arriba(ms=300): deslizar(540, 2150, 540, 250, ms)
def atras(): sh("input keyevent BACK"); time.sleep(.7)


def volver():
    """Con el teclado abierto, el primer "atrás" solo cierra el teclado."""
    atras(); atras()


def gestos(nombre, accion, veces=12):
    """Repite un gesto desde el inicio y cuenta cuántas veces abre lo que tiene que abrir."""
    mal = 0
    for i in range(veces):
        inicio()
        if abierto():
            print(f"!! {nombre} {i}: el inicio no estaba a la vista antes del gesto", flush=True)
            foto(f"gesto-{nombre}-{i}-antes")
        sh("logcat -c")
        accion()
        time.sleep(1.5)
        if not abierto():
            mal += 1
            log = sh("logcat -d -b events,main,system -v time | grep -iE 'wm_|input_|mm20|imms|InputDispatcher|Choreographer' | tail -40")
            print(f"!! {nombre} {i}: no abrió\n{log}", flush=True)
            foto(f"gesto-{nombre}-{i}")
        volver()
    print(f"@@GESTO {nombre}: abrió {veces - mal} de {veces}", flush=True)


def medir(nombre, accion, veces=10):
    """Mide los cuadros de [accion]. 'hilo' es el trabajo de la app en el hilo principal."""
    sh(f"dumpsys gfxinfo {PAQ} reset")
    hilo = []
    for _ in range(veces):
        accion()
        time.sleep(.5)
        # framestats guarda solo los últimos 120 cuadros: se lee en cada vuelta.
        s = sh(f"dumpsys gfxinfo {PAQ} framestats")
        for bloque in s.split("---PROFILEDATA---")[1::2]:
            filas = [f for f in bloque.strip().splitlines() if "," in f]
            if not filas:
                continue
            cab = filas[0].split(",")
            for f in filas[1:]:
                v = f.split(",")
                d = {c: int(x) for c, x in zip(cab, v) if x.strip().lstrip("-").isdigit()}
                if d.get("Flags", 0) & 1:
                    continue
                # Hasta que la app entrega el cuadro. Lo que sigue es espera de la placa de video,
                # que en el emulador es simulada y muy lenta.
                a, b = d.get("HandleInputStart"), d.get("SyncQueued")
                if a and b and 0 < b - a < 5e9:
                    hilo.append((d.get("IntendedVsync"), (b - a) / 1e6))
    unicos = [x for _, x in {k: (k, v) for k, v in hilo}.values()]
    if len(unicos) < 5:
        print(f"@@MEDIDA {nombre}: sin datos", flush=True)
        return
    unicos.sort()
    p = lambda q: unicos[min(len(unicos) - 1, int(len(unicos) * q))]
    pasan = 100 * sum(x > 8.3 for x in unicos) / len(unicos)
    print(f"@@MEDIDA {ETIQUETA} | {nombre} | cuadros {len(unicos)} | mitad {p(.5):.1f} ms | "
          f"90% {p(.9):.1f} ms | 99% {p(.99):.1f} ms | pasan 8,3 ms {pasan:.0f}%", flush=True)


def arranque(veces=6):
    t = []
    for _ in range(veces):
        # Al pararla, Android la vuelve a abrir solo (es el inicio): el tiempo sale del registro.
        sh("logcat -c")
        sh(f"am force-stop {PAQ}")
        time.sleep(4)
        m = re.search(r"Displayed " + re.escape(PAQ) + r"/\S+.*?: \+(?:(\d+)s)?(\d+)ms",
                      sh("logcat -d -b main,system -v brief"))
        if m:
            t.append(int(m[1] or 0) * 1000 + int(m[2]))
    if t:
        print(f"@@MEDIDA {ETIQUETA} | arranque en frío | mitad {statistics.median(t):.0f} ms | {t}", flush=True)


def preferencias(**cambios):
    """Cambia ajustes escribiendo el archivo de la app (el emulador tiene root)."""
    ruta = f"/data/data/{PAQ}/files/datastore/settings.json"
    sh(f"am force-stop {PAQ}")
    try:
        datos = json.loads(sh(f"cat {ruta}"))
    except ValueError:
        datos = {"schemaVersion": 6}  # recién instalada: todavía no guardó nada
    datos.update(cambios)
    b = base64.b64encode(json.dumps(datos).encode()).decode()
    sh(f"mkdir -p $(dirname {ruta}); echo {b} | base64 -d > {ruta}; "
       f"chown -R $(stat -c %u:%g /data/data/{PAQ}) /data/data/{PAQ}/files; restorecon -R /data/data/{PAQ}/files")
    inicio(); time.sleep(3)
    quedo = json.loads(sh(f"cat {ruta}") or "{}")
    for k, v in cambios.items():
        if quedo.get(k) != v:
            print(f"!! el ajuste {k} no quedó en {v}: {quedo.get(k)}", flush=True)


def instalar(apk):
    # Cada APK viene firmado por otra máquina: no se puede instalar uno encima del otro
    subprocess.run(["adb", "uninstall", PAQ], capture_output=True)
    r = subprocess.run(["adb", "install", "-r", "-g", apk], capture_output=True, text=True, timeout=300)
    print(r.stdout.strip(), r.stderr.strip(), flush=True)
    sh(f"cmd package compile -m speed-profile -f {PAQ}", 180)
    sh(f"cmd package set-home-activity {INICIO}")
    sh(f"cmd locale set-app-locales {PAQ} --locales es-AR")


def fluidez():
    arranque()
    inicio()
    sh("logcat -c")
    medir("abrir y cerrar cajón", lambda: (abajo(), time.sleep(.6), volver()))
    medir("abrir y cerrar widgets", lambda: (arriba(), time.sleep(.6), atras()))
    inicio(); abajo(); time.sleep(1); atras()  # el primer "atrás" cierra el teclado
    foto(f"{ETIQUETA}-cajon")
    medir("recorrer el cajón", lambda: (arriba(120), time.sleep(.5), deslizar(540, 700, 540, 1500, 200)), 8)
    medir("tocar buscar y volver", lambda: (sh("input tap 540 250"), time.sleep(.8), atras(), atras()), 8)
    inicio()
    preferencias(appDrawerStyle="niagara")
    inicio()
    medir("abrir y cerrar lista", lambda: (abajo(), time.sleep(.6), atras()))
    abajo(); time.sleep(1)
    foto(f"{ETIQUETA}-lista")
    medir("recorrer la lista", lambda: (arriba(120), time.sleep(.5), abajo(120)), 8)
    atras()
    preferencias(appDrawerStyle="kvaesitso")
    revisar("medición de fluidez")


def paso(nombre, *acciones, espera=1.0):
    for a in acciones:
        a()
        time.sleep(.35)
    time.sleep(espera)
    foto(nombre)
    revisar(nombre)


def recorrido():
    inicio()
    marcar_inicio()
    paso("inicio")
    gestos("bajar", abajo)
    gestos("bajar-corto", lambda: deslizar(540, 900, 540, 1700))
    gestos("subir", arriba)
    gestos("tocar-buscar", lambda: sh("input tap 540 250"))
    inicio()
    paso("cajon", abajo)
    paso("cajon-de-noche", lambda: sh("cmd uimode night yes"), espera=3)
    paso("cajon-de-dia", lambda: sh("cmd uimode night no"), espera=3)
    paso("busqueda", lambda: sh("input tap 540 250"), lambda: sh("input text cal"), espera=1.5)
    atras(); atras(); inicio()
    paso("widgets", arriba)
    atras()
    # Instalar y sacar una app con el cajón abierto
    abajo()
    for _ in range(3):
        sh("pm disable-user --user 0 com.android.settings"); time.sleep(.5)
        sh("pm enable com.android.settings"); time.sleep(.5)
    paso("cajon-app-reinstalada")
    paso("menu-de-app", lambda: sh("input swipe 170 900 170 900 900"), espera=1.5)
    atras(); atras(); inicio()
    paso("menu-de-inicio", lambda: sh("input swipe 540 1100 540 1100 900"), espera=1.5)
    atras(); inicio()
    # Girar y volver, y atrás a medio gesto
    sh("settings put system accelerometer_rotation 0")
    paso("apaisado", lambda: sh("settings put system user_rotation 1"), espera=3)
    paso("apaisado-cajon", lambda: deslizar(1100, 300, 1100, 900))
    sh("settings put system user_rotation 0"); time.sleep(2); inicio()
    # Letra grande
    paso("letra-grande", lambda: sh("settings put system font_scale 1.6"), espera=3)
    paso("letra-grande-cajon", abajo)
    sh("settings put system font_scale 1.0"); time.sleep(2); inicio()
    # Ajustes: recorrer el menú entero
    sh(f"am start -W -n {AJUSTES}"); time.sleep(1.5)
    paso("ajustes")
    for r in range(3):
        for y in (500, 800, 1100, 1400, 1700, 2000):
            sh(f"input tap 400 {y}"); time.sleep(.8)
            arriba(150); time.sleep(.3)
            revisar(f"ajustes, vuelta {r}, y={y}")
            sh(f"am start -W --activity-clear-top -n {AJUSTES}"); time.sleep(.5)
            for _ in range(r): arriba(300); time.sleep(.3)
    inicio()
    preferencias(appDrawerStyle="niagara")
    marcar_inicio()
    gestos("lista-bajar", abajo)
    preferencias(homeScreenWidgets=True)
    inicio()
    paso("lista-inicio")
    paso("lista", abajo)
    paso("lista-letra", lambda: deslizar(1000, 900, 1000, 1700, 1200))
    paso("lista-buscar", lambda: sh("input tap 400 560"), lambda: sh("input text cal"), espera=1.5)
    inicio()


def mono(semillas=(1, 2, 3), eventos=2500):
    for s in semillas:
        inicio()
        r = sh(f"monkey -p {PAQ} --throttle 60 -s {s} --pct-syskeys 0 --pct-anyevent 0 "
               f"--ignore-crashes --ignore-timeouts --ignore-security-exceptions {eventos}", 400)
        print(f"mono {s}:", r.splitlines()[-1] if r else "", flush=True)
        foto(f"mono-{s}")
        print(f"mono {s}: ajustes que cambió:", sh(f"cat /data/data/{PAQ}/files/datastore/settings.json")[:1500])
        revisar(f"mono semilla {s}")
        sh("cmd statusbar collapse"); atras()


subprocess.run(["adb", "root"], capture_output=True); time.sleep(3)
subprocess.run(["adb", "wait-for-device"])
for c in ("wm size 1080x2340", "wm density 450", "settings put global window_animation_scale 1",
          "settings put secure immersive_mode_confirmations confirmed", "cmd overlay enable com.android.internal.systemui.navbar.gestural",
          "settings put secure show_ime_with_hard_keyboard 1", "settings put system screen_off_timeout 1800000",
          "logcat -G 8M"):
    sh(c)
time.sleep(4)
que = sys.argv[1]
for ETIQUETA in ("antes", "debug", "personal") if que == "fluidez" else ("personal",):
    print(f"\n======== {ETIQUETA} ========", flush=True)
    instalar(f"/tmp/apk/{ETIQUETA}.apk")
    inicio(); time.sleep(4)
    if que == "fluidez":
        fluidez()
    elif que == "recorrido":
        recorrido()
    else:
        mono()
print(sh(f"dumpsys meminfo {PAQ}")[:2600])
print(f"\n@@RESUMEN {len(fallas)} fallas")
for d, p in fallas:
    print("-", d, "|", next((l for l in p.splitlines() if "Exception" in l or "Error" in l), p[:150])[:300])
