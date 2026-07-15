import json, sys

fc = json.load(open(sys.argv[1]))
polys = []
for f in fc["features"]:
    g = f["geometry"]
    if g["type"] == "Polygon":
        polys.append(g["coordinates"])
    elif g["type"] == "MultiPolygon":
        polys.extend(g["coordinates"])

merged = {"type": "Feature", "properties": {},
          "geometry": {"type": "MultiPolygon", "coordinates": polys}}
json.dump(merged, open(sys.argv[2], "w"))
print(f"merged {len(polys)} polygons")
