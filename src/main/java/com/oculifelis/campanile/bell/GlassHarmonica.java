package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The Glass Harmonica's numbers, from the {@code campanile/glass_harmonica} table. Glass rings true from the rim, so a
 * harmonica takes element tunings only, comes off the reagent already in tune and never takes the Tuning Hammer.
 *
 * @param item               the harmonica item
 * @param discord            multiplier on Discord length
 * @param lunarExtraDiscord  extra Discord multiplier a lunar-blown harmonica adds under an open night sky
 * @param lunarSaveChance    chance a lunar-blown harmonica rung at night keeps its durability
 * @param allowHammering     whether the Tuning Hammer may strike it at all
 * @param clothRepair        durability one Wet-Finger Cloth restores
 */
public record GlassHarmonica(Identifier item, double discord, double lunarExtraDiscord, double lunarSaveChance,
                             boolean allowHammering, int clothRepair) {
    public static final GlassHarmonica DEFAULT = new GlassHarmonica(Campanile.id("glass_harmonica"), 1.5D, 0.2D,
            0.25D, false, 24);
    public static final DataTable<GlassHarmonica> TABLE = DataTables
            .register(Campanile.id("glass_harmonica"), "campanile/glass_harmonica", GlassHarmonica::parse)
            .synced();

    public static void init() {
    }

    public static GlassHarmonica parse(JsonObject json) {
        return new GlassHarmonica(
                Identifier.parse(GsonHelper.getAsString(json, "item", DEFAULT.item.toString())),
                GsonHelper.getAsDouble(json, "discord_multiplier", DEFAULT.discord),
                GsonHelper.getAsDouble(json, "lunar_night_extra_discord_multiplier", DEFAULT.lunarExtraDiscord),
                GsonHelper.getAsDouble(json, "lunar_night_save_durability_chance", DEFAULT.lunarSaveChance),
                GsonHelper.getAsBoolean(json, "allow_anvil_hammering", DEFAULT.allowHammering),
                GsonHelper.getAsInt(json, "repair_amount_per_cloth", DEFAULT.clothRepair));
    }

    @Nullable
    public static GlassHarmonica of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (GlassHarmonica g : TABLE.entries().values()) {
            if (g.item.equals(id)) {
                return g;
            }
        }
        return id.equals(DEFAULT.item) ? DEFAULT : null;
    }

    public static boolean lunarBlown(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(CampanileRegistry.LUNAR_BLOWN.get()));
    }

    /** Night in the Overworld with open sky above the ringer. */
    public static boolean lunarNight(Level level, BlockPos pos) {
        return level.dimension() == Level.OVERWORLD && level.isDarkOutside() && level.canSeeSky(pos);
    }

    /** Whether this ring gets the lunar bonus: a lunar-blown harmonica under an open night sky. */
    public static boolean lunar(ItemStack stack, Level level, BlockPos pos) {
        return lunarBlown(stack) && lunarNight(level, pos);
    }

    /** The Discord multiplier for one ring. */
    public double discordFor(boolean lunar) {
        return discord + (lunar ? lunarExtraDiscord : 0.0D);
    }

    /** The harmonica's own Discord modifier, added to every ring by {@link BellParts}. */
    public Ring.Mods mods() {
        return new Ring.Mods(1.0D, 1.0D, discord, 1.0D, true, false, 0);
    }

    /** What a lunar ring adds on top of {@link #mods()}, so the two multiply to {@link #discordFor} true. */
    public Ring.Mods lunarMods() {
        double base = discord <= 0.0D ? 1.0D : discord;
        return new Ring.Mods(1.0D, 1.0D, discordFor(true) / base, 1.0D, true, false, 0);
    }

    /** Whether the tuning id is an element tuning, the only kind glass takes. */
    public static boolean accepts(Identifier tuning) {
        Tuning t = Tunings.get(tuning);
        return t != null && t.target() instanceof Tuning.ElementTarget;
    }

    /** A root tuning with every note already true: glass is pitched at the rim, not hammered. */
    public static BellTune trueRoot(Identifier tuning) {
        BellTune t = BellTune.root(tuning);
        for (int p = 0; p < 3; p++) {
            t = t.withNote(p, t.target(p));
        }
        return t;
    }

    public static GlassHarmonica get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }
}
