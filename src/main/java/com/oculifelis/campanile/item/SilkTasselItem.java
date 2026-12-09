package com.oculifelis.campanile.item;

import com.oculifelis.campanile.bell.ChordDrones;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** A Silk Tassel; its tooltip names its drone voice once steeped. */
public class SilkTasselItem extends Item {
    public SilkTasselItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        if (stack.has(com.oculifelis.campanile.CampanileRegistry.DRONE.get())) {
            tooltip.accept(HandbellItem.tasselLine(ChordDrones.fromStack(stack)));
        }
    }
}
