package com.oculifelis.campanile.item;

import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.PitchPipe;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Blows a reference reed tone at the note it is set to. Sneak-use in the air steps the note up one semitone. Used on a
 * Tuning Anvil holding a bell it reads the bell's three partials and opens a guided window; inside a Lararium room it
 * also reads the room's inhabitant and breath reserve.
 */
public class PitchPipeItem extends Item {
    public PitchPipeItem(Item.Properties properties) {
        super(properties);
    }

    public static int note(ItemStack stack) {
        return stack.getOrDefault(CampanileRegistry.PIPE_NOTE.get(), 0);
    }

    /** Steps the stored note up one semitone, back to 0 after 11. */
    public static int cycle(ItemStack stack) {
        int next = (note(stack) + 1) % 12;
        stack.set(CampanileRegistry.PIPE_NOTE.get(), next);
        return next;
    }

    /** Plays the pipe's tone: quiet, never a bell ring, so it moves and calms nothing. */
    public static void blow(Level level, Player player, ItemStack stack) {
        level.playSound(null, player.getX(), player.getY() + 1.0D, player.getZ(), SoundEvents.NOTE_BLOCK_FLUTE.value(),
                SoundSource.PLAYERS, 0.6F, PitchPipe.pitch(note(stack)));
        player.getCooldowns().addCooldown(stack, PitchPipe.get().cooldownTicks());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            cycle(stack);
        }
        blow(level, player, stack);
        Component line = Component.translatable("message.campanile.pitch_pipe.note", PitchPipe.NOTES[note(stack)]);
        Component room = PitchPipe.larariumLine(level, player.blockPosition());
        player.sendOverlayMessage(room == null ? line : line.copy().append(" · ").append(room));
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.campanile.pitch_pipe", PitchPipe.NOTES[note(stack)])
                .withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
