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
 * One entry of the {@code campanile/clappers} table: how a clapper fitted at the Tuning Anvil bends a bell's rings.
 *
 * @param item          the clapper item
 * @param rangeMul      multiplier on reach
 * @param rangeFlat     blocks added to reach after the multiplier
 * @param minRange      reach never drops below this from the clapper
 * @param push          multiplier on push distance
 * @param lulled        multiplier on Lulled length
 * @param discord       multiplier on Discord length
 * @param cooldownDelta ticks added to the handbell cooldown
 * @param quiet         whether rings skip vibrations (sculk sensors, the Warden)
 * @param pitchSemis    semitones the ring is shifted by
 * @param extraWear     durability each hand ring costs on top of the usual 1
 * @param strip         element tiers an aura clearing also reaches (1: the parent element's auras too)
 * @param harvestRadius blocks around the bell whose mature crystals a ring shatters (0: none)
 * @param basinPureBonus extra pure-grade chance passed to other mods' crystal basins through the ring event
 */
public record ClapperRule(Identifier item, double rangeMul, double rangeFlat, double minRange, double push,
                          double lulled, double discord, int cooldownDelta, boolean quiet, double pitchSemis,
                          int extraWear, int strip, int harvestRadius, double basinPureBonus) {
    public static final DataTable<ClapperRule> TABLE = DataTables
            .register(Campanile.id("clappers"), "campanile/clappers", ClapperRule::parse)
            .synced();

    public static void init() {
    }

    /** The rule for the clapper fitted to this stack, or null when none (or an unknown one) is fitted. */
    @Nullable
    public static ClapperRule of(ItemStack bell) {
        Identifier id = bell.get(CampanileRegistry.CLAPPER.get());
        return id == null ? null : forItem(id);
    }

    @Nullable
    public static ClapperRule forItem(Identifier item) {
        for (ClapperRule r : TABLE.entries().values()) {
            if (r.item.equals(item)) {
                return r;
            }
        }
        return null;
    }

    @Nullable
    public static ClapperRule forStack(ItemStack clapper) {
        return clapper.isEmpty() ? null : forItem(BuiltInRegistries.ITEM.getKey(clapper.getItem()));
    }

    public double reach(double radius) {
        double r = radius * rangeMul + rangeFlat;
        return rangeMul < 1.0D ? Math.max(Math.min(radius, minRange), r) : r;
    }

    public float pitch() {
        return (float) Math.pow(2.0D, pitchSemis / 12.0D);
    }

    public Ring.Mods mods() {
        return new Ring.Mods(push, lulled, discord, 1.0D, true, quiet, strip);
    }

    public static ClapperRule parse(JsonObject json) {
        return new ClapperRule(Identifier.parse(GsonHelper.getAsString(json, "item")),
                GsonHelper.getAsDouble(json, "range_multiplier", 1.0D),
                GsonHelper.getAsDouble(json, "range_flat_bonus", 0.0D),
                GsonHelper.getAsDouble(json, "min_range", 0.0D),
                GsonHelper.getAsDouble(json, "knockback_multiplier", 1.0D),
                GsonHelper.getAsDouble(json, "lulled_duration_multiplier", 1.0D),
                GsonHelper.getAsDouble(json, "discord_duration_multiplier", 1.0D),
                GsonHelper.getAsInt(json, "cooldown_delta_ticks", 0),
                GsonHelper.getAsBoolean(json, "suppresses_vibrations", false),
                GsonHelper.getAsDouble(json, "pitch_shift_semitones", 0.0D),
                Math.max(0, GsonHelper.getAsInt(json, "extra_wear", 0)),
                Math.max(0, GsonHelper.getAsInt(json, "strip_tiers", 0)),
                Math.clamp(GsonHelper.getAsInt(json, "crystal_harvest_radius", 0), 0, 16),
                Math.clamp(GsonHelper.getAsDouble(json, "fulgurum_basin_pure_bonus", 0.0D), 0.0D, 1.0D));
    }
}
