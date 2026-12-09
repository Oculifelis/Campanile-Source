package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.block.EchoKeystoneBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
/**
 * Week 19: the {@code campanile/echo_chamber} table. A bell rung under a formed vault is caught by an Echo Keystone and
 * rings again from the keystone a little later, smaller and weaker.
 *
 * @param minBricks        Echo Vault Bricks needed within {@code brickReach} of the keystone
 * @param brickReach       how far from the keystone a brick counts, in blocks on each axis
 * @param catchRadius      how far a ring may be from a keystone and still be caught
 * @param delay            ticks between the ring and its echo
 * @param durationMul      multiplier on the length of every effect the echo applies
 * @param radiusMul        multiplier on the echo's reach
 * @param volume           how loud the echo sounds against the ring
 * @param pitchMul         multiplier on the echo's pitch
 * @param cooldown         ticks a keystone rests after it echoes
 * @param chained          whether an echo may itself be caught by another keystone
 * @param maxChain         the longest chain of echoes when chained echoes are on
 * @param stormRadiusMul   multiplier on an echo's reach during a thunderstorm with no stabilizer near the keystone
 */
public record Echo(int minBricks, int brickReach, double catchRadius, int delay, double durationMul, double radiusMul,
                   float volume, float pitchMul, int cooldown, boolean chained, int maxChain, double stormRadiusMul) {
    public static final DataTable<Echo> TABLE = DataTables
            .register(Campanile.id("echo_chamber"), "campanile/echo_chamber", Echo::parse)
            .synced();
    /** Blocks that keep an echo steady in a storm. Tempestas adds its Still Air Pocket when present. */
    public static final TagKey<Block> STABILIZERS = TagKey.create(Registries.BLOCK, Campanile.id("echo_stabilizers"));

    private static int depth;

    public static void init() {
    }

    public static Echo get() {
        for (Echo e : TABLE.entries().values()) {
            return e;
        }
        return new Echo(8, 3, 6.0D, 25, 0.5D, 0.8D, 0.65F, 1.06F, 40, false, 3, 0.75D);
    }

    /** True while an echo is ringing. */
    public static boolean echoing() {
        return depth > 0;
    }

    /** Runs one echo at chain depth {@code d}, so rings inside it are known to be echoes. */
    private static void run(int d, Runnable body) {
        int was = depth;
        depth = d;
        try {
            body.run();
        } finally {
            depth = was;
        }
    }

    /** A bell stack rang at {@code center}; every keystone that hears it queues an echo. */
    public static void heard(ServerLevel level, Vec3 center, double radius, double strength, ItemStack stack,
                             Identifier sound, float pitch, Ring.Mods extra) {
        ItemStack copy = stack.copy();
        catchAt(level, center, (be, kc, rule) -> Ring.ringStack(level, kc, null,
                radius * rule.radiusMul() * be.stormMul(rule), strength, copy.copy(), sound, pitch * rule.pitchMul(),
                extra.times(rule.mods())));
    }

    /** Anything else that rang (the Iron Knell) hands its own replay. */
    public static void heard(ServerLevel level, Vec3 center, Replay replay) {
        catchAt(level, center, (be, kc, rule) -> replay.at(kc, rule, be.stormMul(rule)));
    }

    @FunctionalInterface
    public interface Replay {
        void at(Vec3 keystone, Echo rule, double stormMul);
    }

    @FunctionalInterface
    private interface Catch {
        void accept(EchoKeystoneBlockEntity be, Vec3 keystone, Echo rule);
    }

    private static void catchAt(ServerLevel level, Vec3 center, Catch out) {
        Echo rule = get();
        if (depth > 0 && (!rule.chained || depth >= rule.maxChain)) {
            return;
        }
        int r = (int) Math.ceil(rule.catchRadius);
        BlockPos c = BlockPos.containing(center);
        double r2 = rule.catchRadius * rule.catchRadius;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            if (!level.getBlockState(p).is(CampanileRegistry.ECHO_KEYSTONE.get())) {
                continue;
            }
            Vec3 kc = net.minecraft.world.phys.Vec3.atCenterOf(p);
            if (kc.distanceToSqr(center) > r2 || !(level.getBlockEntity(p) instanceof EchoKeystoneBlockEntity be)) {
                continue;
            }
            if (be.canCatch(level, rule)) {
                int d = depth + 1;
                be.queue(rule.delay(), () -> run(d, () -> out.accept(be, kc, rule)));
            }
        }
    }

    /** What the echo does to effect lengths: every duration times {@link #durationMul}, no ringing in. */
    public Ring.Mods mods() {
        return new Ring.Mods(1.0D, durationMul, durationMul, durationMul, false, false, 0);
    }

    /** How many vault bricks stand around {@code pos}. */
    public int bricks(ServerLevel level, BlockPos pos) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-brickReach, -brickReach, -brickReach),
                pos.offset(brickReach, brickReach, brickReach))) {
            if (level.getBlockState(p).is(CampanileRegistry.ECHO_VAULT_BRICK.get())) {
                n++;
            }
        }
        return n;
    }

    /** Whether a stabilizer block stands within the brick reach of {@code pos}. */
    public boolean stabilized(ServerLevel level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-brickReach, -brickReach, -brickReach),
                pos.offset(brickReach, brickReach, brickReach))) {
            if (level.getBlockState(p).is(STABILIZERS)) {
                return true;
            }
        }
        return false;
    }

    public static Echo parse(JsonObject json) {
        return new Echo(
                GsonHelper.getAsInt(json, "min_vault_bricks", 8),
                GsonHelper.getAsInt(json, "brick_reach_blocks", 3),
                GsonHelper.getAsDouble(json, "catch_radius_blocks", 6.0D),
                GsonHelper.getAsInt(json, "echo_delay_ticks", 25),
                GsonHelper.getAsDouble(json, "echo_duration_multiplier", 0.5D),
                GsonHelper.getAsDouble(json, "echo_radius_multiplier", 0.8D),
                GsonHelper.getAsFloat(json, "echo_volume", 0.65F),
                GsonHelper.getAsFloat(json, "echo_pitch_multiplier", 1.06F),
                GsonHelper.getAsInt(json, "keystone_cooldown_ticks", 40),
                GsonHelper.getAsBoolean(json, "allow_chained_echoes", false),
                GsonHelper.getAsInt(json, "max_chain", 3),
                GsonHelper.getAsDouble(json, "storm_radius_multiplier", 0.75D));
    }
}
