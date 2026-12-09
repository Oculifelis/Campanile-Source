package com.oculifelis.campanile.block;

import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.api.BellCastEvent;
import com.oculifelis.campanile.bell.BellProfile;
import com.oculifelis.campanile.bell.Foundry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Week 18: a brick crucible that pours bell metal into a clay mold. A loaded mold, a full charge of one metal and a
 * heater underneath cast a handbell in the mold's profile. Taking the heat away pauses the pour; nothing is lost.
 */
public class CastingCrucibleBlockEntity extends BlockEntity {
    private ItemStack mold = ItemStack.EMPTY;
    private ItemStack metal = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;
    private int progress;
    private boolean lit;

    public CastingCrucibleBlockEntity(BlockPos pos, BlockState state) {
        super(CampanileRegistry.CASTING_CRUCIBLE_BE.get(), pos, state);
    }

    public ItemStack mold() {
        return mold;
    }

    public ItemStack metal() {
        return metal;
    }

    public ItemStack output() {
        return output;
    }

    public int progress() {
        return progress;
    }

    public boolean lit() {
        return lit;
    }

    /** Tests set the pour close to done so a cast fits in one test. */
    public void setProgress(int ticks) {
        progress = Math.max(0, ticks);
        changed();
    }

    /** Puts one mold in; returns true when it went in. */
    public boolean insertMold(ItemStack stack) {
        if (!mold.isEmpty() || !output.isEmpty() || BellProfile.forMold(stack) == null) {
            return false;
        }
        mold = stack.split(1);
        progress = 0;
        changed();
        return true;
    }

    /** Adds as much bell metal as fits; returns the count added. */
    public int insertMetal(ItemStack stack) {
        Foundry f = Foundry.get();
        if (f.bellFor(stack) == null || (!metal.isEmpty() && !ItemStack.isSameItem(metal, stack))) {
            return 0;
        }
        int room = f.metalCount() - metal.getCount();
        int n = Math.min(room, stack.getCount());
        if (n <= 0) {
            return 0;
        }
        if (metal.isEmpty()) {
            metal = stack.split(n);
        } else {
            stack.shrink(n);
            metal.grow(n);
        }
        changed();
        return n;
    }

    /** An empty hand takes the cast bell first, then the metal, then the mold. */
    public ItemStack take() {
        ItemStack out;
        if (!output.isEmpty()) {
            out = output;
            output = ItemStack.EMPTY;
            if (level != null) {
                level.playSound(null, worldPosition, SoundEvents.DECORATED_POT_SHATTER, SoundSource.BLOCKS, 0.8F, 1.2F);
            }
        } else if (!metal.isEmpty()) {
            out = metal;
            metal = ItemStack.EMPTY;
            progress = 0;
        } else {
            out = mold;
            mold = ItemStack.EMPTY;
            progress = 0;
        }
        changed();
        return out;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CastingCrucibleBlockEntity be) {
        be.tick(level, pos);
    }

    private void tick(Level level, BlockPos pos) {
        boolean heat = Foundry.get().heats(level.getBlockState(pos.below()));
        if (heat != lit) {
            lit = heat;
            changed();
        }
        BellProfile profile = BellProfile.forMold(mold);
        Foundry f = Foundry.get();
        Identifier bell = f.bellFor(metal);
        if (profile == null || bell == null || metal.getCount() < f.metalCount() || !output.isEmpty() || !heat) {
            return;
        }
        progress++;
        if (progress % 20 == 0) {
            changed();
        }
        if (progress >= profile.castTicks() && level instanceof ServerLevel server) {
            cast(server, profile, bell);
        }
    }

    private void cast(ServerLevel server, BellProfile profile, Identifier bellId) {
        Item item = BuiltInRegistries.ITEM.getValue(bellId);
        ItemStack bell = new ItemStack(item);
        bell.set(CampanileRegistry.BELL_PROFILE.get(), profile.id());
        BellCastEvent event = NeoForge.EVENT_BUS.post(new BellCastEvent(server, worldPosition, profile.id(), bell));
        output = event.bell();
        com.oculifelis.campanile.bell.SeriesLinks.cast(server, worldPosition, output, profile.id());
        mold = ItemStack.EMPTY;
        metal = ItemStack.EMPTY;
        progress = 0;
        server.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.0F);
        changed();
    }

    /** Jade lines: the mold, the metal, the heat and the pour. */
    public void lines(Consumer<Component> out) {
        BellProfile profile = BellProfile.forMold(mold);
        out.accept(Component.translatable("jade.campanile.crucible.mold",
                mold.isEmpty() ? Component.translatable("jade.campanile.crucible.none") : mold.getHoverName()));
        out.accept(Component.translatable("jade.campanile.crucible.metal",
                metal.isEmpty() ? Component.translatable("jade.campanile.crucible.none") : metal.getHoverName(),
                metal.getCount(), Foundry.get().metalCount()));
        out.accept(Component.translatable(lit ? "jade.campanile.crucible.lit" : "jade.campanile.crucible.cold"));
        if (!output.isEmpty()) {
            out.accept(Component.translatable("jade.campanile.crucible.done", output.getHoverName()));
        } else if (profile != null) {
            out.accept(Component.translatable("jade.campanile.crucible.progress",
                    Math.min(100, progress * 100 / profile.castTicks())));
        }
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
        mold = input.read("Mold", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        metal = input.read("Metal", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        output = input.read("Output", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        progress = input.getIntOr("Progress", 0);
        lit = input.getBooleanOr("Lit", false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!mold.isEmpty()) {
            output.store("Mold", ItemStack.CODEC, mold);
        }
        if (!metal.isEmpty()) {
            output.store("Metal", ItemStack.CODEC, metal);
        }
        if (!this.output.isEmpty()) {
            output.store("Output", ItemStack.CODEC, this.output);
        }
        output.putInt("Progress", progress);
        output.putBoolean("Lit", lit);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            for (ItemStack s : new ItemStack[]{mold, metal, output}) {
                if (!s.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D, s);
                }
            }
            mold = ItemStack.EMPTY;
            metal = ItemStack.EMPTY;
            output = ItemStack.EMPTY;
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
