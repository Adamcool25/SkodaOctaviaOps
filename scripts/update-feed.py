"""Generate builds/latest.json next to a signed Cockpit APK after apksigner verification."""
import hashlib
import json
from pathlib import Path
import re
import sys

apk = Path(sys.argv[1])
project = Path(__file__).resolve().parents[1]
gradle = (project / "build.gradle").read_text()
version = re.search(r'versionName "([0-9.]+)"', gradle)[1]
code = int(re.search(r'versionCode (\d+)', gradle)[1])
changes = (project / "CHANGELOG.md").read_text().split("\n\n")[0]
release = json.loads((project / "site/status.json").read_text())["releases"][0]
if apk.name != f"Cockpit-{version}.apk" or release[0] != version or changes.splitlines()[0] != f"# {version}":
    sys.exit("Inconsistent release version")
data = dict(version=version, code=code, sha256=hashlib.sha256(apk.read_bytes()).hexdigest(),
            sk=changes.split("\n", 1)[1], cs="\n".join(release[3:]))
if any(not 0 < len(data[lang]) <= 1500 for lang in ("sk", "cs")):
    sys.exit("Invalid release notes")
(apk.parent / "latest.json").write_text(json.dumps(data, ensure_ascii=False, indent=2)+"\n")
