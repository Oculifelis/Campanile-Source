package com.oculifelis.campanile.api;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * Posted on the NeoForge event bus when a Hollow-Cast Bell rings. A spirit room within {@link #roomRadius()} of
 * {@link #pos()} may answer the call and then {@link #answer()}s it; an answered ring skips the bell's own lull and
 * reveal. Listeners keep their own per-room cooldown, at least {@link #roomCooldown()} ticks.
 */
public class SpiritBellEvent extends Event {
    private final ServerLevel level;
    private final BlockPos pos;
    private final @Nullable LivingEntity ringer;
    private final double roomRadius;
    private final int roomCooldown;
    private final int breatherTicks;
    private final float breatherMultiplier;
    private boolean answered;

    public SpiritBellEvent(ServerLevel level, BlockPos pos, @Nullable LivingEntity ringer, double roomRadius,
                           int roomCooldown, int breatherTicks, float breatherMultiplier) {
        this.level = level;
        this.pos = pos;
        this.ringer = ringer;
        this.roomRadius = roomRadius;
        this.roomCooldown = roomCooldown;
        this.breatherTicks = breatherTicks;
        this.breatherMultiplier = breatherMultiplier;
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

    public double roomRadius() {
        return roomRadius;
    }

    public int roomCooldown() {
        return roomCooldown;
    }

    public int breatherTicks() {
        return breatherTicks;
    }

    public float breatherMultiplier() {
        return breatherMultiplier;
    }

    public boolean answered() {
        return answered;
    }

    public void answer() {
        answered = true;
    }
}
