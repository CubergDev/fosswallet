#!/usr/bin/env python3
"""Builds fork/core/src/main/resources/dev/cuberg/keeppu/core/airports.tsv from airportsdata (MIT).

Pinned release and checksum, so the asset is reproducible. Only airports with an IATA code are kept.
Columns: iata, name, city, country (ISO 3166-1 alpha-2), IANA time zone, latitude, longitude (3 decimals, ~100 m).
Usage: scripts/data/airports.py  (downloads into ~/.cache/keeppu-data, writes the asset)
"""

import csv
import hashlib
import io
import pathlib
import urllib.request

RELEASE = "v20261207"
URL = f"https://raw.githubusercontent.com/mborsetti/airportsdata/{RELEASE}/airportsdata/airports.csv"
SHA256 = "023864ede0b7242459020303cda77631c5f6132b39925cede1915d0cf05b97c4"
OUT = (
    pathlib.Path(__file__).resolve().parents[2]
    / "fork/core/src/main/resources/dev/cuberg/keeppu/core/airports.tsv"
)


def main() -> None:
    cache = pathlib.Path.home() / ".cache/keeppu-data" / f"airports-{RELEASE}.csv"
    if cache.exists():
        data = cache.read_bytes()
    else:
        with urllib.request.urlopen(URL, timeout=60) as r:
            data = r.read()
    digest = hashlib.sha256(data).hexdigest()
    if digest != SHA256:
        raise SystemExit(f"checksum mismatch for {URL}: {digest}")
    # Cached only once verified, so a bad download is fetched again next time.
    if not cache.exists():
        cache.parent.mkdir(parents=True, exist_ok=True)
        cache.write_bytes(data)
    rows = []
    for row in csv.DictReader(io.StringIO(data.decode("utf-8"))):
        iata = row["iata"].strip()
        if len(iata) != 3 or not row["tz"]:
            continue
        fields = [
            iata,
            row["name"],
            row["city"],
            row["country"],
            row["tz"],
            f"{float(row['lat']):.3f}",
            f"{float(row['lon']):.3f}",
        ]
        rows.append("\t".join(f.replace("\t", " ").strip() for f in fields))
    rows.sort()
    OUT.parent.mkdir(parents=True, exist_ok=True)
    header = f"# airportsdata {RELEASE} (MIT, github.com/mborsetti/airportsdata): iata name city country tz lat lon"
    OUT.write_text(header + "\n" + "\n".join(rows) + "\n", encoding="utf-8")
    print(f"{OUT}: {len(rows)} airports")


if __name__ == "__main__":
    main()
