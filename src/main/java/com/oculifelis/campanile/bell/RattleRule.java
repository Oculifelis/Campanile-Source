package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The {@code campanile/rattle_config} table: how the Watchman's Rattle watches the wearer's back.
 *
 * @param scanInterval     ticks between scans
 * @param rearConeDegrees  width of the cone behind the wearer
 * @param radius           how far behind the wearer a mob is noticed
 * @param lineOfSight      whether a wall hides a mob from the rattle
 * @param cooldown         ticks after a clack before the next one, shared by every rattle the player carries
 * @param lulledTicks      Lulled given to the closest mob
 * @param ignored          entity types the rattle never notices
 */
public record RattleRule(int scanInterval, double rearConeDegrees, double radius, boolean lineOfSight, int cooldown,
                         int lulledTicks, TagKey<EntityType<?>> ignored) {
    public static final String LAST_TICK = "campanile:last_rattle_tick";
    public static final TagKey<EntityType<?>> IGNORED = TagKey.create(Registries.ENTITY_TYPE,
            Campanile.id("rattle_ignored"));
    public static final DataTable<RattleRule> TABLE = DataTables
            .register(Campanile.id("rattle_config"), "campanile/rattle_config", RattleRule::parse)
            .synced();
    public static final RattleRule DEFAULT = new RattleRule(10, 120.0D, 7.0D, true, 120, 40, IGNORED);

    public static void init() {
    }

    public static RattleRule get() {
        for (RattleRule r : TABLE.entries().values()) {
            return r;
        }
        return DEFAULT;
    }

    static RattleRule parse(JsonObject json) {
        TagKey<EntityType<?>> tag = json.has("ignored_entity_types")
                ? TagKey.create(Registries.ENTITY_TYPE, Identifier.parse(GsonHelper.getAsString(json, "ignored_entity_types")))
                : IGNORED;
        return new RattleRule(Math.max(1, GsonHelper.getAsInt(json, "scan_interval_ticks", DEFAULT.scanInterval)),
                GsonHelper.getAsDouble(json, "rear_cone_degrees", DEFAULT.rearConeDegrees),
                GsonHelper.getAsDouble(json, "detect_radius", DEFAULT.radius),
                GsonHelper.getAsBoolean(json, "require_line_of_sight", DEFAULT.lineOfSight),
                Math.max(0, GsonHelper.getAsInt(json, "cooldown_ticks", DEFAULT.cooldown)),
                Math.max(0, GsonHelper.getAsInt(json, "hesitate_lulled_ticks", DEFAULT.lulledTicks)), tag);
    }

    /** The closest hostile mob in the rear cone that the wearer could see, or null. */
    public @Nullable Mob threat(ServerLevel level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
        // a 120 degree rear cone keeps mobs whose direction has a dot of -0.5 or less against the look
        double threshold = -Math.cos(Math.toRadians(rearConeDegrees / 2.0D));
        Mob best = null;
        double bestDist = Double.MAX_VALUE;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(player.position(), player.position()).inflate(radius),
                m -> m instanceof Enemy && m.isAlive() && !m.isInvisible() && !m.getType().builtInRegistryHolder().is(ignored))) {
            Vec3 to = mob.position().subtract(player.position());
            Vec3 flat = new Vec3(to.x, 0.0D, to.z);
            double dist = to.length();
            if (dist > radius || flat.lengthSqr() < 1.0E-6D) {
                continue;
            }
            if (flat.normalize().dot(look) > threshold) {
                continue;
            }
            if (lineOfSight && !player.hasLineOfSight(mob)) {
                continue;
            }
            if (dist < bestDist) {
                bestDist = dist;
                best = mob;
            }
        }
        return best;
    }

    /** One scan with the given rattle; returns true when it clacked. */
    public boolean scan(ServerLevel level, Player player, ItemStack rattle) {
        long now = level.getGameTime();
        long last = player.getPersistentData().getLongOr(LAST_TICK, Long.MIN_VALUE / 2);
        if (now - last < cooldown) {
            return false;
        }
        if (Muffler.silenced(player, rattle)) {
            return false;
        }
        Mob mob = threat(level, player);
        if (mob == null) {
            return false;
        }
        player.getPersistentData().putLong(LAST_TICK, now);
        mob.addEffect(new MobEffectInstance(CampanileRegistry.LULLED, lulledTicks, 0, false, true));
        SeriesLinks.rattle(level, player, rattle);
        rattle.hurtAndBreak(1, level, player, item -> {
        });
        if (player instanceof ServerPlayer sp) {
            sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                    net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.WOODEN_BUTTON_CLICK_ON),
                    SoundSource.PLAYERS, sp.getX(), sp.getY(), sp.getZ(), 0.6F * Muffler.volumeOf(rattle), 1.6F, level.getRandom().nextLong()));
        }
        Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
        Vec3 to = mob.position().subtract(player.position());
        double side = look.x * to.z - look.z * to.x;
        player.sendOverlayMessage(Component.translatable(side > 0.0D ? "message.campanile.rattle.right"
                : "message.campanile.rattle.left"));
        return true;
    }
}
