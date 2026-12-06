[![Modrinth](https://img.shields.io/modrinth/dt/GebWh45l?style=for-the-badge&logo=modrinth&label=Modrinth)](https://modrinth.com/mod/GebWh45l)
[![CurseForge Downloads](https://img.shields.io/curseforge/dt/1349231?style=for-the-badge&logo=curseforge&label=Curseforge)](https://www.curseforge.com/minecraft/mc-mods/cobblemonraiddens)
[![Discord](https://img.shields.io/discord/1355016729679499284?style=for-the-badge&logo=discord&label=Discord)](https://discord.gg/6jBar3y6nt)
[![GitHub](https://img.shields.io/badge/GitHub-565656?style=for-the-badge&logo=github)](https://github.com/necro50n3/cobblemon-raiddens)

# Cobblemon Raid Dens — Fabric 26.3 port

This is an experimental community port of Cobblemon Raid Dens for Minecraft 26.3 and Fabric. This integration branch incorporates upstream 0.14.4-era changes on top of the 26.3 port, but is not yet validated as fully equivalent to upstream. The original mod was created by [necro50n3 and contributors](https://github.com/necro50n3/cobblemon-raiddens). Its MIT license and copyright notice are included in [LICENSE](LICENSE).

**Client and server must use the same port build.** The `dev.2` and later candidates change raid-request network packets relative to earlier builds; mixed-version behavior has not been tested.

The port targets Minecraft 26.3, Fabric and Cobblemon 1.8.4. It requires compatible 26.3 builds of Cobblemon and Asymmetric Battles API, plus Fabric API, Fabric Language Kotlin and GeckoLib. See `gradle.properties` for the versions used by this source tree. The 1.21.1 builds of these mods are not substitutes for their 26.3 ports.

Related projects: [Cobblemon 1.8.4 / Fabric 26.3 candidate](https://github.com/hugolsramos01-bit/cobblemon-26.3-fabric-port/tree/fabric/26.3-cobblemon-1.8.4), [Asymmetric Battles 26.3 port](https://github.com/hugolsramos01-bit/asymmetric-battles-26.3-port), [RCT API 26.3 source port](https://github.com/hugolsramos01-bit/rctapi-26.3-fabric-port), [community port index](https://github.com/hugolsramos01-bit/cobblemon-26.3-ecosystem), [original Asymmetric Battles API](https://github.com/necro50n3/asymmetric-battles-api), and [original Raid Dens](https://github.com/necro50n3/cobblemon-raiddens). The original projects' links are for attribution, not compatible 26.3 downloads.

## Current status

This is an experimental development candidate, not a finished release. The [dev.4 pre-release JAR](https://github.com/hugolsramos01-bit/cobblemon-raiddens-26.3-fabric-port/releases/tag/raiddens-0.14.4-26.3-dev.4) fixes crystal interaction on 26.3 and is intended for matching client and server builds. An automated client connected to a disposable dedicated server and entered a generated den with an empty hand and with an unrelated item; a key-required den rejected missing or incorrect keys and accepted and consumed a valid one. The server GameTest suite passed all 48 required tests. These tests do not establish authenticated multiplayer or a complete raid victory and rewards. Automated checks also cover selected raid battles, shared damage and shield scripts, reward delivery and trainer ownership, and default pouches for all seven tiers. An automated client has used a pouch and retried a reward on a local dedicated test server. A separate dedicated server outside Gradle has tested startup, clean-restart persistence of synthetic pending rewards and raid closures, crystal close processing, and natural crystal generation with accelerated rates.

The `dev.3` candidate also reserves regions whose interrupted raids could not
be recovered, preventing new raids from reusing them until recovery succeeds.
On 2 December 2026, the code passed the Fabric build and server GameTest suite
with 48 registered tests; optional scenarios without their dependencies or
explicit opt-in were skipped. This does not replace an external-client or
multiplayer test.

**Still open:** a raid with two real players, join and disconnect behavior over the network, SOS integration, a complete player-driven victory and reward flow, and a clean client connecting to a dedicated server. Some multiplayer cases have only been exercised with simulated server-side players. The standalone tests did not connect a player; they do not replace an end-to-end raid or visual checks. The pre-release remains experimental.

See the [port review](docs/port-26.3-review.md) for exact versions and test limitations, and the [test checklist](docs/raid-dens-test-checklist-26.3.md) for scenarios awaiting validation.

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
