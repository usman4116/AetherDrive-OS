# Architecture decisions

Dash owns activity lifecycle, view composition and runtime consent. Android LocationManager supplies GPS fixes in the foreground. Motion is a pure Java state machine and speed selector. Link isolates RFCOMM transport and Elm parses a strict subset of replies. Mount supplies independent heading only after explicit opt-in. Car uses a depth-buffered OpenGL ES context on a separate render thread. Atlas draws a local road graph and rejects routes calculated for obsolete targets or origins. Roads parses bounded UTF-8 and performs directed Dijkstra searches. A single worker serializes imports and route search. Player uses a platform MediaSession and audio focus.

Storage is private per-install SharedPreferences for settings and a bounded per-profile journal, with an atomic rename for validated map updates. Profiles are convenience selections, not access control. No location trail is written by the app. The built-in receiver uses Kotlin, protobuf and Android TLS. Projection handles USB accessory mode and Bluetooth-assisted local Wi-Fi sessions. Android INTERNET permission enables local sockets. D8 packages the receiver separately in classes2.dex. The embedded region is precompiled. User imports retain the bounded text parser. The small graph is designed for local experiments. Move large structured journals to SQLite and partition graphs before extending geographic coverage.

## Historical candidate screening before 0.2

For current integrated components see receiver/CHANGES.md and THIRD_PARTY_NOTICES.md. The table below describes the initial review.

See docs/candidates.txt for GitHub HEAD identifiers, reported SPDX fields and fetched files. These are reference snapshots, not included dependencies. HEAD may change. This is a preliminary review of metadata, readmes, available licenses and two Android build files. No candidate was compiled, security audited, measured on ARM or cleared for redistribution as part of this application.

| Candidate | Evidence and decision |
|---|---|
| Open Headunit | AGPL v3, Android, NDK 29, protobuf, Conscrypt, AndroidX. Its external launcher is the first Android Auto handoff. Native protocol code, pairing, authorization and licensing need review before embedding. |
| Uniplay | AGPL v3, min SDK 21, Android Auto and CarPlay protocol subprojects. Early receiver, secondary launcher only. |
| LIVI | GPL v3, multi-platform, hardware video and audio paths. Integration would require native pipeline and adapter verification. |
| SceneView and Filament | Apache 2.0, promising Android PBR path. Shader compatibility, ABI packaging and memory on 1 GB panels are open. Fixed-function ES geometry keeps this build small and limits realism. |
| MapLibre Native | BSD 2-clause candidate for native vector tiles. Tile packaging, fonts, styles and offline resolution need qualification. This build uses a minimal Canvas street renderer. |
| BRouter | MIT, Java and Android offline routing. Priority candidate for expanded regions after validating car profiles and data packaging. |
| Valhalla and OSRM | Native graph preparation and runtime cost remain unmeasured. OSRM reports BSD 2-clause. Valhalla license needs manual confirmation. Neither service is called. |
| Khronos samples, Blender | No blanket sample asset clearance. Blender is a possible authoring tool. Its source license is distinct from rights to models. |
| Sketchfab, OpenGameArt, Poly Pizza | No specific vehicle cleared. Check each mesh, texture, author and distribution grant before import. |
| OpenStreetMap | ODbL data via Geofabrik. Attribution in view and source. No online tiles. |

Upstream reference URLs are listed in docs/PRODUCT_SPEC.md. A later integration requires upstream tests, exact source and license review, ABI and memory measurements, safe handling of USB and wireless input and physical verification.
