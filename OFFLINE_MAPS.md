# Local maps
The bundled Lahore extract includes major roads, residential streets and named places. Bounds are 31.32–31.67 N and 74.13–74.52 E. Roads are simplified and some are disconnected. This is a street graph, with no satellite imagery, addresses, live traffic or buildings. A different region can be opened in Settings from local storage or a USB document provider. A successful import replaces the active local file. The built-in file remains in assets.

While parked, tap the map header to search for part of a street name. Each name maps to one representative point. Confirm the area before use. Orange marks the destination. The blue dot requires fresh GPS. Drag to pan, use plus and minus to zoom and select Center in Map to resume following. North stays up. Position more than 100 m from a vertex suspends routing. A* calculates a shortest-distance route on a worker. Progress along the route advances the line. Leaving the path triggers recalculation. The optional purple route uses a penalty on overlapping edges and is offered only if distinct and at most 60% longer. Swap changes the active route before departure. No time or traffic optimization is performed. The banner reports remaining graph distance and next angle or name change. Visual guidance is experimental. Missing restrictions, incomplete roads, grade separation, disconnected components, clipped boundaries, implicit one-ways and snapping to a parallel road can produce incorrect or illegal instructions. Never rely on it for driving.

## Build a region
Install NumPy, SciPy and osmium 4.4.0 for Python 3.12 and obtain a licensed OSM PBF. The source for the bundled extract was https://download.geofabrik.de/asia/pakistan-latest.osm.pbf with SHA-256 e2f81be71ad5300838dbebbf85e1ea86804eb91be18b31f0610b30980e03195c. The latest download changes over time. The exact derived database is included in the repository.

    python scripts/lahore.py pakistan-latest.osm.pbf Lahore.admap
    gzip -nc Lahore.admap > app/src/main/assets/Lahore.admap.gz
    python scripts/places.py pakistan-latest.osm.pbf > places.raw
    python scripts/index-places.py Lahore.admap places.raw app/src/main/assets/places.txt

The place index links one point per name to the closest node within 150 m in the largest strongly connected component. The result can be a different entrance or parallel road. For a more precise location, hold a point on the map and confirm the suggested pin. The imported text format does not include places.

To generate a smaller area for import instead, run

    python scripts/map.py pakistan-latest.osm.pbf Lahore-UMT.admap 31.451 74.294 .038

The final arguments are latitude, longitude, half-width in degrees. Reduce area to fit 60,000 vertices, 55,000 segments and 4 MB. The first line is the lowercase SHA-256 of the remaining UTF-8 text. Body starts with a vertex count, then latitude longitude pairs, then zero-based source, destination, bidirectional flag and street name per line. Retain the ODbL notices. Use OSM-based packages only, as attribution is fixed.

The trip footer estimates minutes from remaining route length and current speed at 5 km/h and above. This is a constant-speed estimate without congestion or stopping time. Settings → Offline voice cues uses an installed English voice marked as offline. The next maneuver may be announced inside 300 m and again inside 65 m. Missing voice data leaves visual guidance available. Cues end when the activity pauses or GPS expires. No road qualification has been performed.
