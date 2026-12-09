package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * The Pitch Pipe's numbers, from the {@code campanile/pitch_pipe} table: how long a reference tone guides the anvil,
 * the crack chance while guided, the pipe's cooldown and how far it listens for a Lararium Hollow Heart.
 */
public record PitchPipe(int guidedTicks, double guidedCrackChance, int cooldownTicks, int larariumRadius) {
    public static final PitchPipe DEFAULT = new PitchPipe(200, 0.5D, 15, 12);
    public static final DataTable<PitchPipe> TABLE = DataTables
            .register(Campanile.id("pitch_pipe"), "campanile/pitch_pipe", PitchPipe::parse)
            .synced();
    /** Note names for the twelve semitones above the pipe's root. */
    public static final String[] NOTES = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};
    private static final Identifier HEART = Identifier.fromNamespaceAndPath("lararium", "hollow_heart");
    private static final String[] FORMS = {"nook", "spire", "loop", "vault"};

    public static void init() {
    }

    public static PitchPipe parse(JsonObject json) {
        return new PitchPipe(
                Math.max(1, GsonHelper.getAsInt(json, "guided_window_ticks", DEFAULT.guidedTicks)),
                Math.max(0.0D, Math.min(1.0D, GsonHelper.getAsDouble(json, "guided_crack_chance_multiplier",
                        DEFAULT.guidedCrackChance))),
                Math.max(0, GsonHelper.getAsInt(json, "pipe_cooldown_ticks", DEFAULT.cooldownTicks)),
                Math.max(1, Math.min(32, GsonHelper.getAsInt(json, "lararium_read_radius", DEFAULT.larariumRadius))));
    }

    public static PitchPipe get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }

    /** Sound pitch for a semitone above the pipe's root, an octave from 0.5 to 1.0. */
    public static float pitch(int semitone) {
        return (float) Math.pow(2.0D, (semitone - 12) / 12.0D);
    }

    /** Offsets of the three partials from true, flat negative: hum, tierce, nominal. */
    public static int[] offsets(BellTune tune) {
        int[] out = new int[3];
        for (int p = 0; p < 3; p++) {
            out[p] = tune.note(p) - tune.target(p);
        }
        return out;
    }

    /** The partial furthest flat, which the next safe hammer strike should raise, or -1 when every note is true. */
    public static int nextSafe(BellTune tune) {
        int best = -1;
        int gap = 0;
        for (int p = 0; p < 3; p++) {
            int d = tune.target(p) - tune.note(p);
            if (d > gap) {
                gap = d;
                best = p;
            }
        }
        return best;
    }

    /**
     * Finds the nearest Lararium Hollow Heart within the read radius, by block id, and reads its room line from its
     * saved data. Null when Lararium is absent or no heart is near.
     */
    @Nullable
    public static Component larariumLine(Level level, BlockPos at) {
        if (!net.neoforged.fml.ModList.get().isLoaded("lararium")) {
            return null;
        }
        Block heart = BuiltInRegistries.BLOCK.getValue(HEART);
        int r = get().larariumRadius();
        BlockPos best = null;
        double dist = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -r, -r), at.offset(r, r, r))) {
            if (level.getBlockState(p).is(heart)) {
                double d = p.distSqr(at);
                if (d < dist) {
                    dist = d;
                    best = p.immutable();
                }
            }
        }
        if (best == null) {
            return null;
        }
        BlockEntity be = level.getBlockEntity(best);
        return be == null ? null : roomLine(be.saveWithoutMetadata(level.registryAccess()));
    }

    /** The room line for a heart's saved data: its inhabitant and breath reserve. */
    public static Component roomLine(CompoundTag tag) {
        int form = Math.max(0, Math.min(3, tag.getIntOr("display_form", 0)));
        return Component.translatable("message.campanile.pitch_pipe.room",
                Component.translatable("form.lararium." + FORMS[form]), tag.getIntOr("breaths", 0));
    }
}
