#!/usr/bin/env bash
# Baja y arranca un Android 16 (emulador) en la máquina de GitHub. Lo usa probar-emulador.yml.
set -e
echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm.rules
sudo udevadm control --reload-rules && sudo udevadm trigger --name-match=kvm
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
# Sin esto, cada versión de las herramientas lo guarda en una carpeta distinta
export ANDROID_AVD_HOME="$HOME/.android/avd"
mkdir -p "$ANDROID_AVD_HOME"
IMG="system-images;android-36;google_apis;x86_64"
yes 2>/dev/null | sdkmanager --install emulator platform-tools "$IMG" > /dev/null
echo no | avdmanager create avd -n s25 -k "$IMG" -d pixel_7 --force
printf 'hw.ramSize=4096\nhw.cpu.ncore=4\nhw.keyboard=no\ndisk.dataPartition.size=6G\n' >> "$ANDROID_AVD_HOME/s25.avd/config.ini"
nohup emulator -avd s25 -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect > /tmp/emu.log 2>&1 &
if ! timeout 400 adb wait-for-device shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'; then
    tail -40 /tmp/emu.log
    exit 1
fi
sleep 15
