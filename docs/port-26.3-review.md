# Fabric 26.3 port review

## 6 December 2026: crystal interaction on 26.3

The dev.3 crystal's item interaction returned `PASS` where Minecraft 26.3
requires `TRY_WITH_EMPTY_HAND` to reach the block's empty-hand interaction.
This could prevent a generated den from starting when clicked without its key.
The dev.4 candidate requests the correct fallback and checks required keys on
the empty-hand path, while preserving re-entry and already-open dens.

An opt-in client GameTest connected to a disposable dedicated server and used
an actual client-to-server block interaction on a generated Zubat den. It
verified entry with an empty hand, entry while holding an unrelated item without
consuming that item, and rejection of empty and incorrect items followed by
entry and consumption of a valid required key. All 48 required server GameTests
also passed with Cobblemon 1.8.4. The client test uses a test-only server lookup
bridge and offline authentication; it does not prove an authenticated multiplayer
raid, victory or reward delivery. No public.4 modpack launcher import is implied.
The packaged dev.4 JAR was additionally installed with the public modpack's
other components in a disposable external client and server: an offline client
joined and received 1,559 trainer records. That external check did not start a raid.

## 5 December 2026: damage comparison test stability

A full 48-test server run against the local Cobblemon 1.8.4 runtime had one
failure: the cheer-attack reload comparison measured 80 and 115 damage, below
the test's required 1.8x ratio. Its independently generated Snorlax bosses had
random stats, and a critical hit could also distort a single-hit comparison.
These are plausible sources of variation; the failed run alone does not prove
the exact cause. The fixture now fixes the boss IVs and nature and uses Battle
Armor to prevent critical hits. No raid production code or released JAR changed.

With that fixture, the full run passed all 48 required tests, followed by a
passing run of the affected test alone. This supports the fixture adjustment but
does not establish that every reload or multiplayer raid path is reliable. A
manual attempt to open a generated den in the public pack was inconclusive and
still needs a controlled client/server investigation.

## Sanitized public-candidate history

This worktree was reconstructed from private integration commit
`748c03edbca0431e278e205a3203e2548344cbc9` using git-filter-repo 2.47.0 to
remove the entire historical `common/libs/` path. The original private
repository and branch remain intact. Before this documentation-only change,
the cleaned candidate and private checkpoint had the identical Git tree
`437143ee13d89a90a3bf2c42634d7a3ced5c6928`. The rewrite changes commit IDs;
the private local clone's `.git/filter-repo/commit-map` records their mapping.
It retains upstream history and attribution but is not ancestry-identical to
the original upstream repository.

The removed path included two Size Variations JAR versions and historical
MoLang JARs. The version 1.4 source branch's original [LICENSE.txt](https://github.com/Cudzer/cobblemonsizevariation/blob/size_variation_1.4/LICENSE.txt)
says all rights reserved, despite the current project pages listing MIT.
The build uses the original externally published 1.4 file as a compile-only
dependency and does not include it in the produced mod JAR. Other dependencies
still need review. Existing older private branches contain the original history;
do not publish those refs. Scan the exact outgoing branch after the rewrite.

The sanitized checkout was rebuilt with JDK 25 on 28 November 2026:
`:fabric:build` passed all 17 required server GameTests. The test exercised
the rewritten checkout with a compatible local Cobblemon 1.8.4/26.3 JAR and
the Asymmetric Battles 1.5.1 integration. It does not establish behavior with
other builds or external multiplayer. A separate `:fabric:runClientGameTest`
also passed its item/model and world-rendering checks in the sanitized checkout.

The sanitized Raid Dens development JAR (SHA-256
`713952febdfe32b85973c7c38e81ecc585a4039820d3fbc45518b3e7b1cec99a`)
was started with Asymmetric Battles 1.5.1 and the public Cobblemon 1.8.4 audit
JAR in a new loopback-only dedicated server; reload and shutdown succeeded.
No players joined. The server logged 27 distinct Cobblemon brewing-recipe
placement warnings. This smoke check did not validate raid gameplay or
multiplayer, and it is not a binary release.

A second standalone start, reload and shutdown included a locally built RCT
API 26.3 candidate. With that candidate loaded, all 17 Raid Dens server
GameTests also passed. Neither check proves battles against RCT trainers or
two-player behavior.

A subsequent 18-test run with RCT API installed exercised the injected RCT
actor selection with a normal trainer and one whose Pokémon has two attacks
per turn. Both produced the expected actor classes. The test is explicitly
skipped when RCT API is absent. It does not execute a full trainer battle or
prove actual multiple moves in a turn.

## 0.14.4 integration in progress — 28 November 2026

This isolated worktree merges upstream `6d3a218e2988e13e1ed3a09dd9c2e1b0ac5f7c3c`
into the 0.14.3 review checkpoint, using the separately adapted Asymmetric
Battles 1.5.1 JAR. It retains the 26.3 serialization, asynchronous boss
lookup and safe Wishing Piece consumption, and adapts the newer dimension
weight selection to reject invalid weights and avoid absent tiers. Existing
`updateRandom()` calls remain binary-compatible, while weights are read on
demand. The code is an integration candidate, not a claim of complete upstream
behavioral equivalence. SOS Encounters remains optional and was not installed
in the tests below.

JDK 25 `:fabric:build` passed with the existing 15 required server GameTests.
The updated suite then passed all 16, including a new test for immediate weight
updates, NaN and empty weights. Its log is
`C:/dev/logs/raiddens-0144-weight-gametest.log`. These do not establish that
the new multi-attack behavior, SOS calls, all loot, multiplayer, or client UI
work end to end. Further review of 0.14.4 changes and interactive client testing
remain required. The historical notes below describe the private integration
before sanitization; see the section above for the public candidate.

The focused client suite also passed in this integration: eight item
translations, ten baked models, shard stages and world rendering were checked
(`C:/dev/logs/raiddens-0144-client-gametest.log`). Afterwards, an upstream
crystal item event was restored, including Wishing Piece dispatch; the updated
server suite passed all 16 tests through the crystal's item-interaction method
(`C:/dev/logs/raiddens-0144-interaction-gametest.log`). This test invokes that
method directly with a simulated server player, not a real networked client.
It checks successful consumption and the exhausted-budget rejection.

A further 17-test server run passed with a RAID-format scenario that builds
the new multi-attack boss actor, checks the initial configured count, verifies
the count assigned for one active player and stops the session cleanly
(`C:/dev/logs/raiddens-0144-multiattack-gametest.log`). This does not yet prove
multiple moves in one turn or behavior with multiple real players.

The port branch started from Raid Dens 0.13.3 at upstream commit `3df707ce`. The upstream 0.14.3 Fabric release for Minecraft 1.21.1 was compared against the 26.3 worktree using the official JAR `C:\dev\logs\raiddens-official-0.14.3.jar` (SHA-1 `599c8165036788794bf9b90f6cd2d4de55108700`). Selected 0.14.3 features and fixes have now been integrated; the port is not claimed to be byte-for-byte or behaviorally identical to upstream.

The 0.14.3 behavior reviewed and integrated in this pass includes configurable Wishing Piece rerolls and tier-range crafting recipes, optional raid-boss generation for eligible Cobblemon species, assigning the winning player's OT to a caught raid reward, and making `/crd forceclear` stop the active raid instance. The Wishing Piece recipes were converted to the 26.3 ingredient format. The two Raidite loot-table entries that warn during 26.3 development are unchanged in the official 0.14.3 JAR; a separate drop-behavior test remains pending. World-generation behavior and complete raid/reward flows still need in-game validation.

The original port history contained `common/libs/CobblemonSizeVariationFabric-1.4.0+1.7.0.jar`, inherited from upstream commit `5b1cde29`. Its embedded Fabric metadata declares `All-Rights-Reserved`, whereas the author’s current CurseForge and Modrinth project pages label the project MIT. Those declarations conflict; the project-page label alone does not establish the terms of this exact older artifact. The previously generated port JAR did not contain it as a nested JAR.

The checked-in copy was replaced with a compile-only dependency on the author's [exact published CurseForge file 7257645](https://www.curseforge.com/minecraft/mc-mods/cobblemon-size-variations/files/7257645). The copy previously in the tree has SHA-1 `3ac2ff9fffc811ce1570a09161779858685e633a`. The earlier private fork branch descends from the upstream commit containing this binary; the separate sanitized candidate is described above. Removing a file from the tip alone is not history sanitization.

On 28 November 2026 the dependency resolved through Curse Maven to that same
SHA-1. In this separate worktree, JDK 25 `:fabric:build` completed and all 15
required server GameTests passed. The resulting development JAR had SHA-256
`918c0e158c5e989e6707ee2a1172f82ad3b11dd7a3379d6dfe99098cc1b51ef0`, included
the Raid Dens license and nested Cloth Config, and did not contain Size
Variations classes or a nested copy. This checks the development build, not a
new client, standalone-server, multiplayer or redistribution validation.
The nested `cloth-config-26.3.158+fabric.jar` declares GNU LGPLv3 in its Fabric
metadata and contains `LICENSE.md`; this is not a determination of every
distribution obligation.

The Raid Dens source is MIT licensed. The Fabric JAR task includes the root copyright and license text as `LICENSE_cobblemonraiddens`. Cloth Config is nested as a separate dependency; its own metadata and applicable notices must be checked for the exact release artifact.

On 16 November 2026, `:fabric:runGameTest` passed all 8 required server tests against Minecraft 26.3 and Cobblemon 1.8.4. These include registry/datapack startup plus Wishing Piece default tier components and the den reroll budget. `:fabric:runClientGameTest` also passed before the subsequent server-side raid cache fix: it baked ten item models, checked translations for eight items, rendered the shard at 0/50/100 charge, and completed world rendering. After the cache fix, `:fabric:build` passed with 8 server GameTests and produced `fabric/build/libs/cobblemonraiddens-fabric-0.14.3+1.8.4+26.3-dev.jar` (SHA-256 `3BD5D9A064BBB26ED1271E11777F19081930C7613565BB03C905EE121C6AE9BB`). This does not include an external dedicated-server run. An earlier external-server check applies only to the older artifact noted in the historical checklist entry, not this updated JAR.

On 17 November, 11 server GameTests passed, including an actual Wishing Piece use in survival, rejection after exhausting its budget, the adventure selection cache, and restoring the budget when the boss-generation method is called without a wish. See `C:\dev\logs\raiddens-review-reset-test.log`. These tests exercise the development environment; the last built JAR and its hash are recorded above. The scheduled natural reset, crafting each recipe, OT on a caught raid reward, complete raids, natural generation, and multiplayer remain unverified.

The same log reports that the Showdown condition receiver was not ready and four status scripts were skipped during reload. Whether and when those scripts are subsequently installed, and their effects during a real battle, require investigation.

On 18 November 2026, the root cause of the Showdown condition receiver warning was traced to `asymmetric-battles-26.3-port` (`ShowdownLoader.java`), which wrote its `index.js` (defining `receiveConditionData`) to `./showdown/sim/index.js` instead of `./showdown/index.js` when Mega Showdown was absent, overwriting Cobblemon's simulator module while leaving `./showdown/index.js` without `receiveConditionData`. `ShowdownLoader` was fixed to write to `./showdown/index.js`, restore any overwritten `./showdown/sim/index.js` from Cobblemon's `data/cobblemon/showdown.zip` without deleting the `./showdown/` folder, and ensure `Dex.dexes[*].conditions.conditionCache.delete(id)` is present across standalone, Genesis Forms, and Mega Showdown `index.js` variants. `StatusEffectsReloadListener.java` was also updated to sync `dataCache.Conditions` and invalidate `conditionCache` across all `Dex.dexes` on `/reload`. In addition, `RaidBoss.getBossEntity()` now initializes `SentOutState` on creation, `RaidInstance` falls back to `session.boss()` and guards `checkFlee()` with `battle.getStarted() && !battle.getEnded()`, `BossNode.startRaid()` avoids overwriting an already-active `RaidInstance`, and `PokemonBattle.stop()` in Cobblemon 1.8.4 is now idempotent (`if (ended) return`).

With these fixes, `:fabric:runGameTest :fabric:jar` passed all 13 required server GameTests (`C:\dev\logs\raiddens-showdown-battle-final.log`), adding:
- `showdownLoaderRecoversCorruptedSimIndexAndSupportsModCombinations` (recovery of overwritten `sim/index.js` preserving custom files, fresh install in Genesis Forms mode, and Mega Showdown mode with `conditionCache` invalidation).
- `raidBattleExecutesShowdownScriptsSharedDamageShieldReloadAndCleanup` (real raid battle execution proving `raidboss`, `shield`, `cheerattack`, and `cheerdefense` load and execute, `|-status|...|shield` and `-raiddamage` shared health sync work, `/reload` invalidates `conditionCache` and applies modified condition multipliers in a subsequent battle, and raid state cleans up from `RaidHelper.ACTIVE_RAIDS`).

The recompiled artifacts were validated together in an external dedicated server (`C:\dev\asymmetric-263-external` and `C:\dev\aventura-184-external-test`) both with Mega Showdown + pre-existing corrupted `showdown/sim/index.js` (`C:\dev\logs\external-server-msd-run.log`) and standalone with a fresh `showdown/` directory (`C:\dev\logs\external-server-standalone-run.log`), including `/reload` and clean `stop` with zero Showdown warnings:
- `Cobblemon-fabric-1.8.4+26.3.jar`: SHA-256 `813ca2c7bf0570c101ffd9cdbe52e1f33312a8fd0d941c65004ac79d0b4f1981`
- `asymmetricbattles-fabric-1.4.2+1.8.4+26.3-dev.jar`: SHA-256 `e24fe918f4aec9724ecb0b3a749306fa518199ed00313ed24d91042862087501`
- `cobblemonraiddens-fabric-0.14.3+1.8.4+26.3-dev.jar`: SHA-256 `77a361396523327b0e063a0529a0100f7ae5d76e421d4d3117cdc79b2b6b0798`
Interactive client UI, natural den worldgen, scheduled natural reset in-game, reward capture OT in-game, and two-player multiplayer remain pending.

## Follow-up verification — 18 November 2026

The three review corrections were hardened and rechecked:

- `RaidNode` passes the `RaidBoss` instance already resolved asynchronously into the new `RaidInstance` constructor. The blocking `.join()` path is gone. The existing four-argument constructor remains for compatibility; it only uses already available boss data and still fails explicitly when that data is unavailable, rather than blocking the server thread.
- Wishing Piece rerolls now consume the item only after the `SetRaidEvent` accepts the new boss and the den is still eligible. Cancellation leaves the crystal and its reroll count unchanged. The old `void generateRaidBoss(...)` method descriptor remains available; the item uses the new boolean `tryGenerateRaidBoss(...)` method. A range with no positive tier weights now fails without selecting a zero-weight tier.
- The Asymmetric Battles loader only repairs the two exact legacy `sim/index.js` snapshots. It backs up the old file once, restores the stock simulator from Cobblemon's bundled archive, leaves unrecognized content unchanged, and recognizes an already-stock Cobblemon file without emitting a warning.

Validation on JDK 25:

- `asymmetric-battles-26.3-port :fabric:build` passed with the final loader implementation.
- `raiddens-014-integration :fabric:jar` passed with the final main sources. The final `:fabric:runGameTest` compiled and ran 15 required tests; 14 passed, including cold-cache boss construction, stock/legacy/custom Showdown index handling, and canceled Wishing Piece rerolls. The one failure was in the existing two-battle Showdown scenario. Log: `C:\dev\raiddens-014-integration\run-gametest-checkpoint\logs\latest.log`. An earlier 14-test run passed all tests before the dedicated cold-cache assertion was added.
- At the time of this run, the battle E2E appeared intermittent: failures alternated between Battle 1 and Battle 2 while waiting for shared health, although a fresh full run had also passed. The follow-up investigation and current validation are recorded below. The full Gradle `:fabric:build` task was not rerun in this follow-up.
- Current Fabric artifacts: Asymmetric Battles SHA-256 `10741C75EEEA27643A5BA88B3A15C4BFAA189701025BE04C9B47BE955B19D066`; Raid Dens SHA-256 `38C316F826DD8A6896B47B1887A2981A9E1AA367CDB1076BDED0E1337787E4B0`.

These are local build outputs only. The broader Raid Dens in-game, client, world-generation, reward-capture, reset-persistence, and multiplayer validations listed above remain open.

### Follow-up on the intermittent E2E test — 18 November 2026

The intermittent shared-health result was traced to the test timing rather than a dropped Showdown instruction. Instrumentation confirmed that `-raiddamage` reached `RaidDamageInstruction` with the correct boss and active raid session. `PokemonBattle.dispatchResult` was a Cobblemon `WaitDispatch`: send-out and move presentation pauses use wall-clock time, while GameTest can advance thousands of simulated ticks in a few real seconds. The old 400-tick timeout could therefore expire with raid damage still queued behind the presentation wait.

The battle test now waits for its setup dispatch queue to drain before sending each move and has a 20,000-tick ceiling so real-time presentation waits can complete. The isolated battle scenario passed twice (`C:\dev\raiddens-014-integration\fabric\run-gametest-raiddamage-verify\logs\latest.log` and `C:\dev\raiddens-014-integration\fabric\run-gametest-raiddamage-repeat\logs\latest.log`), and a complete server GameTest run passed all 15 required tests in 5.713 seconds (`C:\dev\raiddens-014-integration\fabric\run-gametest-full-stability\logs\latest.log`). No production change was needed in `RaidDamageInstruction`. This clears the current local GameTest failure, but additional runs on different machine speeds are still useful before treating the test as proven stable. Client visuals, natural world generation, scheduled reset, reward capture OT, and multiplayer remain separate open validations.

## Client interoperability with RCT trainer (29 November 2026)

A disposable Fabric client GameTest ran RCT Mod 0.19.2 beta with a local development RCT API 0.16.2, Cobblemon 1.8.4, Asymmetric Battles 1.5.1, Raid Dens 0.14.4 and GeckoLib 5.5.7. The client opened a trainer battle, submitted a move via the GUI, and reached the next turn; trainer card click, scroll and drag checks also passed. The test ran in an integrated singleplayer world, not an external server. It did not prove a complete trainer victory, raid battle, multi-attack turn, SOS or multiplayer. Mega Showdown was absent; RCT warned that several trainer teams referenced its missing held items. The local RCT API development dependency was not independently matched to the public candidate artifact in this run.

## Two boss actions in one turn (29 November 2026)

A server GameTest started a RAID-format battle with one mock player and explicitly set the boss's `attacks_per_turn` feature to two after the raid setup. It submitted one player action and verified two separate boss Splash actions in the first Showdown turn. All 19 required server GameTests passed with the public-candidate RCT API development JAR loaded. Because the attack count was forced after setup, this proves the battle engine executed the two actions; it does not validate how multiple players join or set the count. SOS and multiplayer remain pending.

## Shared raid capacity (29 November 2026)

In RAID format all participants share one battle, so counting `getBattles().size()` did not enforce `max_players` correctly and could also accept a challenger after all four actor slots were occupied. `RaidChallengePacket` now checks the number of occupied raid actor slots, respects the configured maximum, and enforces the physical slot count even when `max_players` is unlimited. Other battle formats retain their existing battle-count behavior. A server GameTest checked a configured limit of two and the four-slot limit using synthetic battle actors; all 19 required server GameTests passed with the RCT API candidate loaded. This does not prove network join, reconnection, player departure, or real multiplayer behavior. The locally built JAR for this run had SHA-256 `99c9be3ccfb8c0715274a48931bfb7fa77cd8d4ce69461b5f16fd46499706893`; it has not been validated as a standalone installed artifact or published as a binary.

The JAR identified above was subsequently installed in a fresh isolated dedicated-server directory with Cobblemon 1.8.4, Asymmetric Battles 1.5.1, RCT API 0.16.2, GeckoLib, Fabric API and Fabric Language Kotlin. The server bound to loopback on an ephemeral port, generated a fresh world, reached `Done`, reloaded data (including 942 raid bosses) and shut down cleanly. No player joined; this validates artifact startup and reload, not network raid participation. Existing Cobblemon recipe-book warnings appeared again.

## Shared raid participant departure (29 November 2026)

The RAID-format departure path replaced the leaving actor with a dummy but did not recalculate the boss's attack count before re-requesting AI choices. It now updates the count after freeing the slot and before the AI chooses again. A server GameTest inserted a second mock player through `AsymmetricAPI.setRaidBattleActor`, invoked `addBattle`, then invoked `removePlayer`; it verified attack counts of two and one respectively and that the slot was freed. All 19 required server GameTests passed with the RCT API candidate. This exercises real server-side methods with simulated players; packet delivery, actual network disconnects and concurrent real clients remain unverified.

## Ended battle without a winner (29 November 2026)

A server GameTest reproduced a raid remaining `IN_PROGRESS` after its only battle was stopped without a winner and its only participant had one life. The `BATTLE_ENDED` callback passed a null player into the failure routine; a caught null-pointer exception silently prevented failure processing. The handler now resolves player actors from the battle and processes each available participant, while the removal path detaches an already-ended battle instead of trying to modify its actor slots. The reproducer and all 20 required server GameTests passed with the RCT API candidate loaded. The reproducer uses one mock player and a stopped battle; natural defeat, multi-player battle endings and actual disconnections remain to be validated. The locally built JAR for this revision has SHA-256 `67e28d7158883119cd5295b72c0ae20faa273face20f8110ac114259d6c6fed7`; standalone installation was not retested after this change.

The ended-battle regression suite now also starts a shared RAID battle, inserts a second mock player after battle creation, and verifies that both players are marked failed when the battle is stopped without a winner with one life each. All 21 required server GameTests passed with the RCT API candidate. This covers server-side actor insertion and end processing; it does not simulate actual network transport or a natural knockout.

A further GameTest drove an actual Showdown turn against a low-level Magikarp, verified the `|faint|p1a:` message, and confirmed that a one-life raid marked the participant failed and ended the battle after the natural knockout. The isolated test and the full suite of 22 required server GameTests passed; the full run included the RCT API candidate. The knockout test uses one mock player, so a natural defeat in a shared multi-client raid remains unverified.

The JAR with SHA-256 `67e28d7158883119cd5295b72c0ae20faa273face20f8110ac114259d6c6fed7` was then tested in a fresh standalone Fabric dedicated server with Cobblemon 1.8.4, Asymmetric Battles 1.5.1 and RCT API 0.16.2. It generated a new world, reached `Done`, reloaded data including 942 bosses, and stopped cleanly. The server listened on loopback with an ephemeral port and no player joined; this validates startup and reload only, not battle behavior or network multiplayer. Known Cobblemon recipe-book warnings reappeared.

## Victory reward delivery (29 November 2026)

A server GameTest forced a successful raid and checked the resulting reward queue, then invoked the reward handler with a guaranteed catch and one Poké Ball. It verified that the reward Snorlax was stored in the mock player's PC with the player as original trainer, that the ball was consumed, and that a raid pouch was placed in inventory. The full suite passed all 23 required server GameTests with the RCT API candidate. The test forces victory and calls the handler directly; it does not cover a complete player-driven victory, reward response packet or UI, opening the pouch, its loot table, random capture chances, or multiplayer.

The reward-delivery GameTest was extended to call `RewardResponsePacket.handleServer` rather than the handler directly, and it waits until the reward leaves the queue before checking the Pokémon, original trainer, Poké Ball consumption and pouch. The isolated server GameTest passed. It still forces victory and invokes packet handling directly; network transmission, client UI, duplicate responses, pouch contents and multiplayer remain unverified. The 23-test full suite reported above predates this test change.

## Duplicate reward responses (29 November 2026)

Two consecutive item-only reward responses reproduced a duplication: one queued reward produced two pouches because queue removal ran asynchronously after the second response. The handler now allows one in-progress claim per player, releases the claim after success or failure, performs completion on the server executor, and removes the queued handler only if it is still the same one. A GameTest reproduced two pouches before the change and verifies one after it; a second test confirms that attempting a capture without a Poké Ball preserves the reward and allows a later successful retry. All 25 required server GameTests passed with the RCT API candidate. These tests invoke the server handler directly; client UI, real network delivery and multiplayer remain unverified. The local JAR SHA-256 is `2faf8e06a32c2360a0b8dc5284ede847b5d0181dfd990536b0a443f9112b94b6`; standalone installation has not yet been tested for this revision.

## Full PC during reward capture (29 November 2026)

A GameTest filled a player's PC and reproduced a successful reward claim despite the Pokémon not being stored: `PCStore.add` returned false, but the handler ignored it. The reward handler now checks for space before consuming a ball or catching charm and verifies insertion before completing; English and Brazilian Portuguese messages explain that space is needed. The test checks that a full PC retains the queued reward, ball and charm, and that freeing a slot permits the same reward to be stored. All 26 required server GameTests passed with the RCT API candidate. The test invokes the reward handler directly; a real client, translations in other languages and network interaction remain unverified. Local JAR SHA-256: `516a2a93d62ae888fa58843c73163548edddd73361c904eb950387e88634d4a0`; standalone installation has not been tested for this revision.

The JAR `516a2a93d62ae888fa58843c73163548edddd73361c904eb950387e88634d4a0` was subsequently installed in a fresh isolated dedicated Fabric server with Cobblemon 1.8.4, Asymmetric Battles 1.5.1 and RCT API 0.16.2. It created a new world, reached `Done`, reloaded data including 942 raid bosses and shut down cleanly. The server listened on loopback with an ephemeral port and no players joined; reward behavior was checked by GameTests, not by a client on this server. The known Cobblemon recipe-book warnings appeared again.

## Default raid pouch opening (29 November 2026)

An isolated server GameTest opened a default pouch for each of the seven raid tiers with a mock survival player. Each pouch was consumed and produced at least one inventory item from the installed generated tier loot tables. This tests one random draw per tier and does not establish drop probabilities, verify every item, boss-specific tables, cancellation or inventory-full behavior, or exercise a real client. The full 26-test suite above predates this additional test.

## Boss-specific pouch tables (29 November 2026)

An isolated server GameTest supplied a deterministic test datapack loot table containing one diamond and invoked the pouch reward-list logic for a test boss. With `replace=true`, the result was exactly the custom diamond; with `replace=false`, the result included both default tier-one rewards and the diamond. The test passed. It exercises the list-building method directly, not asynchronous boss lookup, actual opening via a client, or every boss table. `BossLootTable` caches a `LootTable`; how a boss already held by an active session behaves across a datapack reload still needs a dedicated regression test. The full 26-test suite above predates this additional test.

## Boss loot table reload (29 November 2026)

An isolated opt-in server GameTest held a `BossLootTable` instance, performed a real datapack reload, confirmed that the registry replaced its loot table object, and reproduced continued use of the old cached object. The lookup now consults the current reloadable registry when rewards are generated, so a boss retained by an active raid uses the current table. The isolated reload regression passed after the fix. A subsequent standard run reported 29 required tests passing, including an explicit skip of the reload test to avoid affecting other tests; 28 scenarios ran, with the RCT API candidate loaded. The regression checks table identity across reload using unchanged test table contents; changing an actual datapack and opening the pouch through a client remains unverified. Local JAR SHA-256: `6f4b29e441706aaab46d73b72f7179fa927221f89007bb1f86e552b448bf71ad`; standalone installation has not been checked for this revision.

The isolated reload regression was strengthened to change the generated test datapack table from a diamond to a gold ingot, reload it, and verify that the same held `BossLootTable` instance produces gold afterwards. It passed twice; the writable test resource was restored and checked against its source. This test only modifies a resource inside Gradle's build directory and remains opt-in and isolated. Real client interaction is still unverified.

## Client pouch interaction (29 November 2026)

The Fabric client GameTest used a tier-one default raid pouch in a disposable integrated singleplayer world through the client's item-use action. It waited for the serverbound packet and client inventory update, and verified on the integrated server that the pouch was gone and at least one reward item was present. The full client test passed twice, including the existing model and rendering checks. This covers an actual client/integrated-server interaction, not a separate dedicated-server connection, other pouch tiers through the client, boss-specific async lookup, a player-driven victory or multiplayer.

The locally built JAR `6f4b29e441706aaab46d73b72f7179fa927221f89007bb1f86e552b448bf71ad` was subsequently tested in a fresh isolated Fabric dedicated server with Cobblemon 1.8.4, Asymmetric Battles 1.5.1 and RCT API 0.16.2. It generated a world, reached `Done`, reloaded data including 942 bosses, and stopped normally. No player connected; this covers startup and reload, not gameplay on the dedicated server. The known Cobblemon recipe-book warnings reappeared.

## Dedicated server client pouch interaction (29 November 2026)

An opt-in Fabric client GameTest (`:fabric:runClientGameTest -PverifyDedicated`) connected a client to a disposable loopback dedicated test server, used a tier-one pouch through the client item-use action, and verified the pouch was removed and loot arrived in the server inventory. The test passed after removing an unnecessary wait for all chunks to render; an earlier attempt timed out during that render wait before reaching the pouch interaction. The test runs in the development harness with a test-only Cobblemon server lookup bridge and offline authentication; it is not a clean external launcher/JAR installation, an authenticated production server, a complete raid victory, or a two-player test.

## Reward retry from a connected client (29 November 2026)

A dedicated-client GameTest reproduced that accepting a reward with a full PC closed the reward overlay while leaving the reward queued, without presenting a way to retry. The server now resends the existing reward choice when a capture request returns false and the same reward remains queued. The automated client test uses the reward button, verifies that the overlay returns, frees a PC slot, presses the button again and verifies the Pokémon is stored with the player's original trainer ID and the queue is cleared. This passed against Fabric's local dedicated-server test harness with test-only server bridge and offline authentication. A standard server run also reported all 29 tests passing, with the opt-in loot reload case skipped (28 executed). This does not validate a clean external launcher, real accounts or multiplayer. Local JAR SHA-256: `1004984049c6e11a6d721c69e0c668e2959b7771203a39ea04c2c81043d6c65b`; standalone JAR installation was not rechecked for this revision.

## Pending reward reconnect (30 November 2026)

The dedicated-client GameTest now leaves a reward pending, disconnects, reconnects as the same player, verifies that a fresh reward overlay is shown exactly once, and claims the item-only reward. It verifies that the queue is cleared and a new pouch is delivered. The opt-in client test passed in Fabric's local dedicated development harness. This does not test a server restart, persisted reward deserialization, authenticated accounts, an external launcher installation or multiplayer.

## Reward queue save tracking (30 November 2026)

An isolated GameTest reproduced that enqueuing a reward did not mark `RaidHelper` saved data dirty. Claims also removed rewards without marking the saved data dirty. After an earlier save, that could leave disk state stale: a new pending reward might not be written, or a claimed reward might remain in the saved queue. Enqueuing and successful removal now mark the saved data dirty. The isolated test checks both dirty flags and the serialized queue before and after claiming; it passed after the fix. A standard server run reported 30 required tests passing, with the reward-persistence and boss-loot-reload isolation cases explicitly skipped (28 executed); both isolated cases have been run separately. A real server restart and recovery from disk remain unverified. Local JAR SHA-256: `fdc487707af4e85d34d89b44de2c820407b4a05e8a536925f874ab1570f736e9`.

## Serialized reward recovery (30 November 2026)

An isolated opt-in GameTest serialized a pending Pokémon reward through RaidHelper, reloaded the saved queue, resolved a real registered raid boss asynchronously and claimed the restored reward. It verified that the original Pokémon UUID was stored in the player's PC with the correct original trainer. The test passed. This exercises in-memory serialization/deserialization and recovery against the live boss registry; it does not start a second server process or verify disk persistence across a real restart. Fabric's client GameTest createServer clears the named world during creation, so it must not be used unchanged for a same-world restart test.

## Dedicated-server reward persistence (30 November 2026)

A disposable standalone Fabric server ran four separate processes against the same world using the Raid Dens JAR `fdc487707af4e85d34d89b44de2c820407b4a05e8a536925f874ab1570f736e9`. An opt-in, separately packaged test-only `DedicatedRewardPersistenceProbe` inserted a synthetic Pokémon reward directly into the queue and marked the saved data dirty; after a clean save and restart, it recovered the reward and checked its player, catch rate, species and level. The Pokémon UUID logged before and after restart matched. A third process removed the entry directly and marked the data dirty; after saving and another restart, the fourth confirmed it was absent. All four processes stopped normally.

The probe lives in the gametest source set, is not included in the production mod and only runs when separately registered and given the `raiddens.persistenceProbe` system property. Its write and remove modes modify world data: use only on disposable worlds. This test did not connect a player or exercise the production claim path across a restart; the client and handler tests above cover separate parts of that flow. Abrupt termination and multiplayer remain untested.

## Force-clear command from console (30 November 2026)

The `forceclear` command required its source to be a player even when a target player was supplied, preventing use from a dedicated server console. The source restriction has been removed while the existing Cobblemon permission check remains. Without a target, a non-player source returns zero; players can still target themselves. A server GameTest reproduced the console access failure before the change and then passed, checking console access to the target argument, a safe no-target console invocation and denial for an ordinary mock player. The standard suite reported 32 required tests passing; four tests explicitly skipped their optional scenarios (loot reload, two reward-persistence cases and RCT actor integration). This verifies command routing and permissions, not the execution of a targeted force-clear during a live raid.

An additional isolated GameTest created a raid instance and real Cobblemon battle for a mock participant, invoked the no-argument command using an operator source attached to that player, and verified a successful instance state and ended battle. It passed. The test manually cleaned up its synthetic session afterwards; it does not establish that a naturally started raid closes its session, teleports participants or updates its crystal, and it does not exercise the console's explicit-player argument during a battle.

A separate isolated GameTest started a non-den session using `RaidSession.start`, allowed its scheduled boss node to create the instance, invoked the command as an operator attached to a mock participant, and ticked the session until completion. It passed, verifying success, removal from the active registry and release of the participant without manual session cleanup. It did not enter a battle, use a natural den or test a crystal, teleportation, an explicit console target or multiple clients. Together with the preceding battle test it covers complementary portions of the lifecycle, not an end-to-end natural-den run.

## Closed raid queue persistence (30 November 2026)

An isolated GameTest reproduced that adding a failed raid to the persisted close queue did not mark `RaidHelper` dirty. If no other change marked it dirty before a save, an unloaded crystal could lose the pending close state after a restart. Queue insertion now marks saved data dirty. The regression test passed, checking insertion, in-memory serialization and reload of the failed state, and dirty tracking on consumption. The standard server suite reported 35 required tests passing, with five scenarios returning without execution: boss-loot reload, two reward-persistence cases, RCT actor integration and the opt-in worldgen performance measurement. The Fabric JAR was rebuilt with SHA-256 `1d870ef9e036aa86973e375490911abd50af5da3c6919a91080d5db0263b430b`. This test does not validate disk persistence across a real restart or a full crystal lifecycle.

The same JAR was subsequently installed on a disposable standalone dedicated server. A separately packaged test probe inserted a synthetic failed session into the active registry, reset the saved-data dirty flag to reproduce the relevant precondition, and called the production `closeRaid` method. The server saved and stopped; a second process loaded and consumed the FAILED state, then saved and stopped; a third process confirmed the state did not reappear. All three exited normally. This exercises actual disk persistence across clean restarts, but no player or crystal participated; forced termination and a full den lifecycle remain untested. The probe modifies saved data and must only be used with a disposable world.

The standalone probe also placed inactive test crystals and delivered synthetic FAILED and SUCCESS close states through the real queue and crystal tick. With `max_clears_include_fails` disabled, both states were consumed, only SUCCESS incremented the crystal's clear count, and the server shut down normally. Fabric's server GameTest environment lacked the raid dimension required by the crystal, so this scenario ran on the standalone server instead. The crystal had no assigned boss or region and no player joined; natural den generation, teleportation, and full battle-to-crystal behavior remain unverified.

## Natural surface crystal generation (30 November 2026)

On the disposable standalone dedicated server, the test probe temporarily set the Overworld spawn rate to one attempt per eligible chunk, generated 36 new chunks far from spawn, and scanned their blocks. It found 33 natural Raid Crystals; each found crystal was in a biome tagged `raid_spawnable`, had a sturdy supporting face and had a block entity. The configuration was restored after the scan and the server stopped normally. A first scan of only already-materialized block entities found none; scanning block states and then resolving each entity showed why that approach was insufficient. This accelerated test does not measure the default 1-in-8192 frequency or distribution, validate Nether/other dimensions, prove visual accessibility or rule out interference with nearby structures. It did not start a raid or connect a player.

The same probe was extended to generate 36 new Nether chunks with its spawn rate temporarily enabled at one attempt per eligible chunk. It found three natural crystals with block entities in `raid_spawnable_ignore_sky` biomes, each on a sturdy surface. The original configuration was restored and the server stopped normally. The default dimension rate map contains only the Overworld, so Nether generation is disabled by default unless configured; this result does not change that default. This single accelerated sample does not establish probabilities, visual accessibility, safety around lava or structure preservation.

## Distribution metadata (30 November 2026)

The Fabric manifest now declares Fabric Loader, Fabric API and Fabric Language Kotlin using the versions used by this build, and directs port issue reports to this repository rather than upstream. These are tested baseline versions, not a claim that all older versions are incompatible. The rebuilt JAR (`5b80f6557b7985be39a83cbe42740a34de3e101de9639be8dd060ce776e4000c`) was inspected for the expanded manifest and started and stopped successfully on the disposable standalone dedicated server. With Fabric API temporarily removed from that server, Fabric Loader rejected the installation and identified Raid Dens' missing dependency; the file was then restored. At that point, a clean external client and missing-Kotlin/loader-version rejection remained untested.

Removing only the standalone Fabric Language Kotlin JAR did not make Kotlin absent: the tested Cobblemon JAR contains it as a nested dependency, and the disposable server started. That particular process had no usable console input and was force-stopped after startup. A second negative test temporarily removed both Cobblemon and the separate Kotlin JAR; Fabric Loader then reported Raid Dens' missing Kotlin and Cobblemon dependencies. Both files were restored. This tests loader diagnostics, not gameplay without Cobblemon; loader-version rejection and a clean external client remain unverified.

## External client startup (30 November 2026)

A disposable game directory outside Gradle was populated with the Raid Dens JAR `5b80f6557b7985be39a83cbe42740a34de3e101de9639be8dd060ce776e4000c`, Cobblemon 1.8.4, Asymmetric Battles 1.5.1, Architectury, Fabric API, Fabric Language Kotlin and GeckoLib. It used the installed Fabric 0.19.5/26.3 libraries and assets through a temporary launcher script, a local test identity and a dummy token. The client initialized Raid Dens, loaded its resource pack, initialized audio and logged that Cobblemon models and animations finished loading; it remained running for eight seconds after audio initialization and was then terminated by the test. The dummy identity caused expected authentication/Realms errors, and Cobblemon model texture-reference warnings were logged. This is an external client startup check, not a visual UI check, authenticated session, clean launcher import, connection to a server, or raid gameplay test.

Two subsequent loopback-connection attempts used that external client and an isolated dedicated server temporarily configured for offline authentication on localhost. The first used obsolete `--server`/`--port` options, which the client logged as ignored. The second used `--quickPlayMultiplayer`; the arguments reached the client but no connection was observed before the attempt was stopped, and the reason was not determined. Both clients were stopped and the dedicated server's original properties were restored. Neither attempt establishes a protocol failure or a successful connection; clean client-to-server interaction remains open.

After those attempts, inspection of the disposable client's `options.txt` found `onboardAccessibility:true`; the Minecraft 26.3 `Options.onboardingAccessibilityFinished` method sets it to false. The flag was set to false in the disposable test directory to prepare a future retry. This is a possible explanation for the stalled startup flow, not a confirmed cause: no subsequent connection attempt has yet verified it.

## Expired join request refunds (30 November 2026)

A GameTest reproduced that an expired join request disappeared without returning its consumed entry key. Timeout now refunds the key; if the inventory is full the standard inventory return operation drops it, and repeated refunds on the same request do not duplicate it. Requests made by players with infinite materials no longer retain a refundable copy of an item that was not consumed. The timeout and full-inventory cases passed with mock server players, including a check that two refund calls produce one dropped key. The full server suite reported 37 required tests passing, including five optional scenarios returning without execution (32 executed). The creative-mode interaction, real network requests and reconnect behavior remain untested. Local JAR SHA-256: `8bed5661a7d66419ece7e520036d57f1acb8f00e6fcaa464fa548522911cdcc6`.

## Stale join responses (30 November 2026)

A server GameTest reproduced a stale host response canceling a player's newer request for another raid. Join requests now carry the target raid UUID; a response from a different raid is rejected without touching the newer request. If the intended raid or region has disappeared, acceptance removes the stale request and refunds its key. A second GameTest covers that case. The previous two-argument `RaidJoinHelper.addToQueue` overload remains callable but creates an unscoped request, which is deliberately not accepted by the host response handler; addons creating join requests need the new overload with a raid UUID. This compatibility impact needs review before release. Since the response packet carries a player name but no unique request ID, a delayed response cannot yet be distinguished from a newer request by the same player to the same raid.

The full suite subsequently reported 39 required tests passing; five optional scenarios returned without execution (34 executed). Earlier full-suite runs failed the full-inventory drop assertion; placing that mock player inside its own test area fixed the interference. These tests invoke packet handlers with mock server players rather than two actual clients. The rebuilt local JAR SHA-256 is `afff1239b3b1d8b4215332ab2a09d3eaab32c5f174711f813ccc96a2b191f2e6`; it has not been tested in an external installation.

## Identifying repeated requests to the same raid (30 November 2026)

An isolated GameTest reproduced a delayed denial for an earlier request canceling a newer request from the same player to the same raid. Every queued request now has a random UUID, which the server sends in the request packet, the client retains in its overlay or auto-accept path, and the server checks in the response. The new packet identifiers use a `_v2` suffix and the candidate version is `0.14.4+1.8.4+26.3-dev.2`; clients and servers must use the same port build. This is a wire protocol change: mixed-build behavior is untested and no binary release is published. The common network callback signatures changed as well, which may require addon adaptation. The NeoForge wiring was updated for source consistency, but NeoForge was not built or tested.

The server suite passed 41 required tests before the final identifier rename, including five optional scenarios that returned without execution (36 executed). The final source passed the isolated stale-response test and built the Fabric JAR `e8635a0322333d705143937c4c30436f332064b594b9d4f0005f98ea2e682a13`. Codec round trips were tested before the identifier rename. Real two-client interaction, UI response and mixed-version behavior remain unverified; no external JAR installation was tested for this revision.

An additional isolated server GameTest serialized and decoded a request and its denial response, delivered the response twice to the server handler, and verified that the guest received exactly one key, left the join queue, and was removed from the host's pending list. It passed with mock server players. This covers the codecs and server handler together, but does not send the packet over a real client connection or operate the overlay.

Another isolated GameTest invoked the crystal's join-request method with mock survival and creative players. It verified that the host notification carries the queued request UUID, simulated the subsequent item consumption, and checked that refunding leaves exactly one key in each mode. It passed; this is not a full item-use interaction or a network/UI test.

## Pending-request cleanup (1 December 2026)

A server GameTest reproduced that an expired join request was refunded and removed from the join queue, but its player remained in the host's server-side pending list. Queue removal, timeout and player disconnect now also remove that player's pending references from request handlers. Mock-player tests cover expiration and disconnect, including the key refund; existing tests cover stale responses and re-requesting the same raid. The full suite reported 44 required tests passing, with five optional scenarios returning without execution (39 executed), and the Fabric JAR was built as `dev.2` with SHA-256 `580c5a16e2c155f7a1cae7c74db8afa338be10d21dbe63234cb88e607d579b89`. No real client joined and an already displayed client overlay is not automatically dismissed by this server-side cleanup; its stale response is rejected by request ID. External installation and multiplayer remain unverified for this build.

## Canceled raid startup cleanup (1 December 2026)

A server GameTest reproduced that the crystal's failure path left an already registered session active when startup was canceled before the host joined. Startup failure now cancels the session using the server reference, stops and removes any active instance, and closes the raid as canceled without recording a win or loss; failure to register the host also enters this cleanup. The regression passed, and the full server suite reported 45 required tests passing, with five optional scenarios returning without execution (40 executed). The rebuilt `dev.2` JAR has SHA-256 `27c5b638e1203528e83b4dd0090fb1c9dba2314e7322e19355ac4ebbf26c35c5`. The test invokes the failure method with a synthetic session and no raid dimension or region; cleanup of a real placed region and mod event cancellation has not yet been tested end to end.

A separate standalone dedicated-server probe using that JAR allocated a region in the actual raid dimension, placed the default region structure and home marker, and canceled a synthetic registered session via `cancelRaid`. It verified that the session and region were removed, the home marker was cleared, and no pending close state was recorded; the server then stopped normally. This exercised actual region cleanup, but did not join a player, start a battle, verify forced-chunk release, or trigger the cancellation through a mod event. The probe modifies its world and is only for disposable servers.

The standalone probe was then extended and passed again with an explicit forced-chunk check: the region's chunk appeared in the dimension's force-loaded set after placement and was absent after cancellation. This does not test other chunks, player return, a live battle, mod-event cancellation, or recovery after an abrupt shutdown.

An additional standalone probe used a mock server player, a loaded registered boss and a placed crystal, then invoked the crystal's startup method with an event subscriber that canceled the host's `RAID_JOIN`. It verified the event actually fired after the session and region existed and that cancellation left no registered session, region or pending close state. The server stopped normally. This covers the real event-cancellation path in a disposable dedicated world, not a connected player, battle, real addon's behavior, or recovery from abrupt termination.

## Active raids on server shutdown (1 December 2026)

A standalone probe invoked the shutdown cleanup routine for a synthetic active raid with a placed region and host request. An older JAR (`6f4b29e441706aaab46d73b72f7179fa927221f89007bb1f86e552b448bf71ad`) removed the region but left the session registered and its chunk force-loaded. The shutdown routine now cancels active den sessions before closing remaining request crystals. The final JAR (`82c13074091bd28c370f7d378246ef882a9258300dd2698176de354207607ae7`) passed the routine-level check, which also confirmed that a session spawned outside a den was not canceled. An initial check called the asynchronously scheduled entry point and inspected its result immediately; it was inconclusive and was replaced with this direct routine comparison.

The corrected JAR also passed a separate clean-stop test: a synthetic active raid placed its region and force-loaded chunk, the server received `stop`, and a second process verified the region home marker and force-loaded chunk were absent. The full server GameTest suite reported 45 required tests passing, with five optional scenarios returning without execution (40 executed). No real player or live battle was involved; forced termination and recovery remain untested.

## Interrupted raid region recovery (1 December 2026)

After a synthetic active raid was saved and the standalone server process was forcibly terminated, the previous build left its region or force-loaded chunk behind on restart. Newly allocated den regions now record their raid UUID and allocation index in `RaidHelper` saved data. On startup, recorded interrupted regions in the raid dimension are cleared and unforced; a successfully cleared record is removed, while a failed cleanup remains recorded for another attempt. Normal region cleanup also releases the ticket and removes the record. Fabric login now returns a player found in the raid dimension without an active participation record to their saved return point; if that dimension is unavailable, the fallback is the Overworld spawn.

In a fresh disposable standalone world, a probe allocated a region, flushed the save, forcibly terminated the process, and restarted the server. The region marker and forced chunk were absent on restart; the subsequently saved `recoverable_regions` list was empty. This used the local JAR `9c77abecd219fecbc6445636987915e6095fc82fa40b0a26c4ded942f7c3a555`. The server suite reported 46 required tests passing with five optional scenarios returning without execution (41 executed); a separate GameTest verified the missing-home-dimension fallback. The later local JAR `117ab4dd8c13286f62615b1ce17c9e48f671ed6d81d9cf28773d1afe3c24c0da` adds a recovery log message and was rebuilt, but was not rerun in the crash probe.

The crash probe forced termination only after `save-all flush`; crashes before the region record is saved, independently reordered world saves, older orphaned regions without records, real-player reconnection/teleportation, and multiple simultaneous regions remain unverified. Recovery clears tracked raid regions at startup and can require substantial chunk work; it does not inspect or erase untracked regions. NeoForge login behavior has not been updated or tested.
