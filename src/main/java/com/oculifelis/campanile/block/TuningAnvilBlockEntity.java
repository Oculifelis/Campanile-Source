package com.oculifelis.campanile.block;

import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.BellTune;
import com.oculifelis.campanile.bell.BrazingRule;
import com.oculifelis.campanile.bell.TuneRules;
import com.oculifelis.campanile.bell.Tunings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/** Holds the one bell or accessory being tuned. */
public class TuningAnvilBlockEntity extends BlockEntity {
    private ItemStack held = ItemStack.EMPTY;
    private ItemStack flux = ItemStack.EMPTY;
    private ItemStack solder = ItemStack.EMPTY;

    public TuningAnvilBlockEntity(BlockPos pos, BlockState state) {
        super(CampanileRegistry.TUNING_ANVIL_BE.get(), pos, state);
    }

    public ItemStack held() {
        return held;
    }

    public void setHeld(ItemStack stack) {
        held = stack;
        changed();
    }

    public ItemStack take() {
        ItemStack out = held;
        held = ItemStack.EMPTY;
        changed();
        return out;
    }

    /** What a reagent did: set a new root, or added a chord voice. */
    public record Tuned(Identifier id, boolean chord) {
    }

    /**
     * Fits a clapper to the held handbell.
     *
     * @return the clapper it replaced (empty when there was none), or null when it cannot be fitted
     */
    @Nullable
    public ItemStack fitClapper(ItemStack clapper) {
        if (held.isEmpty() || !held.is(CampanileRegistry.HANDBELLS)) {
            return null;
        }
        Identifier id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(clapper.getItem());
        Identifier old = held.get(CampanileRegistry.CLAPPER.get());
        if (id.equals(old)) {
            return null;
        }
        held.set(CampanileRegistry.CLAPPER.get(), id);
        changed();
        return old == null ? ItemStack.EMPTY
                : new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(old));
    }

    /**
     * Ties a Silk Tassel under the held handbell (one per bell).
     *
     * @return the tassel it replaced (empty when there was none), or null when it cannot be tied
     */
    @Nullable
    public ItemStack fitTassel(ItemStack tassel) {
        if (held.isEmpty() || !held.is(CampanileRegistry.HANDBELLS)) {
            return null;
        }
        com.oculifelis.campanile.bell.ChordDrones.Tassel old = held.get(CampanileRegistry.TASSEL.get());
        com.oculifelis.campanile.bell.ChordDrones.Tassel now = com.oculifelis.campanile.bell.ChordDrones.fromStack(tassel);
        if (now.equals(old)) {
            return null;
        }
        held.set(CampanileRegistry.TASSEL.get(), now);
        changed();
        return old == null ? ItemStack.EMPTY : com.oculifelis.campanile.bell.ChordDrones.tasselStack(old);
    }

    /** Cuts the tassel off the held bell, dye and drone kept, or returns null when it has none. */
    @Nullable
    public ItemStack cutTassel() {
        com.oculifelis.campanile.bell.ChordDrones.Tassel old = held.isEmpty() ? null
                : held.get(CampanileRegistry.TASSEL.get());
        if (old == null) {
            return null;
        }
        held.remove(CampanileRegistry.TASSEL.get());
        changed();
        return com.oculifelis.campanile.bell.ChordDrones.tasselStack(old);
    }

    /** What a hammer strike did. */
    public enum Strike { NONE, MOVED, TRUE, CRACKED, BROKE, GLASS, SAVED, MASTER_SAVED }

    /**
     * A Master's Hammer strike. The first {@code maxSaves} over-strikes on a bell are caught and counted on the bell
     * itself; after that the bell cracks as from any hammer.
     */
    public Strike masterStrike(int partial, int delta, int maxSaves) {
        BellTune now = held.isEmpty() ? null : held.get(CampanileRegistry.TUNING.get());
        com.oculifelis.campanile.bell.GlassHarmonica glass = com.oculifelis.campanile.bell.GlassHarmonica.of(held);
        if (delta > 0 && now != null && !now.voices().isEmpty() && (glass == null || glass.allowHammering())
                && now.note(partial) + delta > now.target(partial) && BrazingRule.canCrack(held)) {
            int used = held.getOrDefault(CampanileRegistry.MASTER_SAVES.get(), 0);
            if (used < maxSaves) {
                held.set(CampanileRegistry.MASTER_SAVES.get(), used + 1);
                changed();
                return Strike.MASTER_SAVED;
            }
        }
        return strike(partial, delta);
    }

    /** Game time a Pitch Pipe's guided window ends; anyone striking the anvil before then is guided. */
    private long guidedUntil;

    /** Opens the guided window from a Pitch Pipe reference tone. */
    public void guide(long now, int ticks) {
        guidedUntil = now + ticks;
        changed();
    }

    public boolean isGuided(long now) {
        return now < guidedUntil;
    }

    /** Strikes with a fresh random roll for the guided crack chance. */
    public Strike strike(int partial, int delta) {
        return strike(partial, delta, level == null ? 1.0F : level.getRandom().nextFloat());
    }

    /**
     * {@link #strike(int, int)} with a set roll. While guided, an over-strike only cracks when {@code roll} falls
     * under the guided crack chance; a strike it spares ends the window, so a second reckless strike still cracks.
     */
    public Strike strike(int partial, int delta, float roll) {
        BellTune now = held.isEmpty() ? null : held.get(CampanileRegistry.TUNING.get());
        if (level != null && now != null && !now.voices().isEmpty() && isGuided(level.getGameTime())
                && now.note(partial) + delta > now.target(partial) && BrazingRule.canCrack(held)
                && roll >= com.oculifelis.campanile.bell.PitchPipe.get().guidedCrackChance()) {
            guidedUntil = 0L;
            changed();
            return Strike.SAVED;
        }
        return strikeRaw(partial, delta);
    }

    /**
     * Tunes the held item with this reagent. An untuned item (or {@code reset}, from sneaking) gets this tuning as a
     * fresh root. A tuned item gets it as a chord voice while it has room for one.
     *
     * @return what changed, or null when the reagent does nothing here
     */
    @Nullable
    public Tuned tune(ItemStack reagent, boolean reset) {
        if (held.isEmpty()) {
            return null;
        }
        Identifier id = Tunings.byReagent(reagent);
        if (id == null) {
            return null;
        }
        if (com.oculifelis.campanile.bell.GlassHarmonica.of(held) != null) {
            BellTune glass = com.oculifelis.campanile.bell.GlassHarmonica.trueRoot(id);
            if (!com.oculifelis.campanile.bell.GlassHarmonica.accepts(id)
                    || glass.equals(held.get(CampanileRegistry.TUNING.get()))) {
                return null;
            }
            held.set(CampanileRegistry.TUNING.get(), glass);
            changed();
            return new Tuned(id, false);
        }
        BellTune now = held.get(CampanileRegistry.TUNING.get());
        // the censer bell holds one tuning and no chord voices: a new reagent always replaces it
        reset |= held.is(CampanileRegistry.CENSER_BELL.get());
        if (now == null || now.voices().isEmpty() || reset) {
            if (BellTune.root(id).equals(now)) {
                return null;
            }
            BellTune fresh = BellTune.root(id);
            Integer head = held.remove(CampanileRegistry.RUNG_HEAD.get());
            if (head != null && head > 0) {
                fresh = new BellTune(fresh.voices(), fresh.notes(), head);
            }
            held.set(CampanileRegistry.TUNING.get(), fresh);
            changed();
            return new Tuned(id, false);
        }
        if (now.voices().contains(id) || now.voices().size() >= TuneRules.get().maxVoices()) {
            return null;
        }
        held.set(CampanileRegistry.TUNING.get(), now.withVoice(id));
        changed();
        return new Tuned(id, true);
    }

    /**
     * Moves one partial of the held item's tuning by {@code delta}. Striking past the target cracks the bell: the
     * note drops back to 0 and the bell loses durability (an item with none only loses the note).
     */
    private Strike strikeRaw(int partial, int delta) {
        com.oculifelis.campanile.bell.GlassHarmonica glass = com.oculifelis.campanile.bell.GlassHarmonica.of(held);
        if (glass != null && !glass.allowHammering()) {
            return Strike.GLASS;
        }
        BellTune now = held.isEmpty() ? null : held.get(CampanileRegistry.TUNING.get());
        if (now == null || now.voices().isEmpty()) {
            return Strike.NONE;
        }
        int next = now.note(partial) + delta;
        if (next < 0) {
            return Strike.NONE;
        }
        if (next > now.target(partial)) {
            if (!BrazingRule.canCrack(held)) {
                return Strike.NONE;
            }
            held.set(CampanileRegistry.TUNING.get(), now.withNote(partial, 0));
            held.set(CampanileRegistry.CRACKED.get(), true);
            held.remove(CampanileRegistry.BRAZED.get());
            Strike out = Strike.CRACKED;
            if (held.isDamageableItem()) {
                int damage = held.getDamageValue() + TuneRules.get().crackDamage();
                if (damage >= held.getMaxDamage()) {
                    held = ItemStack.EMPTY;
                    out = Strike.BROKE;
                } else {
                    held.setDamageValue(damage);
                }
            }
            changed();
            return out;
        }
        held.set(CampanileRegistry.TUNING.get(), now.withNote(partial, next));
        changed();
        return next == now.target(partial) ? Strike.TRUE : Strike.MOVED;
    }

    public ItemStack flux() {
        return flux;
    }

    public ItemStack solder() {
        return solder;
    }

    /**
     * Loads one flux or solder onto the anvil for mending.
     *
     * @return true when the item was taken
     */
    public boolean load(ItemStack stack) {
        BrazingRule rule = BrazingRule.get();
        if (rule.flux().test(stack) && flux.isEmpty()) {
            flux = stack.copyWithCount(1);
        } else if (rule.solder().test(stack) && solder.isEmpty()) {
            solder = stack.copyWithCount(1);
        } else {
            return false;
        }
        changed();
        return true;
    }

    /** A cracked bell with flux and solder loaded, so the next hammer strike mends it. */
    public boolean mendReady() {
        return !held.isEmpty() && BrazingRule.cracked(held) && !flux.isEmpty() && !solder.isEmpty();
    }

    /** Mends the held cracked bell, using up the loaded flux and solder. */
    public boolean mend() {
        if (!mendReady()) {
            return false;
        }
        flux = ItemStack.EMPTY;
        solder = ItemStack.EMPTY;
        BrazingRule.mend(held);
        changed();
        return true;
    }

    /** 5 per true note, so a fully true bell reads 15. */
    public int signal() {
        BellTune t = held.isEmpty() ? null : held.get(CampanileRegistry.TUNING.get());
        return t == null || t.voices().isEmpty() ? 0 : 5 * t.trueNotes();
    }

    private void changed() {
        setChanged();
        if (level != null) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        held = input.read("Held", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        flux = input.read("Flux", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        solder = input.read("Solder", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        guidedUntil = input.getLongOr("GuidedUntil", 0L);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!held.isEmpty()) {
            output.store("Held", ItemStack.CODEC, held);
        }
        if (!flux.isEmpty()) {
            output.store("Flux", ItemStack.CODEC, flux);
        }
        if (!solder.isEmpty()) {
            output.store("Solder", ItemStack.CODEC, solder);
        }
        if (guidedUntil > 0L) {
            output.putLong("GuidedUntil", guidedUntil);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            for (ItemStack s : new ItemStack[] {held, flux, solder}) {
                if (!s.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, s);
                }
            }
            held = ItemStack.EMPTY;
            flux = ItemStack.EMPTY;
            solder = ItemStack.EMPTY;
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
