"""Membuat update.json dan catatan.md untuk rilis IQRAapp. Pemakaian: buat_update_json.py <folder dist>"""
import hashlib
import json
import os
import sys
from datetime import datetime, timedelta, timezone
from pathlib import Path

dist = Path(sys.argv[1])
apks = list(dist.glob("*.apk"))
if len(apks) != 1:
    sys.exit(f"Harus ada tepat satu APK di {dist}, ditemukan {len(apks)}")
apk = apks[0]
versi, build = os.environ["VERSI"], int(os.environ["BUILD"])
notes = [n.strip() for n in os.environ.get("CATATAN", "").split(";") if n.strip()]
tag = f"v{versi}-build{build}"

manifest = {
    "versionCode": build,
    "versionName": versi,
    "date": datetime.now(timezone(timedelta(hours=7))).strftime("%d-%m-%Y"),
    "notes": notes,
    "apkUrl": f"https://github.com/{os.environ['REPO_RILIS']}/releases/download/{tag}/{apk.name}",
    "sha256": hashlib.sha256(apk.read_bytes()).hexdigest(),
    "sizeBytes": apk.stat().st_size,
}
(dist / "update.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")
(dist / "catatan.md").write_text("\n".join(f"- {n}" for n in notes) or "Pembaruan IQRAapp.", encoding="utf-8")
