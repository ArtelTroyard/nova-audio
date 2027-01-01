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


# Every loader sorts these three forms the same way. Forge and NeoForge put other endings, such as -pre.1 or
# -hotfix.1, after the release itself.
if not re.fullmatch(r"\d+\.\d+\.\d+(\.[1-9]\d*|-beta\.[1-9]\d*)?", tag):
    stop(f"'{tag}' isn't a release (1.0.0), a beta (1.0.0-beta.1) or a hotfix (1.0.0.1), without a leading v")

versions = json.load(open("versions.json"))["versions"]
expected = {f"{MOD_ID}-paper-{tag}.jar"}
for mc, pins in versions.items():
    for loader, pin in (("fabric", "fabric.api.version"), ("neoforge", "neoforge.version"), ("forge", "forge.version")):
        if pin in pins:
            expected.add(f"{MOD_ID}-{loader}-{mc}-{tag}.jar")

# Every version's job builds the same Paper jar, so one copy of each name is enough.
by_name = {}
for jar in sorted(glob.glob(f"{artifact}/jars-*/build/libs/*.jar")):
    same = by_name.setdefault(os.path.basename(jar), jar)
    if open(same, "rb").read() != open(jar, "rb").read():
        stop(f"The CI run has two different files named {os.path.basename(jar)}")
jars = [by_name[name] for name in sorted(by_name)]
if set(by_name) != expected:
    stop(f"{MOD_NAME} {tag} misses {sorted(expected - set(by_name))} and has {sorted(set(by_name) - expected)} too many")


def identity(z, loader):
    """The mod id and version that a jar gives its loader."""
    if loader == "fabric":
        mod = json.loads(z.read("fabric.mod.json"))
        return mod.get("id"), mod.get("version")
    if loader == "paper":
        text = z.read("plugin.yml").decode()
        name, version = (re.search(rf"^{key}: *'?([^'\n]+)'?$", text, re.M) for key in ("name", "version"))
        return name and name[1].lower(), version and version[1]
    text = z.read("META-INF/neoforge.mods.toml" if loader == "neoforge" else "META-INF/mods.toml").decode()
    name, version = (re.search(rf'^{key} *= *"([^"]+)"$', text, re.M) for key in ("modId", "version"))
    return name and name[1], version and version[1]


for jar in jars:
    name = os.path.basename(jar)
    with zipfile.ZipFile(jar) as z:
        try:
            mod_id, version = identity(z, name.split("-")[1])
        except KeyError as missing:
            stop(f"{name} doesn't say which mod it is: {missing}")
        foreign = [n for n in z.namelist() if n.startswith("com/dreamdisplays/")]
    if mod_id != MOD_ID:
        stop(f"{name} is the mod '{mod_id}', not {MOD_NAME}. Nothing is packaged")
    if version != tag:
        stop(f"{name} is version {version} inside, not {tag}")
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
print(f"{MOD_NAME} {tag}: {', '.join(sorted(by_name))}")
