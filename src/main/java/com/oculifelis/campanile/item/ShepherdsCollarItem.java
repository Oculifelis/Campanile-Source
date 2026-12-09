package com.oculifelis.campanile.item;

import com.oculifelis.campanile.bell.ShepherdCollar;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * A leather collar with a copper bell. Used on a farm animal it stays on: the animal hears calling bells from twice as
 * far, jingles when a threat comes close, and can be sent to a Pasture Post. Shears take it off again.
 */
public class ShepherdsCollarItem extends Item {
    public ShepherdsCollarItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
                                                  InteractionHand hand) {
        if (!(target instanceof Mob mob) || !ShepherdCollar.canWear(mob)) {
            return InteractionResult.PASS;
        }
        if (ShepherdCollar.collared(mob)) {
            if (!player.level().isClientSide()) {
                player.sendOverlayMessage(Component.translatable("message.campanile.collar.already"));
            }
            return InteractionResult.SUCCESS;
        }
        if (!player.level().isClientSide()) {
            ShepherdCollar.fit(mob);
            stack.consume(1, player);
            player.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(),
                    SoundSource.NEUTRAL, 0.5F, 1.9F);
            player.sendOverlayMessage(Component.translatable("message.campanile.collar.fitted"));
        }
        return InteractionResult.SUCCESS;
    }
}
