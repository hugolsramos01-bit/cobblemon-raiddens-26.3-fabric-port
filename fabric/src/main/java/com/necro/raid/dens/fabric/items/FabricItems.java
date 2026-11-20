package com.necro.raid.dens.fabric.items;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.items.ModItems;
import com.necro.raid.dens.common.items.item.CatchingCharmItem;
import com.necro.raid.dens.common.items.item.CheerItem;
import com.necro.raid.dens.common.items.item.RaidPouchItem;
import com.necro.raid.dens.common.items.item.RaidShardItem;
import com.necro.raid.dens.common.items.item.WishingPieceItem;
import com.necro.raid.dens.common.showdown.bagitems.CheerBagItem;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public class FabricItems {
    public static void registerItems() {
        ModItems.RAID_POUCH = registerItem("raid_pouch", new RaidPouchItem(itemProperties("raid_pouch")));
        ModItems.ATTACK_CHEER = registerItem("cheer_attack", new CheerItem(CheerBagItem.CheerType.ATTACK, itemProperties("cheer_attack")));
        ModItems.DEFENSE_CHEER = registerItem("cheer_defense", new CheerItem(CheerBagItem.CheerType.DEFENSE, itemProperties("cheer_defense")));
        ModItems.HEAL_CHEER = registerItem("cheer_heal", new CheerItem(CheerBagItem.CheerType.HEAL, itemProperties("cheer_heal")));
        ModItems.RAID_SHARD = registerItem("raid_shard", new RaidShardItem(itemProperties("raid_shard")));
        ModItems.CATCHING_CHARM = registerItem("catching_charm", new CatchingCharmItem(itemProperties("catching_charm")));
        ModItems.RAIDITE = registerItem("raidite", new Item(itemProperties("raidite")));
        ModItems.WISHING_PIECE = registerItem("wishing_piece", new WishingPieceItem(itemProperties("wishing_piece")));
    }

    private static Item.Properties itemProperties(String name) {
        return new Item.Properties().setId(ResourceKey.create(
            Registries.ITEM,
            Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, name)
        ));
    }

    private static Holder<Item> registerItem(String name, Item item) {
        return Registry.registerForHolder(
            BuiltInRegistries.ITEM,
            Identifier.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, name),
            item
        );
    }
}
