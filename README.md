# MiniHUD Tempofork

A client-side Fabric fork of [MiniHUD](https://github.com/maruohon/minihud) by masa, with newer versions maintained by [Sakura Ryoko and contributors](https://github.com/sakura-ryoko/minihud).

## Install

Pick your Minecraft version below. Install Fabric Loader, the matching [MaLiLib](https://modrinth.com/mod/malilib) and **one** Tempofork JAR in your mods folder. Remove the original MiniHUD JAR first. Both use the same mod ID and config.

- Enable **infoTimeHours** to show world age in hours. At 20 ticks per second, 72,000 ticks display as 1.000 hour. This measures world ticks, so server lag and pauses affect it. It does not measure individual playtime.
- **infoTimeWorld** and the formatted Minecraft clock remain independent.
- The real-time default is `dd.MM.yyyy HH:mm:ss`. Saved preferences win. If you still see dashes, reset **dateFormatReal** or set **dateFormatType** to **Formatted** and **dateFormatString** to that pattern.
- Speed follows upstream. The 1.21 and 26 series builds offer **Speed Units** with km/h.

## Fabric releases

| Minecraft | MiniHUD | Required MaLiLib |
|---|---|---|
| [26.4, 26.4.1](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-26.4.1-r1) | 0.42.1 | `>=0.31.1- <0.32.0-` |
| [26.3](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-26.3-r1) | 0.41.3 | `>=0.30.3- <0.31.0-` |
| [26.2](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-26.2-r1) | 0.40.8 | `>=0.29.7- <0.30.0-` |
| [26.1, 26.1.1, 26.1.2](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-26.1.2-r1) | 0.39.12 | `>=0.28.13- <0.29.0-` |
| [1.21.11](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.21.11-r1) | 0.38.17 | `>=0.27.21- <0.28.0-` |
| [1.21.9, 1.21.10](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.21.10-r1) | 0.37.6 | `>=0.26.4- <0.27.0-` |
| [1.21.6, 1.21.7, 1.21.8](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.21.8-r1) | 0.36.7 | `>=0.25.6- <0.26.0-` |
| [1.21.5](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.21.5-r1) | 0.35.4 | `>=0.24.3-` |
| [1.21.4](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.21.4-r1) | 0.34.8 | `>=0.23.5-` |
| [1.21.2, 1.21.3](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.21.3-r1) | 0.33.10 | `>=0.22.8-` |
| [1.21, 1.21.1](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.21.1-r1) | 0.32.60 | `>=0.21.10-` |
| [1.20.5, 1.20.6](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.20.6-r1) | 0.31.0 | `>=0.19.0` |
| [1.20.3, 1.20.4](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.20.4-r1) | 0.30.2 | `>=0.18.1` |
| [1.20.2](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.20.2-r1) | 0.29.1 | `>=0.17.0` |
| [1.20.1](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.20.1-r1) | 0.27.1 | `0.16.x` |
| [1.19.4](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.19.4-r1) | 0.26.2 | `0.15.x` |
| [1.19.3](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.19.3-r1) | 0.25.0 | `0.14.x` |
| [1.19.2](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.19.2-r1) | 0.23.3 | `0.13.x` |
| [1.19.1](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.19.1-r1) | 0.23.2 | `0.13.x` |
| [1.19](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.19-r1) | 0.23.0 | `0.13.x` |
| [1.18.2](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.18.2-r1) | 0.22.1 | `0.12.x` |
| [1.18.1](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.18.1-r1) | 0.21.5 | `>=0.11.8 <0.12` |
| [1.18](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.18-r1) | 0.19.0-dev.20211204.230657 | `>=0.10.0-dev.26 <0.11` |
| [1.17.1](https://github.com/TempoAres/minihud-tempofork/releases/tag/tempo-1.17.1-r1) | 0.20.0 | `>=0.10.0-dev.25 <0.11` |

## Audit and builds

The nine original Tempofork JARs from 1.17.1 through 1.21.4 had a 72,000-tick hour counter in place of the raw world clock. They used m/s and the upstream `yyyy-MM-dd HH:mm:ss` pattern. The 1.17.1 Java diff against [the beacon branch](https://github.com/maruohon/minihud/commit/cc4f1075054b080092f43f0824203aec1745c74c) was confined to InfoToggle and RenderHandler. This release keeps that beacon overlay. Newer MaLiLib versions use a fixed date in Regular mode, so Tempofork selects Formatted by default.

The root Java project is the 1.17.1 port. Each release includes a separate Java source archive. All tags point to the same matrix builder. Use Python 3.10+, Git and a JDK 16 or newer from the repository root.

```sh
python3 ports/build.py
python3 ports/sources.py
```

Append one or more targets such as `1.17.1 1.21.11 26.4.1` to either command. Outputs go to `build/releases`. The [manifest](ports/versions.json) pins the MiniHUD version, Minecraft versions, Modrinth URL, SHA-512, GitHub owner and revision per target.

The release builder applies the changes to hash-checked upstream Fabric binaries with ASM. This preserves bundled dependencies and version-specific mappings without requiring historical Loom snapshots. For 1.17.1 it retains the earlier fork's beacon build and restores the two clock classes from official 0.20.0 before applying the changes. The Java exports for 1.18, 1.20.1 and 1.20.2 use the nearest available upstream sources, which differ from the distributed upstream binaries. Use the binary builder to reproduce the releases.

Checks cover the hour calculation, both Java date formatters, bytecode data flow, simulated HUD dispatch and archive integrity. The releases have not been tested inside Minecraft.

Distributed under [LGPL v3](LICENSE.txt). See also [GPL v3](ports/COPYING).
