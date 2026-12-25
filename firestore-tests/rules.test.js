// Tes Firestore Security Rules IQRAapp — dijalankan dengan Firebase Emulator.
// Jalankan: cd firestore-tests && npm ci && npm test
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { afterAll, beforeAll, beforeEach, describe, it } from "vitest";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import {
  doc,
  getDoc,
  serverTimestamp,
  setDoc,
  Timestamp,
  updateDoc,
  writeBatch,
} from "firebase/firestore";

let env;

const rulesPath = fileURLToPath(new URL("../firestore.rules", import.meta.url));
const assignedAt = Timestamp.fromDate(new Date("2026-07-15T00:00:00Z"));
const recordedAt = Timestamp.fromDate(new Date("2026-08-01T00:00:00Z"));

const db = (uid) => env.authenticatedContext(uid).firestore();

async function seed(path, data) {
  await env.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), path), data);
  });
}

function setoran(overrides = {}) {
  return {
    id: "r1",
    periodId: "p1",
    studentId: "s1",
    groupId: "g1",
    primaryTeacherId: "t1",
    actualTeacherId: "t1",
    recordedAt: serverTimestamp(),
    attendance: "HADIR",
    learningType: "IQRA",
    iqraLevel: 3,
    iqraPage: 15,
    quranJuz: null,
    quranSurah: null,
    quranAyatStart: null,
    quranAyatEnd: null,
    quranPage: null,
    result: "LANJUT",
    notes: "Makhraj bagus",
    isEdited: false,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

function reportCard(overrides = {}) {
  return {
    id: "p1_s1",
    periodId: "p1",
    studentId: "s1",
    groupId: "g1",
    teacherId: "t1",
    studentNameSnapshot: "Siswa Satu",
    classNameSnapshot: "4A",
    groupNameSnapshot: "Kelompok 1",
    teacherNameSnapshot: "Guru Satu",
    attendanceHadir: 10,
    attendanceIzin: 1,
    attendanceSakit: 0,
    attendanceAlpha: 0,
    makhraj: "A",
    panjangPendek: "B",
    kelancaranBaca: "C",
    kefasihan: "D",
    catatanGuru: "Terus berlatih",
    status: "DRAFT",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    finalizedAt: null,
    ...overrides,
  };
}

function auditLog(overrides = {}) {
  return {
    id: "a1",
    actorId: "admin",
    actorRole: "ADMIN",
    action: "APPROVE_TEACHER",
    entityType: "USER",
    entityId: "t1",
    before: null,
    after: null,
    details: "Menyetujui guru",
    periodId: null,
    createdAt: serverTimestamp(),
    ...overrides,
  };
}

beforeAll(async () => {
  env = await initializeTestEnvironment({
    projectId: "demo-iqraapp",
    firestore: { rules: readFileSync(rulesPath, "utf8") },
  });
});

afterAll(async () => {
  await env?.cleanup();
});

beforeEach(async () => {
  await env.clearFirestore();
  await seed("users/admin", { uid: "admin", role: "ADMIN", status: "ACTIVE", name: "Admin" });
  await seed("users/t1", { uid: "t1", role: "TEACHER", status: "ACTIVE", name: "Guru Satu", nip: "1", phone: "08" });
  await seed("users/t2", { uid: "t2", role: "TEACHER", status: "ACTIVE", name: "Guru Dua" });
  await seed("users/pending", { uid: "pending", role: "TEACHER", status: "PENDING", name: "Guru Baru" });
  await seed("periods/p1", { status: "ACTIVE" });
  await seed("students/s1", { name: "Siswa Satu" });
  await seed("groups/g1", { primaryTeacherId: "t1", periodId: "p1", status: "ACTIVE" });
  await seed("groups/g2", { primaryTeacherId: "t2", periodId: "p1", status: "ACTIVE" });
  await seed("studentAssignments/p1_s1", {
    id: "p1_s1",
    periodId: "p1",
    studentId: "s1",
    groupId: "g1",
    primaryTeacherId: "t1",
    status: "ACTIVE",
    assignedAt,
  });
});

describe("Akses dasar", () => {
  it("guru PENDING tidak bisa membaca data siswa", async () => {
    await assertFails(getDoc(doc(db("pending"), "students/s1")));
  });

  it("guru aktif bisa membaca data siswa", async () => {
    await assertSucceeds(getDoc(doc(db("t1"), "students/s1")));
  });
});

describe("Lisensi (appConfig/license)", () => {
  it("tanpa dokumen lisensi, penulisan berjalan normal", async () => {
    await assertSucceeds(setDoc(doc(db("t1"), "setoranRecords/r1"), setoran()));
  });

  it("aplikasi tidak bisa mengubah dokumen lisensi, termasuk admin", async () => {
    await seed("appConfig/license", { status: "SUSPENDED" });
    await assertFails(setDoc(doc(db("admin"), "appConfig/license"), { status: "ACTIVE" }));
  });

  it("status lisensi bisa dibaca pengguna yang login", async () => {
    await seed("appConfig/license", { status: "SUSPENDED" });
    await assertSucceeds(getDoc(doc(db("t1"), "appConfig/license")));
  });

  describe("saat SUSPENDED", () => {
    beforeEach(async () => {
      await seed("appConfig/license", { status: "SUSPENDED" });
    });

    it("guru tidak bisa mencatat setoran", async () => {
      await assertFails(setDoc(doc(db("t1"), "setoranRecords/r1"), setoran()));
    });

    it("admin tidak bisa menambah siswa", async () => {
      await assertFails(setDoc(doc(db("admin"), "students/s2"), { name: "Baru" }));
    });

    it("admin tidak bisa menyetujui guru", async () => {
      await assertFails(updateDoc(doc(db("admin"), "users/pending"), { status: "ACTIVE" }));
    });

    it("pengguna tetap bisa membaca data yang ada", async () => {
      await assertSucceeds(getDoc(doc(db("t1"), "students/s1")));
      await assertSucceeds(getDoc(doc(db("admin"), "users/t1")));
    });
  });
});

describe("Identitas sekolah (appConfig/school)", () => {
  const school = (uid, overrides = {}) => ({
    name: "Sekolah Contoh",
    unit: "",
    address: "Jalan Contoh 1",
    phone: "",
    city: "Kota Contoh",
    principalName: "Kepala Contoh",
    principalId: "",
    coordinatorName: "",
    coordinatorId: "",
    updatedBy: uid,
    updatedAt: serverTimestamp(),
    ...overrides,
  });

  it("admin aktif bisa membuat dan mengubah", async () => {
    await assertSucceeds(setDoc(doc(db("admin"), "appConfig/school"), school("admin")));
    await assertSucceeds(setDoc(doc(db("admin"), "appConfig/school"), school("admin", { name: "Sekolah Baru" })));
  });

  it("guru hanya bisa membaca", async () => {
    await assertFails(setDoc(doc(db("t1"), "appConfig/school"), school("t1")));
    await assertSucceeds(getDoc(doc(db("t1"), "appConfig/school")));
  });

  it("isi yang tidak sah ditolak", async () => {
    for (const salah of [{ name: "" }, { name: "x".repeat(121) }, { address: 5 }, { status: "ACTIVE" }, { updatedBy: "t1" }]) {
      await assertFails(setDoc(doc(db("admin"), "appConfig/school"), school("admin", salah)));
    }
  });

  it("dokumen appConfig lain tetap tertutup untuk admin", async () => {
    await assertFails(setDoc(doc(db("admin"), "appConfig/license"), school("admin")));
    await assertFails(setDoc(doc(db("admin"), "appConfig/lain"), school("admin")));
  });

  it("ditolak saat lisensi ditangguhkan", async () => {
    await seed("appConfig/license", { status: "SUSPENDED" });
    await assertFails(setDoc(doc(db("admin"), "appConfig/school"), school("admin")));
  });
});

describe("Pendaftaran & profil guru", () => {
  const registration = (overrides = {}) => ({
    uid: "new1",
    name: "Guru Baru",
    nip: "12345",
    email: "guru@contoh.sch.id",
    phone: "0812",
    role: "TEACHER",
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  });

  it("pendaftaran guru yang sah diterima", async () => {
    await assertSucceeds(setDoc(doc(db("new1"), "users/new1"), registration()));
  });

  it("pendaftaran dengan role ADMIN ditolak", async () => {
    await assertFails(setDoc(doc(db("new1"), "users/new1"), registration({ role: "ADMIN" })));
  });

  it("pendaftaran dengan field tambahan ditolak", async () => {
    await assertFails(setDoc(doc(db("new1"), "users/new1"), registration({ isSuperUser: true })));
  });

  it("guru bisa mengubah nama sendiri", async () => {
    await assertSucceeds(updateDoc(doc(db("t1"), "users/t1"), { name: "Nama Baru" }));
  });

  it("guru tidak bisa mengubah role sendiri", async () => {
    await assertFails(updateDoc(doc(db("t1"), "users/t1"), { role: "ADMIN" }));
  });

  it("guru tidak bisa menambah field lain di profilnya", async () => {
    await assertFails(updateDoc(doc(db("t1"), "users/t1"), { email: "lain@contoh.id" }));
  });
});

describe("Validasi setoran", () => {
  it("setoran yang sah diterima", async () => {
    await assertSucceeds(setDoc(doc(db("t1"), "setoranRecords/r1"), setoran()));
  });

  it("setoran tidak hadir (learningType & result null) diterima", async () => {
    await assertSucceeds(
      setDoc(
        doc(db("t1"), "setoranRecords/r1"),
        setoran({ attendance: "SAKIT", learningType: null, iqraLevel: null, iqraPage: null, result: null, notes: null }),
      ),
    );
  });

  it("kehadiran di luar daftar ditolak", async () => {
    await assertFails(setDoc(doc(db("t1"), "setoranRecords/r1"), setoran({ attendance: "LIBUR" })));
  });

  it("hasil di luar LANJUT/ULANG ditolak", async () => {
    await assertFails(setDoc(doc(db("t1"), "setoranRecords/r1"), setoran({ result: "LULUS" })));
  });

  it("catatan lebih dari 1000 karakter ditolak", async () => {
    await assertFails(setDoc(doc(db("t1"), "setoranRecords/r1"), setoran({ notes: "x".repeat(1001) })));
  });

  it("halaman IQRA berupa teks ditolak", async () => {
    await assertFails(setDoc(doc(db("t1"), "setoranRecords/r1"), setoran({ iqraPage: "lima" })));
  });
});

describe("Edit setoran setelah siswa dipindah", () => {
  beforeEach(async () => {
    await seed("setoranRecords/r0", {
      ...setoran({ id: "r0" }),
      recordedAt,
      createdAt: recordedAt,
      updatedAt: recordedAt,
    });
  });

  it("guru pembimbing aktif bisa mengedit setoran yang ia catat", async () => {
    await assertSucceeds(
      updateDoc(doc(db("t1"), "setoranRecords/r0"), { notes: "Revisi", isEdited: true, updatedAt: serverTimestamp() }),
    );
  });

  it("guru lama tidak bisa mengedit setelah siswa pindah ke guru lain", async () => {
    await seed("studentAssignments/p1_s1", {
      id: "p1_s1",
      periodId: "p1",
      studentId: "s1",
      groupId: "g2",
      primaryTeacherId: "t2",
      status: "ACTIVE",
      assignedAt,
    });
    await assertFails(
      updateDoc(doc(db("t1"), "setoranRecords/r0"), { notes: "Revisi", isEdited: true, updatedAt: serverTimestamp() }),
    );
  });
});

describe("Riwayat penugasan (UNASSIGNED)", () => {
  it("guru bisa melepas siswanya sendiri beserta riwayatnya", async () => {
    const t1 = db("t1");
    const batch = writeBatch(t1);
    batch.update(doc(t1, "studentAssignments/p1_s1"), { status: "INACTIVE", updatedAt: serverTimestamp() });
    batch.set(doc(t1, "studentAssignmentHistory/h1"), {
      id: "h1",
      periodId: "p1",
      studentId: "s1",
      fromTeacherId: "t1",
      fromGroupId: "g1",
      toTeacherId: null,
      toGroupId: null,
      action: "UNASSIGNED",
      actorId: "t1",
      reason: null,
      createdAt: serverTimestamp(),
    });
    await assertSucceeds(batch.commit());
  });

  it("guru tidak bisa memalsukan riwayat untuk siswa guru lain", async () => {
    await seed("studentAssignments/p1_s9", {
      id: "p1_s9",
      periodId: "p1",
      studentId: "s9",
      groupId: "g2",
      primaryTeacherId: "t2",
      status: "INACTIVE",
      assignedAt,
    });
    await assertFails(
      setDoc(doc(db("t1"), "studentAssignmentHistory/h2"), {
        id: "h2",
        periodId: "p1",
        studentId: "s9",
        fromTeacherId: "t1",
        fromGroupId: "g1",
        toTeacherId: null,
        toGroupId: null,
        action: "UNASSIGNED",
        actorId: "t1",
        reason: null,
        createdAt: serverTimestamp(),
      }),
    );
  });
});

describe("Validasi rapor", () => {
  it("rapor dengan nilai A–D diterima", async () => {
    await assertSucceeds(setDoc(doc(db("t1"), "reportCards/p1_s1"), reportCard()));
  });

  it("nilai E ditolak", async () => {
    await assertFails(setDoc(doc(db("t1"), "reportCards/p1_s1"), reportCard({ makhraj: "E" })));
  });

  it("status selain DRAFT/FINAL ditolak", async () => {
    await assertFails(setDoc(doc(db("t1"), "reportCards/p1_s1"), reportCard({ status: "APPROVED" })));
  });

  it("guru bisa memfinalisasi rapor DRAFT", async () => {
    await seed("reportCards/p1_s1", { ...reportCard(), createdAt: recordedAt, updatedAt: recordedAt });
    await assertSucceeds(
      updateDoc(doc(db("t1"), "reportCards/p1_s1"), {
        status: "FINAL",
        finalizedAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      }),
    );
  });
});

describe("Audit log", () => {
  it("admin bisa menulis audit log", async () => {
    await assertSucceeds(setDoc(doc(db("admin"), "auditLogs/a1"), auditLog()));
  });

  it("admin bisa menulis audit log berformat 'timestamp' (dipakai SubstituteRepository)", async () => {
    const { createdAt, ...rest } = auditLog({ action: "SUBSTITUTE_GRANTED" });
    await assertSucceeds(setDoc(doc(db("admin"), "auditLogs/a2"), { ...rest, timestamp: serverTimestamp() }));
  });

  it("guru tidak bisa menulis audit log", async () => {
    await assertFails(
      setDoc(doc(db("t1"), "auditLogs/a1"), auditLog({ actorId: "t1", actorRole: "TEACHER" })),
    );
  });

  it("audit log dengan waktu mundur ditolak", async () => {
    await assertFails(
      setDoc(
        doc(db("admin"), "auditLogs/a1"),
        auditLog({ createdAt: Timestamp.fromDate(new Date("2020-01-01T00:00:00Z")) }),
      ),
    );
  });

  it("audit log atas nama orang lain ditolak", async () => {
    await assertFails(setDoc(doc(db("admin"), "auditLogs/a1"), auditLog({ actorId: "t1" })));
  });
});

describe("Jadikan Admin", () => {
  it("admin bisa menjadikan guru aktif sebagai admin", async () => {
    await assertSucceeds(updateDoc(doc(db("admin"), "users/t1"), { role: "ADMIN", updatedAt: serverTimestamp() }));
  });

  it("guru tidak bisa menjadikan guru lain admin", async () => {
    await assertFails(updateDoc(doc(db("t1"), "users/t2"), { role: "ADMIN" }));
  });

  it("admin dapat mencatat audit PROMOTE_TO_ADMIN", async () => {
    await assertSucceeds(
      setDoc(doc(db("admin"), "auditLogs/a9"), auditLog({ action: "PROMOTE_TO_ADMIN", entityId: "t1" })),
    );
  });
});
