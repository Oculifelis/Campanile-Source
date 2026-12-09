package com.oculifelis.campanile.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Week 20: the Swaying Censer Bell. Worn in a Curios ring or hands slot, it rings only when its wearer blocks a blow
 * with a shield. It takes one tuning and no chord voices, clappers or tassels.
 */
public class CenserBellItem extends Item {
    public CenserBellItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return HandbellItem.tuning(stack) != null || super.isFoil(stack);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        HandbellItem.tuningLine(stack, tooltip);
        tooltip.accept(Component.translatable("tooltip.campanile.censer_bell").withStyle(ChatFormatting.GRAY));
    }
}
