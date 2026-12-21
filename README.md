# Scannable — **1.7.10-GTNH Special Edition**

> **This is the 1.7.10-GTNH Special Edition: a 1.7.10 port of Scannable for GregTech: New Horizons 2.9.2, verified on Java 25.**

[中文说明见 [README.zh-CN.md](README.zh-CN.md).]

Scannable adds a scanner item and a set of scanner modules. Using the scanner
brings up overlays that highlight nearby points of interest — animals, monsters,
ores, fluids, blocks and structures — depending on which modules are installed.

This fork ports the mod to Minecraft 1.7.10 for GTNH, adds GregTech ore support,
and is released under the **MITNC-1.0 (MIT + NO CLAUDE)** license, with the
original MIT notice preserved for the upstream Scannable code.

## What this fork adds

- **1.7.10 port.** Rebuilt against Forge 1.7.10 with the RetroFuturaGradle
  toolchain, so it loads on GTNH 2.9.2 alongside GregTech 5 Unofficial.
- **GregTech ore support.** A dedicated ore adapter reads GT's own ore
  dictionaries, so scanner results follow GT's material naming and colors
  instead of vanilla ore blocks. Ore variants (normal / small / rare) map to
  GT's own `ore.mix.*` names.
- **Dark ore visibility.** Ores whose color is nearly black — barren coal,
  lignite — used to be invisible against dark stone: a black fill over dark grey
  is a no-op at any alpha. Dark results now get a near-white rim computed from
  their own hue, a near-opaque fill and a wider outline drawn in its own pass, so
  coal and poor coal read as a solid black volume with a bright edge instead of
  disappearing.
- **Scan results no longer vanish.** Results are released in waves driven by
  time rather than by a flag that the charging state could clear, and charging
  no longer cancels an in-flight scan.

## Requirements

| | |
|---|---|
| Minecraft | 1.7.10 |
| Loader | Forge (GTNH 2.9.2 ships this) |
| Java | 25 (verified), Java 8 for the compile toolchain |
| GregTech | Optional; GT 5.09.54.277 tested |
| CoFH Core / IC2 | Optional; charged-scanner support only |

The mod works without GregTech, CoFH Core and IC2. Those integrations are
detected at runtime.

## Installation

1. Download the jar from [Releases](../../releases).
2. Drop it into `.minecraft/mods` (or your GTNH instance's `mods` folder).
3. Remove any other Scannable jar — only one version may be installed.

## Downloads and versioning

Every release is built by GitHub Actions and attached to a tagged release:

- Tag and version both follow `1.0.1-GTNH`, `1.0.2-GTNH`, `1.0.3-GTNH`, …
- The patch digit goes up by one for every change; the jar name carries the same
  version, so a downloaded file always matches its release tag.
- Each release description summarizes what changed since the previous one.

Builds are unsigned and reproducible from the tag: the workflow compiles with
the checked-in Gradle wrapper against the public GTNH Maven, with no local mod
jars required.

## Building from source

```bash
./gradlew build
```

The jar lands in `build/libs/`. Optional integrations resolve in one of two
ways, and either works on its own:

- `-PgtnhModsDir="<path to your GTNH mods folder>"` compiles against the real
  jars, which keeps the compile classpath identical to the runtime one.
- With no such folder, GregTech and GTNHLib are pulled from the public GTNH
  Maven, and CoFH Core / IC2 fall back to compile-only stubs in `stubs/`. The
  stubs are never packaged into the jar.

To build a specific version, pass it in: `./gradlew build -PmodVersion=1.0.3-GTNH`.

## License

This fork is released under the **MIT + NO CLAUDE License (MITNC-1.0)** — see
[LICENSE](LICENSE) for the full text. It is MIT-style permissive terms for
everyone except **Anthropic, PBC and its affiliates**: the license adds a "NO
CLAUDE" exclusion that reserves all rights against them, so MITNC-1.0 is a
source-available license rather than an OSI-approved open-source license.

The original Scannable code and assets remain under the MIT License, and its
copyright notice is preserved in [LICENSE](LICENSE):

> Copyright (c) 2017-2026 Florian "Sangar" Nücke

All images, textures and localization strings remain public domain (CC0 1.0)
per the original license. Modpacks may use this mod freely; keeping the license
and credits is all that is asked.

## Credits

- **Sangar (MightyPirates)** — original Scannable, its API and its assets.
- The GTNH team — GregTech, GTNHLib and the 1.7.10 toolchain this port builds on.

Not affiliated with or endorsed by the original author. Bug reports about this
port belong here, not upstream.
