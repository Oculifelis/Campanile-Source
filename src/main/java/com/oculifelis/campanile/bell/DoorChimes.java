package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Block;

/**
 * The Door Chime's numbers, from the {@code campanile/door_chimes} table: how long it waits between rings, how long
 * and how strong its redstone pulse is, how deep the doorway it watches goes and the pitch shift for each kind of
 * visitor.
 */
public record DoorChimes(int debounceTicks, int pulseTicks, int power, int depth, double hostilePitch,
                         double playerPitch) {
    public static final DoorChimes DEFAULT = new DoorChimes(20, 10, 15, 2, -4.0D, 2.0D);
    public static final DataTable<DoorChimes> TABLE = DataTables
            .register(Campanile.id("door_chimes"), "campanile/door_chimes", DoorChimes::parse)
            .synced();
    /** Blocks a chime may hang on the front of, besides any sturdy wall: Lararium's lintels when it is present. */
    public static final TagKey<Block> MOUNTS = TagKey.create(Registries.BLOCK, Campanile.id("door_chime_mounts"));

    public static void init() {
    }

    public static DoorChimes parse(JsonObject json) {
        return new DoorChimes(
                Math.max(1, GsonHelper.getAsInt(json, "debounce_ticks", DEFAULT.debounceTicks)),
                Math.max(1, GsonHelper.getAsInt(json, "redstone_pulse_ticks", DEFAULT.pulseTicks)),
                Math.max(0, Math.min(15, GsonHelper.getAsInt(json, "redstone_power", DEFAULT.power))),
                Math.max(1, Math.min(4, GsonHelper.getAsInt(json, "detect_depth_blocks", DEFAULT.depth))),
                GsonHelper.getAsDouble(json, "hostile_pitch_semitones", DEFAULT.hostilePitch),
                GsonHelper.getAsDouble(json, "player_pitch_semitones", DEFAULT.playerPitch));
    }

    public static DoorChimes get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }

    public static float pitch(double semitones) {
        return (float) Math.pow(2.0D, semitones / 12.0D);
    }
}
