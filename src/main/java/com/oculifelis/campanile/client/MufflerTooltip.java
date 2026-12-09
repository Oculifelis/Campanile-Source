package com.oculifelis.campanile.client;

import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.bell.Muffler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Week 21: a muffled worn bell shows whether it is muted. */
@EventBusSubscriber(modid = Campanile.MOD_ID, value = Dist.CLIENT)
public final class MufflerTooltip {
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Muffler.State s = Muffler.of(event.getItemStack());
        if (s != null) {
            event.getToolTip().add(Component.translatable(s.muted() ? "tooltip.campanile.muffled.muted"
                    : "tooltip.campanile.muffled.active").withStyle(ChatFormatting.DARK_AQUA));
        }
    }

    private MufflerTooltip() {
    }
}
