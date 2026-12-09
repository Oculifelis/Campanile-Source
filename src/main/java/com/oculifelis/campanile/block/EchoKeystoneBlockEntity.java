package com.oculifelis.campanile.block;

import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.Echo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Week 19: holds the echoes a keystone has caught until their delay runs out. Queued echoes are not saved; an echo
 * still waiting when the chunk unloads is lost.
 */
public class EchoKeystoneBlockEntity extends BlockEntity {
    private record Pending(long at, Runnable replay) {
    }

    private final List<Pending> pending = new ArrayList<>();
    private long lastCatch = Long.MIN_VALUE / 2;
    private int fired;

    public EchoKeystoneBlockEntity(BlockPos pos, BlockState state) {
        super(CampanileRegistry.ECHO_KEYSTONE_BE.get(), pos, state);
    }

    /** How many echoes this keystone has rung since it was loaded. */
    public int fired() {
        return fired;
    }

    public int cooldownLeft(long now, Echo rule) {
        return (int) Math.max(0L, rule.cooldown() - (now - lastCatch));
    }

    /** A vault is formed with enough bricks around the keystone and open air below it to ring into. */
    public boolean formed(ServerLevel level, Echo rule) {
        return level.getBlockState(worldPosition.below()).isAir()
                && rule.bricks(level, worldPosition) >= rule.minBricks();
    }

    public boolean canCatch(ServerLevel level, Echo rule) {
        return cooldownLeft(level.getGameTime(), rule) == 0 && formed(level, rule);
    }

    /** Queues one echo {@code delay} ticks from now and starts the cooldown. */
    public void queue(int delay, Runnable replay) {
        if (level == null) {
            return;
        }
        lastCatch = level.getGameTime();
        pending.add(new Pending(lastCatch + Math.max(1, delay), replay));
        setChanged();
    }

    /** The echo's reach during a thunderstorm, unless a stabilizer stands near the keystone. */
    public double stormMul(Echo rule) {
        if (level instanceof ServerLevel server && server.isThundering() && !rule.stabilized(server, worldPosition)) {
            return rule.stormRadiusMul();
        }
        return 1.0D;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EchoKeystoneBlockEntity be) {
        if (be.pending.isEmpty() || !(level instanceof ServerLevel server)) {
            return;
        }
        long now = level.getGameTime();
        List<Pending> due = new ArrayList<>();
        be.pending.removeIf(p -> {
            if (p.at() <= now) {
                due.add(p);
                return true;
            }
            return false;
        });
        for (Pending p : due) {
            Vec3 c = net.minecraft.world.phys.Vec3.atCenterOf(pos);
            server.sendParticles(ParticleTypes.NOTE, c.x, c.y - 0.6D, c.z, 3, 0.3D, 0.1D, 0.3D, 0.5D);
            p.replay().run();
            be.fired++;
        }
    }

    public void lines(Consumer<Component> out) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        Echo rule = Echo.get();
        int bricks = rule.bricks(server, worldPosition);
        out.accept(formed(server, rule)
                ? Component.translatable("jade.campanile.echo.formed", bricks, rule.minBricks())
                : Component.translatable("jade.campanile.echo.incomplete", bricks, rule.minBricks()));
        int cd = cooldownLeft(server.getGameTime(), rule);
        out.accept(cd == 0 ? Component.translatable("jade.campanile.echo.ready")
                : Component.translatable("jade.campanile.echo.cooldown", (cd + 19) / 20));
        if (!pending.isEmpty()) {
            out.accept(Component.translatable("jade.campanile.echo.echoing"));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        lastCatch = input.getLongOr("LastCatch", Long.MIN_VALUE / 2);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("LastCatch", lastCatch);
    }
}
