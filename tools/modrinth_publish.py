#!/usr/bin/env python3
"""
Uploads each mod's jar as a new version on its Modrinth project. Run by release.yml only.
MODRINTH_PROJECTS is a repository variable like: midway-misc-mods=AAAA1111,ligand-lab=BBBB2222,heat-treat=CCCC3333
"""
import argparse
import json
import os
import urllib.request
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FABRIC_API = "P7dR8mSH"


def gradle_property(name, text=None):
    """Reads one key from gradle.properties."""
    text = (ROOT / "gradle.properties").read_text() if text is None else text
    for line in text.splitlines():
        key, sep, value = line.partition("=")
        if sep and key.strip() == name:
            return value.strip()
    raise SystemExit(f"{name} is missing from gradle.properties")


def changelog_section(text, version):
    """The lines under '## <version>' or '## <version> (...)' up to the next '## ', like release.yml's awk."""
    out, on = [], False
    for line in text.splitlines():
        if line.startswith("## "):
            on = line == f"## {version}" or line.startswith(f"## {version} ")
            continue
        if on:
            out.append(line)
    section = "\n".join(out).strip("\n")
    if not section.strip():
        raise SystemExit(f"CHANGELOG.md has no section for {version}")
    return section + "\n"


def pick_jar(module, version, mc):
    """The module's main jar for this version, never the -sources jar."""
    libs = ROOT / module / "build/libs"
    found = sorted(p for p in libs.glob(f"*-{version}+mc*.jar") if not p.name.endswith("-sources.jar"))
    exact = [p for p in found if p.name == f"{module}-{version}+mc{mc}.jar"]
    if exact:
        return exact[0]
    if len(found) == 1:
        return found[0]
    raise SystemExit(f"expected one {module} jar for {version} in {libs}, found {[p.name for p in found]}")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--version", required=True)
    a = ap.parse_args()
    token = os.environ["MODRINTH_TOKEN"]
    projects = dict(p.split("=", 1) for p in os.environ.get("MODRINTH_PROJECTS", "").split(",") if "=" in p)
    changelog = changelog_section((ROOT / "CHANGELOG.md").read_text(), a.version)
    mc = gradle_property("minecraft_version")
    with urllib.request.urlopen(urllib.request.Request("https://api.modrinth.com/v2/project/polymer",
                                                       headers={"User-Agent": "midway-misc-mods-release"}), timeout=60) as r:
        polymer = json.load(r)["id"]
    for module, project in projects.items():
        jar = pick_jar(module, a.version, mc)
        data = {"name": f"{a.version}", "version_number": jar.stem.split("-")[-1], "changelog": changelog, "game_versions": [mc],
                "version_type": "release", "loaders": ["fabric"], "featured": True, "project_id": project, "file_parts": ["jar"],
                "dependencies": [{"project_id": FABRIC_API, "dependency_type": "required"},
                                 {"project_id": polymer, "dependency_type": "required"}]}
        boundary = uuid.uuid4().hex
        body = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"data\"\r\nContent-Type: application/json\r\n\r\n{json.dumps(data)}\r\n"
                f"--{boundary}\r\nContent-Disposition: form-data; name=\"jar\"; filename=\"{jar.name}\"\r\nContent-Type: application/java-archive\r\n\r\n"
                ).encode() + jar.read_bytes() + f"\r\n--{boundary}--\r\n".encode()
        req = urllib.request.Request("https://api.modrinth.com/v2/version", data=body, method="POST", headers={
            "Authorization": token, "Content-Type": f"multipart/form-data; boundary={boundary}", "User-Agent": "midway-misc-mods-release"})
        with urllib.request.urlopen(req, timeout=120) as r:
            print(module, "->", json.load(r)["id"])


if __name__ == "__main__":
    main()
