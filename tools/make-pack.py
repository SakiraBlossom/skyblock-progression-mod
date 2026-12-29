#!/usr/bin/env python3
"""Builds a Modrinth pack file (.mrpack) for one Minecraft version: our own mods inside it, and the speed mods as
links to Modrinth (the app downloads them itself, nothing of theirs is copied into the file).

usage: make-pack.py <folder with our jars> <output folder> [minecraft version] [fabric loader version]
"""
import glob, json, os, sys, time, urllib.parse, urllib.request, zipfile

# "--list <minecraft version>" only prints the Modrinth mods the pack would hold, one per line, in the form Modrinth's own maven
# understands (maven.modrinth:<project>:<version>). CI uses it to start the game with them next to our mods.
LIST = len(sys.argv) > 1 and sys.argv[1] == "--list"
JARS, OUT = ("", "") if LIST else (sys.argv[1], sys.argv[2])
MC = (sys.argv[2] if len(sys.argv) > 2 else "26.2") if LIST else (sys.argv[3] if len(sys.argv) > 3 else "26.2")
LOADER = sys.argv[4] if len(sys.argv) > 4 else "0.20.1"
AGENT = "SakiraBlossom/skyblock-progression-mod (modpack builder)"
# What the pack asks Modrinth for. Fabric API is needed by our mods; the rest make the game faster or are small comforts.
# More Culling is not on the list: its newest version (1.8.2) crashes with the newest Sodium (0.9.4) on 26.2 as soon as an item frame
# is drawn (found by the pack check in CI, 24 Dec 2026). Try it again when either of them has a new version.
WANT = ["fabric-api", "sodium", "lithium", "ferrite-core", "immediatelyfast", "entityculling", "ebe", "modelfix",
        "badoptimizations", "sodium-extra", "reeses-sodium-options", "modmenu"]
# Our own mods that go into the pack (the dubbing test mod stays out until it has voices).
OURS = ["skyblock-progression-gui-", "skyblock-progression-chart-", "skyblock-progression-secrets-", "skyblock-progression-qol-",
        "skyblock-progression-optimizations-", "skyblock-progression-0", "skyblock-progression-1"]


def api(path):
    req = urllib.request.Request("https://api.modrinth.com/v2" + path, headers={"User-Agent": AGENT})
    for attempt in range(3):
        try:
            with urllib.request.urlopen(req, timeout=30) as r:
                return json.load(r)
        except Exception as e:  # a hiccup of the network: wait and try again
            last = e
            time.sleep(2 + attempt * 3)
    raise last


def newest(project):
    q = urllib.parse.urlencode({"loaders": json.dumps(["fabric"]), "game_versions": json.dumps([MC])})
    versions = api(f"/project/{project}/version?{q}")
    releases = [v for v in versions if v.get("version_type") == "release"] or versions
    return releases[0] if releases else None


chosen, missing, queue = {}, [], list(WANT)
while queue:
    name = queue.pop(0)
    try:
        v = newest(name)
    except Exception as e:
        missing.append(f"{name}: could not ask Modrinth ({e})")
        continue
    if not v:
        missing.append(f"{name}: no version for Minecraft {MC} yet")
        continue
    if v["project_id"] in chosen:
        continue
    chosen[v["project_id"]] = (name, v)
    for d in v.get("dependencies", []):  # what a mod needs to run comes along
        if d.get("dependency_type") == "required" and d.get("project_id") and d["project_id"] not in chosen:
            queue.append(d["project_id"])

if LIST:
    for name, v in chosen.values():
        print(f"maven.modrinth:{v['project_id']}:{v['id']}")
    for m in missing:
        print("left out:", m, file=sys.stderr)
    sys.exit(0)

files, lines = [], []
for name, v in chosen.values():
    f = next((x for x in v["files"] if x.get("primary")), v["files"][0])
    files.append({"path": "mods/" + f["filename"], "hashes": {"sha1": f["hashes"]["sha1"], "sha512": f["hashes"]["sha512"]},
                  "env": {"client": "required", "server": "unsupported"}, "downloads": [f["url"]], "fileSize": f["size"]})
    lines.append(f"{v.get('name') or name}  ({f['filename']})")

ours = []
drop = ".".join(MC.split(".")[:2])  # our jar for 26.4 is also the one for 26.4.1
for jar in sorted(glob.glob(os.path.join(JARS, f"*+mc{MC}.jar")) or glob.glob(os.path.join(JARS, f"*+mc{drop}.jar"))):
    base = os.path.basename(jar)
    if any(base.startswith(p) for p in OURS):
        ours.append(jar)
if not ours:
    sys.exit(f"none of our jars for Minecraft {MC} in {JARS}")

index = {"formatVersion": 1, "game": "minecraft", "versionId": time.strftime("%Y.%m.%d"), "name": "Skyblock Progression",
         "summary": "The Skyblock Progression mods for Hypixel SkyBlock with the speed mods they run best with. Fan-made, not affiliated with Hypixel or Mojang.",
         "files": files, "dependencies": {"minecraft": MC, "fabric-loader": LOADER}}
os.makedirs(OUT, exist_ok=True)
notes = ["Skyblock Progression pack for Minecraft " + MC, "", "Our own mods (inside the pack file):"] + ["  " + os.path.basename(j) for j in ours]
notes += ["", "From Modrinth (the app downloads them when you import the pack):"] + ["  " + l for l in sorted(lines)]
if missing:
    notes += ["", "Left out this time:"] + ["  " + m for m in missing]
pack = os.path.join(OUT, f"Skyblock-Progression-{MC}.mrpack")
with zipfile.ZipFile(pack, "w", zipfile.ZIP_DEFLATED) as z:
    z.writestr("modrinth.index.json", json.dumps(index, indent=2))
    for j in ours:
        z.write(j, "overrides/mods/" + os.path.basename(j))
    z.writestr("overrides/skyblock-progression-pack.txt", "\n".join(notes) + "\n")
with open(os.path.join(OUT, f"PACK-{MC}.txt"), "w") as f:
    f.write("\n".join(notes) + "\n")
print("\n".join(notes))
print("wrote", pack, os.path.getsize(pack), "bytes")
