package com.oculifelis.campanile.api;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * Posted on the NeoForge event bus after a Storm Bell tolls. {@link #thunder()} is true for a toll set off by a
 * lightning strike or by the bell's own storm timer. When {@link #primed()} is true the toll also sent its static pulse:
 * every block entity in {@link #primedBlocks()} now carries the persistent long {@link #PRIMED_UNTIL_KEY} (game time),
 * and {@link #relays()} lists the blocks of the relay tag in reach, for mods that want the spark.
 */
public class StormBellTollEvent extends Event {
    /** Persistent data key on a primed block entity: the game time the prime lasts until. */
    public static final String PRIMED_UNTIL_KEY = "campanile:storm_primed_until";
    private final ServerLevel level;
    private final BlockPos pos;
    private final @Nullable LivingEntity ringer;
    private final boolean thunder;
    private final boolean storm;
    private final boolean primed;
    private final double primeRadius;
    private final int primeTicks;
    private final List<BlockPos> primedBlocks;
    private final List<BlockPos> relays;

    public StormBellTollEvent(ServerLevel level, BlockPos pos, @Nullable LivingEntity ringer, boolean thunder,
                              boolean storm, boolean primed, double primeRadius, int primeTicks,
                              List<BlockPos> primedBlocks, List<BlockPos> relays) {
        this.level = level;
        this.pos = pos;
        this.ringer = ringer;
        this.thunder = thunder;
        this.storm = storm;
        this.primed = primed;
        this.primeRadius = primeRadius;
        this.primeTicks = primeTicks;
        this.primedBlocks = List.copyOf(primedBlocks);
        this.relays = List.copyOf(relays);
    }

    public ServerLevel level() {
        return level;
    }

    public BlockPos pos() {
        return pos;
    }

    public @Nullable LivingEntity ringer() {
        return ringer;
    }

    /** Set off by lightning or the storm timer rather than by hand or rope. */
    public boolean thunder() {
        return thunder;
    }

    /** A thunder toll, or a toll by hand or rope during a thunderstorm. */
    public boolean storm() {
        return storm;
    }

    /** Whether this toll sent the static prime pulse (storm toll, prime cooldown over). */
    public boolean primed() {
        return primed;
    }

    public double primeRadius() {
        return primeRadius;
    }

    public int primeTicks() {
        return primeTicks;
    }

    public List<BlockPos> primedBlocks() {
        return primedBlocks;
    }

    public List<BlockPos> relays() {
        return relays;
    }
}
