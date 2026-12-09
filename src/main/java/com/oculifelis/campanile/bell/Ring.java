package com.oculifelis.campanile.bell;

import com.fundamentum.creature.CreatureTypes;
import com.oculifelis.campanile.CampanileRegistry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One ring: a single area query around the bell, then the tuning's actions on every mob it matches. Players, bosses
 * and owned pets are never touched. Nothing here ticks; the only follow-up is the effects the actions apply.
 */
public final class Ring {
    public static final TagKey<EntityType<?>> C_BOSSES =
            TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("c", "bosses"));

    /** Everything a single ring needs. */
    public record Context(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double radius, double strength,
                          @Nullable Identifier tuningId, @Nullable Tuning tuning, Mods mods) {
        public Context(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double radius, double strength,
                       @Nullable Identifier tuningId, @Nullable Tuning tuning) {
            this(level, center, ringer, radius, strength, tuningId, tuning, Mods.NONE);
        }
    }

    /**
     * A focused ring from a Resonance Soundboard: only mobs inside the cone around {@code axis} are touched, plus any
     * within {@code rearLeak} behind it. Listeners behind the board hear the ring at {@code rearVolume}.
     */
    public record Cone(Vec3 axis, double cosHalf, double rearLeak, float rearVolume) {
        public boolean contains(Vec3 center, Vec3 at) {
            Vec3 d = at.subtract(center);
            double len = d.length();
            if (len < 0.5D) {
                return true;
            }
            double dot = d.dot(axis) / len;
            if (dot >= cosHalf) {
                return true;
            }
            return rearLeak > 0.0D && len <= rearLeak;
        }

        public boolean behind(Vec3 center, Vec3 at) {
            return at.subtract(center).dot(axis) < 0.0D;
        }
    }

    private static @Nullable Cone cone;

    /** The cone of the ring now running, or null. */
    public static @Nullable Cone cone() {
        return cone;
    }

    /** Runs {@code body} with every ring inside it focused into {@code focus}. */
    public static <T> T focused(@Nullable Cone focus, java.util.function.Supplier<T> body) {
        Cone was = cone;
        cone = focus;
        try {
            return body.get();
        } finally {
            cone = was;
        }
    }

    /**
     * How the parts fitted to a bell (clapper, tassel, profile, mount) bend one ring.
     *
     * @param push    multiplier on push distance
     * @param lulled  multiplier on Lulled length
     * @param discord multiplier on Discord length
     * @param effect  multiplier on other effect lengths
     * @param ringIn  whether this ring may ring the bell in
     * @param quiet   whether the ring skips game events (sculk sensors, the Warden)
     * @param strip   extra element tiers an aura clearing reaches (1: parent element auras too)
     * @param drone   element of a tassel's drone voice, or null
     * @param droneTicks extra Discord ticks the drone adds to that element
     */
    public record Mods(double push, double lulled, double discord, double effect, boolean ringIn, boolean quiet,
                       int strip, @Nullable Identifier drone, int droneTicks) {
        public static final Mods NONE = new Mods(1.0D, 1.0D, 1.0D, 1.0D, true, false, 0);

        public Mods(double push, double lulled, double discord, double effect, boolean ringIn, boolean quiet,
                    int strip) {
            this(push, lulled, discord, effect, ringIn, quiet, strip, null, 0);
        }

        public Mods noRingIn() {
            return new Mods(push, lulled, discord, effect, false, quiet, strip, drone, droneTicks);
        }

        public Mods withDrone(Identifier element, int ticks) {
            return new Mods(push, lulled, discord, effect, ringIn, quiet, strip, element, ticks);
        }

        public Mods times(Mods o) {
            Identifier d = o.drone != null ? o.drone : drone;
            return new Mods(push * o.push, lulled * o.lulled, discord * o.discord, effect * o.effect,
                    ringIn && o.ringIn, quiet || o.quiet, strip + o.strip, d, Math.max(droneTicks, o.droneTicks));
        }
    }

    /**
     * Rings at {@code center}. Untuned bells (no tuning, or a tuning id missing from the table) only make the sound.
     *
     * @return how many mobs the tuning acted on
     */
    public static int ring(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double radius, double strength,
                           @Nullable Identifier tuningId, Identifier sound, float pitch) {
        return ring(level, center, ringer, radius, strength, tuningId,
                tuningId == null ? null : Tunings.get(tuningId), sound, pitch);
    }

    /** Rings with a tuning already looked up (or built by a test). */
    public static int ring(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double radius, double strength,
                           @Nullable Identifier tuningId, @Nullable Tuning tuning, Identifier sound, float pitch) {
        show(level, center, radius, tuning, sound, pitch, Mods.NONE);
        return tuning == null ? 0 : act(level, center, ringer, radius, strength, tuningId, tuning, Mods.NONE);
    }

    /**
     * Rings a bell or accessory stack with its own tuning. Strength follows how many notes are true and how far the
     * bell is rung in, and each chord voice acts in turn at its own share. A ring that reaches a matching mob while
     * every note is true counts toward ringing in.
     *
     * @return how many mobs the voices acted on, counted once per voice
     */
    public static int ringStack(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double radius,
                                double strength, ItemStack stack, Identifier sound, float pitch) {
        return ringStack(level, center, ringer, radius, strength, stack, sound, pitch, Mods.NONE);
    }

    /** Rings a stack with extra modifiers; the stack's own fitted parts are added by {@link BellParts}. */
    public static int ringStack(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double radius,
                                double strength, ItemStack stack, Identifier sound, float pitch, Mods extra) {
        ItemStack heard = stack.copy();
        int n;
        ShepherdCollar.begin(stack);
        try {
            n = ringTide(level, center, ringer, radius, strength, stack, sound, pitch, extra);
        } finally {
            ShepherdCollar.end();
        }
        Echo.heard(level, center, radius, strength, heard, sound, pitch, extra);
        SeriesLinks.rung(level, center, ringer, radius, heard, extra);
        return n;
    }

    private static int ringTide(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double radius,
                                double strength, ItemStack stack, Identifier sound, float pitch, Mods extra) {
        Tidebell tide = Tidebell.of(stack);
        if (tide == null) {
            return ringParts(level, center, ringer, radius, strength, stack, sound, pitch, extra);
        }
        Tidebell.Reach reach = tide.reach(level);
        tide.shimmer(level, center, reach);
        Tidebell.begin(tide.aquaticBonus());
        try {
            return ringParts(level, center, ringer, radius * tide.radiusScale(reach), strength, stack, sound, pitch,
                    extra.times(tide.mods(reach)));
        } finally {
            Tidebell.end();
        }
    }

    private static int ringParts(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double radius,
                                 double strength, ItemStack stack, Identifier sound, float pitch, Mods extra) {
        BellParts.Shape shape = BellParts.shape(stack, radius);
        radius = shape.radius();
        Mods mods = shape.mods().times(extra);
        pitch *= shape.pitch();
        ShatterTone.harvest(level, center, ringer, stack);
        HearthRule hearth = HearthRule.of(stack);
        if (hearth != null) {
            Bell own = Bells.of(stack.getItem());
            double scale = own == null || own.radius() <= 0.0D ? 1.0D : radius / own.radius();
            show(level, center, hearth.range(stack) * scale, null, sound, pitch, mods);
            return hearth.ring(level, center, ringer, scale, stack, mods);
        }
        SpiritBell spirit = SpiritBell.of(stack);
        if (spirit != null) {
            Bell own = Bells.of(stack.getItem());
            double scale = own == null || own.radius() <= 0.0D ? 1.0D : radius / own.radius();
            show(level, center, spirit.revealRadius() * scale, null, sound, pitch, mods);
            return spirit.ring(level, center, ringer, scale, mods);
        }
        BellTune tune = stack.get(CampanileRegistry.TUNING.get());
        if (tune == null || tune.voices().isEmpty()) {
            show(level, center, radius, null, sound, pitch, mods);
            return 0;
        }
        TuneRules r = TuneRules.get();
        int stage = tune.stage();
        double s = strength * r.noteStrength()[tune.trueNotes()] * r.stageStrength()[stage];
        double rad = radius * r.stageRadius()[stage];
        show(level, center, rad, Tunings.get(tune.rootId()), sound, pitch, mods);
        if (BrazingRule.brazed(stack)) {
            undertone(level, center, sound, pitch * BrazingRule.get().undertone());
        }
        int matched = 0;
        for (int i = 0; i < tune.voices().size() && i < r.maxVoices(); i++) {
            Identifier id = tune.voices().get(i);
            Tuning t = Tunings.get(id);
            if (t != null) {
                matched += act(level, center, ringer, rad, s * r.chordStrength()[i], id, t, mods);
            }
        }
        if (mods.ringIn() && matched > 0 && tune.inTune() && tune.rung() < BrazingRule.rungCap(stack)) {
            stack.set(CampanileRegistry.TUNING.get(), tune.rungOnce());
        }
        BellParts.afterRing(level, center, ringer, rad, stack, tune, matched);
        return matched;
    }

    private static void show(ServerLevel level, Vec3 center, double radius, @Nullable Tuning tuning, Identifier sound,
                             float pitch, Mods mods) {
        if (!mods.quiet()) {
            level.gameEvent(null, net.minecraft.world.level.gameevent.GameEvent.NOTE_BLOCK_PLAY, center);
        }
        RingEvents.fire(level, center, radius, tuning);
        float finalPitch = pitch * (tuning == null ? 1.0F : tuning.pitch());
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.getValue(sound);
        if (event != null && (cone == null || cone.rearVolume() >= 1.0F)) {
            level.playSound(null, center.x, center.y, center.z, event, SoundSource.BLOCKS, 1.5F * echoVolume(), finalPitch);
        } else if (event != null) {
            Holder<SoundEvent> holder = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(event);
            long seed = level.getRandom().nextLong();
            for (net.minecraft.server.level.ServerPlayer p : level.players()) {
                if (p.distanceToSqr(center) > 24.0D * 24.0D) {
                    continue;
                }
                float vol = (cone.behind(center, p.position()) ? 1.5F * cone.rearVolume() : 1.5F) * echoVolume();
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(holder,
                        SoundSource.BLOCKS, center.x, center.y, center.z, vol, finalPitch, seed));
            }
        }
        particles(level, center, radius, tuning == null ? 0xD8C690 : tuning.color());
    }

    /** Echoes sound softer than the ring they repeat. */
    public static float echoVolume() {
        return (Echo.echoing() ? Echo.get().volume() : 1.0F) * Muffler.softening();
    }

    /** The low rasp under a brazed bell's ring. */
    private static void undertone(ServerLevel level, Vec3 center, Identifier sound, float pitch) {
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.getValue(sound);
        if (event != null) {
            level.playSound(null, center.x, center.y, center.z, event, SoundSource.BLOCKS, 0.7F,
                    Math.max(0.5F, pitch));
        }
    }

    private static int act(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double radius,
                           double strength, @Nullable Identifier tuningId, Tuning tuning, Mods mods) {
        Context ctx = new Context(level, center, ringer, radius, strength, tuningId, tuning, mods);
        boolean herd = ShepherdCollar.calls(tuning);
        ShepherdCollar collar = ShepherdCollar.get();
        AABB box = herd ? ShepherdCollar.callBox(center, radius, tuning) : new AABB(center, center).inflate(radius);
        double r2 = radius * radius;
        List<Mob> mobs = level.getEntitiesOfClass(Mob.class, box,
                m -> m.isAlive() && !exempt(m) && tuning.target().matches(m)
                        && m.distanceToSqr(center) <= (herd ? sq(collar.callReach(m, radius)) : r2)
                        && (cone == null || cone.contains(center, m.position())));
        boolean storm = !mobs.isEmpty() && SeriesTies.stormy(level, center);
        for (Mob mob : mobs) {
            for (TuneAction action : tuning.actions()) {
                action.apply(mob, ctx);
            }
            if (storm) {
                SeriesTies.chargeStorm(mob);
            }
        }
        return mobs.size();
    }

    private static double sq(double d) {
        return d * d;
    }

    /** Bosses and owned pets ignore every tuning. */
    public static boolean exempt(Mob mob) {
        if (mob.getType().builtInRegistryHolder().is(C_BOSSES) || CreatureTypes.is(mob, "boss")) {
            return true;
        }
        return mob instanceof OwnableEntity owned && owned.getOwnerReference() != null;
    }

    private static void particles(ServerLevel level, Vec3 c, double radius, int color) {
        DustParticleOptions dust = new DustParticleOptions(color, 1.2F);
        int points = (int) Math.min(64, Math.max(16, radius * 4));
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            if (cone != null && cone.axis().y == 0.0D
                    && Math.cos(a) * cone.axis().x + Math.sin(a) * cone.axis().z < cone.cosHalf()) {
                continue;
            }
            level.sendParticles(dust, c.x + Math.cos(a) * radius, c.y + 0.3D, c.z + Math.sin(a) * radius,
                    1, 0.0D, 0.05D, 0.0D, 0.0D);
        }
    }

    private Ring() {
    }
}
