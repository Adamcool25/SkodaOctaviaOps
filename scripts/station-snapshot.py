"""Generate an attributed ODbL station subset for manual review before bundling."""
import json
import re
from pathlib import Path

points = []
for feature in json.loads(Path("fuel.json").read_text())["features"]:
    tags = feature["properties"]
    if tags.get("amenity") != "fuel":
        continue
    if not any(re.search(r"\b(?:tank[ -]*)?ono\b", tags.get(k, ""), re.I) for k in ("name","brand","operator")):
        continue
    shape = feature["geometry"]
    coords = shape["coordinates"]
    if shape["type"] == "Point":
        lon, lat = coords
    elif shape["type"] in ("Polygon", "MultiPolygon"):
        ring = coords[0] if shape["type"] == "Polygon" else coords[0][0]
        lon, lat = [(max(axis)+min(axis))/2 for axis in zip(*ring)]
    else:
        continue
    city = tags.get("addr:city") or tags.get("addr:place") or tags.get("addr:street") or ""
    city = re.sub(r"[^\w .-]", "", city)[:40]
    points.append(f"{lat:.5f},{lon:.5f},{city}")
stamp = Path("snapshot.txt").read_text().strip()
print("::notice::Snapshot "+stamp+" count "+str(len(points)))
lines = sorted(set(points))
for i in range(0,len(lines),10):
    print("::notice::Stations "+str(i)+" "+"|".join(lines[i:i+10]))
assert len(lines) >= 35 and stamp
Path("stations.csv").write_text("\n".join([stamp]+lines)+"\n")
