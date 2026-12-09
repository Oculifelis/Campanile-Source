package com.oculifelis.campanile.block;

import com.oculifelis.campanile.CampanileRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/** Holds the one Silk Tassel on the loom's spindle. */
public class TasselLoomBlockEntity extends BlockEntity {
    private ItemStack tassel = ItemStack.EMPTY;

    public TasselLoomBlockEntity(BlockPos pos, BlockState state) {
        super(CampanileRegistry.TASSEL_LOOM_BE.get(), pos, state);
    }

    public ItemStack tassel() {
        return tassel;
    }

    public void setTassel(ItemStack stack) {
        tassel = stack;
        changed();
    }

    public ItemStack take() {
        ItemStack out = tassel;
        tassel = ItemStack.EMPTY;
        changed();
        return out;
    }

    void changed() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        tassel = input.read("Tassel", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!tassel.isEmpty()) {
            output.store("Tassel", ItemStack.CODEC, tassel);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !tassel.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D, tassel);
            tassel = ItemStack.EMPTY;
        }
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
}
