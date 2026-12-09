package com.oculifelis.campanile.block.mount;

import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.Bell;
import com.oculifelis.campanile.bell.Ring;
import com.oculifelis.campanile.item.HandbellItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/** Holds the mounted bell and the times it last rang by hand and by redstone. */
public class BellMountBlockEntity extends BlockEntity implements com.oculifelis.campanile.block.BellHolder {
    @Override
    public ItemStack heldBell() {
        return bell;
    }

    @Override
    public void extraLines(java.util.function.Consumer<net.minecraft.network.chat.Component> out) {
        double bonus = baseBonus();
        if (bonus > 0.0D && !bell.isEmpty()) {
            out.accept(net.minecraft.network.chat.Component.translatable("jade.campanile.base_bonus",
                    String.format(java.util.Locale.ROOT, "%.0f", bonus)));
        }
    }

    private ItemStack bell = ItemStack.EMPTY;
    private long lastRing = Long.MIN_VALUE / 2;
    private long lastRedstone = Long.MIN_VALUE / 2;
    /** Rings since load; tests read it. */
    public int rings;

    public BellMountBlockEntity(BlockPos pos, BlockState state) {
        super(CampanileRegistry.BELL_MOUNT_BE.get(), pos, state);
    }

    public ItemStack bell() {
        return bell;
    }

    public void setBell(ItemStack stack) {
        bell = stack;
        changed();
    }

    public ItemStack takeBell() {
        ItemStack out = bell;
        bell = ItemStack.EMPTY;
        changed();
        return out;
    }

    public MountRule rule() {
        return MountRule.of(getBlockState().getBlock());
    }

    /** The extra reach the block underneath gives, or 0. */
    public double baseBonus() {
        MountRule r = rule();
        if (level == null || r.bonusBaseTag() == null) {
            return 0.0D;
        }
        return level.getBlockState(worldPosition.below()).is(r.bonusBaseTag()) ? r.rangeBonus() : 0.0D;
    }

    /** The mounted bell's reach before tuning stage, base bonus included. */
    public double reach() {
        return bell.getItem() instanceof HandbellItem item ? item.bell().radius() + baseBonus() : 0.0D;
    }

    /** A ring by hand: the bell's own cooldown, and it may ring the bell in. */
    public boolean handRing(ServerLevel level, @Nullable LivingEntity ringer) {
        if (!(bell.getItem() instanceof HandbellItem item)) {
            return false;
        }
        Bell b = item.bell();
        long now = level.getGameTime();
        if (now - lastRing < b.cooldown()) {
            return false;
        }
        lastRing = now;
        ring(level, ringer, b, Ring.Mods.NONE);
        return true;
    }

    /** A ring from a rising redstone edge: the rule's cooldown, and no ringing in unless the rule allows it. */
    public boolean redstoneRing(ServerLevel level) {
        if (!(bell.getItem() instanceof HandbellItem item)) {
            return false;
        }
        MountRule r = rule();
        long now = level.getGameTime();
        if (now - lastRedstone < r.redstoneCooldown()) {
            return false;
        }
        lastRedstone = now;
        ring(level, null, item.bell(), r.grantsRingIn() ? Ring.Mods.NONE : Ring.Mods.NONE.noRingIn());
        return true;
    }

    private void ring(ServerLevel level, @Nullable LivingEntity ringer, Bell b, Ring.Mods mods) {
        rings++;
        com.oculifelis.campanile.bell.Soundboard.ringVoid(level, worldPosition, m -> Ring.ringStack(level,
                net.minecraft.world.phys.Vec3.atCenterOf(worldPosition), ringer, (b.radius() + baseBonus()) * m, b.strength(), bell,
                b.sound(), b.pitch(), mods));
        changed();
    }

    private void changed() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        bell = input.read("Bell", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        lastRing = input.getLongOr("LastRing", Long.MIN_VALUE / 2);
        lastRedstone = input.getLongOr("LastRedstone", Long.MIN_VALUE / 2);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!bell.isEmpty()) {
            output.store("Bell", ItemStack.CODEC, bell);
        }
        output.putLong("LastRing", lastRing);
        output.putLong("LastRedstone", lastRedstone);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !bell.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, bell);
            bell = ItemStack.EMPTY;
        }
    }
}
