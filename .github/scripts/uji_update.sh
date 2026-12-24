#!/bin/bash
P=com.musa.iqraapp; O=hasil; mkdir -p $O; n=0
dump(){ for i in 1 2 3 4; do adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1 && break; sleep 3; done; adb exec-out cat /sdcard/u.xml > /tmp/u.xml; }
foto(){ n=$((n+1)); adb exec-out screencap -p > $O/$n-$1.png; dump; cp /tmp/u.xml $O/$n-$1.xml; }
ketuk(){ dump; XY=$(python3 - "$1" <<'Y'
import re,sys
s=open('/tmp/u.xml',encoding='utf8',errors='ignore').read()
for m in re.finditer(r'<node [^>]*>',s):
    t=m.group(0); v=re.findall(r'(?:text|content-desc)="([^"]*)"',t)
    if any(re.fullmatch(sys.argv[1],x,re.I) for x in v):
        a,b,c,d=map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',t).groups()); print((a+c)//2,(b+d)//2); break
Y
); echo "ketuk '$1' -> ${XY:-TIDAK ADA}" | tee -a $O/ringkasan.txt; [ -n "$XY" ] && adb shell input tap $XY; }
ver(){ echo "$1: $(adb shell dumpsys package $P | grep -m1 -E versionCode | xargs) $(adb shell dumpsys package $P | grep -m1 versionName | xargs)" | tee -a $O/ringkasan.txt; }
adb install -r apk/v15.apk; ver sebelum
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 30; foto login15
ketuk 'Info aplikasi, ada pembaruan'; sleep 4; foto info
ketuk 'Perbarui sekarang'; sleep 25; foto setelah-unduh
if grep -qi "Allow from this source" /tmp/u.xml; then ketuk 'Allow from this source'; sleep 3; adb shell input keyevent BACK; sleep 8; foto setelah-izin; fi
ketuk 'Update|Install'; sleep 25; foto setelah-pasang
ver sesudah
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 25; foto login16
grep -oE 'content-desc="Info aplikasi[^"]*"' /tmp/u.xml | tee -a $O/ringkasan.txt
