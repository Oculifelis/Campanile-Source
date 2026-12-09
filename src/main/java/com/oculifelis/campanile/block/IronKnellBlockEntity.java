package com.oculifelis.campanile.block;

import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.MourningToll;
import com.oculifelis.campanile.bell.Ring;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Remembers when the Heavy Iron Knell last tolled, and does what one toll does. */
public class IronKnellBlockEntity extends BlockEntity {
    private long lastToll = Long.MIN_VALUE / 2;

    public IronKnellBlockEntity(BlockPos pos, BlockState state) {
        super(CampanileRegistry.IRON_KNELL_BE.get(), pos, state);
    }

    public int cooldownLeft(long now) {
        return (int) Math.max(0L, MourningToll.get().cooldown() - (now - lastToll));
    }

    /**
     * One toll. {@code redstone} picks the smaller spawner delay. Returns false while the knell is still swinging.
     */
    public boolean toll(ServerLevel level, @Nullable LivingEntity ringer, boolean redstone) {
        MourningToll rule = MourningToll.get();
        long now = level.getGameTime();
        if (now - lastToll < rule.cooldown()) {
            return false;
        }
        lastToll = now;
        setChanged();
        Vec3 c = net.minecraft.world.phys.Vec3.atCenterOf(worldPosition);
        level.playSound(null, worldPosition, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.0F, 0.5F);
        level.sendParticles(ParticleTypes.SMOKE, c.x, c.y - 0.3D, c.z, 12, 0.3D, 0.2D, 0.3D, 0.01D);
        Ring.Cone cone = com.oculifelis.campanile.bell.Soundboard.cone(level, worldPosition);
        double mult = cone == null ? 1.0D : com.oculifelis.campanile.bell.Soundboard.get().forwardMult();
        Ring.focused(cone, () -> lull(level, c, rule, mult));
        com.oculifelis.campanile.bell.Echo.heard(level, c, (kc, echo, storm) -> {
            level.playSound(null, kc.x, kc.y, kc.z, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.0F * echo.volume(),
                    0.5F * echo.pitchMul());
            lull(level, kc, rule, echo.radiusMul() * storm, echo.durationMul());
        });
        delaySpawners(level, rule, redstone ? rule.redstoneDelay() : rule.manualDelay());
        return true;
    }

    /** Lulls every undead in reach and makes it forget its target. Returns how many. */
    public static int lull(ServerLevel level, Vec3 c, MourningToll rule) {
        return lull(level, c, rule, 1.0D);
    }

    /** Lulls undead in reach times {@code mult}, inside the running soundboard cone if there is one. */
    public static int lull(ServerLevel level, Vec3 c, MourningToll rule, double mult) {
        return lull(level, c, rule, mult, 1.0D);
    }

    /** Lulls undead in reach times {@code mult} for the rule's Lulled length times {@code ticksMult}. */
    public static int lull(ServerLevel level, Vec3 c, MourningToll rule, double mult, double ticksMult) {
        int ticks = Math.max(1, (int) Math.round(rule.lullTicks() * ticksMult));
        double r = rule.lullRadius() * mult;
        Ring.Cone cone = Ring.cone();
        int n = 0;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(c, c).inflate(r))) {
            if (!mob.isAlive() || mob.distanceToSqr(c) > r * r || !mob.getType().builtInRegistryHolder().is(rule.undead()) || Ring.exempt(mob)
                    || (cone != null && !cone.contains(c, mob.position()))) {
                continue;
            }
            mob.addEffect(new MobEffectInstance(CampanileRegistry.LULLED, ticks, 0, false, true));
            mob.setTarget(null);
            n++;
        }
        return n;
    }

    /** Adds {@code add} ticks to the countdown of every monster spawner in reach, never past its longest delay. */
    public int delaySpawners(ServerLevel level, MourningToll rule, int add) {
        int n = 0;
        for (SpawnerBlockEntity spawner : spawners(level, worldPosition, rule.spawnerRadius())) {
            addDelay(level, spawner, add);
            n++;
        }
        return n;
    }

    /** Monster spawners within {@code radius}, from the loaded chunks' block entity lists. */
    public static List<SpawnerBlockEntity> spawners(Level level, BlockPos pos, double radius) {
        List<SpawnerBlockEntity> out = new ArrayList<>();
        int r = (int) Math.ceil(radius);
        double r2 = radius * radius;
        ChunkPos min = ChunkPos.containing(pos.offset(-r, 0, -r));
        ChunkPos max = ChunkPos.containing(pos.offset(r, 0, r));
        for (int cx = min.x(); cx <= max.x(); cx++) {
            for (int cz = min.z(); cz <= max.z(); cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof SpawnerBlockEntity s && be.getBlockPos().distSqr(pos) <= r2) {
                        out.add(s);
                    }
                }
            }
        }
        return out;
    }

    /** The spawner's current countdown, in ticks. */
    public static int delayOf(Level level, SpawnerBlockEntity spawner) {
        return saved(level, spawner.getSpawner()).getShortOr("Delay", (short) 20);
    }

    /** The spawner's longest countdown, in ticks. */
    public static int maxDelayOf(Level level, SpawnerBlockEntity spawner) {
        return saved(level, spawner.getSpawner()).getShortOr("MaxSpawnDelay", (short) 800);
    }

    /** Sets a spawner's countdown through its own save data, since the field is private. */
    public static void setDelay(Level level, SpawnerBlockEntity spawner, int delay) {
        BaseSpawner base = spawner.getSpawner();
        CompoundTag tag = saved(level, base);
        tag.putShort("Delay", (short) Math.clamp(delay, 0, Short.MAX_VALUE));
        base.load(level, spawner.getBlockPos(), TagValueInput.create(ProblemReporter.DISCARDING,
                level.registryAccess(), tag));
        spawner.setChanged();
    }

    public static void addDelay(Level level, SpawnerBlockEntity spawner, int add) {
        int max = maxDelayOf(level, spawner);
        int now = delayOf(level, spawner);
        if (now < max) {
            setDelay(level, spawner, Math.min(max, now + add));
        }
    }

    private static CompoundTag saved(Level level, BaseSpawner base) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        base.save(out);
        return out.buildResult();
    }

    /** Jade lines: ready or cooling down, and how many spawners the toll reaches. */
    public void lines(Consumer<Component> out) {
        if (level == null) {
            return;
        }
        int left = cooldownLeft(level.getGameTime());
        out.accept(left > 0 ? Component.translatable("jade.campanile.iron_knell.cooldown", (left + 19) / 20)
                : Component.translatable("jade.campanile.iron_knell.ready"));
        out.accept(Component.translatable("jade.campanile.iron_knell.spawners",
                spawners(level, worldPosition, MourningToll.get().spawnerRadius()).size()));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        lastToll = input.getLongOr("LastToll", Long.MIN_VALUE / 2);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("LastToll", lastToll);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
