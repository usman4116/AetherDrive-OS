# Device matrix

| Environment | Evidence | Open questions |
|---|---|---|
| Linux x86-64 JDK 21 | Pure Java tests and SDK packaging | No Android hardware |
| Android API 27 AOSP x86 | See TEST_REPORT.md | Software rendering and synthetic sensors only |
| ARMv7 / ARM64, API 26+ | DEX only, no native app libraries | Installation, OEM firmware, GL, Bluetooth and GPS unverified |
| Allwinner, Rockchip, MediaTek, Qualcomm, UIS7862, TS10 | Untested | Test separately on each firmware |
| ELM327, Android phones, iPhone, USB dongles | No hardware available | No receiver or adapter qualified |

Bench plan for 1, 2, 4 and 6 GB units at 800×480, 1024×600, 1280×720 and ultrawide. Record OS, RAM, firmware, GPU, screen density, storage, app hash, permissions, sensor availability, results and sanitized logs. Target cold startup under 4 seconds, balanced rendering above 18 fps and PSS below 120 MiB with the included map. These are goals, not measured results. Collect am start -W, dumpsys meminfo os.aether, dumpsys gfxinfo os.aether framestats and thermal readings over 30 minutes. Test touch and readability in day and night lighting. Do not drive while operating test controls.
