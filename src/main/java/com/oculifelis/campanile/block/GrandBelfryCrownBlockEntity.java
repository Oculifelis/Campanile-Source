package com.oculifelis.campanile.block;

import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.GrandBelfry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.function.Consumer;

/**
 * Week 26: a Grand Belfry Crown's four channels, each one linked bell block, and the other-mod bridges it found
 * nearby. Only one conducted ring runs at a time, so a bell that sets off another signal can never loop back
 * into a crown.
 */
public class GrandBelfryCrownBlockEntity extends BlockEntity {
    private static final long NONE = Long.MIN_VALUE;
    private static final Identifier[] LARARIUM_SOURCES = {
            Identifier.fromNamespaceAndPath("lararium", "household_crown"),
            Identifier.fromNamespaceAndPath("lararium", "listener"),
            Identifier.fromNamespaceAndPath("lararium", "hollow_heart")};
    private static final Identifier[] PERIGEE_SOURCES = {
            Identifier.fromNamespaceAndPath("perigee", "perigee_orrery"),
            Identifier.fromNamespaceAndPath("perigee", "silver_plumb")};
    private static final Identifier[] FULGURUM_SOURCES = {
            Identifier.fromNamespaceAndPath("fulgurum", "signal_prism"),
            Identifier.fromNamespaceAndPath("fulgurum", "triad_core")};
    private static boolean conducting;

    private final long[] links = new long[GrandBelfry.MAX_CHANNELS];
    private final long[] ready = new long[GrandBelfry.MAX_CHANNELS];
    private int lastPower;
    private int lastChannel = -1;
    private int bridges;
    private long lastDay = -1L;
    private long nextScan;
    public int conducted;

    public GrandBelfryCrownBlockEntity(BlockPos pos, BlockState state) {
        super(CampanileRegistry.GRAND_BELFRY_CROWN_BE.get(), pos, state);
        Arrays.fill(links, NONE);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) {
            GrandBelfry.track(this);
        }
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level != null && !level.isClientSide()) {
            GrandBelfry.track(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        GrandBelfry.untrack(this);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        GrandBelfry.untrack(this);
    }

    @Nullable
    public BlockPos link(int channel) {
        return channel < 0 || channel >= links.length || links[channel] == NONE ? null : BlockPos.of(links[channel]);
    }

    public int linkedCount() {
        int n = 0;
        for (long l : links) {
            n += l == NONE ? 0 : 1;
        }
        return n;
    }

    public int lastChannel() {
        return lastChannel;
    }

    public int bridges() {
        return bridges;
    }

    /** Sets the bridge mask directly; tests use this in place of the other mods' blocks. */
    public void setBridges(int mask) {
        bridges = mask;
    }

    public enum LinkResult { LINKED, TOO_FAR, NOT_A_BELL, ALREADY, FULL }

    /** Links a bell block to the first free channel. Returns what happened, and the channel through {@code out}. */
    public LinkResult addLink(Level level, BlockPos bell, int[] out) {
        GrandBelfry rule = GrandBelfry.get();
        if (!GrandBelfry.linkable(level, bell)) {
            return LinkResult.NOT_A_BELL;
        }
        if (bell.distSqr(worldPosition) > (double) rule.radius() * rule.radius()) {
            return LinkResult.TOO_FAR;
        }
        for (long l : links) {
            if (l == bell.asLong()) {
                return LinkResult.ALREADY;
            }
        }
        for (int c = 0; c < rule.channels(); c++) {
            if (links[c] == NONE) {
                links[c] = bell.asLong();
                out[0] = c;
                setChanged();
                return LinkResult.LINKED;
            }
        }
        return LinkResult.FULL;
    }

    public void clearLinks() {
        Arrays.fill(links, NONE);
        lastChannel = -1;
        setChanged();
    }

    /** A redstone update: a new nonzero strength conducts its channel once. */
    public void signal(ServerLevel level, int power) {
        if (power != lastPower) {
            lastPower = power;
            setChanged();
            int c = GrandBelfry.channelFor(power);
            if (c >= 0) {
                conduct(level, c);
            }
        }
    }

    /**
     * Rings the bell linked to a channel. False when the channel is empty or cooling down, its bell is unloaded, gone
     * or still cooling down itself, or another conducted ring is running right now.
     */
    public boolean conduct(ServerLevel level, int channel) {
        GrandBelfry rule = GrandBelfry.get();
        BlockPos pos = link(channel);
        long now = level.getGameTime();
        if (conducting || pos == null || channel >= rule.channels() || now < ready[channel]
                || !level.isLoaded(pos) || !GrandBelfry.linkable(level, pos)) {
            return false;
        }
        boolean rang;
        conducting = true;
        try {
            rang = RopeLine.ring(level, pos, null);
        } finally {
            conducting = false;
        }
        if (rang) {
            ready[channel] = now + rule.minCooldown();
            lastChannel = channel;
            conducted++;
            Vec3 c = net.minecraft.world.phys.Vec3.atCenterOf(worldPosition);
            level.sendParticles(ParticleTypes.NOTE, c.x, c.y + 0.7D, c.z, 2, 0.2D, 0.1D, 0.2D, (channel + 1) / 4.0D);
            setChanged();
        }
        return rang;
    }

    /** A bridge signal: rings the channel when this crown reads that bridge. */
    public boolean bridge(ServerLevel level, int bridge, int channel) {
        return (bridges & bridge) != 0 && conduct(level, channel);
    }

    /** The Perigee bridge: channel 1 at dusk, channel 2 at the midnight zenith. */
    public void dayTick(ServerLevel level, long from, long to) {
        GrandBelfry rule = GrandBelfry.get();
        if ((bridges & GrandBelfry.PERIGEE) == 0) {
            return;
        }
        if (GrandBelfry.crossed(from, to, rule.duskTick())) {
            conduct(level, 0);
        }
        if (GrandBelfry.crossed(from, to, rule.zenithTick())) {
            conduct(level, 1);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GrandBelfryCrownBlockEntity be) {
        if (!(level instanceof ServerLevel server) || (server.getGameTime() + pos.asLong()) % 20L != 0L) {
            return;
        }
        long now = server.getGameTime();
        if (now >= be.nextScan) {
            be.nextScan = now + 1200L;
            if (GrandBelfry.anyBridgeMod()) {
                be.scan(server);
            }
        }
        long day = com.fundamentum.moon.Moons.dayTime(server);
        if (be.lastDay >= 0L && day != be.lastDay) {
            be.dayTick(server, be.lastDay, day);
        }
        be.lastDay = day;
    }

    /** Looks for each installed bridge mod's blocks within reach, up to the table's source limit. */
    private void scan(ServerLevel level) {
        GrandBelfry rule = GrandBelfry.get();
        int r = rule.radius();
        Block[] lar = blocks("lararium", LARARIUM_SOURCES);
        Block[] per = blocks("perigee", PERIGEE_SOURCES);
        Block[] ful = blocks("fulgurum", FULGURUM_SOURCES);
        int eligible = (lar.length > 0 ? GrandBelfry.LARARIUM : 0)
                | (per.length > 0 ? GrandBelfry.PERIGEE : 0) | (ful.length > 0 ? GrandBelfry.FULGURUM : 0);
        int found = 0;
        BlockPos lo = worldPosition.offset(-r, -r, -r), hi = worldPosition.offset(r, r, r);
        search:
        for (int cx = lo.getX() >> 4; found != eligible && cx <= hi.getX() >> 4; cx++) {
            for (int cz = lo.getZ() >> 4; cz <= hi.getZ() >> 4; cz++) {
                var chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                var sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    int base = chunk.getSectionYFromSectionIndex(i) << 4;
                    if (base > hi.getY() || base + 15 < lo.getY()) continue;
                    var section = sections[i];
                    if (section.hasOnlyAir() || !section.maybeHas(s -> is(s, lar) || is(s, per) || is(s, ful))) continue;
                    for (BlockPos at : BlockPos.betweenClosed(Math.max(lo.getX(), cx << 4), Math.max(lo.getY(), base),
                            Math.max(lo.getZ(), cz << 4), Math.min(hi.getX(), (cx << 4) + 15),
                            Math.min(hi.getY(), base + 15), Math.min(hi.getZ(), (cz << 4) + 15))) {
                        BlockState state = section.getBlockState(at.getX() & 15, at.getY() & 15, at.getZ() & 15);
                        if (is(state, lar)) found |= GrandBelfry.LARARIUM;
                        if (is(state, per)) found |= GrandBelfry.PERIGEE;
                        if (is(state, ful)) found |= GrandBelfry.FULGURUM;
                        if (found == eligible) break search;
                    }
                }
            }
        }
        int kept = 0;
        int n = 0;
        for (int bit : new int[] {GrandBelfry.LARARIUM, GrandBelfry.PERIGEE, GrandBelfry.FULGURUM}) {
            if ((found & bit) != 0 && n < rule.maxSources()) {
                kept |= bit;
                n++;
            }
        }
        if (kept != bridges) {
            bridges = kept;
            setChanged();
        }
    }

    private static Block[] blocks(String mod, Identifier[] ids) {
        if (!ModList.get().isLoaded(mod)) {
            return new Block[0];
        }
        return Arrays.stream(ids).filter(BuiltInRegistries.BLOCK::containsKey)
                .map(BuiltInRegistries.BLOCK::getValue).toArray(Block[]::new);
    }

    private static boolean is(BlockState s, Block[] blocks) {
        for (Block b : blocks) {
            if (s.is(b)) {
                return true;
            }
        }
        return false;
    }

    public void lines(Consumer<Component> out) {
        out.accept(Component.translatable("jade.campanile.belfry.channels", linkedCount(),
                GrandBelfry.get().channels()));
        if (bridges == 0) {
            out.accept(Component.translatable("jade.campanile.belfry.no_bridges"));
        } else {
            MutableComponent names = Component.empty();
            String[] keys = {"lararium", "perigee", "fulgurum"};
            boolean first = true;
            for (int i = 0; i < 3; i++) {
                if ((bridges & (1 << i)) != 0) {
                    if (!first) {
                        names.append(", ");
                    }
                    names.append(Component.translatable("jade.campanile.belfry.bridge." + keys[i]));
                    first = false;
                }
            }
            out.accept(Component.translatable("jade.campanile.belfry.bridges", names));
        }
        if (lastChannel >= 0) {
            out.accept(Component.translatable("jade.campanile.belfry.last", lastChannel + 1));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int c = 0; c < links.length; c++) {
            links[c] = input.getLongOr("Link" + c, NONE);
        }
        lastPower = input.getIntOr("Power", 0);
        lastChannel = input.getIntOr("LastChannel", -1);
        bridges = input.getIntOr("Bridges", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int c = 0; c < links.length; c++) {
            if (links[c] != NONE) {
                output.putLong("Link" + c, links[c]);
            }
        }
        output.putInt("Power", lastPower);
        output.putInt("LastChannel", lastChannel);
        output.putInt("Bridges", bridges);
    }
}
