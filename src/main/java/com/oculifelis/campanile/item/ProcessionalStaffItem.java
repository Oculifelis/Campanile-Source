package com.oculifelis.campanile.item;

import com.oculifelis.campanile.bell.ProcessionalStaff;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * The Processional Staff: two handbells on one staff. Use rings the upper bell, sneak-use the lower one. In the
 * inventory, right-clicking a handbell onto the staff mounts it; right-clicking the staff with an empty cursor takes
 * the lower bell (then the upper) off.
 */
public class ProcessionalStaffItem extends Item {
    public ProcessionalStaffItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack staff = player.getItemInHand(hand);
        int side = player.isShiftKeyDown() ? ProcessionalStaff.LOWER : ProcessionalStaff.UPPER;
        if (ProcessionalStaff.bell(staff, side).isEmpty()) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable(side == ProcessionalStaff.UPPER
                        ? "message.campanile.staff.no_upper" : "message.campanile.staff.no_lower"));
            }
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server && ProcessionalStaff.ring(server, player, staff, side) < 0) {
            return InteractionResult.FAIL;
        }
        player.swing(hand, true);
        return InteractionResult.SUCCESS;
    }

    /** A handbell on the cursor right-clicked onto the staff, or an empty cursor taking one off. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack staff, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess carried) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        if (other.isEmpty()) {
            ItemStack out = ProcessionalStaff.unmount(staff);
            if (out.isEmpty()) {
                return false;
            }
            carried.set(out);
            player.playSound(SoundEvents.CHAIN_BREAK, 0.6F, 1.4F);
            return true;
        }
        if (ProcessionalStaff.mount(staff, other)) {
            other.shrink(1);
            player.playSound(SoundEvents.CHAIN_PLACE, 0.6F, 1.4F);
            return true;
        }
        return false;
    }

    /** The staff on the cursor right-clicked onto a handbell in a slot. */
    @Override
    public boolean overrideStackedOnOther(ItemStack staff, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY) {
            return false;
        }
        ItemStack bell = slot.getItem();
        if (!ProcessionalStaff.mountable(bell) || !slot.mayPickup(player)) {
            return false;
        }
        if (ProcessionalStaff.mount(staff, bell)) {
            slot.remove(1);
            player.playSound(SoundEvents.CHAIN_PLACE, 0.6F, 1.4F);
            return true;
        }
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        for (int side = ProcessionalStaff.UPPER; side <= ProcessionalStaff.LOWER; side++) {
            ItemStack bell = ProcessionalStaff.bell(stack, side);
            String key = side == ProcessionalStaff.UPPER ? "upper" : "lower";
            if (bell.isEmpty()) {
                tooltip.accept(Component.translatable("tooltip.campanile.staff." + key + "_empty")
                        .withStyle(ChatFormatting.DARK_GRAY));
                continue;
            }
            tooltip.accept(Component.translatable("tooltip.campanile.staff." + key, bell.getHoverName())
                    .withStyle(ChatFormatting.WHITE));
            HandbellItem.tuningLine(bell, tooltip);
            HandbellItem.clapperLine(bell, tooltip);
        }
        if (ProcessionalStaff.distinctTunings(stack)) {
            tooltip.accept(Component.translatable("tooltip.campanile.staff.cadence").withStyle(ChatFormatting.AQUA));
        }
    }
}
