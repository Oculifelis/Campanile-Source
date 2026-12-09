package com.oculifelis.campanile.bell;

import com.fundamentum.link.LinkIds;
import com.fundamentum.link.Readouts;
import com.fundamentum.link.Signal;
import com.fundamentum.link.Signals;
import com.fundamentum.port.FId;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity;
import com.oculifelis.campanile.block.RopeLine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The soft links to the other series mods, through the Fundamentum signal bus and readouts. Campanile posts its own
 * signals next to its events and answers readouts, and listens for the ids of Lararium, Perigee, Tempestas and Votum.
 * Nothing here names another mod: with a partner absent nothing posts the signals it listens for and no readout
 * answers, so every link does nothing.
 */
public final class SeriesLinks {
    /** How long a ring stays on record for the muffler and tuning readouts. */
    private static final long RECENT = 200L;
    /** A rising wind rings the crowns when it passes this strength. */
    public static final double WIND_RINGS = 0.5D;
    /** Blocks from an oath at a shrine to a bell that tolls for it. */
    private static final int OATH_REACH = 6;

    private record Rang(long tick, boolean muffled, String tuning, int stage) {
    }

    private static final Map<String, Rang> RECENT_RINGS = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Rang> eldest) {
            return size() > 256;
        }
    };

    private static boolean wired;

    public static synchronized void init() {
        if (wired) {
            return;
        }
        wired = true;
        Signals.declare(LinkIds.SPIRIT_BELL, false);
        Signals.listen(LinkIds.LARARIUM_BEAT, SeriesLinks::onBeat);
        Signals.listen(LinkIds.PHASE_CHANGED, SeriesLinks::onPhase);
        Signals.listen(LinkIds.GUST, SeriesLinks::onGust);
        Signals.listen(LinkIds.WIND_SHIFT, SeriesLinks::onWindShift);
        Signals.listen(LinkIds.VOW_SWORN, s -> onOath(s, false));
        Signals.listen(LinkIds.VOW_BROKEN, s -> onOath(s, true));
        Readouts.register(LinkIds.SHEPHERD_COLLAR, q -> {
            if (q.entity() == null || !ShepherdCollar.collared(q.entity())) {
                return null;
            }
            return Readouts.Reading.of(true).withText("flock", BuiltInRegistries.ENTITY_TYPE
                    .getKey(q.entity().getType()).toString());
        });
        Readouts.register(LinkIds.BELL_TUNING, q -> {
            if (!q.stack().isEmpty()) {
                BellTune tune = q.stack().get(CampanileRegistry.TUNING.get());
                return tune == null || tune.voices().isEmpty() ? null
                        : Readouts.Reading.of(tune.stage()).withText("tuning", tune.rootId().toString());
            }
            Rang r = recent(q.level(), q.pos());
            return r == null || r.tuning().isEmpty() ? null
                    : Readouts.Reading.of(r.stage()).withText("tuning", r.tuning());
        });
        Readouts.register(LinkIds.MUFFLER, q -> {
            Rang r = recent(q.level(), q.pos());
            return r == null ? null : Readouts.Reading.of(r.muffled());
        });
    }

    // ------------------------------------------------------------------ publishers

    /** One ring through {@link Ring#ringStack}: posts bell_rung and notes it for the muffler and tuning readouts. */
    public static void rung(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double radius, ItemStack stack,
                     Ring.Mods mods) {
        if (stack.isEmpty()) {
            return;
        }
        BlockPos at = BlockPos.containing(center);
        BellTune tune = stack.get(CampanileRegistry.TUNING.get());
        String tuning = tune == null || tune.voices().isEmpty() ? "" : tune.rootId().toString();
        boolean muffled = mods.quiet() || Muffler.softening() < 1.0F || Muffler.volumeOf(stack) < 1.0F;
        synchronized (RECENT_RINGS) {
            RECENT_RINGS.put(key(level, at), new Rang(level.getGameTime(), muffled, tuning,
                    tune == null ? 0 : tune.stage()));
        }
        Signal s = Signal.of(LinkIds.BELL_RUNG, level, at).by(player(ringer))
                .kind(FId.from(BuiltInRegistries.ITEM.getKey(stack.getItem()))).strength(radius)
                .with("muffled", muffled).with("tuning", tuning);
        if (Readouts.has(LinkIds.WIND)) {
            s = s.with("wind", Readouts.value(LinkIds.WIND, Readouts.Query.at(level, at), 0.0D));
        }
        if (Readouts.has(LinkIds.SHRINE)) {
            String vow = Readouts.read(LinkIds.SHRINE, Readouts.Query.at(level, at))
                    .filter(Readouts.Reading::yes).map(r -> r.text("vow", "")).orElse(null);
            if (vow != null) {
                s = s.with("shrine", vow);
            }
        }
        Signals.post(s);
    }

    /** A crystal clapper harvest. */
    public static void shatter(ServerLevel level, Vec3 center, double radius, @Nullable LivingEntity ringer, ItemStack stack) {
        Signals.post(Signal.of(LinkIds.SHATTER_TONE, level, BlockPos.containing(center)).by(player(ringer))
                .kind(FId.from(BuiltInRegistries.ITEM.getKey(stack.getItem()))).strength(radius));
    }

    /**
     * Offers a Hollow-Cast ring to the rooms and mods listening for it.
     *
     * @return true when a listener answered that a room took the call
     */
    public static boolean spirit(ServerLevel level, BlockPos at, @Nullable LivingEntity ringer, double radius) {
        Signal s = Signal.of(LinkIds.SPIRIT_BELL, level, at).by(player(ringer)).strength(radius);
        Signals.post(s);
        return s.flag("answered");
    }

    /** A bell poured at the Casting Crucible. A listener's rung_in_fraction answer sets the bell's head start. */
    public static void cast(ServerLevel level, BlockPos at, ItemStack bell, Identifier profile) {
        if (bell.isEmpty()) {
            return;
        }
        Signal s = Signal.of(LinkIds.BELL_CAST, level, at)
                .kind(FId.from(BuiltInRegistries.ITEM.getKey(bell.getItem()))).strength(1.0D)
                .with("profile", profile.toString());
        Signals.post(s);
        double fraction = Math.max(0.0D, Math.min(1.0D, s.number("rung_in_fraction", 0.0D)));
        if (fraction > 0.0D) {
            int head = (int) Math.round(fraction * BrazingRule.rungCap(bell));
            BellTune tune = bell.get(CampanileRegistry.TUNING.get());
            if (tune != null) {
                bell.set(CampanileRegistry.TUNING.get(), new BellTune(tune.voices(), tune.notes(),
                        Math.max(tune.rung(), head)));
            } else if (head > 0) {
                bell.set(CampanileRegistry.RUNG_HEAD.get(), head);
            }
        }
    }

    /** A Storm Bell toll. */
    public static void toll(ServerLevel level, BlockPos at, @Nullable LivingEntity ringer, double radius) {
        BlockState state = level.getBlockState(at);
        Signals.post(Signal.of(LinkIds.STORM_TOLL, level, at).by(player(ringer))
                .kind(FId.from(BuiltInRegistries.BLOCK.getKey(state.getBlock()))).strength(radius));
    }

    /** A Watchman's Rattle clack. */
    public static void rattle(ServerLevel level, Player player, ItemStack rattle) {
        Signals.post(Signal.of(LinkIds.RATTLE, level, player.blockPosition()).by(player(player))
                .kind(FId.from(BuiltInRegistries.ITEM.getKey(rattle.getItem()))).strength(1.0D));
    }

    /** A Door Chime pulse. */
    public static void chime(ServerLevel level, BlockPos at) {
        Signals.post(Signal.of(LinkIds.DOOR_CHIME, level, at).strength(1.0D));
    }

    // ------------------------------------------------------------------ readers

    /** Whether Tempestas reports a squall over this block. False with Tempestas absent. */
    public static boolean squall(Level level, BlockPos at) {
        return Readouts.has(LinkIds.SQUALL) && Readouts.yes(LinkIds.SQUALL, Readouts.Query.at(level, at), false);
    }

    /** The factor a Votum staff cap puts on a cadence cooldown: 1 with no cap, down to half. */
    public static float staffCap(@Nullable LivingEntity wearer) {
        if (wearer == null || !Readouts.has(LinkIds.STAFF_CAP)) {
            return 1.0F;
        }
        double cap = Readouts.value(LinkIds.STAFF_CAP, Readouts.Query.of(wearer), 0.0D);
        return (float) Math.max(0.5D, 1.0D - 0.1D * Math.max(0.0D, cap));
    }

    // ------------------------------------------------------------------ listeners

    /** A Lararium beat rings the Belfry Crowns that read the Lararium bridge, one channel per step of the pattern. */
    private static void onBeat(Signal s) {
        if (s.level() == null) {
            return;
        }
        for (GrandBelfryCrownBlockEntity crown : near(s.level(), s.pos())) {
            int channel = Math.floorMod((int) s.strength(), Math.max(1, GrandBelfry.get().channels()));
            crown.bridge(s.level(), GrandBelfry.LARARIUM, channel);
        }
    }

    /** A new Perigee phase rings the crowns' moon channel, once (the channel's own cooldown absorbs a repeat). */
    private static void onPhase(Signal s) {
        if (s.level() == null) {
            return;
        }
        for (GrandBelfryCrownBlockEntity crown : GrandBelfry.loaded(s.level())) {
            crown.bridge(s.level(), GrandBelfry.PERIGEE, GrandBelfry.get().moonChannel());
        }
    }

    /** A gust near a crown rings its wind channel. */
    private static void onGust(Signal s) {
        if (s.level() == null) {
            return;
        }
        for (GrandBelfryCrownBlockEntity crown : near(s.level(), s.pos())) {
            crown.conduct(s.level(), GrandBelfry.get().windChannel());
        }
    }

    /** A wind that rises past {@link #WIND_RINGS} rings every crown's wind channel. */
    private static void onWindShift(Signal s) {
        if (s.level() == null || s.strength() < WIND_RINGS || s.number("previous", 0.0D) >= WIND_RINGS) {
            return;
        }
        for (GrandBelfryCrownBlockEntity crown : GrandBelfry.loaded(s.level())) {
            crown.conduct(s.level(), GrandBelfry.get().windChannel());
        }
    }

    /** An oath sworn or broken at a shrine tolls the nearest bell block that a rope can ring. */
    private static void onOath(Signal s, boolean broken) {
        ServerLevel level = s.level();
        if (level == null) {
            return;
        }
        BlockPos best = null;
        double dist = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(s.pos().offset(-OATH_REACH, -OATH_REACH, -OATH_REACH),
                s.pos().offset(OATH_REACH, OATH_REACH, OATH_REACH))) {
            if (level.isLoaded(p) && GrandBelfry.linkable(level, p) && p.distSqr(s.pos()) < dist) {
                dist = p.distSqr(s.pos());
                best = p.immutable();
            }
        }
        if (best != null) {
            RopeLine.ring(level, best, null);
            if (broken) {
                level.playSound(null, best, net.minecraft.sounds.SoundEvents.BELL_RESONATE,
                        net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.6F);
            }
        }
    }

    private static java.util.List<GrandBelfryCrownBlockEntity> near(ServerLevel level, BlockPos at) {
        int r = GrandBelfry.get().radius();
        java.util.List<GrandBelfryCrownBlockEntity> out = new java.util.ArrayList<>();
        for (GrandBelfryCrownBlockEntity crown : GrandBelfry.loaded(level)) {
            if (crown.getBlockPos().distSqr(at) <= (double) r * r) {
                out.add(crown);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ helpers

    private static @Nullable Rang recent(@Nullable Level level, BlockPos at) {
        if (level == null) {
            return null;
        }
        synchronized (RECENT_RINGS) {
            Rang r = RECENT_RINGS.get(key(level, at));
            return r != null && level.getGameTime() - r.tick() <= RECENT ? r : null;
        }
    }

    private static String key(Level level, BlockPos at) {
        return level.dimension() + "@" + at.asLong();
    }

    private static @Nullable ServerPlayer player(@Nullable LivingEntity who) {
        return who instanceof ServerPlayer p ? p : null;
    }

    private SeriesLinks() {
    }
}
