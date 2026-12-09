package com.oculifelis.campanile.item;

import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.Bell;
import com.oculifelis.campanile.bell.BellTune;
import com.oculifelis.campanile.bell.ChordDrones;
import com.oculifelis.campanile.bell.GlassHarmonica;
import com.oculifelis.campanile.bell.Ring;
import com.oculifelis.campanile.bell.Tunings;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * The Glass Harmonica. Sneak-use with an element reagent in the other hand tunes it, already true; a plain use rings
 * it like a handbell with a longer Discord. A lunar-blown harmonica rung under an open night sky holds Discord longer
 * still and sometimes keeps its durability.
 */
public class GlassHarmonicaItem extends HandbellItem {
    public GlassHarmonicaItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            ItemStack reagent = player.getItemInHand(hand == InteractionHand.MAIN_HAND
                    ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            Identifier id = reagent.isEmpty() ? null : Tunings.byReagent(reagent);
            if (id != null) {
                if (!level.isClientSide()) {
                    if (!GlassHarmonica.accepts(id)) {
                        player.sendOverlayMessage(Component.translatable("message.campanile.harmonica.element_only"));
                        return InteractionResult.FAIL;
                    }
                    tune(stack, id);
                    reagent.consume(1, player);
                    level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                            SoundSource.PLAYERS, 1.0F, 1.6F);
                    player.sendOverlayMessage(Component.translatable("message.campanile.tuned", targetName(id)));
                }
                return InteractionResult.SUCCESS;
            }
        }
        Bell b = bell();
        if (level instanceof ServerLevel server) {
            ring(server, player, stack, b);
        }
        player.getCooldowns().addCooldown(stack, ChordDrones.cooldown(stack, b.cooldown()));
        player.swing(hand, true);
        return InteractionResult.SUCCESS;
    }

    /** Sets the harmonica's tuning to the element, every note true. */
    public static void tune(ItemStack stack, Identifier tuning) {
        stack.set(CampanileRegistry.TUNING.get(), GlassHarmonica.trueRoot(tuning));
    }

    /**
     * One ring by a player. Returns whether the ring was lunar. Wear is 1 per ring, skipped by chance on a lunar night.
     */
    @Override
    public void ringBy(ServerLevel server, net.minecraft.world.entity.LivingEntity ringer, ItemStack stack,
                       Ring.Mods extra) {
        ring(server, ringer, stack, bell(), extra);
    }

    public static boolean ring(ServerLevel server, Player player, ItemStack stack, Bell b) {
        return ring(server, player, stack, b, Ring.Mods.NONE);
    }

    /** A ring with extra modifiers on top of the lunar ones. */
    public static boolean ring(ServerLevel server, net.minecraft.world.entity.LivingEntity player, ItemStack stack,
                               Bell b, Ring.Mods extra) {
        GlassHarmonica g = GlassHarmonica.of(stack);
        if (g == null) {
            g = GlassHarmonica.DEFAULT;
        }
        BlockPos pos = player.blockPosition().above();
        boolean lunar = GlassHarmonica.lunar(stack, server, pos);
        double mult = player.isUnderWater() ? b.waterMultiplier() : 1.0D;
        Ring.ringStack(server, player.position().add(0.0D, 1.0D, 0.0D), player, b.radius() * mult,
                b.strength() * mult, stack, b.sound(), b.pitch(), lunar ? g.lunarMods().times(extra) : extra);
        BellTune tune = tune(stack);
        if (tune != null && !tune.voices().isEmpty()
                && !(lunar && server.getRandom().nextDouble() < g.lunarSaveChance())) {
            stack.hurtAndBreak(1, server, player, item -> { });
        }
        return lunar;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tuningLine(stack, tooltip);
        if (GlassHarmonica.lunarBlown(stack)) {
            tooltip.accept(Component.translatable("tooltip.campanile.lunar_blown").withStyle(ChatFormatting.AQUA));
        }
        clapperLine(stack, tooltip);
    }
}
