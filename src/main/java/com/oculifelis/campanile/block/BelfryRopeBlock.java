package com.oculifelis.campanile.block;

import com.mojang.serialization.MapCodec;
import com.oculifelis.campanile.bell.BelfryRopes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A segment of pull line. A hanging rope holds on under a bell block, a Guide Pulley or another hanging rope; a
 * level run holds on to a pulley or a rope of the same run. Using any segment pulls the line and rings the bell at
 * its far end. Players climb hanging rope like a ladder. Mobs walking into it never pull it.
 */
public class BelfryRopeBlock extends Block {
    public static final MapCodec<BelfryRopeBlock> CODEC = simpleCodec(BelfryRopeBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    private static final VoxelShape Y = Block.box(7.0D, 0.0D, 7.0D, 9.0D, 16.0D, 9.0D);
    private static final VoxelShape X = Block.box(0.0D, 7.0D, 7.0D, 16.0D, 9.0D, 9.0D);
    private static final VoxelShape Z = Block.box(7.0D, 7.0D, 0.0D, 9.0D, 9.0D, 16.0D);

    public BelfryRopeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> X;
            case Z -> Z;
            default -> Y;
        };
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = defaultBlockState().setValue(AXIS, ctx.getClickedFace().getAxis());
        return s.canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? s : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction.Axis axis = state.getValue(AXIS);
        if (axis == Direction.Axis.Y) {
            BlockState above = level.getBlockState(pos.above());
            return above.is(BelfryRopes.get().targets()) || RopeLine.isPulley(above)
                    || RopeLine.isRope(above) && above.getValue(AXIS) == Direction.Axis.Y;
        }
        for (Direction d : new Direction[] {Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE),
                Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE)}) {
            BlockState s = level.getBlockState(pos.relative(d));
            if (RopeLine.isPulley(s) || RopeLine.isRope(s) && s.getValue(AXIS) == axis) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction dir, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        if (dir.getAxis() == state.getValue(AXIS) && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, dir, neighbourPos, neighbourState, random);
    }

    /** Rope used on a hanging rope pays out one more segment at the bottom of that drop. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(asItem())) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (state.getValue(AXIS) != Direction.Axis.Y) {
            return InteractionResult.PASS;
        }
        BlockPos bottom = pos;
        for (int i = 0; i < BelfryRopes.get().maxLength(); i++) {
            BlockState below = level.getBlockState(bottom.below());
            if (!RopeLine.isRope(below) || below.getValue(AXIS) != Direction.Axis.Y) {
                break;
            }
            bottom = bottom.below();
        }
        BlockPos at = bottom.below();
        if (!level.getBlockState(at).canBeReplaced() || level.isOutsideBuildHeight(at)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlock(at, defaultBlockState(), Block.UPDATE_ALL);
            level.playSound(null, at, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            RopeLine.pull(server, pos, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        RopeLine.arrive(level, pos);
    }
}
