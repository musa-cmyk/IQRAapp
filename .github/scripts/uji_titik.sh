#!/bin/bash
# $1 = apk, $2 = awalan nama hasil
A=$1; N=$2; P=com.musa.iqraapp; O=hasil; mkdir -p $O
catat(){ for i in 1 2 3; do adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1 && break; sleep 3; done
 adb exec-out cat /sdcard/u.xml > $O/$N-$1.xml; adb exec-out screencap -p > $O/$N-$1.png
 T=$(grep -oE 'content-desc="Info aplikasi[^"]*"' $O/$N-$1.xml | head -1); echo "$N | $1 | ${T:-ikon tidak ditemukan}" | tee -a $O/ringkasan.txt; }
buka(){ adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep ${1:-20}; }
net(){ adb shell svc wifi $1; adb shell svc data $1; sleep 12; }
adb uninstall $P >/dev/null 2>&1; adb install -r $A || exit 0
adb shell dumpsys package $P | grep -m1 versionCode | tee -a $O/ringkasan.txt
net enable
buka 30; catat A-buka-baru-online
adb shell am force-stop $P; net disable
buka 20; catat B1-buka-saat-belum-ada-kabar
net enable; adb shell input keyevent HOME; sleep 3
buka 20; catat B2-kembali-dari-latar
adb shell am force-stop $P
buka 20; catat B3-ditutup-total-lalu-dibuka
