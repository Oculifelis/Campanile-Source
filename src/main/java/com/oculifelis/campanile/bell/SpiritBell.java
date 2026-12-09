package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.api.SpiritBellEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;

/**
 * Week 22: the {@code campanile/spirit_bell} table and the Hollow-Cast Bell. Near a Lararium spirit room the ring is
 * offered to the room (through {@link SpiritBellEvent} and, when Lararium ships it, its HollowWakeAPI); otherwise it
 * lulls ethereal mobs and makes invisible ones glow.
 *
 * @param item          the bell item
 * @param roomRadius    how far from the bell a Hollow Heart may answer
 * @param roomCooldown  ticks a room waits before it answers again (kept by the room)
 * @param breatherTicks length of a Breather updraft burst
 * @param breatherMult  lift multiplier of that burst
 * @param revealRadius  reach of the glowing reveal on invisible mobs
 * @param revealTicks   glowing length
 * @param lullRadius    reach of Lulled on ethereal mobs
 * @param lulledTicks   Lulled length
 * @param ethereal      entity tag of the mobs the bell lulls
 */
public record SpiritBell(Identifier item, double roomRadius, int roomCooldown, int breatherTicks, float breatherMult,
                         double revealRadius, int revealTicks, double lullRadius, int lulledTicks,
                         TagKey<EntityType<?>> ethereal) {
    public static final DataTable<SpiritBell> TABLE = DataTables
            .register(Campanile.id("spirit_bell"), "campanile/spirit_bell", SpiritBell::parse)
            .synced();
    public static final SpiritBell DEFAULT = new SpiritBell(Campanile.id("hollow_cast_bell"), 6.0D, 120, 40, 1.25F,
            12.0D, 60, 12.0D, 120, TagKey.create(Registries.ENTITY_TYPE, Campanile.id("ethereal_mobs")));
    private static final String API = "com.oculifelis.lararium.api.HollowWakeAPI";
    private static @Nullable Method wake;
    private static boolean looked;

    public static void init() {
    }

    public static SpiritBell get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }

    public static @Nullable SpiritBell of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        SpiritBell rule = get();
        return rule.item.equals(BuiltInRegistries.ITEM.getKey(stack.getItem())) ? rule : null;
    }

    public static SpiritBell parse(JsonObject json) {
        Identifier tag = Identifier.tryParse(GsonHelper.getAsString(json, "ethereal_tag", "campanile:ethereal_mobs"));
        Identifier item = Identifier.tryParse(GsonHelper.getAsString(json, "item", "campanile:hollow_cast_bell"));
        return new SpiritBell(item == null ? DEFAULT.item : item,
                Math.max(0.0D, GsonHelper.getAsDouble(json, "room_search_radius", DEFAULT.roomRadius)),
                Math.max(0, GsonHelper.getAsInt(json, "per_room_wake_cooldown_ticks", DEFAULT.roomCooldown)),
                Math.max(0, GsonHelper.getAsInt(json, "breather_burst_ticks", DEFAULT.breatherTicks)),
                Math.max(0.0F, GsonHelper.getAsFloat(json, "breather_burst_multiplier", DEFAULT.breatherMult)),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "solo_reveal_radius", DEFAULT.revealRadius)),
                Math.max(0, GsonHelper.getAsInt(json, "solo_reveal_ticks", DEFAULT.revealTicks)),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "solo_lull_radius", DEFAULT.lullRadius)),
                Math.max(0, GsonHelper.getAsInt(json, "solo_lulled_ticks", DEFAULT.lulledTicks)),
                TagKey.create(Registries.ENTITY_TYPE, tag == null ? DEFAULT.ethereal.location() : tag));
    }

    /**
     * Rings the Hollow-Cast Bell. {@code scale} carries mount, chime and clapper reach changes.
     *
     * @return how many mobs the solo ring lulled or revealed, or 1 when a spirit room answered
     */
    public int ring(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double scale, Ring.Mods mods) {
        if (offerToRoom(level, BlockPos.containing(center), ringer)) {
            return 1;
        }
        return solo(level, center, ringer, scale, mods);
    }

    /** True when a spirit room took the call. */
    public boolean offerToRoom(ServerLevel level, BlockPos at, @Nullable LivingEntity ringer) {
        SpiritBellEvent event = NeoForge.EVENT_BUS.post(new SpiritBellEvent(level, at, ringer, roomRadius,
                roomCooldown, breatherTicks, breatherMult));
        if (event.answered() || SeriesLinks.spirit(level, at, ringer, roomRadius)) {
            return true;
        }
        if (!ModList.get().isLoaded("lararium")) {
            return false;
        }
        Method m = wakeMethod();
        if (m == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(m.invoke(null, level, at, roomRadius, roomCooldown, breatherTicks,
                    breatherMult, ringer));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static @Nullable Method wakeMethod() {
        if (!looked) {
            looked = true;
            try {
                wake = Class.forName(API).getMethod("wake", ServerLevel.class, BlockPos.class, double.class, int.class,
                        int.class, float.class, Entity.class);
            } catch (ReflectiveOperationException | LinkageError e) {
                wake = null;
            }
        }
        return wake;
    }

    /** The ring with no spirit room: Lulled on ethereal mobs, Glowing on invisible ones. */
    public int solo(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double scale, Ring.Mods mods) {
        double lull = lullRadius * scale;
        double reveal = revealRadius * scale;
        double wide = Math.max(lull, reveal);
        boolean pvp = level.getGameRules().get(GameRules.PVP);
        int n = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(wide),
                x -> x.isAlive() && x != ringer)) {
            double d2 = e.distanceToSqr(center);
            boolean hit = false;
            if (e instanceof Mob mob && mob.is(ethereal) && d2 <= lull * lull) {
                mob.addEffect(new MobEffectInstance(CampanileRegistry.LULLED,
                        Math.max(1, (int) Math.round(lulledTicks * mods.lulled()))), ringer);
                hit = true;
            }
            if ((e.isInvisible() || e.hasEffect(MobEffects.INVISIBILITY)) && d2 <= reveal * reveal && (pvp || !(e instanceof Player))) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, revealTicks, 0, false, false), ringer);
                hit = true;
            }
            if (hit) {
                n++;
            }
        }
        return n;
    }
}
