#!/usr/bin/env python3
"""Gambar untuk README, diambil dari aplikasi yang benar-benar berjalan di emulator. Pakai: potret.py <apk> <folder-hasil>"""
import datetime, os, re, subprocess, sys, time

APK, OUT = sys.argv[1:3]
PKG = "com.musa.iqraapp"
os.makedirs(OUT, exist_ok=True)

def sh(*a, timeout=400): return subprocess.run(["adb", *a], capture_output=True, text=True, timeout=timeout, errors="replace").stdout
def shell(c): return sh("shell", c)
def shot(n):
    with open(f"{OUT}/{n}.png", "wb") as f: subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=f)
    print("potret", n, flush=True)
def ui():
    shell("uiautomator dump /sdcard/u.xml"); return sh("exec-out", "cat", "/sdcard/u.xml")
def find(t, last=False):
    m = re.findall(r'(?:text|content-desc)="' + t + r'"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', ui())
    if not m: return None
    a, b, c, d = map(int, m[-1 if last else 0]); return (a + c) // 2, (b + d) // 2
def wait(t, sec=60, last=False):
    end = time.time() + sec
    while time.time() < end:
        p = find(t, last)
        if p: return p
        time.sleep(1)
    shot("gagal"); print("TEKS:", re.findall(r'(?:text|content-desc)="([^"]+)"', ui()))
    print(sh("logcat", "-d", "-t", "400", "*:W")[-6000:]); raise LookupError(f"tidak ditemukan: {t}")
def tap(t, sec=60, last=False, jeda=2): p = wait(t, sec, last); shell(f"input tap {p[0]} {p[1]}"); time.sleep(jeda)
def swipe(a, b): shell(f"input swipe 540 {a} 540 {b} 900"); time.sleep(1.5)
def bilah_bersih():
    shell("settings put global sysui_demo_allowed 1")
    for c in ("enter", "clock -e hhmm 1000", "battery -e level 100 -e plugged false", "network -e wifi show -e level 4 -e fully true",
              "network -e mobile hide", "notifications -e visible false"): shell(f"am broadcast -a com.android.systemui.demo -e command {c}")
def masuk(email):
    wait("Masuk ke IQRAapp", 120)
    kolom = [((int(a) + int(c)) // 2, (int(b) + int(d)) // 2) for a, b, c, d in
             re.findall(r'class="android.widget.EditText"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', ui())]
    for (x, y), isi in zip(kolom, (email, "contoh-potret")):
        shell(f"input tap {x} {y}"); time.sleep(1); shell(f"input text '{isi}'"); time.sleep(1)
    tap("Masuk", jeda=8)

sh("root"); time.sleep(5); sh("wait-for-device")
shell("settings put global hide_error_dialogs 1"); shell("settings put secure autofill_service null"); shell("settings put secure show_ime_with_hard_keyboard 0")
shell("cmd overlay enable com.android.internal.systemui.navbar.gestural")
# Zona waktu dipilih supaya di emulator selalu sekitar pukul 10 pagi, jam pelajaran.
geser = (10 - datetime.datetime.now(datetime.timezone.utc).hour + 11) % 24 - 11
shell(f"cmd alarm set-timezone Etc/GMT{'-' if geser >= 0 else '+'}{abs(geser)}" if geser else "cmd alarm set-timezone Etc/GMT")
time.sleep(20); print(sh("install", APK), shell("date"))
shell(f"cmd locale set-app-locales {PKG} --locales id-ID"); bilah_bersih()

shell(f"am start -n {PKG}/com.example.MainActivity"); wait("Masuk ke IQRAapp", 120); time.sleep(3); shot("login")
masuk("guru1@contoh.id")
wait("Assalamu.*", 90); time.sleep(8); bilah_bersih(); shot("beranda")
swipe(1800, 700); shot("beranda-2")

def setoran():
    tap("Setoran", last=True, jeda=5)
    shell("input swipe 950 1104 250 1104 700"); time.sleep(2); tap("Langit", jeda=4); shot("setoran-1")
    swipe(1700, 1250); shot("setoran-2")
    swipe(1700, 600); shot("setoran-3")
    tap("Simpan Setoran", jeda=6); shot("setoran-4")

def siswa():
    tap("Kelompok", last=True, jeda=5); shot("kelompok")
    tap("Siswa", last=True, jeda=5); shot("siswa")
    tap("Bintang Pagi", jeda=6); shot("detail")
    swipe(1800, 900); shot("detail-2")
    swipe(700, 2000); tap("Report Card", jeda=7); shot("rapor")
    swipe(1800, 900); shot("rapor-2")

def materi():
    for _ in range(3):
        if find("Materi"): break
        shell("input keyevent BACK"); time.sleep(3)
    tap("Materi", last=True, jeda=5); shot("materi")

def admin():
    tap("Keluar / Ganti Akun", jeda=5); wait("Masuk ke IQRAapp"); shot("login-tersimpan")
    masuk("admin@contoh.id")
    wait("Dashboard IQRAapp", 90); time.sleep(8); bilah_bersih(); shot("admin")
    swipe(1800, 900); shot("admin-2"); swipe(1800, 900); shot("admin-3"); swipe(700, 2000); swipe(700, 2000)

def laporan():
    x, y = wait("Periode"); shell(f"input swipe 950 {y} 150 {y} 500"); time.sleep(2)
    tap("Laporan", jeda=8); shot("admin-laporan")

def cetak_pdf():
    """Mengisi identitas sekolah lewat aplikasi, lalu mencetak PDF sungguhan ke folder hasil."""
    tap("Cetak PDF", jeda=5); shot("pdf-kosong")
    tap("Isi sekarang", jeda=3); shot("identitas")
    for label, isi in (("Nama sekolah", "Sekolah%sContoh"), ("Alamat", "Jalan%sContoh%sNomor%s1"), ("Telepon", "0800-0000-0000"),
                       ("Kota untuk tanggal tanda tangan", "Kota%sContoh"), ("Nama kepala sekolah", "Kepala%sContoh"), ("NIP atau NIY kepala sekolah", "NIY.%s0001")):
        if not find(label): swipe(1500, 1000)
        tap(label, jeda=1); shell(f"input text '{isi}'"); time.sleep(1)
    shot("identitas-terisi"); tap("Simpan", jeda=6); shot("pdf-terisi")
    swipe(1800, 500); swipe(1800, 500); shot("pdf-terisi-2")
    tap("Cetak & Bagikan PDF|Cetak &amp; Bagikan PDF", jeda=8)
    berkas = shell(f"ls /data/data/{PKG}/cache/reports/*.pdf").split()
    if not berkas: raise LookupError("PDF tidak terbentuk")
    sh("pull", berkas[0], f"{OUT}/laporan.pdf"); print("pdf", berkas[0])

gagal = []
for langkah in (setoran, siswa, materi, admin, laporan, cetak_pdf):
    try: langkah()
    except LookupError as e: gagal.append(f"{langkah.__name__}: {e}")
if gagal: sys.exit("\n".join(gagal))
