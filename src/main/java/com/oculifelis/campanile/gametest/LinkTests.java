package com.oculifelis.campanile.gametest;

import com.fundamentum.link.LinkIds;
import com.fundamentum.link.Readouts;
import com.fundamentum.link.Signal;
import com.fundamentum.link.Signals;
import com.fundamentum.port.FId;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.GrandBelfry;
import com.oculifelis.campanile.bell.Ring;
import com.oculifelis.campanile.bell.SeriesLinks;
import com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity;
import com.oculifelis.campanile.block.mount.BellMountBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * GameTests for the soft links to the other series mods. The partner mods are played by listeners and readers the test
 * registers once; each switches on only inside its own test, so with nothing switched on every link does nothing.
 */
final class LinkTests {
    private static final List<String> SEEN = new ArrayList<>();
    private static double castAnswer;
    private static boolean spiritAnswer;
    private static boolean squallOn;
    private static double staffCap;
    private static boolean armed;

    private static synchronized void arm() {
        if (armed) {
            return;
        }
        armed = true;
        for (FId id : new FId[] {LinkIds.BELL_RUNG, LinkIds.SHATTER_TONE, LinkIds.STORM_TOLL, LinkIds.RATTLE,
                LinkIds.DOOR_CHIME, LinkIds.BELL_CAST, LinkIds.SPIRIT_BELL}) {
            Signals.listen(id, s -> SEEN.add(s.id().toString()));
        }
        Signals.listen(LinkIds.BELL_CAST, s -> {
            if (castAnswer > 0.0D) {
                s.answer("rung_in_fraction", castAnswer);
            }
        });
        Signals.listen(LinkIds.SPIRIT_BELL, s -> {
            if (spiritAnswer) {
                s.answer("answered", true);
            }
        });
        Readouts.register(LinkIds.SQUALL, q -> squallOn ? Readouts.Reading.of(true) : null);
        Readouts.register(LinkIds.STAFF_CAP, q -> staffCap > 0.0D ? Readouts.Reading.of(staffCap) : null);
    }

    static void addAll(Map<String, Consumer<GameTestHelper>> t) {
        t.put("link_bell_rung_posts_and_readouts", LinkTests::bellRung);
        t.put("link_collar_readout", LinkTests::collar);
        t.put("link_bell_cast_head_start", LinkTests::cast);
        t.put("link_spirit_bell_answer", LinkTests::spirit);
        t.put("link_chime_toll_rattle_post", LinkTests::posts);
        t.put("link_beat_rings_lararium_channel", LinkTests::beat);
        t.put("link_phase_rings_moon_channel", LinkTests::phase);
        t.put("link_gust_and_wind_rings_wind_channel", LinkTests::wind);
        t.put("link_oath_tolls_nearest_bell", LinkTests::oath);
        t.put("link_squall_counts_as_storm", LinkTests::squall);
        t.put("link_staff_cap_slows_cadence", LinkTests::staffCapFactor);
        t.put("link_absent_partner_does_nothing", LinkTests::absent);
    }

    private static int count(String id) {
        return (int) SEEN.stream().filter(id::equals).count();
    }

    private static void bellRung(GameTestHelper helper) {
        arm();
        ServerLevel level = helper.getLevel();
        ItemStack bell = WeekTests.tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "undead", 0);
        BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
        Vec3 c = Vec3.atCenterOf(at);
        int before = count("campanile:bell_rung");
        Ring.ringStack(level, c, null, 8.0D, 1.0D, bell, Campanile.id("bell.iron"), 1.0F);
        helper.assertTrue(count("campanile:bell_rung") == before + 1, "a ring did not post bell_rung");
        var tuning = Readouts.read(LinkIds.BELL_TUNING, Readouts.Query.at(level, at));
        helper.assertTrue(tuning.isPresent() && tuning.get().text("tuning", "").contains("undead"),
                "bell_tuning did not read the ring's tuning: " + tuning);
        helper.assertTrue(Readouts.read(LinkIds.BELL_TUNING, Readouts.Query.of(bell)).isPresent(),
                "bell_tuning did not read a tuned stack");
        helper.assertTrue(Readouts.has(LinkIds.MUFFLER)
                && !Readouts.yes(LinkIds.MUFFLER, Readouts.Query.at(level, at), true),
                "the muffler readout was not a plain no for a plain ring");
        Vec3 far = c.add(40.0D, 0.0D, 0.0D);
        Ring.ringStack(level, far, null, 8.0D, 1.0D, new ItemStack(CampanileRegistry.IRON_HANDBELL.get()),
                Campanile.id("bell.iron"), 1.0F, new Ring.Mods(1.0D, 1.0D, 1.0D, 1.0D, true, true, 0));
        helper.assertTrue(Readouts.yes(LinkIds.MUFFLER, Readouts.Query.at(level, BlockPos.containing(far)), false),
                "a quiet ring did not read as muffled");
        helper.assertTrue(Readouts.read(LinkIds.MUFFLER, Readouts.Query.at(level, at.above(9))).isEmpty(),
                "the muffler answered for a block nothing rang");
        helper.succeed();
    }

    private static void collar(GameTestHelper helper) {
        arm();
        Mob sheep = WeekTests.still(helper, net.minecraft.world.entity.EntityTypes.SHEEP, new Vec3(2.5D, 1.0D, 2.5D));
        helper.assertTrue(Readouts.read(LinkIds.SHEPHERD_COLLAR, Readouts.Query.of(sheep)).isEmpty(),
                "a bare sheep read as collared");
        helper.assertTrue(Readouts.read(LinkIds.SHEPHERD_COLLAR,
                Readouts.Query.of(helper.makeMockPlayer(GameType.SURVIVAL))).isEmpty(),
                "a player read as collared");
        helper.succeed();
    }

    private static void cast(GameTestHelper helper) {
        arm();
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        ItemStack bare = new ItemStack(CampanileRegistry.IRON_HANDBELL.get());
        SeriesLinks.cast(level, at, bare, Campanile.id("iron"));
        helper.assertTrue(bare.get(CampanileRegistry.RUNG_HEAD.get()) == null, "no answer still set a head start");
        castAnswer = 0.5D;
        try {
            SeriesLinks.cast(level, at, bare, Campanile.id("iron"));
            Integer head = bare.get(CampanileRegistry.RUNG_HEAD.get());
            helper.assertTrue(head != null && head > 0, "a half answer gave no head start on a bare bell");
            ItemStack tuned = WeekTests.tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "undead", 0);
            SeriesLinks.cast(level, at, tuned, Campanile.id("iron"));
            helper.assertTrue(tuned.get(CampanileRegistry.TUNING.get()).rung() > 0,
                    "a half answer did not raise the rung of a tuned bell");
        } finally {
            castAnswer = 0.0D;
        }
        helper.succeed();
    }

    private static void spirit(GameTestHelper helper) {
        arm();
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.assertTrue(!SeriesLinks.spirit(level, at, null, 8.0D), "an unanswered spirit bell read as answered");
        spiritAnswer = true;
        try {
            helper.assertTrue(SeriesLinks.spirit(level, at, null, 8.0D), "an answered spirit bell read as unanswered");
        } finally {
            spiritAnswer = false;
        }
        helper.succeed();
    }

    private static void posts(GameTestHelper helper) {
        arm();
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        int chime = count("campanile:door_chime");
        int toll = count("campanile:storm_toll");
        int shatter = count("campanile:shatter_tone");
        int rattle = count("campanile:rattle");
        ItemStack any = new ItemStack(CampanileRegistry.IRON_HANDBELL.get());
        SeriesLinks.chime(level, at);
        SeriesLinks.toll(level, at, null, 12.0D);
        SeriesLinks.shatter(level, Vec3.atCenterOf(at), 6.0D, null, any);
        SeriesLinks.rattle(level, helper.makeMockPlayer(GameType.SURVIVAL), any);
        helper.assertTrue(count("campanile:door_chime") == chime + 1 && count("campanile:storm_toll") == toll + 1
                        && count("campanile:shatter_tone") == shatter + 1 && count("campanile:rattle") == rattle + 1,
                "a chime, toll, shatter or rattle did not post");
        helper.succeed();
    }

    private static GrandBelfryCrownBlockEntity belfry(GameTestHelper helper, int bridges, BellMountBlockEntity[] stands) {
        GrandBelfryCrownBlockEntity be = WeekTests.crown(helper, new BlockPos(1, 2, 3));
        BlockPos[] at = {new BlockPos(3, 2, 1), new BlockPos(5, 2, 1), new BlockPos(3, 2, 5), new BlockPos(5, 2, 5)};
        for (int i = 0; i < 4; i++) {
            stands[i] = WeekTests.belfryStand(helper, at[i], true);
            WeekTests.link(helper, be, at[i], GrandBelfryCrownBlockEntity.LinkResult.LINKED);
        }
        be.setBridges(bridges);
        return be;
    }

    private static int total(BellMountBlockEntity[] s) {
        int n = 0;
        for (BellMountBlockEntity b : s) {
            n += b.rings;
        }
        return n;
    }

    private static void beat(GameTestHelper helper) {
        BellMountBlockEntity[] stands = new BellMountBlockEntity[4];
        belfry(helper, GrandBelfry.LARARIUM, stands);
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 3));
        Signals.post(Signal.of(LinkIds.LARARIUM_BEAT, level, at.offset(100, 0, 0)).strength(1.0D));
        helper.assertTrue(total(stands) == 0, "a beat far from the belfry rang it");
        Signals.post(Signal.of(LinkIds.LARARIUM_BEAT, level, at).strength(1.0D));
        helper.assertTrue(stands[1].rings == 1 && total(stands) == 1,
                "beat 1 did not ring channel 1 only, total " + total(stands));
        helper.succeed();
    }

    private static void phase(GameTestHelper helper) {
        BellMountBlockEntity[] stands = new BellMountBlockEntity[4];
        GrandBelfryCrownBlockEntity be = belfry(helper, 0, stands);
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 3));
        Signals.post(Signal.of(LinkIds.PHASE_CHANGED, level, at).strength(2.0D));
        helper.assertTrue(total(stands) == 0, "a phase rang a belfry with no Perigee bridge");
        be.setBridges(GrandBelfry.PERIGEE);
        Signals.post(Signal.of(LinkIds.PHASE_CHANGED, level, at).strength(2.0D));
        helper.assertTrue(total(stands) == 1, "a phase change rang " + total(stands) + " bells");
        helper.succeed();
    }

    private static void wind(GameTestHelper helper) {
        BellMountBlockEntity[] stands = new BellMountBlockEntity[4];
        belfry(helper, 0, stands);
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 3));
        Signals.post(Signal.of(LinkIds.WIND_SHIFT, level, at).strength(0.3D).with("previous", 0.1D));
        helper.assertTrue(total(stands) == 0, "a weak wind rang the belfry");
        Signals.post(Signal.of(LinkIds.WIND_SHIFT, level, at).strength(0.8D).with("previous", 0.7D));
        helper.assertTrue(total(stands) == 0, "a wind that was already strong rang the belfry");
        Signals.post(Signal.of(LinkIds.WIND_SHIFT, level, at).strength(0.8D).with("previous", 0.1D));
        helper.assertTrue(total(stands) == 1, "a rising wind rang " + total(stands) + " bells");
        helper.runAfterDelay(30, () -> {
            Signals.post(Signal.of(LinkIds.GUST, level, at.offset(100, 0, 0)).strength(5.0D));
            helper.assertTrue(total(stands) == 1, "a gust far away rang the belfry");
            Signals.post(Signal.of(LinkIds.GUST, level, at).strength(5.0D));
            helper.assertTrue(total(stands) == 2, "a gust at the belfry rang " + (total(stands) - 1) + " bells");
            helper.succeed();
        });
    }

    private static void oath(GameTestHelper helper) {
        BellMountBlockEntity stand = WeekTests.belfryStand(helper, new BlockPos(3, 2, 1), true);
        ServerLevel level = helper.getLevel();
        BlockPos shrine = helper.absolutePos(new BlockPos(1, 2, 1));
        Signals.post(Signal.of(LinkIds.VOW_SWORN, level, shrine));
        helper.assertTrue(stand.rings == 1, "a vow sworn near a bell did not toll it");
        Signals.post(Signal.of(LinkIds.VOW_SWORN, level, shrine.offset(60, 0, 0)));
        helper.assertTrue(stand.rings == 1, "a vow sworn far away tolled the bell");
        helper.succeed();
    }

    private static void squall(GameTestHelper helper) {
        arm();
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.assertTrue(!SeriesLinks.squall(level, at), "a squall read with the readout off");
        squallOn = true;
        try {
            helper.assertTrue(SeriesLinks.squall(level, at), "the squall readout was not seen");
        } finally {
            squallOn = false;
        }
        helper.succeed();
    }

    private static void staffCapFactor(GameTestHelper helper) {
        arm();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(SeriesLinks.staffCap(player) == 1.0F, "no cap changed the cadence");
        staffCap = 3.0D;
        try {
            float f = SeriesLinks.staffCap(player);
            helper.assertTrue(Math.abs(f - 0.7F) < 0.001F, "cap 3 gave factor " + f);
            staffCap = 20.0D;
            helper.assertTrue(SeriesLinks.staffCap(player) == 0.5F, "a large cap went below half");
        } finally {
            staffCap = 0.0D;
        }
        helper.succeed();
    }

    private static void absent(GameTestHelper helper) {
        arm();
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(!SeriesLinks.squall(level, at) && SeriesLinks.staffCap(player) == 1.0F
                && !SeriesLinks.spirit(level, at, null, 4.0D), "a link acted with no partner answering");
        ItemStack bare = new ItemStack(CampanileRegistry.IRON_HANDBELL.get());
        SeriesLinks.cast(level, at, bare, Campanile.id("iron"));
        helper.assertTrue(bare.get(CampanileRegistry.RUNG_HEAD.get()) == null, "a cast moved with no answer");
        BellMountBlockEntity[] stands = new BellMountBlockEntity[4];
        belfry(helper, GrandBelfry.LARARIUM, stands);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(total(stands) == 0, "a belfry rang with no partner signal");
            helper.succeed();
        });
    }

    private LinkTests() {
    }
}
