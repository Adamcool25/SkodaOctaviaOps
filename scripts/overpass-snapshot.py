"""Feed the same review process from the public Overpass endpoint."""
from pathlib import Path
import json

data = json.loads(Path("overpass.json").read_text())
assert not data.get("remark")
points = []
for item in data["elements"]:
    pos = item.get("center", item)
    points.append({"properties": item["tags"], "geometry": {
        "type":"Point", "coordinates":[pos["lon"],pos["lat"]]}})
Path("snapshot.txt").write_text(data["osm3s"]["timestamp_osm_base"])
Path("fuel.json").write_text(json.dumps({"features":points}))
