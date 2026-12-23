#!/usr/bin/env python3
"""
Writes the two packwiz packs (packs/roadster, packs/workshop) and, with --mrpack, local .mrpack files for testing.

External mods (Fabric API, JEI, Mod Menu) come from the Modrinth API with their published hashes. Our own mods point
at the GitHub release for --tag, hashed from the jars in each module's build/libs, so run this after building the
release jars. The local .mrpack carries our jars inside it instead (for testing before anything is published).
"""
import argparse
import hashlib
import json
import urllib.parse
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MC, LOADER = "26.4.1", "0.20.1"
REPO = "https://github.com/evanda/midway-minecraft-mod"
EXTERNAL = {  # modrinth slug: (display name, packwiz side, server needs it)
    "fabric-api": ("Fabric API", "both"),
    "jei": ("Just Enough Items", "client"),
    "modmenu": ("Mod Menu", "client"),
}
OURS = {  # module: (display name, jar prefix)
    "midway-misc-mods": ("Midway Misc Mods", "midway-misc-mods"),
    "ligand-lab": ("Midway Misc: Ligand Lab", "ligand-lab"),
    "heat-treat": ("Midway Misc: Heat Treat", "heat-treat"),
}
PACKS = {
    "roadster": {"name": "Midway Misc Pack", "summary": "Roadster minecarts, dirt bikes and races.",
                 "external": ["fabric-api", "jei", "modmenu"], "ours": ["midway-misc-mods"]},
    "workshop": {"name": "Midway Workshop Pack", "summary": "Roadsters and bikes plus crystal growing and heat treating.",
                 "external": ["fabric-api", "jei", "modmenu"], "ours": ["midway-misc-mods", "ligand-lab", "heat-treat"]},
}


def api(path):
    req = urllib.request.Request("https://api.modrinth.com/v2/" + path, headers={"User-Agent": "midway-misc-mods-packs"})
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.load(r)


def latest(slug):
    q = urllib.parse.urlencode({"game_versions": json.dumps([MC]), "loaders": json.dumps(["fabric"])})
    versions = api(f"project/{slug}/version?{q}")
    if not versions:
        raise SystemExit(f"No {MC} Fabric build of {slug} on Modrinth")
    v = versions[0]
    f = next((x for x in v["files"] if x["primary"]), v["files"][0])
    return {"project": v["project_id"], "version": v["id"], "number": v["version_number"], "filename": f["filename"], "url": f["url"],
            "sha1": f["hashes"]["sha1"], "sha512": f["hashes"]["sha512"], "size": f["size"]}


def our_jar(module):
    jars = [p for p in (ROOT / module / "build/libs").glob("*.jar") if not p.name.endswith("-sources.jar")]
    if len(jars) != 1:
        raise SystemExit(f"Build {module} first (expected one jar in build/libs, found {len(jars)})")
    return jars[0]


def digest(path, algo):
    return hashlib.new(algo, path.read_bytes()).hexdigest()


def toml_str(s):
    return json.dumps(s)


def write_packs(tag, pack_version, ext):
    for key, pack in PACKS.items():
        base = ROOT / "packs" / key
        mods = base / "mods"
        mods.mkdir(parents=True, exist_ok=True)
        for old in mods.glob("*.pw.toml"):
            old.unlink()
        for slug in pack["external"]:
            e = ext[slug]
            name, side = EXTERNAL[slug]
            (mods / f"{slug}.pw.toml").write_text(
                f"name = {toml_str(name)}\nfilename = {toml_str(e['filename'])}\nside = \"{side}\"\n\n[download]\n"
                f"url = {toml_str(e['url'])}\nhash-format = \"sha512\"\nhash = \"{e['sha512']}\"\n\n"
                f"[update]\n[update.modrinth]\nmod-id = \"{e['project']}\"\nversion = \"{e['version']}\"\n")
        for module in pack["ours"]:
            jar = our_jar(module)
            name, _ = OURS[module]
            url = f"{REPO}/releases/download/{tag}/{urllib.parse.quote(jar.name)}"
            (mods / f"{module}.pw.toml").write_text(
                f"name = {toml_str(name)}\nfilename = {toml_str(jar.name)}\nside = \"both\"\n\n[download]\n"
                f"url = {toml_str(url)}\nhash-format = \"sha512\"\nhash = \"{digest(jar, 'sha512')}\"\n")
        lines = ["hash-format = \"sha256\"", ""]
        for f in sorted(mods.glob("*.pw.toml")):
            lines += ["[[files]]", f"file = \"mods/{f.name}\"", f"hash = \"{digest(f, 'sha256')}\"", "metafile = true", ""]
        (base / "index.toml").write_text("\n".join(lines))
        (base / "pack.toml").write_text(
            f"name = {toml_str(pack['name'])}\nauthor = \"Evanda\"\nversion = \"{pack_version}\"\npack-format = \"packwiz:1.1.0\"\n\n"
            f"[index]\nfile = \"index.toml\"\nhash-format = \"sha256\"\nhash = \"{digest(base / 'index.toml', 'sha256')}\"\n\n"
            f"[versions]\nminecraft = \"{MC}\"\nfabric = \"{LOADER}\"\n")
        print(f"wrote packs/{key} ({len(pack['external']) + len(pack['ours'])} mods)")


def write_mrpack(out_dir, pack_version, ext):
    out_dir.mkdir(parents=True, exist_ok=True)
    for key, pack in PACKS.items():
        files = []
        for slug in pack["external"]:
            e = ext[slug]
            side = EXTERNAL[slug][1]
            files.append({"path": f"mods/{e['filename']}", "hashes": {"sha1": e["sha1"], "sha512": e["sha512"]},
                          "env": {"client": "required", "server": "required" if side == "both" else "unsupported"},
                          "downloads": [e["url"]], "fileSize": e["size"]})
        index = {"formatVersion": 1, "game": "minecraft", "versionId": f"{pack_version}-local",
                 "name": f"{pack['name']} (local test)", "summary": pack["summary"], "files": files,
                 "dependencies": {"minecraft": MC, "fabric-loader": LOADER}}
        name = pack["name"].replace(" ", "-")
        path = out_dir / f"{name}-{pack_version}-local.mrpack"
        with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as z:
            z.writestr("modrinth.index.json", json.dumps(index, indent=2))
            for module in pack["ours"]:
                jar = our_jar(module)
                z.write(jar, f"overrides/mods/{jar.name}")
        print(f"wrote {path}")


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--tag", default="v1.0.0")
    ap.add_argument("--pack-version", default="1.0.0")
    ap.add_argument("--mrpack", type=Path, help="also write local test .mrpack files to this folder")
    a = ap.parse_args()
    ext = {slug: latest(slug) for slug in EXTERNAL}
    for slug, e in ext.items():
        print(f"{slug}: {e['number']}")
    write_packs(a.tag, a.pack_version, ext)
    if a.mrpack:
        write_mrpack(a.mrpack, a.pack_version, ext)
