# Performance

The current baseline. It describes one run only, and a new measurement replaces it. See [Measuring performance](development.md#measuring-performance).

- **Commit:** `bedb237`
- **Date:** 2026-12-25
- **Command:** `python scripts/measure/measure.py --side before=main --side after=HEAD` (the figures below are the `after` side)
- **Runs:** three a side, alternating, with seed `12345` on dedicated servers without a player

| Setting | Value |
| --- | --- |
| Processor | AMD Ryzen 9 5900HX with Radeon Graphics |
| Memory | 31 GB |
| System | Windows 10.0.26300 |
| Java | openjdk version "21.0.7" 2025-04-15 LTS |
| Minecraft and NeoForge | 1.21.1, 21.1.268 |
| Power source | plugged in |
| Windows power plan | Balanced |
| G-Helper mode | Balanced |
| G-Helper GPU | mode 1, auto 1 |

## Results

Median, with the fastest and slowest run. "World start" is the time the server reports. "New area" is the loading of 256 chunks.

| Scenario | World start | New area |
| --- | --- | --- |
| No landmarks | 7.5 s (7.5 to 7.7) | 8.6 s (8.5 to 8.6) |
| Six landmarks, `spacing` 8 | 9.7 s (9.6 to 9.8) | 11.1 s (11.0 to 11.5) |
| Six landmarks, `spacing` 4 | 14.1 s (14.0 to 14.7) | 18.4 s (18.0 to 18.5) |
| Six landmarks, `spacing` 1 | 43.3 s (41.5 to 44.0) | 61.5 s (61.0 to 62.0) |
| One large and one small, `spacing` 16 | 7.5 s (7.3 to 7.6) | 9.5 s (9.2 to 9.6) |
| One large and one small, `spacing` 4 | 8.0 s (7.9 to 8.0) | 9.7 s (9.6 to 9.8) |
| 50 landmarks | 11.8 s (11.3 to 12.2) | 15.0 s (14.5 to 15.2) |

| `/steadings locate`, mean of five points | Time |
| --- | --- |
| The example outpost alone | 0.3 s (0.2 to 0.3) |
| The example outpost and 50 other landmarks | 1.1 s (1.0 to 1.1) |

The watchdog is off (`max-tick-time=-1`), since `spacing` 1 loads the area in one tick of more than 60 s.
