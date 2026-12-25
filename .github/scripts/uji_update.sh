#!/bin/bash
A=$1; O=hasil/$2; P=com.musa.iqraapp; mkdir -p $O; n=0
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
adb uninstall $P >/dev/null 2>&1; adb install -r $A; ver sebelum
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 30; foto login15
ketuk 'Info aplikasi, ada pembaruan'; sleep 4; foto info
ketuk 'Perbarui sekarang'; sleep 25; foto setelah-unduh
if grep -qi "Allow from this source" /tmp/u.xml; then ketuk 'Allow from this source'; sleep 3; adb shell input keyevent BACK; sleep 8; foto setelah-izin; fi
ketuk 'Update|Install'; sleep 25; foto setelah-pasang
ver sesudah
adb logcat -c
ketuk 'Open'; sleep 25; foto buka-lewat-tombol-Open
fokus(){ echo "$1: proses=$(adb shell pidof $P) fokus=$(adb shell dumpsys window | grep -m1 mCurrentFocus | xargs)" | tee -a $O/ringkasan.txt; grep -oE 'content-desc="Info aplikasi[^"]*"' /tmp/u.xml | tee -a $O/ringkasan.txt; }
fokus setelah-Open
adb shell input keyevent HOME; sleep 2; adb shell am force-stop $P; sleep 2
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 2>&1 | tail -3 | tee -a $O/ringkasan.txt; sleep 25; foto buka-dari-ikon
fokus dari-ikon
ketuk 'Info aplikasi'; sleep 5; foto info16
grep -oE 'text="(1\.[0-9]|Aplikasi Anda[^"]*|Pembaruan tersedia)"' /tmp/u.xml | tee -a $O/ringkasan.txt
adb logcat -d -b crash,main | grep -E "FATAL|AndroidRuntime|$P.*(crash|died)" | head -30 > $O/crash.txt; echo "baris crash: $(wc -l < $O/crash.txt)" | tee -a $O/ringkasan.txt
