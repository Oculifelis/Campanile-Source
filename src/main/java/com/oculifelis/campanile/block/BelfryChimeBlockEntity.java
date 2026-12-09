package com.oculifelis.campanile.block;

import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.Bell;
import com.oculifelis.campanile.bell.BellTune;
import com.oculifelis.campanile.bell.TuneRules;
import com.oculifelis.campanile.bell.Tuning;
import com.oculifelis.campanile.bell.Tunings;
import com.oculifelis.campanile.bell.Ring;
import com.oculifelis.campanile.item.HandbellItem;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/** Holds the hung handbell, the warding cap if any, and when it last rang. */
public class BelfryChimeBlockEntity extends BlockEntity {
    private ItemStack bell = ItemStack.EMPTY;
    private ItemStack cap = ItemStack.EMPTY;
    private long lastRing = Long.MIN_VALUE / 2;
    private long lastWard = Long.MIN_VALUE / 2;
    private boolean waxed;

    public BelfryChimeBlockEntity(BlockPos pos, BlockState state) {
        super(CampanileRegistry.BELFRY_CHIME_BE.get(), pos, state);
    }

    public ItemStack bell() {
        return bell;
    }

    public void setBell(ItemStack stack) {
        this.bell = stack;
        setChanged();
    }

    /** Waxed Cord: the chime rings two semitones lower and counts as domestic. */
    public boolean waxed() {
        return waxed;
    }

    public void setWaxed(boolean waxed) {
        this.waxed = waxed;
        setChanged();
    }

    public static final float WAXED_PITCH = (float) Math.pow(2.0D, -2.0D / 12.0D);

    public ItemStack cap() {
        return cap;
    }

    public void setCap(ItemStack stack) {
        this.cap = stack;
        setChanged();
    }

    public ItemStack takeCap() {
        ItemStack out = cap;
        cap = ItemStack.EMPTY;
        setChanged();
        return out;
    }

    /** A warded chime checks for mobs of its bell's tuning every few ticks and rings when one is in range. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, BelfryChimeBlockEntity be) {
        if (!(level instanceof ServerLevel server) || !state.getValue(BelfryChimeBlock.HAS_BELL)) {
            return;
        }
        TuneRules r = TuneRules.get();
        long now = server.getGameTime();
        if (Math.floorMod(now + pos.hashCode(), r.wardScan()) != 0 || now - be.lastWard < r.wardCooldown()) {
            return;
        }
        if (be.sensesMob(server) && BelfryChimeBlock.ring(server, state, pos, null)) {
            be.lastWard = now;
            be.setChanged();
        }
    }

    /** Whether a mob that any voice of the hung bell reaches stands within the chime's reach. */
    public boolean sensesMob(ServerLevel level) {
        if (!(bell.getItem() instanceof HandbellItem item)) {
            return false;
        }
        BellTune tune = bell.get(CampanileRegistry.TUNING.get());
        if (tune == null || tune.voices().isEmpty()) {
            return false;
        }
        Bell b = item.bell();
        double radius = b.radius() * b.chimeMultiplier() * TuneRules.get().stageRadius()[tune.stage()];
        Vec3 c = Vec3.atCenterOf(worldPosition);
        double r2 = radius * radius;
        AABB box = new AABB(c, c).inflate(radius);
        for (Identifier id : tune.voices()) {
            Tuning t = Tunings.get(id);
            if (t != null && !level.getEntitiesOfClass(Mob.class, box,
                    m -> m.isAlive() && m.distanceToSqr(c) <= r2 && !Ring.exempt(m) && t.target().matches(m))
                    .isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public ItemStack takeBell() {
        ItemStack out = bell;
        bell = ItemStack.EMPTY;
        setChanged();
        return out;
    }

    /**
     * Rings the hung bell with its own numbers, the radius scaled by the bell's chime multiplier. Uses no durability.
     *
     * @return false when there is no bell or it is still on cooldown
     */
    public boolean ring(ServerLevel level, @Nullable LivingEntity ringer) {
        if (!(bell.getItem() instanceof HandbellItem item)) {
            return false;
        }
        Bell b = item.bell();
        long now = level.getGameTime();
        if (now - lastRing < b.cooldown()) {
            return false;
        }
        lastRing = now;
        setChanged();
        com.oculifelis.campanile.bell.Soundboard.ringVoid(level, worldPosition, m -> Ring.ringStack(level,
                Vec3.atCenterOf(worldPosition), ringer, b.radius() * b.chimeMultiplier() * m, b.strength(), bell,
                b.sound(), b.pitch() * (waxed ? WAXED_PITCH : 1.0F)));
        return true;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        bell = input.read("Bell", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        lastRing = input.getLongOr("LastRing", Long.MIN_VALUE / 2);
        cap = input.read("Cap", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        lastWard = input.getLongOr("LastWard", Long.MIN_VALUE / 2);
        waxed = input.getBooleanOr("Waxed", false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!bell.isEmpty()) {
            output.store("Bell", ItemStack.CODEC, bell);
        }
        output.putLong("LastRing", lastRing);
        if (!cap.isEmpty()) {
            output.store("Cap", ItemStack.CODEC, cap);
        }
        output.putLong("LastWard", lastWard);
        output.putBoolean("Waxed", waxed);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !bell.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, bell);
            bell = ItemStack.EMPTY;
        }
        if (level != null && !cap.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, cap);
            cap = ItemStack.EMPTY;
        }
    }
}
