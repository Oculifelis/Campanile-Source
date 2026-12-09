package com.oculifelis.campanile.api;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * Posted on the NeoForge event bus each time a bell with a crystal harvesting clapper (the Amethyst Striker) rings,
 * after Campanile has shattered the blocks in {@code #campanile:resonant_harvestables}. Other mods listen to it to
 * pop finished crystals out of their own blocks without a compile dependency on Campanile's internals.
 */
public class ShatterToneEvent extends Event {
    private final ServerLevel level;
    private final Vec3 center;
    private final double radius;
    private final @Nullable LivingEntity ringer;
    private final double pureBonus;

    public ShatterToneEvent(ServerLevel level, Vec3 center, double radius, @Nullable LivingEntity ringer, double pureBonus) {
        this.level = level;
        this.center = center;
        this.radius = radius;
        this.ringer = ringer;
        this.pureBonus = pureBonus;
    }

    public ServerLevel level() {
        return level;
    }

    public Vec3 center() {
        return center;
    }

    /** Harvest radius in blocks. */
    public double radius() {
        return radius;
    }

    public @Nullable LivingEntity ringer() {
        return ringer;
    }

    /** Extra chance (0..1) the clapper adds to a pure-grade yield, from {@code fulgurum_basin_pure_bonus}. */
    public double pureBonus() {
        return pureBonus;
    }
}
