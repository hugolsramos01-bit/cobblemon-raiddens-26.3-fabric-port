package com.necro.raid.dens.common.items.item;

import com.necro.raid.dens.common.components.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

public class CatchingCharmItem extends Item {
    public CatchingCharmItem() {
        this(new Item.Properties());
    }

    public CatchingCharmItem(Item.Properties properties) {
        super(properties.rarity(Rarity.EPIC).component(ModComponents.CATCH_BOOST.value(), 0F));
    }

    @Override
    public void appendHoverText(@NotNull ItemStack itemStack, @NotNull TooltipContext context, @NotNull TooltipDisplay display, @NotNull Consumer<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.cobblemonraiddens.cheer.tooltip").withStyle(ChatFormatting.GRAY));
        float boost = itemStack.getOrDefault(ModComponents.CATCH_BOOST.value(), 0F);
        tooltip.accept(Component.translatable("item.cobblemonraiddens.catching_charm.tooltip.1", (Math.round(boost * 100))).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("item.cobblemonraiddens.catching_charm.tooltip.2", (Math.round(boost * 100))).withStyle(ChatFormatting.GRAY));
    }
}
