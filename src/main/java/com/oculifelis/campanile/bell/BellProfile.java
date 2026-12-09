package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * One entry of the {@code campanile/bell_profiles} table: the shape a bell is cast in at the Casting Crucible.
 *
 * @param id             the profile id stored on a cast bell
 * @param mold           the mold item that casts it
 * @param rangeMul       multiplier on reach
 * @param cooldownMul    multiplier on the handbell cooldown
 * @param effectMul      multiplier on Lulled and Discord length
 * @param push           multiplier on push distance
 * @param pitchSemis     semitones the ring is shifted by
 * @param castTicks      ticks a pour takes
 */
public record BellProfile(Identifier id, Identifier mold, double rangeMul, double cooldownMul, double effectMul,
                          double push, double pitchSemis, int castTicks) {
    public static final DataTable<BellProfile> TABLE = DataTables
            .register(Campanile.id("bell_profiles"), "campanile/bell_profiles", BellProfile::parse)
            .synced();

    public static void init() {
    }

    public static @Nullable BellProfile get(@Nullable Identifier id) {
        if (id == null) {
            return null;
        }
        for (BellProfile p : TABLE.entries().values()) {
            if (p.id.equals(id)) {
                return p;
            }
        }
        return null;
    }

    /** The profile a bell was cast in, or null for a bench-made bell. */
    public static @Nullable BellProfile of(ItemStack bell) {
        return get(bell.get(CampanileRegistry.BELL_PROFILE.get()));
    }

    /** The profile a mold casts, or null when the stack is no mold. */
    public static @Nullable BellProfile forMold(ItemStack mold) {
        if (mold.isEmpty()) {
            return null;
        }
        Identifier item = BuiltInRegistries.ITEM.getKey(mold.getItem());
        for (BellProfile p : TABLE.entries().values()) {
            if (p.mold.equals(item)) {
                return p;
            }
        }
        return null;
    }

    public float pitch() {
        return (float) Math.pow(2.0D, pitchSemis / 12.0D);
    }

    public Ring.Mods mods() {
        return new Ring.Mods(push, effectMul, effectMul, 1.0D, true, false, 0);
    }

    public static BellProfile parse(JsonObject json) {
        return new BellProfile(Identifier.parse(GsonHelper.getAsString(json, "id")),
                Identifier.parse(GsonHelper.getAsString(json, "mold_item")),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "range_multiplier", 1.0D)),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "cooldown_multiplier", 1.0D)),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "effect_duration_multiplier", 1.0D)),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "knockback_multiplier", 1.0D)),
                GsonHelper.getAsDouble(json, "pitch_shift_semitones", 0.0D),
                Math.max(1, GsonHelper.getAsInt(json, "cast_ticks", 200)));
    }
}
