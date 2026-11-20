package com.necro.raid.dens.common.items.item;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.item.battle.BagItem;
import com.cobblemon.mod.common.item.battle.SimpleBagItemLike;
import com.cobblemon.mod.common.util.LocalizationUtilsKt;
import com.necro.raid.dens.common.raids.RaidInstance;
import com.necro.raid.dens.common.raids.RaidSession;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.showdown.bagitems.CheerBagItem;
import com.necro.raid.dens.common.util.ComponentUtils;
import com.necro.raid.dens.common.util.IRaidAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Consumer;
import java.util.UUID;

public class CheerItem extends Item implements SimpleBagItemLike {
    private final CheerBagItem.CheerType cheerType;
    private final BagItem bagItem;

    private CheerItem(CheerBagItem.CheerType cheerType, BagItem bagItem) {
        this(cheerType, bagItem, new Properties());
    }

    private CheerItem(CheerBagItem.CheerType cheerType, BagItem bagItem, Properties properties) {
        super(properties.rarity(Rarity.RARE));
        this.cheerType = cheerType;
        this.bagItem = bagItem;
    }

    public CheerItem(CheerBagItem.CheerType cheerType) {
        this(cheerType, new CheerBagItem(cheerType));
    }

    public CheerItem(CheerBagItem.CheerType cheerType, Properties properties) {
        this(cheerType, new CheerBagItem(cheerType), properties);
    }

    @Override
    public @NotNull BagItem getBagItem() {
        return this.bagItem;
    }

    @Override
    public boolean handleInteraction(@NotNull ServerPlayer player, @NotNull BattlePokemon battlePokemon, @NotNull ItemStack stack) {
        PokemonBattle battle = battlePokemon.getActor().getBattle();
        BattlePokemon raidPokemon = battle.getSide2().getActivePokemon().getFirst().getBattlePokemon();
        if (raidPokemon == null || raidPokemon.getEntity() == null || !((IRaidAccessor) raidPokemon.getEntity()).crd_isRaidBoss()) return false;

        BagItem bagItem = this.getBagItem(stack);
        if (bagItem == null) return false;
        if (!battlePokemon.getActor().canFitForcedAction()) {
            player.sendOverlayMessage(ComponentUtils.getErrorMessage(LocalizationUtilsKt.battleLang("bagitem.cannot")));
            return false;
        }
        else if (!bagItem.canUse(stack, battle, battlePokemon)) {
            player.sendOverlayMessage(ComponentUtils.getErrorMessage(LocalizationUtilsKt.battleLang("bagitem.invalid")));
            return false;
        }

        UUID raidId = ((IRaidAccessor) raidPokemon.getEntity()).crd_getRaidId();
        String data = player.getName().getString();
        RaidSession session = RaidHelper.ACTIVE_RAIDS.get(raidId);
        RaidInstance raid = session == null ? null : session.getActive();
        if (raid == null || !raid.runCheer(player, battle, (CheerBagItem) this.getBagItem(), data)) {
            player.sendOverlayMessage(ComponentUtils.getErrorMessage("battle.cobblemonraiddens.cheer.cannot"));
            return false;
        }

        return true;
    }

    @Override
    public @NotNull InteractionResult use(Level level, Player player, @NotNull InteractionHand interactionHand) {
        ItemStack itemStack = player.getItemInHand(interactionHand);
        if (!level.isClientSide()) return this.cheer((ServerPlayer) player, itemStack);
        else return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    public InteractionResult cheer(ServerPlayer player, ItemStack itemStack) {
        PokemonBattle battle = BattleRegistry.getBattleByParticipatingPlayer(player);
        if (battle == null) return InteractionResult.FAIL;
        BattleActor actor = battle.getActor(player);
        if (actor == null) return InteractionResult.FAIL;
        BattlePokemon battlePokemon = actor.getActivePokemon().getFirst().getBattlePokemon();
        BattlePokemon raidPokemon = battle.getSide2().getActivePokemon().getFirst().getBattlePokemon();
        if (battlePokemon == null || raidPokemon == null) return InteractionResult.FAIL;
        else if (raidPokemon.getEntity() == null || !((IRaidAccessor) raidPokemon.getEntity()).crd_isRaidBoss()) {
            return InteractionResult.FAIL;
        }

        boolean success = this.handleInteraction(player, battlePokemon, itemStack);
        if (!success) return InteractionResult.FAIL;
        itemStack.consume(1, player);
        CriteriaTriggers.CONSUME_ITEM.trigger(player, itemStack);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack itemStack, @NotNull TooltipContext context, @NotNull TooltipDisplay display, @NotNull Consumer<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.cobblemonraiddens.cheer.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable(String.format("item.cobblemonraiddens.%s.tooltip", this.cheerType.getId())).withStyle(ChatFormatting.GRAY));
    }
}
