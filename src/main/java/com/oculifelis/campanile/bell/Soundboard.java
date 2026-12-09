package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.block.ResonanceSoundboardBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The {@code campanile/soundboards} table: how a Resonance Soundboard behind a bell bends its ring into a cone.
 *
 * @param coneAngle    full cone angle in degrees
 * @param forwardMult  reach multiplier along the cone
 * @param rearLeak     reach behind the board (0: nothing behind it is touched)
 * @param rearVolume   ring volume for listeners behind a board bordered by Acoustic Wedges
 * @param targets      bell blocks a board couples to
 */
public record Soundboard(double coneAngle, double forwardMult, double rearLeak, float rearVolume,
                         TagKey<Block> targets) {
    public static final DataTable<Soundboard> TABLE = DataTables
            .register(Campanile.id("soundboards"), "campanile/soundboards", Soundboard::parse)
            .synced();
    public static final TagKey<Block> DEFAULT_TARGETS = TagKey.create(Registries.BLOCK, Campanile.id("soundboard_targets"));
    public static final Soundboard DEFAULT = new Soundboard(90.0D, 1.45D, 0.0D, 0.5F, DEFAULT_TARGETS);

    public static void init() {
    }

    public static Soundboard get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }

    static Soundboard parse(JsonObject json) {
        String tag = GsonHelper.getAsString(json, "supported_bell_blocks_tag", DEFAULT_TARGETS.location().toString());
        Identifier id = Identifier.tryParse(tag.startsWith("#") ? tag.substring(1) : tag);
        return new Soundboard(Math.clamp(GsonHelper.getAsDouble(json, "cone_angle_degrees", DEFAULT.coneAngle), 1.0D, 360.0D),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "forward_range_multiplier", DEFAULT.forwardMult)),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "rear_leak_radius", DEFAULT.rearLeak)),
                Math.clamp(GsonHelper.getAsFloat(json, "rear_audio_volume_multiplier", DEFAULT.rearVolume), 0.0F, 1.0F),
                id == null ? DEFAULT_TARGETS : TagKey.create(Registries.BLOCK, id));
    }

    /**
     * The board coupled to the bell at {@code bell}: the first neighbour, in {@link Direction#values()} order, that is a
     * soundboard facing the bell's way with the bell directly in front of it. Null when none, or the bell block is not
     * in the target tag.
     */
    public static @Nullable BlockPos board(BlockGetter level, BlockPos bell) {
        if (!level.getBlockState(bell).is(get().targets)) {
            return null;
        }
        for (Direction d : Direction.values()) {
            BlockPos at = bell.relative(d);
            BlockState s = level.getBlockState(at);
            if (s.is(CampanileRegistry.RESONANCE_SOUNDBOARD.get())
                    && s.getValue(ResonanceSoundboardBlock.FACING) == d.getOpposite()) {
                return at;
            }
        }
        return null;
    }

    /** The cone for a bell at {@code bell}, or null when no board backs it. */
    public static @Nullable Ring.Cone cone(BlockGetter level, BlockPos bell) {
        BlockPos at = board(level, bell);
        if (at == null) {
            return null;
        }
        Soundboard rule = get();
        Direction facing = level.getBlockState(at).getValue(ResonanceSoundboardBlock.FACING);
        boolean damped = false;
        for (Direction d : Direction.values()) {
            if (level.getBlockState(at.relative(d)).is(CampanileRegistry.ACOUSTIC_WEDGES.get())) {
                damped = true;
                break;
            }
        }
        return new Ring.Cone(new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ()),
                Math.cos(Math.toRadians(rule.coneAngle / 2.0D)), rule.rearLeak, damped ? rule.rearVolume : 1.0F);
    }

    /** Reach of a bell backed by a board: the base reach times the forward multiplier. */
    public static double reach(double base) {
        return base * get().forwardMult;
    }

    /**
     * Runs one ring of the bell at {@code bell} with its board's cone, if any. {@code ring} gets the reach multiplier
     * (1 with no board).
     */
    public static <T> T ring(BlockGetter level, BlockPos bell, java.util.function.DoubleFunction<T> ring) {
        Ring.Cone cone = cone(level, bell);
        if (cone == null) {
            return ring.apply(1.0D);
        }
        return Ring.focused(cone, () -> ring.apply(get().forwardMult));
    }

    /** Helper for callers without a value. */
    public static void ringVoid(BlockGetter level, BlockPos bell, java.util.function.DoubleConsumer ring) {
        ring(level, bell, m -> {
            ring.accept(m);
            return null;
        });
    }
}
