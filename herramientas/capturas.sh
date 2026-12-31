#!/usr/bin/env bash
# Saca capturas de las pantallas reales de SHITARI, sin celu ni emulador.
# Uso (desde la carpeta del repo):
#   herramientas/capturas.sh inicio        una pantalla
#   herramientas/capturas.sh 'ajustes*'    todas las que empiezan así
#   herramientas/capturas.sh               todas
#   herramientas/capturas.sh --lista       muestra los nombres
# Los PNG (1080 x 2340, S25 Ultra) quedan en capturas/
set -e
cd "$(dirname "$0")/.."
pruebas=app/app/src/test/java/de/mm20/launcher2/pruebas/Capturas.kt
if [ "$1" = "--lista" ]; then
    grep -A1 '@Test' "$pruebas" | sed -n 's/.*fun \([A-Za-z0-9]*\)().*/\1/p'
    exit 0
fi
source herramientas/preparar-nube.sh >/dev/null
filtros=()
[ $# -eq 0 ] && set -- 'inicio*' widgets cajon busqueda lista 'ajustes*'
for n in "$@"; do filtros+=(--tests "de.mm20.launcher2.pruebas.*.$n"); done
registro="$(mktemp)"
if ! ./gradlew :app:app:testDefaultDebugUnitTest "${filtros[@]}" --console=plain >"$registro" 2>&1; then
    grep -E '^e: |FAILED|error:|What went wrong|Exception' "$registro" | head -40
    echo "Falló. Detalle completo en $registro y en app/app/build/reports/tests/"
    exit 1
fi
find capturas -name '*.png' -mmin -30 | sort | sed 's/^/  /'
