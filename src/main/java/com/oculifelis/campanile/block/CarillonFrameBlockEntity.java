package com.oculifelis.campanile.block;

import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.Bell;
import com.oculifelis.campanile.bell.Carillon;
import com.oculifelis.campanile.bell.Ring;
import com.oculifelis.campanile.item.HandbellItem;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Up to four handbells in slot order, the cursor for Sequential mode, and when each slot last rang. Rings never queue:
 * a pulse inside the cooldown does nothing.
 */
public class CarillonFrameBlockEntity extends BlockEntity {
    private final List<ItemStack> bells = new ArrayList<>();
    private int cursor;
    private boolean analog;
    private int lastPower;
    private int active = -1;
    private long lastStep = Long.MIN_VALUE / 2;
    private final long[] lastSlot = {Long.MIN_VALUE / 2, Long.MIN_VALUE / 2, Long.MIN_VALUE / 2, Long.MIN_VALUE / 2};
    /** Slots rung since load, in order; tests read it. */
    public final List<Integer> rung = new ArrayList<>();

    public CarillonFrameBlockEntity(BlockPos pos, BlockState state) {
        super(CampanileRegistry.CARILLON_FRAME_BE.get(), pos, state);
    }

    public int count() {
        return bells.size();
    }

    public ItemStack bell(int slot) {
        return slot >= 0 && slot < bells.size() ? bells.get(slot) : ItemStack.EMPTY;
    }

    public int cursor() {
        return cursor;
    }

    public boolean analog() {
        return analog;
    }

    /** The slot that rang last, or -1. */
    public int active() {
        return active;
    }

    public boolean insert(ItemStack stack) {
        if (bells.size() >= Carillon.get().maxBells() || !(stack.getItem() instanceof HandbellItem)) {
            return false;
        }
        bells.add(stack);
        changed();
        return true;
    }

    /** Takes the last inserted bell back out, whole. */
    public ItemStack takeLast() {
        if (bells.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack out = bells.remove(bells.size() - 1);
        if (cursor >= bells.size()) {
            cursor = 0;
        }
        if (active >= bells.size()) {
            active = -1;
        }
        changed();
        return out;
    }

    public void toggleMode() {
        analog = !analog;
        changed();
    }

    /** A rising pulse in Sequential mode: rings the slot under the cursor and moves it on. Returns the slot or -1. */
    public int step(ServerLevel level, long now) {
        if (bells.isEmpty()) {
            return -1;
        }
        int slot = cursor % bells.size();
        if (!ring(level, slot, now)) {
            return -1;
        }
        cursor = (slot + 1) % bells.size();
        changed();
        return slot;
    }

    /** A new signal level in Analog Select mode: rings the slot it picks. Returns the slot or -1. */
    public int select(ServerLevel level, int power, long now) {
        int slot = Carillon.get().slotFor(power);
        if (slot < 0 || slot >= bells.size()) {
            return -1;
        }
        return ring(level, slot, now) ? slot : -1;
    }

    /** What a redstone change does in the current mode; {@code power} is the strongest neighbour signal. */
    public int signal(ServerLevel level, int power, long now) {
        int was = lastPower;
        lastPower = power;
        if (power <= 0 || power == was) {
            return -1;
        }
        if (analog) {
            return select(level, power, now);
        }
        return was == 0 ? step(level, now) : -1;
    }

    private boolean ring(ServerLevel level, int slot, long now) {
        Carillon rule = Carillon.get();
        ItemStack stack = bells.get(slot);
        if (now - lastStep < rule.stepCooldown() || now - lastSlot[slot] < rule.slotCooldown()
                || !(stack.getItem() instanceof HandbellItem item)) {
            return false;
        }
        lastStep = now;
        lastSlot[slot] = now;
        active = slot;
        rung.add(slot);
        Bell b = item.bell();
        com.oculifelis.campanile.bell.Soundboard.ringVoid(level, worldPosition, m -> Ring.ringStack(level,
                net.minecraft.world.phys.Vec3.atCenterOf(worldPosition), null, b.radius() * rule.rangeMultiplier() * m, b.strength(), stack,
                b.sound(), b.pitch() * (1.0F + 0.06F * slot), rule.ringIn() ? Ring.Mods.NONE : Ring.Mods.NONE.noRingIn()));
        changed();
        return true;
    }

    /** Jade lines: mode, next slot and each bell with its tuning. */
    public void lines(Consumer<Component> out) {
        out.accept(Component.translatable("jade.campanile.carillon.mode",
                Component.translatable(analog ? "jade.campanile.carillon.analog" : "jade.campanile.carillon.sequential")));
        if (!analog && !bells.isEmpty()) {
            out.accept(Component.translatable("jade.campanile.carillon.next", cursor % bells.size() + 1));
        }
        for (int i = 0; i < bells.size(); i++) {
            List<Component> tune = new ArrayList<>();
            HandbellItem.tuningLine(bells.get(i), tune::add);
            Component line = Component.translatable("jade.campanile.carillon.slot", i + 1, bells.get(i).getHoverName());
            out.accept(tune.isEmpty() ? line : line.copy().append(" ").append(tune.get(0)));
        }
    }

    private void changed() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        bells.clear();
        for (int i = 0; i < 4; i++) {
            input.read("Bell" + i, ItemStack.CODEC).ifPresent(bells::add);
        }
        cursor = input.getIntOr("Cursor", 0);
        analog = input.getBooleanOr("Analog", false);
        lastPower = input.getIntOr("LastPower", 0);
        active = input.getIntOr("Active", -1);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int i = 0; i < bells.size(); i++) {
            output.store("Bell" + i, ItemStack.CODEC, bells.get(i));
        }
        output.putInt("Cursor", cursor);
        output.putBoolean("Analog", analog);
        output.putInt("LastPower", lastPower);
        output.putInt("Active", active);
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
        if (level != null) {
            for (ItemStack s : bells) {
                Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, s);
            }
            bells.clear();
        }
    }
}
