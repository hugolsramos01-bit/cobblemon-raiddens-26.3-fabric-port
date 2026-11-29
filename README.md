[![Modrinth](https://img.shields.io/modrinth/dt/GebWh45l?style=for-the-badge&logo=modrinth&label=Modrinth)](https://modrinth.com/mod/GebWh45l)
[![CurseForge Downloads](https://img.shields.io/curseforge/dt/1349231?style=for-the-badge&logo=curseforge&label=Curseforge)](https://www.curseforge.com/minecraft/mc-mods/cobblemonraiddens)
[![Discord](https://img.shields.io/discord/1355016729679499284?style=for-the-badge&logo=discord&label=Discord)](https://discord.gg/6jBar3y6nt)
[![GitHub](https://img.shields.io/badge/GitHub-565656?style=for-the-badge&logo=github)](https://github.com/necro50n3/cobblemon-raiddens)

# Cobblemon Raid Dens — Fabric 26.3 port

This is an experimental community port of Cobblemon Raid Dens for Minecraft 26.3 and Fabric. This integration branch incorporates upstream 0.14.4-era changes on top of the 26.3 port, but is not yet validated as fully equivalent to upstream. The original mod was created by [necro50n3 and contributors](https://github.com/necro50n3/cobblemon-raiddens). Its MIT license and copyright notice are included in [LICENSE](LICENSE).

The port targets Minecraft 26.3, Fabric and Cobblemon 1.8.4. It requires compatible 26.3 builds of Cobblemon and Asymmetric Battles API, plus Fabric API, Fabric Language Kotlin and GeckoLib. See `gradle.properties` for the versions used by this source tree. The 1.21.1 builds of these mods are not substitutes for their 26.3 ports.

Related projects: [Cobblemon 1.8.4 / Fabric 26.3 candidate](https://github.com/hugolsramos01-bit/cobblemon-26.3-fabric-port/tree/fabric/26.3-cobblemon-1.8.4), [Asymmetric Battles 26.3 port](https://github.com/hugolsramos01-bit/asymmetric-battles-26.3-port), [RCT API 26.3 source port](https://github.com/hugolsramos01-bit/rctapi-26.3-fabric-port), [original Asymmetric Battles API](https://github.com/necro50n3/asymmetric-battles-api), and [original Raid Dens](https://github.com/necro50n3/cobblemon-raiddens). The original projects' links are for attribution, not compatible 26.3 downloads.

## Current status

This is a source-first development candidate, not a finished release. The automated checks cover selected raid battles, shared damage and shield scripts, a boss executing two actions in a turn, reward delivery and trainer ownership, default pouches for all seven tiers, and a client opening a tier-one pouch in singleplayer. A dedicated server with the port and its dependencies has started, reloaded data and stopped cleanly outside Gradle.

**Still open:** a raid with two real players, join and disconnect behavior over the network, SOS integration, a complete player-driven victory and reward flow, and a clean client connecting to a dedicated server. Some multi-player cases have only been exercised with simulated server-side players. The latest loot-table reload fix has also passed a standalone server startup and reload check, without a player connected.

See the [port review](docs/port-26.3-review.md) for exact versions and test limitations, and the [test checklist](docs/raid-dens-test-checklist-26.3.md) for scenarios awaiting validation. No binary release is published in this repository.

Pokemon's raid dens have finally made their way to Cobblemon! Face the MIGHTY raid Pokemon in an epic battle just like in the main series.

![Raid Crystal](https://i.imgur.com/vkJYS5d.png)

## Features
- Raid crystals are generated in the overworld ranging from Tier 1 to Tier 7.
- Base mod contains all Cobblemon from Tier 1 to Tier 5.
- Host a raid, or join one that has already started.
- The raid boss' health pool is SHARED between all battlers.
- Obtain the Pokemon as well as receive extra rewards for completing the raid.
- Fully configurable!

![Raid Boss](https://i.imgur.com/u5zD078.png)

## Raiding
- The first person to join a raid will become the host.
- All raid participants will be teleported into a separate dimension containing the raid Pokemon.
- The host can accept and deny future join requests while the raid is active.
- All players can start their own battles simultaneously.
- The boss' health is synced across all battlers.
- Once your Pokemon has fainted, you cannot rejoin the battle, but you will still receive the rewards if the raid is cleared.
- Once the boss is defeated, you can receive the Pokemon in your chosen Pokeball, as well as a Raid Pouch with random item rewards.

## Developer / Addon Features
- Create custom raid bosses with a datapack.
- Assign item tags or data components for raid key requirements.
- Edit existing and create variations of raid bosses using boss additions.
- Specify raid spawn buckets using raid buckets.
- Create and assign custom raid dens or a pool of raid dens for each raid boss.
- Create custom scripted events to make raid battles even more challenging.

## Dependencies
- Minecraft 26.3 and Fabric Loader
- Fabric API and Fabric Language Kotlin
- A compatible Cobblemon 1.8.4 / Minecraft 26.3 port
- A compatible Asymmetric Battles API / Minecraft 26.3 port
- GeckoLib for Minecraft 26.3

The source build currently takes the Cobblemon common/Fabric JARs and the
Asymmetric Battles Fabric JAR from sibling development directories by default.
To use other paths, set Gradle properties `cobblemonCommonJar`,
`cobblemonFabricJar`, and `asymmetricBattlesJar` to the corresponding files.
These are local build inputs, not bundled copies. See the [port review](docs/port-26.3-review.md)
for validation and distribution limitations.

## Optional Compatibilities
- Mega Showdown: Tera, Dynamax and Mega raids supported! (Addons required)
- CobbleDollars: Raids give a configurable amount of currency!
- RCT API: Enables the RCT AI config for Raid Bosses!
- Jade / WTHIT: See raid details, including the raid boss!
- [And More!](https://github.com/necro50n3/cobblemon-raiddens/wiki/Compatibilities)
![Jade Compat](https://i.imgur.com/Zw6mWA2.png)

### For more information, visit the [Wiki!](https://github.com/necro50n3/cobblemon-raiddens/wiki)
