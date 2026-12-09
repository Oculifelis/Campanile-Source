package com.oculifelis.campanile.block.mount;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A block that holds one bell from its mount rule's tag. An empty hand rings it with the bell's full tuning, sneaking
 * with an empty hand takes the bell back, and a rising redstone edge rings it no faster than the rule allows. The Oak
 * Yoke hangs on a wall or under a ceiling; the Iron Bell Stand sits on the floor.
 */
public class BellMountBlock extends BaseEntityBlock {
    public static final MapCodec<BellMountBlock> CODEC = simpleCodec(p -> new BellMountBlock(p, false));
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
    public static final BooleanProperty HAS_BELL = BooleanProperty.create("has_bell");
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape FLOOR = Block.box(3.0D, 0.0D, 3.0D, 13.0D, 15.0D, 13.0D);
    private static final VoxelShape CEILING = Block.box(3.0D, 4.0D, 3.0D, 13.0D, 16.0D, 13.0D);
    private static final VoxelShape[] WALL = {
            Block.box(3.0D, 4.0D, 6.0D, 13.0D, 15.0D, 16.0D), Block.box(0.0D, 4.0D, 3.0D, 10.0D, 15.0D, 13.0D),
            Block.box(3.0D, 4.0D, 0.0D, 13.0D, 15.0D, 10.0D), Block.box(6.0D, 4.0D, 3.0D, 16.0D, 15.0D, 13.0D)};

    private final boolean wall;

    public BellMountBlock(BlockBehaviour.Properties properties, boolean wall) {
        super(properties);
        this.wall = wall;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HANGING, false)
                .setValue(HAS_BELL, false).setValue(POWERED, false));
    }

    public boolean wallMount() {
        return wall;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HANGING, HAS_BELL, POWERED);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BellMountBlockEntity(pos, state);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState base = defaultBlockState();
        if (!wall) {
            BlockState s = base.setValue(FACING, ctx.getHorizontalDirection().getOpposite());
            return s.canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? s : null;
        }
        for (Direction dir : ctx.getNearestLookingDirections()) {
            BlockState s;
            if (dir == Direction.UP) {
                s = base.setValue(HANGING, true).setValue(FACING, ctx.getHorizontalDirection().getOpposite());
            } else if (dir.getAxis().isHorizontal()) {
                s = base.setValue(FACING, dir.getOpposite());
            } else {
                continue;
            }
            if (s.canSurvive(ctx.getLevel(), ctx.getClickedPos())) {
                return s;
            }
        }
        return null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!wall) {
            return Block.canSupportCenter(level, pos.below(), Direction.UP);
        }
        if (state.getValue(HANGING)) {
            return Block.canSupportCenter(level, pos.above(), Direction.DOWN);
        }
        Direction back = state.getValue(FACING).getOpposite();
        BlockPos behind = pos.relative(back);
        return level.getBlockState(behind).isFaceSturdy(level, behind, back.getOpposite());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction dir, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        if (!state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, dir, neighbourPos, neighbourState, random);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!wall) {
            return FLOOR;
        }
        if (state.getValue(HANGING)) {
            return CEILING;
        }
        return WALL[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(HAS_BELL) || !stack.is(MountRule.of(this).acceptsTag())) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof BellMountBlockEntity be) {
            be.setBell(stack.consumeAndReturn(1, player));
            level.setBlock(pos, state.setValue(HAS_BELL, true), Block.UPDATE_ALL);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!state.getValue(HAS_BELL)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof BellMountBlockEntity be) {
            if (player.isShiftKeyDown()) {
                ItemStack out = be.takeBell();
                if (!player.addItem(out)) {
                    player.drop(out, false);
                }
                level.setBlock(pos, state.setValue(HAS_BELL, false), Block.UPDATE_ALL);
            } else {
                be.handRing(server, player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                   @Nullable Orientation orientation, boolean movedByPiston) {
        boolean signal = level.hasNeighborSignal(pos);
        if (signal == state.getValue(POWERED)) {
            return;
        }
        level.setBlock(pos, state.setValue(POWERED, signal), Block.UPDATE_CLIENTS);
        if (signal && level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof BellMountBlockEntity be) {
            be.redstoneRing(server);
        }
    }
}
