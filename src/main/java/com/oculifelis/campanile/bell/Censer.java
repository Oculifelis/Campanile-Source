package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.item.HandbellItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.List;

/**
 * Week 20: the {@code campanile/censer_bell} table and the parry pulse of the Swaying Censer Bell.
 *
 * @param radius           blocks around the wearer the pulse reaches
 * @param cooldown         ticks between pulses, kept per wearer
 * @param duration         Discord or Lulled ticks the pulse gives
 * @param pushback         push strength on creature-tuned pulses
 * @param minBlocked       blocked damage below this never rings the bell
 * @param allowStacking    when true, every worn censer bell rings on a block instead of only the first
 */
public record Censer(double radius, int cooldown, int duration, double pushback, float minBlocked,
                     boolean allowStacking) {
    public static final DataTable<Censer> TABLE = DataTables
            .register(Campanile.id("censer_bell"), "campanile/censer_bell", Censer::parse)
            .synced();
    public static final Censer DEFAULT = new Censer(4.5D, 80, 60, 0.45D, 1.0F, false);

    public static void init() {
    }

    public static Censer get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }

    public static Censer parse(JsonObject json) {
        return new Censer(
                GsonHelper.getAsDouble(json, "parry_radius", DEFAULT.radius()),
                GsonHelper.getAsInt(json, "cooldown_ticks", DEFAULT.cooldown()),
                GsonHelper.getAsInt(json, "effect_duration_ticks", DEFAULT.duration()),
                GsonHelper.getAsDouble(json, "creature_pushback_strength", DEFAULT.pushback()),
                GsonHelper.getAsFloat(json, "min_blocked_damage", DEFAULT.minBlocked()),
                GsonHelper.getAsBoolean(json, "allow_stacking_two_rings", DEFAULT.allowStacking()));
    }

    /** The censer bells a wearer has in Curios slots, the first only unless stacking is allowed. */
    public static List<ItemStack> worn(LivingEntity wearer, Censer rule) {
        List<SlotResult> found = CuriosApi.getCuriosInventory(wearer)
                .map(inv -> inv.findCurios(CampanileRegistry.CENSER_BELL.get())).orElse(List.of());
        List<ItemStack> out = found.stream().map(SlotResult::stack).filter(s -> !s.isEmpty()).toList();
        return rule.allowStacking() || out.size() <= 1 ? out : out.subList(0, 1);
    }

    /** Game ticks until this wearer's censer bells may ring again. */
    public static long cooldownLeft(LivingEntity wearer, Censer rule) {
        long last = wearer.getData(CampanileRegistry.LAST_CENSER_RING.get());
        return last < 0L ? 0L : Math.max(0L, rule.cooldown() - (wearer.level().getGameTime() - last));
    }

    /**
     * A shield block by {@code wearer} that stopped {@code blocked} damage. Rings every worn censer bell (see
     * {@link #worn}) once the cooldown is over.
     *
     * @return mobs the pulse reached
     */
    public static int parried(ServerLevel level, LivingEntity wearer, float blocked) {
        return parried(level, wearer, blocked, worn(wearer, get()));
    }

    /** {@link #parried(ServerLevel, LivingEntity, float)} with the worn censer bells given. */
    public static int parried(ServerLevel level, LivingEntity wearer, float blocked, List<ItemStack> bells) {
        Censer rule = get();
        if (bells.isEmpty() || blocked < rule.minBlocked() || cooldownLeft(wearer, rule) > 0) {
            return 0;
        }
        int n = 0;
        boolean rang = false;
        for (ItemStack stack : bells) {
            Tuning tuning = tuningOf(stack);
            if (tuning == null || Muffler.silenced(wearer, stack)) {
                continue;
            }
            n += pulse(level, wearer, stack, tuning, rule);
            rang = true;
        }
        if (rang) {
            wearer.setData(CampanileRegistry.LAST_CENSER_RING.get(), level.getGameTime());
        }
        return n;
    }

    public static Tuning tuningOf(ItemStack stack) {
        Identifier id = HandbellItem.tuning(stack);
        return id == null ? null : Tunings.get(id);
    }

    /** One pulse from one censer bell: Discord when element-tuned, Lulled and a push when creature-tuned. */
    public static int pulse(ServerLevel level, LivingEntity wearer, ItemStack stack, Tuning tuning, Censer rule) {
        Vec3 c = wearer.position().add(0.0D, 0.5D, 0.0D);
        double r2 = rule.radius() * rule.radius();
        List<Mob> mobs = level.getEntitiesOfClass(Mob.class, new AABB(c, c).inflate(rule.radius()),
                m -> m != wearer && m.isAlive() && m instanceof Enemy && !Ring.exempt(m) && !m.isAlliedTo(wearer)
                        && m.distanceToSqr(c) <= r2 && tuning.target().matches(m));
        boolean creature = tuning.target() instanceof Tuning.CreatureTarget;
        for (Mob mob : mobs) {
            if (creature) {
                mob.addEffect(new MobEffectInstance(CampanileRegistry.LULLED, rule.duration()), wearer);
                mob.setTarget(null);
                Vec3 away = mob.position().subtract(wearer.position()).multiply(1.0D, 0.0D, 1.0D);
                if (away.lengthSqr() > 1.0E-4D) {
                    away = away.normalize().scale(rule.pushback());
                    mob.push(away.x, 0.1D, away.z);
                    mob.hurtMarked = true;
                }
            } else {
                mob.addEffect(new MobEffectInstance(CampanileRegistry.DISCORD, rule.duration()), wearer);
            }
        }
        level.playSound(null, wearer.getX(), wearer.getY(), wearer.getZ(), SoundEvents.BELL_BLOCK,
                SoundSource.PLAYERS, 0.9F * Muffler.volumeOf(stack), 1.9F);
        level.sendParticles(ParticleTypes.NOTE, c.x, c.y + 0.4D, c.z, 4, 0.4D, 0.2D, 0.4D, 0.6D);
        stack.hurtAndBreak(1, level, wearer, item -> { });
        return mobs.size();
    }
}
