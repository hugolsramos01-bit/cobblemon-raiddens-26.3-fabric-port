package com.necro.raid.dens.fabric.gametest;

import com.geckolib.cache.GeckoLibResources;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;

/** Exercise actual client resource reload/baking, not only JAR path existence. */
public final class RaidDensResourceClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        if (Boolean.getBoolean("raidDens.verifyCrystalInteraction")) {
            RaidCrystalNetworkClientTest.verify(context);
            return;
        }
        context.waitForScreen(TitleScreen.class);
        context.runOnClient(client -> {
            client.options.renderDistance().set(16);
            var missing = client.getModelManager().getItemModel(Identifier.parse("cobblemonraiddens:missing_test_item"));
            for (String name : new String[]{"raid_crystal_block", "raid_home_block", "raid_pouch", "cheer_attack",
                    "cheer_defense", "cheer_heal", "raid_shard", "raid_shard_50", "raid_shard_100", "catching_charm"}) {
                var id = Identifier.fromNamespaceAndPath("cobblemonraiddens", name);
                if (client.getModelManager().getItemModel(id) == missing)
                    throw new AssertionError("Registered item has no baked client model: " + id);
            }
            var model = Identifier.parse("cobblemonraiddens:raid_crystal_block");
            var animation = Identifier.parse("cobblemonraiddens:raid_den_sparkle");
            if (!GeckoLibResources.getBakedModels().cache().containsKey(model))
                throw new AssertionError("Raid crystal model did not bake in GeckoLib's real resource cache");
            if (!GeckoLibResources.getBakedAnimations().cache().containsKey(animation))
                throw new AssertionError("Raid crystal animation did not bake in GeckoLib's real resource cache");
            for (String name : new String[]{"textures/entity/raid_den_beam.png", "textures/entity/raid_den_glow.png",
                    "textures/block/raid_crystal_block.png"})
                if (client.getResourceManager().getResource(Identifier.fromNamespaceAndPath("cobblemonraiddens", name)).isEmpty())
                    throw new AssertionError("Raid crystal texture missing: " + name);
        });
        System.out.println("[Raid Dens client test] actual GeckoLib model, animation and texture resources loaded");
        try (var world = context.worldBuilder().create()) {
            var server = world.getServer();
            server.runOnServer(mc -> mc.getPlayerList().setViewDistance(16));
            server.runCommand("gamemode spectator @a");
            server.runCommand("setblock 0 64 0 minecraft:stone");
            server.runCommand("setblock 0 65 0 cobblemonraiddens:raid_crystal_block");
            server.runCommand("tp @a 0 69 -7 0 25");
            world.getConnection().waitForChunksRender(false, 1200);
            context.waitTicks(100);
            context.takeScreenshot("raid-crystal-renderfix2");
            server.runCommand("gamemode creative @a");
            String[] itemNames = {"raid_crystal_block", "raid_home_block", "raid_pouch", "cheer_attack",
                    "cheer_defense", "cheer_heal", "raid_shard", "catching_charm"};
            for (String name : itemNames) server.runCommand("give @a cobblemonraiddens:" + name);
            server.runOnServer(mc -> {
                int required = Math.max(2, com.necro.raid.dens.common.CobblemonRaidDens.CONFIG.required_energy);
                for (var player : mc.getPlayerList().getPlayers()) for (int i = 0; i < 2; i++) {
                    var shard = new net.minecraft.world.item.ItemStack(com.necro.raid.dens.common.items.ModItems.RAID_SHARD.value());
                    shard.set(com.necro.raid.dens.common.components.ModComponents.RAID_ENERGY.value(),
                            i == 0 ? (required + 1) / 2 : required);
                    com.necro.raid.dens.common.items.item.RaidShardItem.updateVisualModel(shard);
                    player.getInventory().setItem(8 + i, shard);
                }
            });
            context.waitFor(client -> client.player != null && !client.player.getInventory().getItem(7).isEmpty(), 400);
            context.runOnClient(client -> {
                for (int i = 0; i < itemNames.length; i++) {
                    var stack = client.player.getInventory().getItem(i);
                    if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(Identifier.parse("cobblemonraiddens:" + itemNames[i])))
                        throw new AssertionError("Test inventory has the wrong item in slot " + i);
                    String translated = stack.getHoverName().getString();
                    if (translated.startsWith("item.cobblemonraiddens.") || translated.startsWith("block.cobblemonraiddens."))
                        throw new AssertionError("Untranslated item name: " + translated);
                }
                if (!client.player.getInventory().getItem(0).getHoverName().getString().equals("Raid Den Crystal"))
                    throw new AssertionError("Raid crystal did not use its block translation");
            });
            context.waitTicks(40);
            context.runOnClient(client -> {
                for (int i = 0; i < 3; i++) {
                    var stack = client.player.getInventory().getItem(i == 0 ? 6 : 7 + i);
                    var expected = Identifier.parse("cobblemonraiddens:raid_shard" + (i == 0 ? "" : i == 1 ? "_50" : "_100"));
                    if (!expected.equals(stack.get(net.minecraft.core.component.DataComponents.ITEM_MODEL)))
                        throw new AssertionError("Shard charge stage has an invisible or missing model: " + stack);
                }
            });
            context.takeScreenshot("raid-items-hotbar-and-hand-renderfix3");
            server.runCommand("gamemode survival @a");
            context.waitTicks(5);
            context.runOnClient(client -> client.setScreenAndShow(new InventoryScreen(client.player)));
            context.waitTicks(20);
            context.takeScreenshot("raid-items-inventory-renderfix3");
            context.runOnClient(client -> client.gui.setScreen(null));
            System.out.println("[Raid Dens client test] all eight items translated and ten models baked; shard 0/50/100 stages, hotbar, hand and inventory rendered");
            server.runOnServer(mc -> {
                var player = world.getConnection().getServerPlayer();
                player.getInventory().clearContent();
                var pouch = com.necro.raid.dens.common.items.ModItems.RAID_POUCH.value().getDefaultInstance();
                pouch.set(com.necro.raid.dens.common.components.ModComponents.TIER_COMPONENT.value(),
                        com.necro.raid.dens.common.data.raid.RaidTier.TIER_ONE);
                pouch.set(com.necro.raid.dens.common.components.ModComponents.FEATURE_COMPONENT.value(), "none");
                pouch.set(com.necro.raid.dens.common.components.ModComponents.TYPE_COMPONENT.value(),
                        com.necro.raid.dens.common.data.raid.RaidType.NORMAL);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pouch);
                player.containerMenu.broadcastChanges();
            });
            context.waitFor(client -> client.player != null && client.player.getMainHandItem()
                    .is(com.necro.raid.dens.common.items.ModItems.RAID_POUCH), 400);
            context.runOnClient(client -> {
                if (!client.gameMode.useItem(client.player, net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction())
                    throw new AssertionError("The client could not use the raid pouch");
            });
            world.getConnection().waitForServerboundPackets();
            context.waitFor(client -> client.player != null && !client.player.getMainHandItem()
                    .is(com.necro.raid.dens.common.items.ModItems.RAID_POUCH), 400);
            boolean serverReceivedReward = server.computeOnServer(mc -> {
                var player = world.getConnection().getServerPlayer();
                return java.util.stream.IntStream.range(0, player.getInventory().getContainerSize())
                        .anyMatch(slot -> !player.getInventory().getItem(slot).isEmpty()
                                && !player.getInventory().getItem(slot).is(com.necro.raid.dens.common.items.ModItems.RAID_POUCH))
                        && java.util.stream.IntStream.range(0, player.getInventory().getContainerSize())
                                .noneMatch(slot -> player.getInventory().getItem(slot).is(com.necro.raid.dens.common.items.ModItems.RAID_POUCH));
            });
            if (!serverReceivedReward) throw new AssertionError("Pouch was consumed without giving an item on the server");
            System.out.println("[Raid Dens client test] client used a tier-one pouch; server consumed it and delivered loot");
            server.runCommand("gamemode spectator @a");
            if (Boolean.getBoolean("raidDens.verifyAdventure")) {
                String[] templates = {"ice_cave", "sky_pillar", "mesa_peak", "power_plant_upper", "team_rocket_hq", "rgs/kanto_league"};
                for (int i = 0; i < templates.length; i++) {
                    int x = 512 * (i + 1);
                    String template = templates[i];
                    long started = System.nanoTime();
                    var size = server.computeOnServer(mc -> {
                        var source = mc.getStructureTemplateManager().get(Identifier.parse("aventura:" + template))
                                .orElseThrow(() -> new AssertionError("Missing template " + template));
                        BlockPos origin = new BlockPos(x, 64, 0);
                        var dimensions = source.getSize();
                        // /place fails silently through runCommand if a teleport's
                        // destination has not generated yet. Load this bounded region
                        // and assert the placement result instead.
                        for (int cx = x >> 4; cx <= (x + dimensions.getX()) >> 4; cx++)
                            for (int cz = 0; cz <= dimensions.getZ() >> 4; cz++) mc.overworld().getChunk(cx, cz);
                        if (!source.placeInWorld(mc.overworld(), origin, origin,
                                new StructurePlaceSettings(), mc.overworld().getRandom(), 2))
                            throw new AssertionError("Template placement failed: " + template);
                        return dimensions;
                    });
                    int distance = Math.max(size.getX(), size.getZ());
                    int eyeY = 64 + size.getY() / 2 + (int)(distance * 0.65);
                    server.runCommand("tp @a " + (x + size.getX() / 2) + " " + eyeY + " " + (-distance) + " 0 35");
                    BlockPos sample = server.computeOnServer(mc -> {
                        for (int y = 0; y < size.getY(); y++) {
                            BlockPos p = new BlockPos(x + size.getX() / 2, 64 + y, size.getZ() / 2);
                            if (!mc.overworld().getBlockState(p).isAir()) return p;
                        }
                        throw new AssertionError("Template's centre column contains no evidence block: " + template);
                    });
                    var expectedBlock = server.computeOnServer(mc -> mc.overworld().getBlockState(sample));
                    context.waitFor(client -> client.level != null && client.level.getBlockState(sample).equals(expectedBlock), 1200);
                    world.getConnection().waitForChunksRender(false, 1200);
                    context.waitTicks(60);
                    context.takeScreenshot("aventura-" + template.replace('/', '-') + "-render");
                    System.out.println("[Raid Dens client test] rendered " + template + " in "
                            + ((System.nanoTime() - started) / 1_000_000) + "ms");
                }
            }
        }
        if (Boolean.getBoolean("raidDens.verifyDedicated")) verifyDedicatedPouch(context);
        System.out.println("[Raid Dens client test] world rendering completed");
    }

    private static void verifyDedicatedPouch(ClientGameTestContext context) {
        var properties = new java.util.Properties();
        properties.setProperty("online-mode", "false");
        properties.setProperty("server-ip", "127.0.0.1");
        properties.setProperty("max-players", "1");
        properties.setProperty("level-name", "raid-dedicated-test-" + java.util.UUID.randomUUID());
        try (var socket = new java.net.ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())) {
            properties.setProperty("server-port", Integer.toString(socket.getLocalPort()));
        } catch (java.io.IOException e) {
            throw new AssertionError("Could not reserve dedicated test port", e);
        }
        try {
            try (var dedicated = context.worldBuilder().createServer(properties)) {
                DedicatedServerTestBridge.activeServer = dedicated.computeOnServer(server -> server);
                var playerId = new java.util.concurrent.atomic.AtomicReference<java.util.UUID>();
                var originalOverlay = new java.util.concurrent.atomic.AtomicReference<Object>();
                try (var connection = dedicated.connect()) {
                    context.waitFor(client -> client.player != null && client.level != null, 400);
                    dedicated.runOnServer(server -> {
                        var player = connection.getServerPlayer();
                        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                        player.getInventory().clearContent();
                        var pouch = com.necro.raid.dens.common.items.ModItems.RAID_POUCH.value().getDefaultInstance();
                        pouch.set(com.necro.raid.dens.common.components.ModComponents.TIER_COMPONENT.value(),
                                com.necro.raid.dens.common.data.raid.RaidTier.TIER_ONE);
                        pouch.set(com.necro.raid.dens.common.components.ModComponents.FEATURE_COMPONENT.value(), "none");
                        pouch.set(com.necro.raid.dens.common.components.ModComponents.TYPE_COMPONENT.value(),
                                com.necro.raid.dens.common.data.raid.RaidType.NORMAL);
                        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pouch);
                        player.containerMenu.broadcastChanges();
                    });
                    context.waitFor(client -> client.player != null && client.player.getMainHandItem()
                            .is(com.necro.raid.dens.common.items.ModItems.RAID_POUCH), 400);
                    context.runOnClient(client -> {
                        if (!client.gameMode.useItem(client.player, net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction())
                            throw new AssertionError("Dedicated client could not use the raid pouch");
                    });
                    connection.waitForServerboundPackets();
                    context.waitFor(client -> client.player != null && !client.player.getMainHandItem()
                            .is(com.necro.raid.dens.common.items.ModItems.RAID_POUCH), 400);
                    boolean delivered = dedicated.computeOnServer(server -> {
                        var inventory = connection.getServerPlayer().getInventory();
                        return java.util.stream.IntStream.range(0, inventory.getContainerSize())
                                .anyMatch(i -> !inventory.getItem(i).isEmpty()
                                        && !inventory.getItem(i).is(com.necro.raid.dens.common.items.ModItems.RAID_POUCH))
                                && java.util.stream.IntStream.range(0, inventory.getContainerSize())
                                        .noneMatch(i -> inventory.getItem(i).is(com.necro.raid.dens.common.items.ModItems.RAID_POUCH));
                    });
                    if (!delivered) throw new AssertionError("Dedicated server did not consume pouch and deliver loot");
                    System.out.println("[Raid Dens client test] dedicated client opened a tier-one pouch and received loot");
                    dedicated.runOnServer(server -> {
                        var player = connection.getServerPlayer();
                        var pc = com.cobblemon.mod.common.util.PlayerExtensionsKt.pc(player);
                        pc.resize(1, false, pokemon -> kotlin.Unit.INSTANCE);
                        while (pc.getFirstAvailablePosition() != null) {
                            var pokemon = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("pikachu level=5").create();
                            if (!pc.add(pokemon)) throw new AssertionError("Could not fill test PC");
                        }
                        var boss = new com.necro.raid.dens.common.data.raid.RaidBoss();
                        boss.setId(Identifier.parse("cobblemonraiddens_test:dedicated_reward"));
                        var props = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("snorlax level=20");
                        boss.setBoss(props);
                        boss.setReward(props);
                        boss.setTier(com.necro.raid.dens.common.data.raid.RaidTier.TIER_ONE);
                        boss.setType(com.necro.raid.dens.common.data.raid.RaidType.NORMAL);
                        boss.applyDefaults();
                        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                                new net.minecraft.world.item.ItemStack(com.cobblemon.mod.common.CobblemonItems.POKE_BALL));
                        player.containerMenu.broadcastChanges();
                        new com.necro.raid.dens.common.raids.rewards.RewardHandler(boss, player.getUUID(),
                                props.create(), true, 1.0F).sendRewardMessage(player);
                    });
                    context.waitFor(client -> client.player != null
                            && client.player.getMainHandItem().is(com.cobblemon.mod.common.CobblemonItems.POKE_BALL)
                            && com.necro.raid.dens.common.client.gui.RaidDenGuiManager.hasQueue()
                            && com.necro.raid.dens.common.client.gui.RaidDenGuiManager.getNext()
                                instanceof com.necro.raid.dens.common.client.gui.screens.RaidRewardOverlay, 400);
                    context.runOnClient(client -> com.necro.raid.dens.common.client.gui.RaidScreenComponents.ACCEPT_REWARD_BUTTON
                            .onPress(new net.minecraft.client.input.KeyEvent(89, 89, 0)));
                    connection.waitForServerboundPackets();
                    context.waitFor(client -> com.necro.raid.dens.common.client.gui.RaidDenGuiManager.hasQueue()
                            && com.necro.raid.dens.common.client.gui.RaidDenGuiManager.getNext()
                                instanceof com.necro.raid.dens.common.client.gui.screens.RaidRewardOverlay, 400);
                    dedicated.runOnServer(server -> {
                        var pc = com.cobblemon.mod.common.util.PlayerExtensionsKt.pc(connection.getServerPlayer());
                        pc.remove(pc.iterator().next());
                    });
                    context.runOnClient(client -> com.necro.raid.dens.common.client.gui.RaidScreenComponents.ACCEPT_REWARD_BUTTON
                            .onPress(new net.minecraft.client.input.KeyEvent(89, 89, 0)));
                    connection.waitForServerboundPackets();
                    context.waitFor(client -> !com.necro.raid.dens.common.client.gui.RaidDenGuiManager.hasQueue(), 400);
                    boolean claimed = dedicated.computeOnServer(server -> {
                        var player = connection.getServerPlayer();
                        var pc = com.cobblemon.mod.common.util.PlayerExtensionsKt.pc(player);
                        return !com.necro.raid.dens.common.raids.helpers.RaidHelper.REWARD_QUEUE.containsKey(player.getUUID())
                                && java.util.stream.StreamSupport.stream(pc.spliterator(), false)
                                    .anyMatch(pokemon -> player.getUUID().toString().equals(pokemon.getOriginalTrainer())
                                        && pokemon.getSpecies().getName().equalsIgnoreCase("snorlax"));
                    });
                    if (!claimed) throw new AssertionError("Reward was not stored after freeing PC space and retrying");
                    System.out.println("[Raid Dens client test] full PC preserves and reopens reward choice");
                    dedicated.runOnServer(server -> {
                        var player = connection.getServerPlayer();
                        playerId.set(player.getUUID());
                        player.getInventory().clearContent();
                        var boss = new com.necro.raid.dens.common.data.raid.RaidBoss();
                        boss.setId(Identifier.parse("cobblemonraiddens_test:reconnect_reward"));
                        var props = com.cobblemon.mod.common.api.pokemon.PokemonProperties.Companion.parse("snorlax level=20");
                        boss.setBoss(props);
                        boss.setReward(props);
                        boss.setTier(com.necro.raid.dens.common.data.raid.RaidTier.TIER_ONE);
                        boss.setType(com.necro.raid.dens.common.data.raid.RaidType.NORMAL);
                        boss.applyDefaults();
                        new com.necro.raid.dens.common.raids.rewards.RewardHandler(boss, player.getUUID(),
                                props.create(), true, 1.0F).sendRewardMessage(player);
                    });
                    context.waitFor(client -> com.necro.raid.dens.common.client.gui.RaidDenGuiManager.hasQueue(), 400);
                    originalOverlay.set(context.computeOnClient(client -> com.necro.raid.dens.common.client.gui.RaidDenGuiManager.getNext()));
                }
                try (var reconnect = dedicated.connect()) {
                    var id = dedicated.computeOnServer(server -> reconnect.getServerPlayer().getUUID());
                    if (!id.equals(playerId.get())) throw new AssertionError("Reconnect changed player identity");
                    context.waitFor(client -> client.player != null && com.necro.raid.dens.common.client.gui.RaidDenGuiManager.hasQueue(), 400);
                    context.waitTicks(40);
                    long count = context.computeOnClient(client -> com.necro.raid.dens.common.client.gui.RaidDenGuiManager.PRIORITY_QUEUE.stream()
                            .filter(overlay -> overlay instanceof com.necro.raid.dens.common.client.gui.screens.RaidRewardOverlay).count());
                    if (count != 1) throw new AssertionError("Reconnect duplicated the pending reward overlay: " + count);
                    boolean resent = context.computeOnClient(client -> com.necro.raid.dens.common.client.gui.RaidDenGuiManager.getNext() != originalOverlay.get());
                    if (!resent) throw new AssertionError("Reconnect retained a stale overlay instead of receiving a fresh reward message");
                    context.runOnClient(client -> com.necro.raid.dens.common.client.gui.RaidScreenComponents.DENY_REWARD_BUTTON
                            .onPress(new net.minecraft.client.input.KeyEvent(78, 78, 0)));
                    reconnect.waitForServerboundPackets();
                    context.waitFor(client -> !com.necro.raid.dens.common.client.gui.RaidDenGuiManager.hasQueue(), 400);
                    boolean rewardClaimed = dedicated.computeOnServer(server -> {
                        var player = reconnect.getServerPlayer();
                        var inventory = player.getInventory();
                        return !com.necro.raid.dens.common.raids.helpers.RaidHelper.REWARD_QUEUE.containsKey(player.getUUID())
                                && java.util.stream.IntStream.range(0, inventory.getContainerSize())
                                    .anyMatch(i -> inventory.getItem(i).is(com.necro.raid.dens.common.items.ModItems.RAID_POUCH));
                    });
                    if (!rewardClaimed) throw new AssertionError("Pending reward was not claimable after reconnect");
                    System.out.println("[Raid Dens client test] pending reward restored once and claimed after reconnect");
                }
            }
        } finally {
            DedicatedServerTestBridge.activeServer = null;
        }
    }
}
