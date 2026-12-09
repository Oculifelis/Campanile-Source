package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import net.minecraft.util.GsonHelper;

/**
 * Week 24: the {@code campanile/masters_hammer} table.
 *
 * @param stepCents          cents one note step stands for in the readout
 * @param maxSaves           over-strikes the hammer catches on one bell before it cracks as normal
 * @param costStandard       durability one strike costs
 * @param costSave           durability a caught over-strike costs
 * @param allowBrazedRetune  whether the hammer may strike a brazed bell
 */
public record MastersHammer(int stepCents, int maxSaves, int costStandard, int costSave, boolean allowBrazedRetune) {
    public static final DataTable<MastersHammer> TABLE = DataTables
            .register(Campanile.id("masters_hammer"), "campanile/masters_hammer", MastersHammer::parse)
            .synced();
    public static final MastersHammer DEFAULT = new MastersHammer(12, 1, 1, 8, false);

    public static void init() {
        // loads the class so the table registers
    }

    public static MastersHammer get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }

    public static MastersHammer parse(JsonObject json) {
        return new MastersHammer(
                Math.max(1, GsonHelper.getAsInt(json, "standard_step_cents", DEFAULT.stepCents)),
                Math.max(0, GsonHelper.getAsInt(json, "max_crack_saves_per_bell", DEFAULT.maxSaves)),
                Math.max(0, GsonHelper.getAsInt(json, "durability_cost_standard", DEFAULT.costStandard)),
                Math.max(0, GsonHelper.getAsInt(json, "durability_cost_crack_save", DEFAULT.costSave)),
                GsonHelper.getAsBoolean(json, "allow_brazed_bell_retune", DEFAULT.allowBrazedRetune));
    }

    /** A note offset in cents. */
    public int cents(int offset) {
        return offset * stepCents;
    }
}
