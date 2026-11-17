# Fabric 26.3 port review

The port branch starts from Raid Dens 0.13.3 at upstream commit `3df707ce`. The upstream `master` revision examined on 16 November 2026 was `36d4809c`, with 71 commits and 397 changed files since that base. Published upstream releases include 0.14.3 for Minecraft 1.21.1. These releases are a separate upgrade from this 26.3 port.

Notable upstream changes include raid adventures and their reward flow, fixes to party and PC synchronization, multiplayer join/deny behavior, and a fix to crystal placement in world generation. The 26.3 port already places crystals in its own `RaidDenFeature`; the later upstream generation fix targets a different implementation. Equivalence in natural world generation still needs runtime verification. The later party, adventure and reward fixes require individual analysis before adopting them.

The port history contains `common/libs/CobblemonSizeVariationFabric-1.4.0+1.7.0.jar`, inherited from upstream commit `5b1cde29` and used as a compile-only dependency. Its embedded Fabric metadata declares `All-Rights-Reserved`. The port's generated JAR was inspected and did not contain that dependency as a nested JAR. The history and build dependency need a redistribution review before making this branch public.

The Raid Dens source is MIT licensed. The Fabric JAR task includes the root copyright and license text as `LICENSE_cobblemonraiddens`. Cloth Config is nested as a separate dependency; its own metadata and applicable notices must be checked for the exact release artifact.

On 16 November 2026, `:fabric:jar :fabric:runGameTest` passed all seven required server tests against the 1.8.2 development dependency. The client GameTest loaded GeckoLib models, animations and textures and rendered world and item scenarios. A rebuilt Fabric JAR containing the MIT notice has SHA-256 `950832e3f012a4bb67836a5381f398591998c96eaf945b127d91d0ff5d7b1e04`. The exact JAR started an isolated external dedicated server with Cobblemon 1.8.4 and shut down cleanly. No player joined that server during this check.

The multiplayer checklist in `raid-dens-test-checklist-26.3.md` remains applicable. These runs do not establish behavior of two external players, a complete raid, or natural raid generation in the dedicated server.
