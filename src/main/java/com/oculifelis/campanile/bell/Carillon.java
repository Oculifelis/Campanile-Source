package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import net.minecraft.util.GsonHelper;

/**
 * The {@code campanile/carillon} table: how a Carillon Frame steps through its bells.
 *
 * @param maxBells        bells one frame holds, 1 to 4
 * @param stepCooldown    ticks between any two rings of the frame
 * @param slotCooldown    ticks before the same slot rings again
 * @param thresholds      the lowest signal that picks each slot in Analog Select mode, rising
 * @param ringIn          whether a frame's rings count toward ringing a bell in
 * @param rangeMultiplier multiplies each bell's reach when the frame rings it
 */
public record Carillon(int maxBells, int stepCooldown, int slotCooldown, int[] thresholds, boolean ringIn,
                       double rangeMultiplier) {
    public static final DataTable<Carillon> TABLE = DataTables
            .register(Campanile.id("carillon"), "campanile/carillon", Carillon::parse)
            .synced();
    public static final Carillon DEFAULT = new Carillon(4, 10, 20, new int[]{1, 4, 8, 12}, false, 1.0D);

    public static void init() {
    }

    public static Carillon get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }

    static Carillon parse(JsonObject json) {
        int[] th = DEFAULT.thresholds.clone();
        if (json.has("analog_thresholds")) {
            JsonArray arr = GsonHelper.getAsJsonArray(json, "analog_thresholds");
            for (int i = 0; i < Math.min(4, arr.size()); i++) {
                th[i] = Math.clamp(arr.get(i).getAsInt(), 1, 15);
            }
        }
        return new Carillon(Math.clamp(GsonHelper.getAsInt(json, "max_bells", DEFAULT.maxBells), 1, 4),
                Math.max(0, GsonHelper.getAsInt(json, "min_step_cooldown_ticks", DEFAULT.stepCooldown)),
                Math.max(0, GsonHelper.getAsInt(json, "per_slot_cooldown_ticks", DEFAULT.slotCooldown)), th,
                GsonHelper.getAsBoolean(json, "grants_ring_in_xp", DEFAULT.ringIn),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "range_multiplier", DEFAULT.rangeMultiplier)));
    }

    /** The slot a signal picks in Analog Select mode: the highest slot whose threshold it meets, or -1 below all. */
    public int slotFor(int power) {
        int slot = -1;
        for (int i = 0; i < thresholds.length; i++) {
            if (power >= thresholds[i]) {
                slot = i;
            }
        }
        return slot;
    }

    /** The comparator level that reports {@code slot}: 3, 7, 11, 15. */
    public static int comparatorFor(int slot) {
        return slot < 0 ? 0 : Math.min(15, slot * 4 + 3);
    }
}
