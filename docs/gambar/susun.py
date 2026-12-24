#!/usr/bin/env python3
"""Merangkai gambar README dari hasil workflow "Potret layar untuk README".  Pakai: susun.py <folder-hasil-potret>
Butuh playwright, pillow, dan huruf Roboto. Bilah status HP dipotong lewat susun.html."""
import io, pathlib, re, sys, tempfile
from PIL import Image
from playwright.sync_api import sync_playwright

sini = pathlib.Path(__file__).resolve().parent
sumber = pathlib.Path(sys.argv[1]).resolve()
ikon = sini.parents[1] / "app/src/main/res/drawable/iqra_icon_1789912466269.jpg"
html = (sini / "susun.html").read_text()
with tempfile.TemporaryDirectory() as t:
    t = pathlib.Path(t)
    for n in set(re.findall(r"IN/([\w-]+)\.webp", html)):
        asal = next(p for p in (sumber / f"{n}.png", sumber / f"{n}.webp") if p.exists())
        Image.open(asal).convert("RGB").save(t / f"{n}.webp", lossless=True)
    (t / "susun.html").write_text(html.replace("IN/", "").replace("IKON", ikon.as_uri()))
    with sync_playwright() as p:
        b = p.chromium.launch(); g = b.new_page(viewport={"width": 1700, "height": 1000})
        g.goto((t / "susun.html").as_uri()); g.wait_for_timeout(800)
        for n in re.findall(r'id="([\w-]+)"', html):
            im = Image.open(io.BytesIO(g.locator(f"#{n}").screenshot(omit_background=True)))
            im.save(sini / f"{n}.webp", quality=88, method=6)
        b.close()
