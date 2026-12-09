package com.oculifelis.campanile.block;

import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.api.StormBellTollEvent;
import com.oculifelis.campanile.bell.StormBell;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/** The Storm Bell: tolls with thunder, calms animals, gives hostile mobs Discord and primes storm catchers. */
public class StormBellBlockEntity extends BlockEntity {
    private long lastToll = Long.MIN_VALUE / 2;
    private long lastPrime = Long.MIN_VALUE / 2;
    private long lastLightning = Long.MIN_VALUE / 2;
    private long lastStormTick = Long.MIN_VALUE / 2;

    public StormBellBlockEntity(BlockPos pos, BlockState state) {
        super(CampanileRegistry.STORM_BELL_BE.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) {
            StormBell.track(level, worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide()) {
            StormBell.untrack(level, worldPosition);
        }
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        if (level != null && !level.isClientSide()) {
            StormBell.untrack(level, worldPosition);
        }
        super.onChunkUnloaded();
    }

    /** The storm timer: during a thunderstorm under open sky the bell tolls on its own every interval. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, StormBellBlockEntity be) {
        if (!(level instanceof ServerLevel server) || (level.getGameTime() + pos.asLong()) % 20 != 0) {
            return;
        }
        StormBell rule = StormBell.get();
        long now = level.getGameTime();
        if (!level.isThundering() || !rule.openSky(level, pos)) {
            be.lastStormTick = now;
            return;
        }
        if (now - be.lastStormTick >= rule.ambientInterval()) {
            be.lastStormTick = now;
            be.toll(server, null, true);
        }
    }

    /** A lightning strike in reach: tolls as thunder, at most once per prime cooldown. */
    public boolean lightning(ServerLevel level) {
        StormBell rule = StormBell.get();
        long now = level.getGameTime();
        if (now - lastLightning < rule.primeCooldown() || !rule.openSky(level, worldPosition)) {
            return false;
        }
        lastLightning = now;
        lastStormTick = now;
        return toll(level, null, true);
    }

    /** True when it is storming over this bell: thundering weather and open sky. */
    public boolean storming(ServerLevel level) {
        return (level.isThundering() || com.oculifelis.campanile.bell.SeriesLinks.squall(level, worldPosition))
                && StormBell.get().openSky(level, worldPosition);
    }

    /** A toll by hand or rope. Returns false while the bell is still swinging. */
    public boolean ring(ServerLevel level, @Nullable LivingEntity ringer) {
        return toll(level, ringer, false);
    }

    /**
     * One toll. {@code thunder} marks a toll set off by lightning or the storm timer. Returns false while the bell is
     * still swinging from a toll by hand.
     */
    public boolean toll(ServerLevel level, @Nullable LivingEntity ringer, boolean thunder) {
        StormBell rule = StormBell.get();
        long now = level.getGameTime();
        if (!thunder && now - lastToll < rule.swingCooldown()) {
            return false;
        }
        lastToll = now;
        boolean storm = thunder || storming(level);
        Vec3 c = net.minecraft.world.phys.Vec3.atCenterOf(worldPosition);
        level.playSound(null, worldPosition, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 3.0F, 0.6F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y - 0.3D, c.z, 16, 0.4D, 0.3D, 0.4D, 0.05D);
        calm(level, c, rule, storm ? rule.discordTicks() : rule.manualDiscord(), ringer);
        boolean prime = storm && now - lastPrime >= rule.primeCooldown();
        List<BlockPos> primed = new ArrayList<>();
        List<BlockPos> relays = new ArrayList<>();
        if (prime) {
            lastPrime = now;
            for (BlockEntity be : StormBell.blockEntities(level, worldPosition, rule.primeRadius(), rule.primeTargets())) {
                be.getPersistentData().putLong(StormBellTollEvent.PRIMED_UNTIL_KEY, now + rule.primeTicks());
                be.setChanged();
                primed.add(be.getBlockPos());
                Vec3 p = net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos());
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y + 0.6D, p.z, 10, 0.3D, 0.4D, 0.3D, 0.02D);
            }
            for (BlockEntity be : StormBell.blockEntities(level, worldPosition, rule.primeRadius(), rule.relayTargets())) {
                relays.add(be.getBlockPos());
            }
        }
        setChanged();
        NeoForge.EVENT_BUS.post(new StormBellTollEvent(level, worldPosition, ringer, thunder, storm, prime,
                rule.primeRadius(), rule.primeTicks(), primed, relays));
        com.oculifelis.campanile.bell.SeriesLinks.toll(level, worldPosition, ringer, rule.primeRadius());
        return true;
    }

    /** Lulls animals, villagers and pets and gives hostile mobs Discord in reach. Returns how many mobs. */
    public static int calm(ServerLevel level, Vec3 c, StormBell rule, int discordTicks, @Nullable LivingEntity ringer) {
        double r = rule.effectRadius();
        int n = 0;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(c, c).inflate(r),
                m -> m.isAlive() && m.distanceToSqr(c) <= r * r)) {
            boolean pet = mob instanceof OwnableEntity owned && owned.getOwnerReference() != null;
            if (mob instanceof Animal || mob instanceof AbstractVillager || pet) {
                if (pet || !com.oculifelis.campanile.bell.Ring.exempt(mob)) {
                    mob.addEffect(new MobEffectInstance(CampanileRegistry.LULLED, rule.lullTicks(), 0, false, true));
                    n++;
                }
            } else if (mob instanceof Enemy && discordTicks > 0 && !com.oculifelis.campanile.bell.Ring.exempt(mob)) {
                mob.addEffect(new MobEffectInstance(CampanileRegistry.DISCORD, discordTicks), ringer);
                n++;
            }
        }
        return n;
    }

    /** Ticks until the next prime pulse may go out. */
    public int primeCooldownLeft(long now) {
        return (int) Math.max(0L, StormBell.get().primeCooldown() - (now - lastPrime));
    }

    /** Jade lines: weather state, prime cooldown and, with Fulgurum, the catchers in reach. */
    public void lines(Consumer<Component> out) {
        if (level == null) {
            return;
        }
        StormBell rule = StormBell.get();
        boolean storm = level.isThundering() && rule.openSky(level, worldPosition);
        out.accept(Component.translatable(storm ? "jade.campanile.storm_bell.storm" : "jade.campanile.storm_bell.listening"));
        int left = primeCooldownLeft(level.getGameTime());
        out.accept(left > 0 ? Component.translatable("jade.campanile.storm_bell.cooldown", (left + 19) / 20)
                : Component.translatable("jade.campanile.storm_bell.ready"));
        if (ModList.get().isLoaded("fulgurum")) {
            out.accept(Component.translatable("jade.campanile.storm_bell.spires",
                    StormBell.blockEntities(level, worldPosition, rule.primeRadius(), rule.primeTargets()).size()));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        lastToll = input.getLongOr("LastToll", Long.MIN_VALUE / 2);
        lastPrime = input.getLongOr("LastPrime", Long.MIN_VALUE / 2);
        lastLightning = input.getLongOr("LastLightning", Long.MIN_VALUE / 2);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("LastToll", lastToll);
        output.putLong("LastPrime", lastPrime);
        output.putLong("LastLightning", lastLightning);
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
