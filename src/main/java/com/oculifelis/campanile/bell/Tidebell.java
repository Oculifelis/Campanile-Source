package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.fundamentum.moon.Moons;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * The Tidebell's numbers, from the {@code campanile/tidebell} table. Its reach and push follow the tide: the moon's
 * fullness in the Overworld, nothing elsewhere. With Perigee installed the same tide stretches over a wider range.
 * The bell's own radius in the bells table is the low-tide reach; every ring path scales from it.
 */
public record Tidebell(Identifier item, double soloMinRadius, double soloMaxRadius, double soloMinKnockback,
                       double soloMaxKnockback, double perigeeMinRadius, double perigeeMaxRadius,
                       double perigeeMinKnockback, double perigeeMaxKnockback, double aquaticBonus,
                       double shimmerAt) {
    public static final Tidebell DEFAULT = new Tidebell(Campanile.id("tidebell"), 8.0D, 14.0D, 0.4D, 0.95D, 8.0D, 16.0D,
            0.4D, 1.1D, 0.15D, 0.75D);
    public static final DataTable<Tidebell> TABLE = DataTables
            .register(Campanile.id("tidebell"), "campanile/tidebell", Tidebell::parse)
            .synced();
    public static final TagKey<EntityType<?>> AQUATIC =
            TagKey.create(Registries.ENTITY_TYPE, Campanile.id("tidebell_aquatic"));
    /** The push a plain bell gives, which the knockback numbers are measured against. */
    public static final double BASE_KNOCKBACK = 0.4D;

    /** Set by tests to pin the tide; null reads the moon. */
    @Nullable
    public static Double testTide;
    /** Set by tests to act as if Perigee is installed or not; null asks the mod list. */
    @Nullable
    public static Boolean testPerigee;

    private static final ThreadLocal<Double> RINGING_AQUATIC = new ThreadLocal<>();

    public static void init() {
    }

    public static Tidebell parse(JsonObject json) {
        return new Tidebell(
                Identifier.parse(GsonHelper.getAsString(json, "item", DEFAULT.item.toString())),
                GsonHelper.getAsDouble(json, "solo_min_radius", DEFAULT.soloMinRadius),
                GsonHelper.getAsDouble(json, "solo_max_radius", DEFAULT.soloMaxRadius),
                GsonHelper.getAsDouble(json, "solo_min_knockback", DEFAULT.soloMinKnockback),
                GsonHelper.getAsDouble(json, "solo_max_knockback", DEFAULT.soloMaxKnockback),
                GsonHelper.getAsDouble(json, "perigee_min_radius", DEFAULT.perigeeMinRadius),
                GsonHelper.getAsDouble(json, "perigee_max_radius", DEFAULT.perigeeMaxRadius),
                GsonHelper.getAsDouble(json, "perigee_min_knockback", DEFAULT.perigeeMinKnockback),
                GsonHelper.getAsDouble(json, "perigee_max_knockback", DEFAULT.perigeeMaxKnockback),
                GsonHelper.getAsDouble(json, "aquatic_knockback_bonus", DEFAULT.aquaticBonus),
                GsonHelper.getAsDouble(json, "perigee_shimmer_at", DEFAULT.shimmerAt));
    }

    @Nullable
    public static Tidebell of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (Tidebell t : TABLE.entries().values()) {
            if (t.item.equals(id)) {
                return t;
            }
        }
        return id.equals(DEFAULT.item) ? DEFAULT : null;
    }

    public static boolean perigee() {
        return testPerigee != null ? testPerigee : ModList.get() != null && ModList.get().isLoaded("perigee");
    }

    /** Tide strength 0..1 for a dimension at a day time: the moon's fullness in the Overworld, 0 anywhere else. */
    public static double tideFor(ResourceKey<Level> dimension, long dayTime) {
        if (dimension != Level.OVERWORLD) {
            return 0.0D;
        }
        int phase = Math.floorMod(Moons.moonPhase(dayTime), 8);
        int fromFull = Math.min(phase, 8 - phase);
        return 1.0D - fromFull / 4.0D;
    }

    public static double tide(Level level) {
        if (testTide != null) {
            return level.dimension() == Level.OVERWORLD ? testTide : 0.0D;
        }
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) {
            return 0.0D; // rings and Jade lines are worked out on the server
        }
        return tideFor(level.dimension(), Moons.dayTime(server));
    }

    /** Reach and knockback at a tide strength. */
    public record Reach(double radius, double knockback, double tide, boolean perigee) {
    }

    public Reach reach(double tide, boolean perigee) {
        double t = Math.max(0.0D, Math.min(1.0D, tide));
        return perigee
                ? new Reach(lerp(perigeeMinRadius, perigeeMaxRadius, t), lerp(perigeeMinKnockback, perigeeMaxKnockback, t),
                        t, true)
                : new Reach(lerp(soloMinRadius, soloMaxRadius, t), lerp(soloMinKnockback, soloMaxKnockback, t), t, false);
    }

    public Reach reach(Level level) {
        return reach(tide(level), perigee());
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** Scale on the radius a ring path passes in, which starts from the bell's own (low tide) radius. */
    public double radiusScale(Reach r) {
        return soloMinRadius <= 0.0D ? 1.0D : r.radius() / soloMinRadius;
    }

    /** The ring modifier for this tide: push measured against a plain bell's. */
    public Ring.Mods mods(Reach r) {
        return new Ring.Mods(r.knockback() / BASE_KNOCKBACK, 1.0D, 1.0D, 1.0D, true, false, 0);
    }

    /** Pearly bubbles round the ring at a strong Perigee tide. */
    public void shimmer(ServerLevel level, Vec3 c, Reach r) {
        if (!r.perigee() || r.tide() < shimmerAt) {
            return;
        }
        int points = (int) Math.min(48, Math.max(12, r.radius() * 3));
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            level.sendParticles(ParticleTypes.GLOW, c.x + Math.cos(a) * r.radius() * 0.5D, c.y + 0.6D,
                    c.z + Math.sin(a) * r.radius() * 0.5D, 1, 0.0D, 0.05D, 0.0D, 0.0D);
        }
    }

    /** Marks the ring in progress so its push knows the aquatic bonus. */
    static void begin(double bonus) {
        RINGING_AQUATIC.set(bonus);
    }

    static void end() {
        RINGING_AQUATIC.remove();
    }

    /** Push multiplier for one mob during the current ring: the aquatic bonus for water creatures under a Tidebell. */
    public static double aquaticFactor(Mob mob) {
        Double bonus = RINGING_AQUATIC.get();
        return bonus == null ? 1.0D : aquaticFactor(mob, bonus);
    }

    public static double aquaticFactor(Mob mob, double bonus) {
        return mob.getType().builtInRegistryHolder().is(AQUATIC) ? 1.0D + bonus : 1.0D;
    }

    public static Tidebell get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }
}
