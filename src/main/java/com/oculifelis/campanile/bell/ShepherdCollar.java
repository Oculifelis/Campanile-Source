package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The {@code campanile/shepherd_collar} table and the collar's behaviour. A collared animal hears herd calls from
 * farther off, jingles when a threat comes near, and walks to a Pasture Post when a bell bound to it rings nearby.
 *
 * @param callRangeMultiplier reach of a calling bell on a collared animal, against a bare one
 * @param alertRadius         how near a threat comes before the collar jingles
 * @param alertCooldown       ticks between jingles
 * @param musterRadius        how near the post a bound bell must ring to send the herd there
 * @param dropOnDeath         whether a collared animal drops its collar when it dies
 */
public record ShepherdCollar(double callRangeMultiplier, double alertRadius, int alertCooldown, double musterRadius,
                             boolean dropOnDeath) {
    public static final ShepherdCollar DEFAULT = new ShepherdCollar(2.0D, 8.0D, 100, 24.0D, true);
    public static final DataTable<ShepherdCollar> TABLE = DataTables
            .register(Campanile.id("shepherd_collar"), "campanile/shepherd_collar", ShepherdCollar::parse)
            .synced();
    public static final TagKey<EntityType<?>> COLLARABLE =
            TagKey.create(Registries.ENTITY_TYPE, Campanile.id("collarable_animals"));
    /** Value stored while no jingle has played yet. */
    static final long NEVER = 0L;

    private static final ThreadLocal<GlobalPos> MUSTER = new ThreadLocal<>();

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ShepherdCollar::onInteract);
        NeoForge.EVENT_BUS.addListener(ShepherdCollar::onDeath);
        NeoForge.EVENT_BUS.addListener(ShepherdCollar::onTick);
    }

    static ShepherdCollar parse(JsonObject json) {
        return new ShepherdCollar(
                Math.max(1.0D, GsonHelper.getAsDouble(json, "call_range_multiplier", DEFAULT.callRangeMultiplier)),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "predator_alert_radius", DEFAULT.alertRadius)),
                Math.max(1, GsonHelper.getAsInt(json, "predator_alert_cooldown_ticks", DEFAULT.alertCooldown)),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "muster_post_radius", DEFAULT.musterRadius)),
                GsonHelper.getAsBoolean(json, "drop_collar_on_death", DEFAULT.dropOnDeath));
    }

    public static ShepherdCollar get() {
        for (ShepherdCollar c : TABLE.entries().values()) {
            return c;
        }
        return DEFAULT;
    }

    // ------------------------------------------------------------ the collar on an animal

    public static boolean collared(Entity e) {
        return e.hasData(CampanileRegistry.COLLAR) && e.getData(CampanileRegistry.COLLAR) >= 0L;
    }

    public static boolean canWear(Entity e) {
        return e instanceof Mob && e.getType().builtInRegistryHolder().is(COLLARABLE);
    }

    /** Fits a collar; false when the animal can't wear one or already does. */
    public static boolean fit(Mob mob) {
        if (!canWear(mob) || collared(mob)) {
            return false;
        }
        mob.setData(CampanileRegistry.COLLAR, NEVER);
        mob.setPersistenceRequired();
        return true;
    }

    /** Takes a collar off; false when there was none. */
    public static boolean remove(Mob mob) {
        if (!collared(mob)) {
            return false;
        }
        mob.removeData(CampanileRegistry.COLLAR);
        return true;
    }

    /** The reach a bell's call has on this mob. */
    public double callReach(Mob mob, double radius) {
        return collared(mob) ? radius * callRangeMultiplier : radius;
    }

    // ------------------------------------------------------------ predator jingle

    /** Jingles if a threat is near and the cooldown is over. True when it jingled. */
    public boolean alert(ServerLevel level, Mob animal) {
        if (!collared(animal)) {
            return false;
        }
        long now = level.getGameTime();
        long last = animal.getData(CampanileRegistry.COLLAR);
        if (last != NEVER && now - last < alertCooldown) {
            return false;
        }
        double r2 = alertRadius * alertRadius;
        List<Mob> threats = level.getEntitiesOfClass(Mob.class, animal.getBoundingBox().inflate(alertRadius),
                m -> m != animal && m.isAlive() && m.distanceToSqr(animal) <= r2 && threat(m, animal));
        if (threats.isEmpty()) {
            return false;
        }
        animal.setData(CampanileRegistry.COLLAR, Math.max(1L, now));
        level.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(),
                SoundSource.NEUTRAL, 0.6F, 1.7F);
        level.sendParticles(ParticleTypes.NOTE, animal.getX(), animal.getY() + animal.getBbHeight() + 0.3D,
                animal.getZ(), 3, 0.25D, 0.1D, 0.25D, 0.6D);
        return true;
    }

    private static boolean threat(Mob m, Mob animal) {
        if (m instanceof Enemy) {
            return true;
        }
        return (m.getType() == net.minecraft.world.entity.EntityTypes.WOLF || m.getType() == net.minecraft.world.entity.EntityTypes.FOX) && m.getTarget() == animal;
    }

    // ------------------------------------------------------------ muster point

    /** Marks the ring in progress with the post its bell is bound to. */
    static void begin(ItemStack stack) {
        GlobalPos post = stack.get(CampanileRegistry.MUSTER_POST.get());
        if (post != null) {
            MUSTER.set(post);
        }
    }

    static void end() {
        MUSTER.remove();
    }

    /** Where a herd call sends this mob instead of the ringer: the bound post, for a collared animal, when near. */
    @Nullable
    public static Vec3 musterFor(Mob mob, Vec3 center) {
        GlobalPos post = MUSTER.get();
        if (post == null || !collared(mob) || post.dimension() != mob.level().dimension()) {
            return null;
        }
        Vec3 at = Vec3.atBottomCenterOf(post.pos()).add(0.0D, 1.0D, 0.0D);
        double r = get().musterRadius;
        if (at.distanceToSqr(center) > r * r) {
            return null;
        }
        return Vec3.atBottomCenterOf(post.pos().relative(net.minecraft.core.Direction.Plane.HORIZONTAL
                .getRandomDirection(mob.getRandom())));
    }

    /** True when any voice on this tuning calls mobs, so collars reach farther. */
    public static boolean calls(Tuning tuning) {
        for (TuneAction a : tuning.actions()) {
            if (a instanceof TuneAction.Call) {
                return true;
            }
        }
        return false;
    }

    /** True when any of the stack's voices calls mobs. */
    public static boolean calls(ItemStack stack) {
        BellTune tune = stack.get(CampanileRegistry.TUNING.get());
        if (tune == null) {
            return false;
        }
        for (net.minecraft.resources.Identifier id : tune.voices()) {
            Tuning t = Tunings.get(id);
            if (t != null && calls(t)) {
                return true;
            }
        }
        return false;
    }

    /** Binds a calling bell to a post. False when the bell has no calling voice. */
    public static boolean bind(ItemStack bell, ServerLevel level, BlockPos post) {
        if (!calls(bell)) {
            return false;
        }
        bell.set(CampanileRegistry.MUSTER_POST.get(), GlobalPos.of(level.dimension(), post.immutable()));
        return true;
    }

    // ------------------------------------------------------------ events

    private static void onInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!player.isShiftKeyDown() || !(stack.getItem() instanceof ShearsItem)
                || !(event.getTarget() instanceof Mob mob) || !collared(mob)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(mob.level() instanceof ServerLevel level)) {
            return;
        }
        remove(mob);
        stack.hurtAndBreak(1, player, event.getHand());
        ItemStack collar = new ItemStack(CampanileRegistry.SHEPHERDS_COLLAR.get());
        if (!player.addItem(collar)) {
            player.drop(collar, false);
        }
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.8F,
                1.3F);
    }

    private static void onDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        if (!(e.level() instanceof ServerLevel level) || !(e instanceof Mob mob) || !collared(mob)) {
            return;
        }
        remove(mob);
        if (get().dropOnDeath) {
            ItemEntity drop = new ItemEntity(level, mob.getX(), mob.getY() + 0.3D, mob.getZ(),
                    new ItemStack(CampanileRegistry.SHEPHERDS_COLLAR.get()));
            level.addFreshEntity(drop);
        }
    }

    private static void onTick(EntityTickEvent.Post event) {
        Entity e = event.getEntity();
        if ((e.tickCount + e.getId()) % 20 != 0 || !(e.level() instanceof ServerLevel level) || !(e instanceof Mob mob)
                || !collared(mob)) {
            return;
        }
        get().alert(level, mob);
    }

    /** The bounding box a calling ring searches, wide enough for collared animals. */
    static AABB callBox(Vec3 center, double radius, Tuning tuning) {
        double reach = calls(tuning) ? radius * get().callRangeMultiplier : radius;
        return new AABB(center, center).inflate(reach);
    }
}
