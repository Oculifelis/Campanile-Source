package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Block;

/**
 * The {@code campanile/belfry_ropes} table: how far a pull line reaches and what it rings.
 *
 * @param maxLength   rope and pulley blocks a line may run through, counted from the pulled segment
 * @param maxTurns    guide pulleys a line may pass through
 * @param delayPer8   ticks the tug takes to travel each started run of 8 blocks
 * @param targets     blocks a line rings when it reaches them
 * @param ringIn      whether a player's pull rings a mounted bell in like a ring by hand
 */
public record BelfryRopes(int maxLength, int maxTurns, int delayPer8, TagKey<Block> targets, boolean ringIn) {
    public static final TagKey<Block> RINGABLE = TagKey.create(Registries.BLOCK, Campanile.id("rope_ringable"));
    public static final DataTable<BelfryRopes> TABLE = DataTables
            .register(Campanile.id("belfry_ropes"), "campanile/belfry_ropes", BelfryRopes::parse)
            .synced();
    public static final BelfryRopes DEFAULT = new BelfryRopes(32, 4, 1, RINGABLE, true);

    public static void init() {
    }

    public static BelfryRopes get() {
        for (BelfryRopes r : TABLE.entries().values()) {
            return r;
        }
        return DEFAULT;
    }

    static BelfryRopes parse(JsonObject json) {
        TagKey<Block> tag = json.has("bell_targets_tag")
                ? TagKey.create(Registries.BLOCK, Identifier.parse(GsonHelper.getAsString(json, "bell_targets_tag")))
                : RINGABLE;
        return new BelfryRopes(Math.max(1, GsonHelper.getAsInt(json, "max_total_length", DEFAULT.maxLength)),
                Math.max(0, GsonHelper.getAsInt(json, "max_pulley_turns", DEFAULT.maxTurns)),
                Math.max(0, GsonHelper.getAsInt(json, "pull_delay_ticks_per_8_blocks", DEFAULT.delayPer8)), tag,
                GsonHelper.getAsBoolean(json, "grants_ring_in_xp", DEFAULT.ringIn));
    }

    /** Ticks a tug takes to travel {@code length} blocks. */
    public int delay(int length) {
        return delayPer8 * ((length + 7) / 8);
    }
}
