# Vehicle geometry
AetherSync Technology originals under Apache 2.0. Shape.types supplies hatchback, sedan and SUV proportions, Car generates extruded panels, dark windows, wheel cylinders and rotating spokes. No exact make, year, generation or variant is represented. Vehicle names are profile text. Presets in vehicles/ are generic, with integrity hashes in SHA256SUMS. No external mesh or texture paths are read.

    python scripts/body.py Compact 3.65 1.53 .72 Compact.adbody

Choose Garage → Import body dimensions. Body payload is one name, length in metres, height in metres and cabin length fraction. Only 3–5.5 m, 1.3–2 m and 0.45–0.85 are accepted respectively. A SHA-256 header covers the payload. This importer cannot load GLB or glTF. A future format will need signed provenance, triangle and texture budgets, author, licensing, materials, wheel pivots and supported model years.
