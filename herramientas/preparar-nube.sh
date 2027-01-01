#!/usr/bin/env bash
# Deja lista una PC con Linux (o la nube de Claude) para compilar SHITARI y sacar capturas.
# Uso:  source herramientas/preparar-nube.sh
#
# Baja el SDK de Android a /opt/android-sdk (o a $ANDROID_HOME) si todavía no está
# y hace que Gradle use el espejo de Google de Maven Central, porque el original
# suele cortar con "429 Too Many Requests" desde la nube.

export ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}"
_sdkmanager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"

if [ ! -x "$_sdkmanager" ]; then
    echo "==> Bajando las herramientas del SDK de Android..."
    mkdir -p "$ANDROID_HOME/cmdline-tools"
    _tmp="$(mktemp -d)"
    curl -fsSL -o "$_tmp/tools.zip" https://dl.google.com/android/repository/commandlinetools-linux-17093898_latest.zip
    unzip -q "$_tmp/tools.zip" -d "$_tmp"
    rm -rf "$ANDROID_HOME/cmdline-tools/latest"
    mv "$_tmp/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
    rm -rf "$_tmp"
fi

if [ ! -d "$ANDROID_HOME/platforms/android-37.1" ] || [ ! -d "$ANDROID_HOME/build-tools/36.0.0" ]; then
    echo "==> Bajando la plataforma de Android 17..."
    yes | "$_sdkmanager" --licenses >/dev/null 2>&1
    "$_sdkmanager" "platform-tools" "platforms;android-37.1" "build-tools;36.0.0" >/dev/null
fi

_gradle_init="${GRADLE_USER_HOME:-$HOME/.gradle}/init.d"
mkdir -p "$_gradle_init"
cat > "$_gradle_init/espejo-maven.gradle" <<'GRADLE'
def espejo = 'https://maven-central.storage-download.googleapis.com/maven2/'
def cambiar = { repo ->
    if (repo instanceof org.gradle.api.artifacts.repositories.MavenArtifactRepository) {
        def u = repo.url?.toString() ?: ''
        if (u.contains('repo.maven.apache.org') || u.contains('repo1.maven.org')) {
            repo.setUrl(espejo)
        }
    }
}
gradle.settingsEvaluated { s ->
    s.pluginManagement.repositories.all(cambiar)
    s.dependencyResolutionManagement.repositories.all(cambiar)
}
GRADLE

unset _sdkmanager _gradle_init _tmp
echo "==> Listo. ANDROID_HOME=$ANDROID_HOME"
