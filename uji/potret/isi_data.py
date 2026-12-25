#!/usr/bin/env python3
"""Mengisi server Firebase tiruan dengan data karangan untuk gambar README. Tidak ada orang, sekolah, atau akun asli."""
import datetime as dt, json, os, random, urllib.request

PROYEK = "demo-iqraapp"
SANDI = "contoh-potret"
random.seed(7)
now = dt.datetime.now(dt.timezone.utc)

def kirim(url, isi):
    r = urllib.request.Request(url, json.dumps(isi).encode(), {"Content-Type": "application/json", "Authorization": "Bearer owner"})
    return json.load(urllib.request.urlopen(r))

def nilai(v):
    if v is None: return {"nullValue": None}
    if isinstance(v, bool): return {"booleanValue": v}
    if isinstance(v, int): return {"integerValue": str(v)}
    if isinstance(v, dt.datetime): return {"timestampValue": v.strftime("%Y-%m-%dT%H:%M:%S.%fZ")}
    return {"stringValue": v}

tulis = []
def dok(koleksi, kunci, /, **isi):
    alamat = f"projects/{PROYEK}/databases/(default)/documents/{koleksi}/{kunci}"
    tulis.append({"update": {"name": alamat, "fields": {k: nilai(v) for k, v in isi.items()}}})

def akun(uid, nama, email, role="TEACHER", status="ACTIVE", nip="0000"):
    kirim(f"http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/projects/{PROYEK}/accounts",
          {"localId": uid, "email": email, "password": SANDI, "displayName": nama})
    dok("users", uid, uid=uid, name=nama, email=email, nip=nip, phone="0800-0000-0000", role=role, status=status, createdAt=now, updatedAt=now)

akun("admin1", "Admin Contoh", "admin@contoh.id", role="ADMIN")
GURU = {"guru1": "Ustadzah Melati Contoh", "guru2": "Ustadz Cemara Contoh", "guru3": "Ustadzah Kenanga Contoh"}
for uid, n in GURU.items(): akun(uid, n, f"{uid}@contoh.id")
akun("guru4", "Ustadz Banyu Contoh", "guru4@contoh.id", status="PENDING")

ganjil = now.month >= 7
tahun = now.year if ganjil else now.year - 1
P = "periode1"
dok("periods", P, id=P, name=f"Semester {'Ganjil' if ganjil else 'Genap'}", academicYear=f"{tahun}/{tahun + 1}", status="ACTIVE", createdBy="admin1",
    startAt=dt.datetime(now.year, 7 if ganjil else 1, 13, now.hour, tzinfo=dt.timezone.utc),
    endAt=dt.datetime(now.year, 12 if ganjil else 6, 30, now.hour, tzinfo=dt.timezone.utc), createdAt=now, updatedAt=now)

KELOMPOK = [
    ("k1", "Kelompok Melati", "guru1", "2A", ["Awan Cerah", "Bintang Pagi", "Embun Lestari", "Fajar Jingga", "Kenari Riang", "Langit Biru", "Mentari Senja", "Pelangi Rimba"]),
    ("k2", "Kelompok Kenanga", "guru1", "2B", ["Cemara Rindang", "Gema Lembah", "Intan Samudra", "Ombak Tenang", "Rintik Hujan", "Surya Kencana"]),
    ("k3", "Kelompok Cempaka", "guru2", "3A", ["Angin Selatan", "Bukit Hijau", "Delima Ranum", "Kabut Tipis", "Merpati Putih", "Padi Kuning", "Telaga Bening"]),
    ("k4", "Kelompok Anggrek", "guru3", "3B", ["Batu Karang", "Daun Salam", "Elang Jauh", "Lentera Malam", "Pasir Putih", "Rembulan Perak", "Wangi Pandan"]),
]
SURAH = [("An-Naba'", 40), ("An-Nazi'at", 46), ("'Abasa", 42)]
CATATAN = ["Bacaan lancar, pertahankan.", "Perhatikan panjang pendek bacaan.", "Makhraj sudah lebih jelas.", "Ulangi bagian dengung di rumah.", None, None, None]

nomor = 0
def setoran(sid, kid, guru, waktu, hadir="HADIR", **isi):
    global nomor
    nomor += 1; id = f"r{nomor:05d}"
    dok("setoranRecords", id, id=id, periodId=P, studentId=sid, groupId=kid, primaryTeacherId=guru, actualTeacherId=guru,
        recordedAt=waktu, attendance=hadir, isEdited=False, createdAt=waktu, updatedAt=waktu, **isi)

s = 0
for kid, nama_k, guru, kelas, siswa in KELOMPOK:
    dok("groups", kid, id=kid, periodId=P, name=nama_k, primaryTeacherId=guru, status="ACTIVE", createdBy=guru, createdAt=now, updatedAt=now)
    for urut, nama in enumerate(siswa):
        s += 1; sid = f"s{s:02d}"
        dok("students", sid, id=sid, name=nama, className=kelas, status="ACTIVE", studentNumber=f"C-{s:03d}", createdAt=now, updatedAt=now)
        dok("studentAssignments", f"{P}_{sid}", id=f"{P}_{sid}", periodId=P, studentId=sid, groupId=kid, primaryTeacherId=guru, status="ACTIVE", assignedAt=now, updatedAt=now)
        jilid, hal, quran = 1 + (s * 2 + urut) % 6, random.randint(2, 14), s % 7 == 0
        surah, ayat = 0, 1
        hitung = {"HADIR": 0, "IZIN": 0, "SAKIT": 0}
        for hari in range(34, -1, -1):
            # Jam di emulator dibuat sekitar pukul 10 pagi, jadi "sekian menit lalu" selalu jatuh di jam pelajaran.
            waktu = now - dt.timedelta(days=hari, minutes=5 + urut * 6 + random.randint(0, 4))
            if hari and (now - dt.timedelta(days=hari)).weekday() >= 5: continue
            if hari == 0 and urut > len(siswa) - 4: continue          # sebagian belum dicatat hari ini
            if hari and random.random() < .07:
                h = random.choice(["IZIN", "SAKIT"]); hitung[h] += 1
                setoran(sid, kid, guru, waktu, h); continue
            hitung["HADIR"] += 1
            lanjut = random.random() < .82
            umum = dict(result="LANJUT" if lanjut else "ULANG", notes=random.choice(CATATAN) if lanjut else "Ulangi halaman ini, perhatikan panjang pendek.")
            if quran:
                setoran(sid, kid, guru, waktu, learningType="QURAN", quranJuz=30, quranSurah=SURAH[surah][0], quranAyatStart=ayat, quranAyatEnd=min(ayat + 4, SURAH[surah][1]), **umum)
                if lanjut:
                    ayat += 5
                    if ayat > SURAH[surah][1]: surah, ayat = min(surah + 1, 2), 1
            else:
                setoran(sid, kid, guru, waktu, learningType="IQRA", iqraLevel=jilid, iqraPage=hal, **umum)
                if lanjut:
                    hal += 1
                    if hal > 30 and jilid < 6: jilid, hal = jilid + 1, 2
        if urut < 5 and not (kid == "k1" and urut == 1):
            id = f"{P}_{sid}"
            dok("reportCards", id, id=id, periodId=P, studentId=sid, groupId=kid, teacherId=guru, studentNameSnapshot=nama, classNameSnapshot=kelas,
                groupNameSnapshot=nama_k, teacherNameSnapshot=GURU[guru], attendanceHadir=hitung["HADIR"], attendanceIzin=hitung["IZIN"], attendanceSakit=hitung["SAKIT"],
                attendanceAlpha=0, makhraj="A", panjangPendek="B", kelancaranBaca="A", kefasihan="B", catatanGuru="Bacaan semakin lancar.",
                status="FINAL" if urut < 3 else "DRAFT", createdAt=now, updatedAt=now)

# Khusus menguji laporan panjang (isian "beban" di workflow): siswa dan guru tambahan tanpa setoran.
for i in range(1, int(os.environ.get("BEBAN") or 0) + 1):
    if i % 3 == 1:
        guru, kid = f"gx{i}", f"kx{i}"
        akun(guru, f"Guru Tambahan {i:03d}", f"{guru}@contoh.id")
        dok("groups", kid, id=kid, periodId=P, name=f"Kelompok Tambahan {i:03d}", primaryTeacherId=guru, status="ACTIVE", createdBy=guru, createdAt=now, updatedAt=now)
    sid = f"x{i:03d}"
    dok("students", sid, id=sid, name=f"Siswa Tambahan {i:03d}", className="4C", status="ACTIVE", studentNumber=f"X-{i:03d}", createdAt=now, updatedAt=now)
    dok("studentAssignments", f"{P}_{sid}", id=f"{P}_{sid}", periodId=P, studentId=sid, groupId=kid, primaryTeacherId=guru, status="ACTIVE", assignedAt=now, updatedAt=now)

MATERI = [("Pedoman Penilaian Setoran", "Cara menentukan hasil Lanjut atau Ulang.", "Pedoman Guru", "PDF"),
          ("Latihan Panjang Pendek", "Latihan singkat untuk pembuka kelas.", "Latihan", "PDF"),
          ("Contoh Membuka Kelas Tahsin", "Urutan kegiatan sepuluh menit pertama.", "Video Tahsin", "VIDEO")]
for i, (j, d, k, t) in enumerate(MATERI, 1):
    dok("materials", f"m{i}", id=f"m{i}", title=j, description=d, category=k, type=t, url="https://contoh.invalid/materi", status="PUBLISHED", order=i, createdBy="admin1", createdAt=now, updatedAt=now)
for i, (a, e, d) in enumerate([("APPROVE_TEACHER", "USER", "Menyetujui akun Ustadzah Kenanga Contoh"), ("APPROVE_TEACHER", "USER", "Menyetujui akun Ustadz Cemara Contoh")], 1):
    dok("auditLogs", f"a{i}", id=f"a{i}", actorId="admin1", actorRole="ADMIN", action=a, entityType=e, entityId=f"guru{i + 1}", details=d, createdAt=now - dt.timedelta(minutes=40 * i))

for i in range(0, len(tulis), 400):
    kirim(f"http://127.0.0.1:8080/v1/projects/{PROYEK}/databases/(default)/documents:commit", {"writes": tulis[i:i + 400]})
print(f"{len(tulis)} dokumen contoh, {nomor} setoran, {s} siswa")
