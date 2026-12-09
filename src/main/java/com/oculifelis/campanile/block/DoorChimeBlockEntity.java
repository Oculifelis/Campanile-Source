package com.oculifelis.campanile.block;

import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.DoorChimes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Watches the doorway under a Door Chime. Only an entity that was not in the doorway on the last tick counts as a
 * passage, so a mob standing under the chime rings it once.
 */
public class DoorChimeBlockEntity extends BlockEntity {
    private final Set<UUID> insideLastTick = new HashSet<>();
    private long lastRing = Long.MIN_VALUE / 2;
    private int rings;

    public DoorChimeBlockEntity(BlockPos pos, BlockState state) {
        super(CampanileRegistry.DOOR_CHIME_BE.get(), pos, state);
    }

    public int rings() {
        return rings;
    }

    public long lastRing() {
        return lastRing;
    }

    /** The doorway the chime watches: the column under it and, on a wall, the column under its support. */
    public static AABB doorway(BlockState state, BlockPos pos, int depth) {
        BlockPos support = DoorChimeBlock.support(state, pos);
        BlockPos low = pos.below(depth);
        AABB box = new AABB(low.getX(), low.getY(), low.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
        if (!state.getValue(DoorChimeBlock.HANGING)) {
            BlockPos sl = support.below(depth);
            box = box.minmax(new AABB(sl.getX(), sl.getY(), sl.getZ(), support.getX() + 1, support.getY(),
                    support.getZ() + 1));
        }
        return box;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DoorChimeBlockEntity be) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        DoorChimes table = DoorChimes.get();
        DoorChimeBlock.Filter filter = state.getValue(DoorChimeBlock.FILTER);
        List<Entity> inside = server.getEntities((Entity) null, doorway(state, pos, table.depth()), filter::matches);
        Entity newcomer = null;
        Set<UUID> now = new HashSet<>();
        for (Entity e : inside) {
            now.add(e.getUUID());
            if (newcomer == null && !be.insideLastTick.contains(e.getUUID())) {
                newcomer = e;
            }
        }
        be.insideLastTick.clear();
        be.insideLastTick.addAll(now);
        long time = server.getGameTime();
        if (newcomer != null && time - be.lastRing >= table.debounceTicks()) {
            be.lastRing = time;
            be.rings++;
            be.setChanged();
            double semis = newcomer instanceof Player ? table.playerPitch()
                    : newcomer instanceof Enemy ? table.hostilePitch() : 0.0D;
            server.playSound(null, pos, CampanileRegistry.RING_SMALL.get(), SoundSource.BLOCKS, 0.7F,
                    1.3F * DoorChimes.pitch(semis));
            DoorChimeBlock.pulse(server, pos, state, table);
        }
    }

    /** Jade lines: the filter, whether it hangs on a lintel and whether it is ready. */
    public void lines(Consumer<Component> out) {
        BlockState state = getBlockState();
        out.accept(Component.translatable("jade.campanile.door_chime.mode", Component.translatable(
                "jade.campanile.door_chime.filter." + state.getValue(DoorChimeBlock.FILTER).getSerializedName())));
        if (level != null && DoorChimeBlock.onLintel(level, state, worldPosition)) {
            out.accept(Component.translatable("jade.campanile.door_chime.lintel"));
        }
        boolean ready = level == null || level.getGameTime() - lastRing >= DoorChimes.get().debounceTicks();
        out.accept(Component.translatable(ready ? "jade.campanile.door_chime.ready"
                : "jade.campanile.door_chime.cooldown"));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        rings = input.getIntOr("Rings", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Rings", rings);
    }
}
