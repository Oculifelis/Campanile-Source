package com.oculifelis.campanile.item;

import com.oculifelis.campanile.bell.Muffler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Week 21: the Wool Muffler. Crafted onto a worn bell; sneak-used in hand, it mutes or arms every muffled worn bell. */
public class WoolMufflerItem extends Item {
    public WoolMufflerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown() || !Muffler.get().manualToggle()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer sp) {
            Boolean muted = Muffler.toggle(sp);
            if (muted == null) {
                sp.sendOverlayMessage(Component.translatable("message.campanile.muffler.none"));
                return InteractionResult.FAIL;
            }
            sp.sendOverlayMessage(Component.translatable(muted ? "message.campanile.muffler.muted"
                    : "message.campanile.muffler.armed"));
        }
        return InteractionResult.SUCCESS;
    }
}
