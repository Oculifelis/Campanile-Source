package com.oculifelis.campanile.bell;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Lets other parts of the mod hear every ring (echo vaults, storm bells, harvest tones) without Ring knowing them. */
public final class RingEvents {
    @FunctionalInterface
    public interface Listener {
        void heard(ServerLevel level, Vec3 center, double radius, @Nullable Tuning tuning);
    }

    private static final List<Listener> LISTENERS = new ArrayList<>();
    private static int depth;

    public static void listen(Listener listener) {
        LISTENERS.add(listener);
    }

    static void fire(ServerLevel level, Vec3 center, double radius, @Nullable Tuning tuning) {
        if (depth > 2) {
            return;
        }
        depth++;
        try {
            for (Listener l : LISTENERS) {
                l.heard(level, center, radius, tuning);
            }
        } finally {
            depth--;
        }
    }

    private RingEvents() {
    }
}
