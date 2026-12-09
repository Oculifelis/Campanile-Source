package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The {@code campanile/brazing} table: how a cracked bell rings, and how flux and solder mend it into a brazed one.
 *
 * @param flux              item or tag loaded as the flux
 * @param solder            item or tag loaded as the solder
 * @param radiusMultiplier  reach of a brazed bell
 * @param discordMultiplier Discord length of a brazed bell
 * @param maxStage          highest ring-in stage a brazed bell reaches (0 rough, 1 rung in, 2 perfect)
 * @param allowRebrazing    whether a brazed bell can crack and be mended again
 * @param hammerCost        tuning hammer durability one mend costs
 * @param crackedRadius     reach of a cracked bell before it is mended
 * @param undertone         pitch of the extra low note a brazed bell plays, relative to its ring
 */
public record BrazingRule(Match flux, Match solder, double radiusMultiplier, double discordMultiplier, int maxStage,
                          boolean allowRebrazing, int hammerCost, double crackedRadius, float undertone) {
    public static final DataTable<BrazingRule> TABLE = DataTables
            .register(Campanile.id("brazing"), "campanile/brazing", BrazingRule::parse)
            .synced();
    public static final BrazingRule DEFAULT = new BrazingRule(
            new Match(Campanile.id("brazing_flux"), null), new Match(Campanile.id("solder_wire"), null),
            0.85D, 1.25D, 1, false, 4, 0.7D, 0.5F);

    /** One item, or every item in a tag. */
    public record Match(@Nullable Identifier item, @Nullable TagKey<Item> tag) {
        public boolean test(ItemStack stack) {
            if (stack.isEmpty()) {
                return false;
            }
            if (tag != null) {
                return stack.is(tag);
            }
            return item != null && item.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        }

        static Match parse(JsonObject json, Identifier fallback) {
            if (json.has("tag")) {
                return new Match(null, TagKey.create(Registries.ITEM,
                        Identifier.parse(GsonHelper.getAsString(json, "tag"))));
            }
            return new Match(Identifier.parse(GsonHelper.getAsString(json, "item", fallback.toString())), null);
        }
    }

    public static void init() {
    }

    public static BrazingRule get() {
        for (BrazingRule r : TABLE.entries().values()) {
            return r;
        }
        return DEFAULT;
    }

    public static boolean cracked(ItemStack stack) {
        return stack.getOrDefault(CampanileRegistry.CRACKED.get(), false);
    }

    public static boolean brazed(ItemStack stack) {
        return stack.getOrDefault(CampanileRegistry.BRAZED.get(), false);
    }

    /** Whether an over-strike on this bell cracks it; a brazed bell's notes lock unless rebrazing is on. */
    public static boolean canCrack(ItemStack stack) {
        return !brazed(stack) || get().allowRebrazing;
    }

    /** Highest rung count a ring can take this bell to. */
    public static int rungCap(ItemStack stack) {
        TuneRules r = TuneRules.get();
        if (cracked(stack)) {
            return 0;
        }
        if (!brazed(stack)) {
            return r.perfectAt();
        }
        int stage = get().maxStage;
        return stage >= 2 ? r.perfectAt() : stage == 1 ? r.trueAt() : 0;
    }

    /** Mends a cracked bell: the crack goes, a brazed seam stays, tuning and chord voices are kept. */
    public static void mend(ItemStack stack) {
        stack.remove(CampanileRegistry.CRACKED.get());
        stack.set(CampanileRegistry.BRAZED.get(), true);
        BellTune tune = stack.get(CampanileRegistry.TUNING.get());
        int cap = rungCap(stack);
        if (tune != null && tune.rung() > cap) {
            stack.set(CampanileRegistry.TUNING.get(), new BellTune(tune.voices(), tune.notes(), cap));
        }
    }

    private static int stage(String s) {
        return switch (s) {
            case "rough" -> 0;
            case "perfect" -> 2;
            default -> 1;
        };
    }

    public static BrazingRule parse(JsonObject json) {
        return new BrazingRule(
                Match.parse(GsonHelper.getAsJsonObject(json, "flux_ingredient", new JsonObject()),
                        Campanile.id("brazing_flux")),
                Match.parse(GsonHelper.getAsJsonObject(json, "solder_ingredient", new JsonObject()),
                        Campanile.id("solder_wire")),
                GsonHelper.getAsDouble(json, "radius_multiplier", 0.85D),
                GsonHelper.getAsDouble(json, "discord_duration_multiplier", 1.25D),
                stage(GsonHelper.getAsString(json, "max_ring_in_stage", "rung_in")),
                GsonHelper.getAsBoolean(json, "allow_rebrazing", false),
                GsonHelper.getAsInt(json, "repair_hammer_durability_cost", 4),
                GsonHelper.getAsDouble(json, "cracked_radius_multiplier", 0.7D),
                GsonHelper.getAsFloat(json, "undertone_pitch", 0.5F));
    }
}
