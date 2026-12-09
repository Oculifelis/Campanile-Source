package com.oculifelis.campanile.bell;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Reads the parts fitted to a bell stack and turns them into one ring's radius, pitch and modifiers. */
public final class BellParts {
    /** A ring's final reach, pitch multiplier and modifiers. */
    public record Shape(double radius, float pitch, Ring.Mods mods) {
    }

    public static Shape shape(ItemStack stack, double radius) {
        double r = radius;
        float pitch = 1.0F;
        Ring.Mods mods = Ring.Mods.NONE;
        ClapperRule clapper = ClapperRule.of(stack);
        if (clapper != null) {
            r = clapper.reach(r);
            pitch *= clapper.pitch();
            mods = mods.times(clapper.mods());
        }
        if (BrazingRule.cracked(stack)) {
            r *= BrazingRule.get().crackedRadius();
            mods = mods.noRingIn();
        } else if (BrazingRule.brazed(stack)) {
            BrazingRule b = BrazingRule.get();
            r *= b.radiusMultiplier();
            mods = mods.times(new Ring.Mods(1.0D, 1.0D, b.discordMultiplier(), 1.0D, true, false, 0));
        }
        GlassHarmonica glass = GlassHarmonica.of(stack);
        if (glass != null) {
            mods = mods.times(glass.mods());
        }
        BellProfile profile = BellProfile.of(stack);
        if (profile != null) {
            r = Math.min(r * profile.rangeMul(), Foundry.get().maxRange());
            pitch *= profile.pitch();
            mods = mods.times(profile.mods());
        }
        ChordDrones.Tassel tassel = ChordDrones.of(stack);
        if (tassel != null && tassel.drone().isPresent()) {
            mods = mods.withDrone(tassel.drone().get().element(), ChordDrones.get().bonus(tassel));
        }
        return new Shape(r, pitch, mods);
    }

    /** Ticks the fitted parts add to a handbell's cooldown. */
    public static int cooldownDelta(ItemStack stack) {
        ClapperRule clapper = ClapperRule.of(stack);
        return clapper == null ? 0 : clapper.cooldownDelta();
    }

    /** Durability a hand ring costs on top of the usual 1. */
    public static int extraWear(ItemStack stack) {
        ClapperRule clapper = ClapperRule.of(stack);
        return clapper == null ? 0 : clapper.extraWear();
    }

    /** Follow-ups from the fitted parts, once the ring is done. */
    static void afterRing(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double radius, ItemStack stack,
                          BellTune tune, int matched) {
        droneVoice(level, center, ringer, radius, stack, tune);
    }

    /**
     * A tassel drone whose element no chord voice already sounds rings as a voice of its own: Discord, for the drone's
     * bonus ticks, on every mob in reach that resists that element.
     */
    private static void droneVoice(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double radius,
                                   ItemStack stack, BellTune tune) {
        ChordDrones.Tassel tassel = ChordDrones.of(stack);
        if (tassel == null || tassel.drone().isEmpty()) {
            return;
        }
        com.fundamentum.damage.Elements.Element de = com.fundamentum.damage.Elements.get(tassel.drone().get().element());
        int ticks = ChordDrones.get().bonus(tassel);
        if (de == null || ticks <= 0) {
            return;
        }
        for (net.minecraft.resources.Identifier v : tune.voices()) {
            Tuning t = Tunings.get(v);
            if (t != null && t.target() instanceof Tuning.ElementTarget et) {
                com.fundamentum.damage.Elements.Element e = et.resolve();
                if (e != null && e.isA(de)) {
                    return;
                }
            }
        }
        double r2 = radius * radius;
        for (net.minecraft.world.entity.Mob mob : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,
                new net.minecraft.world.phys.AABB(center, center).inflate(radius),
                m -> m.isAlive() && m.distanceToSqr(center) <= r2 && !Ring.exempt(m)
                        && Tuning.ElementTarget.resistance(m, de) > 0.0D)) {
            mob.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    com.oculifelis.campanile.CampanileRegistry.DISCORD, ticks), ringer);
        }
    }

    private BellParts() {
    }
}
