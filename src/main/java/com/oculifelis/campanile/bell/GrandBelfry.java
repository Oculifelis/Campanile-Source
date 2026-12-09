package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.fundamentum.element.ElementEvents;
import com.fundamentum.moon.Moon;
import com.fundamentum.moon.Moons;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity;
import com.oculifelis.campanile.item.PitchPipeItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Week 26: the {@code campanile/grand_belfry} table and the Grand Belfry Crown's links. A Pitch Pipe or Master's
 * Hammer sneak-used on a bell block remembers it; using that tool on a crown links the bell to the crown's next free
 * channel. Rings the crown conducts are world rings: no ringer, no ringing in.
 *
 * @param radius          how far a linked bell may stand from the crown, in blocks
 * @param channels        how many channels a crown has
 * @param minCooldown     ticks before the same channel can be conducted again
 * @param maxSources      how many other-mod signal bridges a crown reads
 * @param ringIn          whether conducted rings count toward ringing bells in (needs a ringer, so off by default)
 * @param duskTick        day time at which a Perigee bridge rings channel 1
 * @param zenithTick      day time at which a Perigee bridge rings channel 2
 * @param moonChannel     channel a Perigee bridge rings when a special moon rises (0 based)
 * @param reactionChannel channel a Fulgurum bridge rings on an element reaction nearby (0 based)
 * @param windChannel     channel a Tempestas gust or rising wind rings on a crown in reach (0 based)
 */
public record GrandBelfry(int radius, int channels, int minCooldown, int maxSources, boolean ringIn, int duskTick,
                          int zenithTick, int moonChannel, int reactionChannel, int windChannel) {
    public static final DataTable<GrandBelfry> TABLE = DataTables
            .register(Campanile.id("grand_belfry"), "campanile/grand_belfry", GrandBelfry::parse)
            .synced();
    public static final GrandBelfry DEFAULT = new GrandBelfry(24, 4, 20, 3, false, 12500, 18000, 2, 3, 3);
    /** The bell blocks a crown can link. */
    public static final TagKey<Block> LINKABLE = TagKey.create(Registries.BLOCK, Campanile.id("belfry_linkable"));
    public static final int MAX_CHANNELS = 4;

    /** Bridges, as bits of a crown's mask. */
    public static final int LARARIUM = 1;
    public static final int PERIGEE = 2;
    public static final int FULGURUM = 4;

    private static final Set<GrandBelfryCrownBlockEntity> LOADED = Collections.newSetFromMap(new WeakHashMap<>());

    public static void init() {
        NeoForge.EVENT_BUS.addListener(GrandBelfry::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(GrandBelfry::onReaction);
        Moons.addListener(new Moons.Listener() {
            @Override
            public void onRise(ServerLevel level, Moon moon) {
                for (GrandBelfryCrownBlockEntity be : loaded(level)) {
                    be.bridge(level, PERIGEE, get().moonChannel);
                }
            }
        });
    }

    public static GrandBelfry get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }

    public static GrandBelfry parse(JsonObject json) {
        return new GrandBelfry(
                Math.max(1, Math.min(64, GsonHelper.getAsInt(json, "conduct_radius_blocks", DEFAULT.radius))),
                Math.max(1, Math.min(MAX_CHANNELS, GsonHelper.getAsInt(json, "max_bell_channels", DEFAULT.channels))),
                Math.max(0, GsonHelper.getAsInt(json, "min_channel_trigger_cooldown_ticks", DEFAULT.minCooldown)),
                Math.max(0, Math.min(3, GsonHelper.getAsInt(json, "max_cross_mod_signal_sources", DEFAULT.maxSources))),
                GsonHelper.getAsBoolean(json, "grants_ring_in_xp", DEFAULT.ringIn),
                GsonHelper.getAsInt(json, "perigee_dusk_tick", DEFAULT.duskTick),
                GsonHelper.getAsInt(json, "perigee_zenith_tick", DEFAULT.zenithTick),
                Math.max(1, Math.min(MAX_CHANNELS, GsonHelper.getAsInt(json, "special_moon_channel",
                        DEFAULT.moonChannel + 1))) - 1,
                Math.max(1, Math.min(MAX_CHANNELS, GsonHelper.getAsInt(json, "fulgurum_reaction_channel",
                        DEFAULT.reactionChannel + 1))) - 1,
                Math.max(1, Math.min(MAX_CHANNELS, GsonHelper.getAsInt(json, "wind_channel",
                        DEFAULT.windChannel + 1))) - 1);
    }

    /** The channel an analog signal picks: 1-3 is channel 1, 4-7 channel 2, 8-11 channel 3, 12-15 channel 4. */
    public static int channelFor(int power) {
        if (power <= 0) {
            return -1;
        }
        return power <= 3 ? 0 : power <= 7 ? 1 : power <= 11 ? 2 : 3;
    }

    public static boolean linkTool(ItemStack stack) {
        return stack.getItem() instanceof PitchPipeItem || stack.is(CampanileRegistry.MASTERS_HAMMER.get());
    }

    public static boolean linkable(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(LINKABLE);
    }

    /** Whether one of the bridge mods is installed at all. */
    public static boolean anyBridgeMod() {
        ModList m = ModList.get();
        return m.isLoaded("lararium") || m.isLoaded("perigee") || m.isLoaded("fulgurum");
    }

    public static void track(GrandBelfryCrownBlockEntity be) {
        synchronized (LOADED) {
            LOADED.add(be);
        }
    }

    public static void untrack(GrandBelfryCrownBlockEntity be) {
        synchronized (LOADED) {
            LOADED.remove(be);
        }
    }

    public static List<GrandBelfryCrownBlockEntity> loaded(ServerLevel level) {
        List<GrandBelfryCrownBlockEntity> out = new ArrayList<>();
        synchronized (LOADED) {
            for (GrandBelfryCrownBlockEntity be : LOADED) {
                if (be.getLevel() == level && !be.isRemoved()) {
                    out.add(be);
                }
            }
        }
        return out;
    }

    /** Sneak-using a Pitch Pipe or Master's Hammer on a bell block marks it for the next crown. */
    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!event.getEntity().isShiftKeyDown() || !linkTool(stack) || !linkable(event.getLevel(), event.getPos())) {
            return;
        }
        if (event.getLevel() instanceof ServerLevel server) {
            stack.set(CampanileRegistry.BELFRY_LINK.get(), GlobalPos.of(server.dimension(), event.getPos().immutable()));
            server.playSound(null, event.getPos(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.4F, 1.6F);
            event.getEntity().sendOverlayMessage(Component.translatable("message.campanile.belfry.marked",
                    server.getBlockState(event.getPos()).getBlock().getName()));
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** A Fulgurum bridge tolls its warning channel when an element reaction goes off within reach of the crown. */
    private static void onReaction(ElementEvents.Reaction event) {
        if (!(event.getTarget().level() instanceof ServerLevel server)) {
            return;
        }
        GrandBelfry rule = get();
        double r2 = (double) rule.radius * rule.radius;
        for (GrandBelfryCrownBlockEntity be : loaded(server)) {
            if (net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos()).distanceToSqr(event.getTarget().position()) <= r2) {
                be.bridge(server, FULGURUM, rule.reactionChannel);
            }
        }
    }

    /** Whether day time {@code at} falls in (from, to], wrapping at a day's end. */
    public static boolean crossed(long from, long to, int at) {
        long a = Math.floorMod(from, 24000L);
        long b = Math.floorMod(to, 24000L);
        if (a == b) {
            return false;
        }
        return a < b ? a < at && at <= b : at > a || at <= b;
    }
}
