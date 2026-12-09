package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.api.StormBellTollEvent;
import com.oculifelis.campanile.block.StormBellBlockEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Week 23: the {@code campanile/storm_bell} table, the index of loaded Storm Bells, and the lightning listener that
 * tolls them.
 *
 * @param lightningRadius  how far a lightning strike sets a bell off
 * @param ambientInterval  ticks between tolls on the bell's own storm timer
 * @param effectRadius     reach of the lull and the Discord
 * @param primeRadius      reach of the static prime pulse
 * @param primeTicks       how long a primed block stays primed
 * @param primeCooldown    ticks between two prime pulses, and between two lightning tolls
 * @param discordTicks     Discord on hostile mobs from a storm toll
 * @param manualDiscord    Discord on hostile mobs from a toll in clear weather
 * @param lullTicks        Lulled on animals, villagers and pets
 * @param swingCooldown    ticks a bell swings before it can toll again by hand or rope
 * @param skyReach         how far sideways the bell looks for open sky
 * @param primeTargets     block tag of what the pulse primes
 * @param relayTargets     block tag of what the pulse reports as relays
 */
public record StormBell(double lightningRadius, int ambientInterval, double effectRadius, double primeRadius,
                        int primeTicks, int primeCooldown, int discordTicks, int manualDiscord, int lullTicks,
                        int swingCooldown, int skyReach, TagKey<Block> primeTargets, TagKey<Block> relayTargets) {
    public static final DataTable<StormBell> TABLE = DataTables
            .register(Campanile.id("storm_bell"), "campanile/storm_bell", StormBell::parse)
            .synced();
    public static final StormBell DEFAULT = new StormBell(48.0D, 400, 16.0D, 10.0D, 300, 200, 120, 80, 200, 20, 2,
            TagKey.create(Registries.BLOCK, Campanile.id("storm_primeable")),
            TagKey.create(Registries.BLOCK, Campanile.id("storm_relays")));
    private static final Map<ResourceKey<Level>, Set<BlockPos>> INDEX = new HashMap<>();

    public static void init() {
        NeoForge.EVENT_BUS.addListener(StormBell::onJoin);
    }

    public static StormBell get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }

    public static StormBell parse(JsonObject json) {
        return new StormBell(
                Math.max(0.0D, GsonHelper.getAsDouble(json, "lightning_trigger_radius", DEFAULT.lightningRadius)),
                Math.max(20, GsonHelper.getAsInt(json, "ambient_thunder_interval_ticks", DEFAULT.ambientInterval)),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "bell_effect_radius", DEFAULT.effectRadius)),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "fulgurum_prime_radius", DEFAULT.primeRadius)),
                Math.max(1, GsonHelper.getAsInt(json, "fulgurum_prime_duration_ticks", DEFAULT.primeTicks)),
                Math.max(0, GsonHelper.getAsInt(json, "prime_cooldown_ticks", DEFAULT.primeCooldown)),
                Math.max(1, GsonHelper.getAsInt(json, "lightning_discord_ticks", DEFAULT.discordTicks)),
                Math.max(0, GsonHelper.getAsInt(json, "clear_sky_discord_ticks", DEFAULT.manualDiscord)),
                Math.max(1, GsonHelper.getAsInt(json, "animal_lull_ticks", DEFAULT.lullTicks)),
                Math.max(0, GsonHelper.getAsInt(json, "swing_cooldown_ticks", DEFAULT.swingCooldown)),
                Math.max(0, GsonHelper.getAsInt(json, "open_sky_reach", DEFAULT.skyReach)),
                tag(json, "prime_targets_tag", DEFAULT.primeTargets),
                tag(json, "relay_targets_tag", DEFAULT.relayTargets));
    }

    private static TagKey<Block> tag(JsonObject json, String key, TagKey<Block> fallback) {
        if (!json.has(key)) {
            return fallback;
        }
        Identifier id = Identifier.tryParse(GsonHelper.getAsString(json, key).replace("#", ""));
        return id == null ? fallback : TagKey.create(Registries.BLOCK, id);
    }

    public static void track(Level level, BlockPos pos) {
        INDEX.computeIfAbsent(level.dimension(), k -> new HashSet<>()).add(pos.immutable());
    }

    public static void untrack(Level level, BlockPos pos) {
        Set<BlockPos> set = INDEX.get(level.dimension());
        if (set != null) {
            set.remove(pos);
        }
    }

    /** True while the sky is open over the bell or within {@link #skyReach} blocks beside it. */
    public boolean openSky(Level level, BlockPos pos) {
        for (int dx = -skyReach; dx <= skyReach; dx++) {
            for (int dz = -skyReach; dz <= skyReach; dz++) {
                if (level.canSeeSky(pos.offset(dx, 0, dz))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof LightningBolt bolt) || event.loadedFromDisk()
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Set<BlockPos> set = INDEX.get(level.dimension());
        if (set == null || set.isEmpty()) {
            return;
        }
        StormBell rule = get();
        double r2 = rule.lightningRadius * rule.lightningRadius;
        for (BlockPos pos : new ArrayList<>(set)) {
            if (net.minecraft.world.phys.Vec3.atCenterOf(pos).distanceToSqr(bolt.position()) <= r2 && level.isLoaded(pos)
                    && level.getBlockEntity(pos) instanceof StormBellBlockEntity bell) {
                bell.lightning(level);
            }
        }
    }

    /** Block entities within {@code radius} of {@code pos} whose block is in {@code tag}, from loaded chunks. */
    public static List<BlockEntity> blockEntities(Level level, BlockPos pos, double radius, TagKey<Block> tag) {
        List<BlockEntity> out = new ArrayList<>();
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
                    if (be.getBlockPos().distSqr(pos) <= r2 && be.getBlockState().is(tag)) {
                        out.add(be);
                    }
                }
            }
        }
        return out;
    }

    /** Whether a block entity carries a live static prime from a Storm Bell. */
    public static boolean primed(BlockEntity be) {
        Level level = be.getLevel();
        return level != null && be.getPersistentData().getLongOr(StormBellTollEvent.PRIMED_UNTIL_KEY, 0L)
                > level.getGameTime();
    }
}
