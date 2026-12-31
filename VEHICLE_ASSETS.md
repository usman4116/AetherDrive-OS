# Vehicle geometry
AetherSync Technology originals under Apache 2.0. Shape.types supplies hatchback, sedan and SUV proportions, Car generates extruded panels, dark windows, wheel cylinders and rotating spokes. No exact make, year, generation or variant is represented. Vehicle names are profile text. Presets in vehicles/ are generic, with integrity hashes in SHA256SUMS. No external mesh or texture paths are read.

    python scripts/body.py Compact 3.65 1.53 .72 Compact.adbody

Choose Garage → Import body dimensions. Body payload is one name, length in metres, height in metres and cabin length fraction. Only 3–5.5 m, 1.3–2 m and 0.45–0.85 are accepted respectively. A SHA-256 header covers the payload. For a static shell, use the separate Garage → Load static GLB body command. Import only assets you own or have permission to use.

## Restricted GLB 2.0 support

Use one untransformed node, mesh and triangle primitive. Apply transforms before export. X points forward and Y points up. Supply tightly packed float32 positions and optional unsigned 16-bit or 32-bit indices. Use one embedded binary buffer. The limits are 2 MiB, 64 KiB JSON, 90,000 positions and 30,000 triangles. External buffers, images, skins, animations and required extensions are rejected. The renderer normalizes length and applies local paint and flat shading. Imported models have no animated wheels or materials. The model is local to its driver and excluded from portable backups. Remove it to restore procedural wheels.
