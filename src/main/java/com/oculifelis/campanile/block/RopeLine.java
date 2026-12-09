package com.oculifelis.campanile.block;

import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.BelfryRopes;
import com.oculifelis.campanile.block.mount.BellMountBlockEntity;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

/**
 * Follows a pull line of Belfry Ropes and Guide Pulleys to the bell it rings. The walk is breadth first over a visited
 * set capped by the belfry ropes table, so a looped line ends, and it never loads a chunk.
 */
public final class RopeLine {
    /** Pulls waiting for their tug to reach the bell: who pulled, by level and start block. */
    private static final Map<Key, WeakReference<LivingEntity>> PENDING = new HashMap<>();

    private record Key(ResourceKey<Level> level, BlockPos pos) {
    }

    private record Node(BlockPos pos, int length, int turns) {
    }

    /**
     * What a walk found.
     *
     * @param bell    the bell block the line reaches, or null
     * @param length  rope and pulley blocks from the start to the bell
     * @param locked  a tied Rope Cleat sits beside a rope of the line
     * @param tooFar  part of the line runs into an unloaded chunk
     */
    public record Trace(@Nullable BlockPos bell, int length, boolean locked, boolean tooFar) {
    }

    private RopeLine() {
    }

    static boolean isRope(BlockState s) {
        return s.is(CampanileRegistry.BELFRY_ROPE.get());
    }

    static boolean isPulley(BlockState s) {
        return s.is(CampanileRegistry.GUIDE_PULLEY.get());
    }

    /** Walks the line from {@code start}, a rope or pulley. */
    public static Trace trace(Level level, BlockPos start) {
        BelfryRopes rule = BelfryRopes.get();
        int cap = rule.maxLength() + rule.maxTurns() + 1;
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<Node> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(new Node(start, 1, isPulley(level.getBlockState(start)) ? 1 : 0));
        boolean locked = false;
        boolean tooFar = false;
        while (!queue.isEmpty()) {
            Node n = queue.poll();
            BlockState s = level.getBlockState(n.pos);
            boolean rope = isRope(s);
            if (rope && !locked) {
                locked = cleatBeside(level, n.pos);
            }
            for (Direction dir : Direction.values()) {
                if (rope && dir.getAxis() != s.getValue(BlockStateProperties.AXIS)) {
                    continue;
                }
                BlockPos np = n.pos.relative(dir);
                if (visited.contains(np)) {
                    continue;
                }
                if (!level.isLoaded(np)) {
                    tooFar = true;
                    continue;
                }
                BlockState ns = level.getBlockState(np);
                if (ns.is(rule.targets())) {
                    return new Trace(np, n.length, locked, tooFar);
                }
                if (visited.size() >= cap || n.length >= rule.maxLength()) {
                    continue;
                }
                if (isRope(ns) && ns.getValue(BlockStateProperties.AXIS) == dir.getAxis()) {
                    visited.add(np);
                    queue.add(new Node(np, n.length + 1, n.turns));
                } else if (isPulley(ns) && n.turns < rule.maxTurns()) {
                    visited.add(np);
                    queue.add(new Node(np, n.length + 1, n.turns + 1));
                }
            }
        }
        return new Trace(null, 0, locked, tooFar);
    }

    private static boolean cleatBeside(Level level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState s = level.getBlockState(pos.relative(d));
            if (s.is(CampanileRegistry.ROPE_CLEAT.get()) && s.getValue(RopeCleatBlock.LOCKED)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A pull on the line at {@code start} by a player, or by redstone when {@code puller} is null. The bell rings once
     * the tug has travelled up the line.
     *
     * @return the walk, for the caller's message
     */
    public static Trace pull(ServerLevel level, BlockPos start, @Nullable LivingEntity puller) {
        Trace t = trace(level, start);
        if (t.bell() == null || t.locked()) {
            if (puller instanceof Player p) {
                p.sendOverlayMessage(Component.translatable(t.locked() ? "message.campanile.rope.tied_off"
                        : t.tooFar() ? "message.campanile.rope.too_far" : "message.campanile.rope.unattached"));
            }
            return t;
        }
        level.playSound(null, start, SoundEvents.WOOL_HIT, SoundSource.BLOCKS, 0.7F, 0.8F);
        int delay = BelfryRopes.get().delay(t.length());
        if (delay <= 0) {
            ring(level, t.bell(), puller);
        } else {
            PENDING.put(new Key(level.dimension(), start.immutable()), new WeakReference<>(puller));
            level.scheduleTick(start, level.getBlockState(start).getBlock(), delay);
        }
        return t;
    }

    /** The scheduled end of a pull started at {@code start}: walks the line again and rings what it reaches now. */
    static void arrive(ServerLevel level, BlockPos start) {
        WeakReference<LivingEntity> ref = PENDING.remove(new Key(level.dimension(), start));
        LivingEntity puller = ref == null ? null : ref.get();
        Trace t = trace(level, start);
        if (t.bell() != null && !t.locked()) {
            ring(level, t.bell(), puller);
        }
    }

    /** Rings the bell block at {@code pos}: a chime with its own numbers, a mount by hand or as a redstone pulse. */
    public static boolean ring(ServerLevel level, BlockPos pos, @Nullable LivingEntity puller) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof BelfryChimeBlock) {
            return BelfryChimeBlock.ring(level, s, pos, puller);
        }
        if (level.getBlockEntity(pos) instanceof CarillonFrameBlockEntity frame) {
            return frame.step(level, level.getGameTime()) >= 0;
        }
        if (level.getBlockEntity(pos) instanceof StormBellBlockEntity storm) {
            return storm.ring(level, puller);
        }
        if (level.getBlockEntity(pos) instanceof IronKnellBlockEntity knell) {
            return knell.toll(level, puller, false);
        }
        if (level.getBlockEntity(pos) instanceof BellMountBlockEntity mount) {
            return puller != null && BelfryRopes.get().ringIn() ? mount.handRing(level, puller)
                    : mount.redstoneRing(level);
        }
        return false;
    }
}
