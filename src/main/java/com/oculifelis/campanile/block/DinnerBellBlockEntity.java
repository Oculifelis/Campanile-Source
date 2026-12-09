package com.oculifelis.campanile.block;

import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.DinnerBell;
import com.oculifelis.campanile.bell.ShepherdCollar;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The Dinner Bell's last ring and the mobs walking to it. Called mobs are re-sent every half second until the call ends. */
public class DinnerBellBlockEntity extends BlockEntity {
    private long lastRing = Long.MIN_VALUE / 2;
    private long rallyUntil;
    /** Mobs answering the current call; tests read it. */
    public final List<Mob> rallied = new ArrayList<>();

    public DinnerBellBlockEntity(BlockPos pos, BlockState state) {
        super(CampanileRegistry.DINNER_BELL_BE.get(), pos, state);
    }

    public int cooldownLeft(long now) {
        return (int) Math.max(0L, DinnerBell.get().cooldown() - (now - lastRing));
    }

    /** One ring: the triad, Called to Table on nearby players, and the call. Returns false while cooling down. */
    public boolean ring(ServerLevel level) {
        DinnerBell rule = DinnerBell.get();
        long now = level.getGameTime();
        if (now - lastRing < rule.cooldown()) {
            return false;
        }
        lastRing = now;
        setChanged();
        for (float pitch : new float[]{1.0F, 1.26F, 1.5F}) {
            level.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.25F, pitch * 1.6F);
            level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.2F, pitch);
        }
        Vec3 c = net.minecraft.world.phys.Vec3.atCenterOf(worldPosition);
        double b = rule.buffRadius();
        for (Player p : level.getEntitiesOfClass(Player.class, new AABB(c, c).inflate(b))) {
            if (p.distanceToSqr(c) <= b * b && !p.isSpectator()) {
                rule.callToTable(level, p);
            }
        }
        rallied.clear();
        rallied.addAll(callable(level, worldPosition, rule));
        rallyUntil = now + rule.rallyTicks();
        send();
        return true;
    }

    /** Villagers not trading or asleep, owned pets not sitting, and collared animals, each within its reach. */
    public static List<Mob> callable(Level level, BlockPos pos, DinnerBell rule) {
        Vec3 c = net.minecraft.world.phys.Vec3.atCenterOf(pos);
        double far = Math.max(rule.callRadius(), rule.collarRadius());
        List<Mob> out = new ArrayList<>();
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(c, c).inflate(far))) {
            double d2 = mob.distanceToSqr(c);
            boolean near = d2 <= rule.callRadius() * rule.callRadius();
            if (mob instanceof Villager v) {
                if (near && rule.rallyVillagers() && !v.isTrading() && !v.isSleeping() && !v.isBaby()) {
                    out.add(v);
                }
            } else if (mob instanceof TamableAnimal pet && pet.getOwnerReference() != null) {
                boolean reach = near || (ShepherdCollar.collared(pet) && d2 <= rule.collarRadius() * rule.collarRadius());
                if (reach && !pet.isOrderedToSit()) {
                    out.add(pet);
                }
            } else if (ShepherdCollar.collared(mob) && d2 <= rule.collarRadius() * rule.collarRadius()) {
                out.add(mob);
            }
        }
        return out;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DinnerBellBlockEntity be) {
        if (be.rallied.isEmpty() || (level.getGameTime() + pos.asLong()) % 10 != 0) {
            return;
        }
        if (level.getGameTime() >= be.rallyUntil) {
            be.rallied.clear();
            return;
        }
        be.send();
    }

    private void send() {
        rallied.removeIf(m -> !m.isAlive() || (m instanceof Villager v && v.isTrading()));
        BlockPos stand = worldPosition.below();
        for (Mob mob : rallied) {
            if (mob.blockPosition().closerThan(stand, 2.5D)) {
                continue;
            }
            if (mob instanceof Villager v) {
                v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(stand, 0.6F, 2));
            } else {
                mob.getNavigation().moveTo(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D, 1.1D);
            }
        }
    }

    /** Jade lines: ready or cooling down, and how many villagers and pets would answer. */
    public void lines(Consumer<Component> out) {
        if (level == null) {
            return;
        }
        int left = cooldownLeft(level.getGameTime());
        out.accept(left > 0 ? Component.translatable("jade.campanile.dinner_bell.cooldown", (left + 19) / 20)
                : Component.translatable("jade.campanile.dinner_bell.ready"));
        out.accept(Component.translatable("jade.campanile.dinner_bell.nearby",
                callable(level, worldPosition, DinnerBell.get()).size()));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        lastRing = input.getLongOr("LastRing", Long.MIN_VALUE / 2);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("LastRing", lastRing);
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
