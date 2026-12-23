#!/usr/bin/env python3
"""Builds the release .mrpack files from packs/*/ (after make_packs.py), with every mod downloaded from its link."""
import argparse
import json
import tomllib
import urllib.request
import hashlib
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def fetch_sha1(url, sha512, local):
    data = local.read_bytes() if local and local.exists() else urllib.request.urlopen(
        urllib.request.Request(url, headers={"User-Agent": "midway-misc-mods-packs"}), timeout=60).read()
    if hashlib.sha512(data).hexdigest() != sha512:
        raise SystemExit(f"hash mismatch for {url}")
    return hashlib.sha1(data).hexdigest(), len(data)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--version", required=True)
    ap.add_argument("--out", type=Path, default=ROOT / "build/mrpack")
    a = ap.parse_args()
    a.out.mkdir(parents=True, exist_ok=True)
    for packdir in sorted((ROOT / "packs").iterdir()):
        pack = tomllib.loads((packdir / "pack.toml").read_text())
        files = []
        for meta in sorted((packdir / "mods").glob("*.pw.toml")):
            m = tomllib.loads(meta.read_text())
            local = next((p for p in ROOT.glob(f"*/build/libs/{m['filename']}")), None)
            sha1, size = fetch_sha1(m["download"]["url"], m["download"]["hash"], local)
            server = "required" if m.get("side", "both") in ("both", "server") else "unsupported"
            client = "required" if m.get("side", "both") in ("both", "client") else "unsupported"
            files.append({"path": f"mods/{m['filename']}", "hashes": {"sha1": sha1, "sha512": m["download"]["hash"]},
                          "env": {"client": client, "server": server}, "downloads": [m["download"]["url"]], "fileSize": size})
        index = {"formatVersion": 1, "game": "minecraft", "versionId": a.version, "name": pack["name"], "files": files,
                 "dependencies": {"minecraft": pack["versions"]["minecraft"], "fabric-loader": pack["versions"]["fabric"]}}
        out = a.out / f"{pack['name'].replace(' ', '-')}-{a.version}.mrpack"
        with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
            z.writestr("modrinth.index.json", json.dumps(index, indent=2))
        print("wrote", out)


if __name__ == "__main__":
    main()
