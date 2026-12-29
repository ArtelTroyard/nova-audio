# check-jars.py <artifact dir> <tag> <out dir>: picks Nova Audio's jars out of a CI run's artifact, proves that
# they are Nova Audio <tag>, and writes the jars, their checksums and the release notes to <out dir>.
#
# Nova Display's release lives in another repository. To keep the two mods apart, this reads the mod id inside
# each jar. A file name alone proves nothing.
import glob, hashlib, json, os, re, shutil, sys, zipfile

MOD_ID, MOD_NAME = "novaaudio", "Nova Audio"
artifact, tag, out = sys.argv[1:4]


def stop(message):
    raise SystemExit(f"::error::{message}")


if not re.fullmatch(r"\d+\.\d+\.\d+(-(beta|pre)\.\d+)?", tag):
    stop(f"'{tag}' isn't a version like 1.0.0, 1.0.0-beta.1 or 1.0.0-pre.1 (no leading v)")

jars = sorted(glob.glob(f"{artifact}/build/libs/*.jar"))
expected = {f"{MOD_ID}-fabric-{mc}-{tag}.jar" for mc in json.load(open("versions.json"))["versions"]}
found = {os.path.basename(jar) for jar in jars}
if found != expected:
    stop(f"The CI run has {sorted(found)}, but {MOD_NAME} {tag} needs exactly {sorted(expected)}")

for jar in jars:
    name = os.path.basename(jar)
    with zipfile.ZipFile(jar) as z:
        if "fabric.mod.json" not in z.namelist():
            stop(f"{name} has no fabric.mod.json")
        mod = json.loads(z.read("fabric.mod.json"))
        foreign = [n for n in z.namelist() if n.startswith("com/dreamdisplays/")]
    if mod.get("id") != MOD_ID:
        stop(f"{name} is the mod '{mod.get('id')}', not {MOD_NAME}. Nothing is packaged")
    if mod.get("version") != tag:
        stop(f"{name} is version {mod.get('version')} inside, not {tag}")
    if foreign:
        stop(f"{name} contains Nova Display's code ({foreign[0]})")

changelog = open("CHANGELOG.md", encoding="utf-8").read()
heading, _, rest = changelog.partition("\n")
if not re.match(rf"# {MOD_NAME} {re.escape(tag)}( |$)", heading):
    stop(f"The newest entry in CHANGELOG.md is '{heading}', not {MOD_NAME} {tag}")
entry = re.split(r"^# ", rest, maxsplit=1, flags=re.M)[0].strip()

status = ("**Coming soon: this is a test build, not the finished add-on.** Expect rough edges, and back up your world "
          "and server folders first.\n\n" if "-" in tag else "")
notes = f"""{status}{MOD_NAME} is an add-on for [Nova Display](https://github.com/ArtelTroyard/nova-display) and needs it installed.
Please report bugs [here](https://github.com/ArtelTroyard/nova-audio/issues), with your mod list.

{entry}

## Other mods and shader packs

We test {MOD_NAME} in a clean setup. Other mods can interfere with it in ways we can't control. If you run into a
problem, please send a bug report and we'll look into a fix.

## About

{MOD_NAME} is developed with help from AI tools, mainly Anthropic's Claude. See the
[AI disclosure](https://github.com/ArtelTroyard/nova-audio#ai-disclosure). It is made by ArtelTroyard as an add-on for
Nova Display, which continues [Dream Displays](https://github.com/arnodoelinger/dreamdisplays) by arnodoelinger.
License: [LGPL-3.0](https://github.com/ArtelTroyard/nova-audio/blob/main/LICENSE). Checksums are in SHA256SUMS.txt.
"""

os.makedirs(f"{out}/files")
with open(f"{out}/files/SHA256SUMS.txt", "w") as sums:
    for jar in jars:
        shutil.copy(jar, f"{out}/files/")
        sums.write(f"{hashlib.sha256(open(jar, 'rb').read()).hexdigest()}  {os.path.basename(jar)}\n")
with open(f"{out}/notes.md", "w", encoding="utf-8") as f:
    f.write(notes)
print(f"{MOD_NAME} {tag}: {', '.join(sorted(found))}")
