package com.oculifelis.campanile.bell;

import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.api.ShatterToneEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Week 17: a bell fitted with a crystal harvesting clapper shatters mature crystals around it into their pickaxe drops.
 * Budding amethyst and growing buds are never touched.
 */
public final class ShatterTone {
    public static final TagKey<Block> HARVESTABLES = TagKey.create(Registries.BLOCK, Campanile.id("resonant_harvestables"));
    /** Most blocks one ring shatters. */
    public static final int CAP = 16;

    /** Runs the harvest for one ring of {@code stack}; returns the blocks shattered. */
    public static int harvest(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, ItemStack stack) {
        ClapperRule rule = ClapperRule.of(stack);
        if (rule == null || rule.harvestRadius() <= 0) {
            return 0;
        }
        int r = rule.harvestRadius();
        double r2 = (double) r * r;
        BlockPos c = BlockPos.containing(center);
        Ring.Cone cone = Ring.cone();
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            Vec3 at = Vec3.atCenterOf(p);
            if (at.distanceToSqr(center) > r2 || (cone != null && !cone.contains(center, at))) {
                continue;
            }
            if (harvestable(level.getBlockState(p))) {
                found.add(p.immutable());
            }
        }
        found.sort(Comparator.comparingDouble(p -> Vec3.atCenterOf(p).distanceToSqr(center)));
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        int n = 0;
        for (BlockPos p : found) {
            if (n >= CAP) {
                break;
            }
            BlockState state = level.getBlockState(p);
            if (ringer instanceof Player player
                    && NeoForge.EVENT_BUS.post(new BreakBlockEvent(level, p, state, player)).isCanceled()) {
                continue;
            }
            Block.dropResources(state, level, p, level.getBlockEntity(p), ringer, tool);
            level.levelEvent(2001, p, Block.getId(state));
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            n++;
        }
        NeoForge.EVENT_BUS.post(new ShatterToneEvent(level, center, r, ringer, rule.basinPureBonus()));
        SeriesLinks.shatter(level, center, r, ringer, stack);
        return n;
    }

    /** In the tag, and never a budding block or a growing bud. */
    public static boolean harvestable(BlockState state) {
        return state.is(HARVESTABLES) && !state.is(Blocks.BUDDING_AMETHYST) && !state.is(Blocks.SMALL_AMETHYST_BUD)
                && !state.is(Blocks.MEDIUM_AMETHYST_BUD) && !state.is(Blocks.LARGE_AMETHYST_BUD);
    }

    private ShatterTone() {
    }
}
