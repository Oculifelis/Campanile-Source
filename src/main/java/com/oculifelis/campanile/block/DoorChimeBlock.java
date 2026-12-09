package com.oculifelis.campanile.block;

import com.mojang.serialization.MapCodec;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.DoorChimes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A small brass shop bell hung under a doorway header or on the front of a lintel. It rings when something its filter
 * allows walks into the doorway below it, then sends a short redstone pulse into the block that holds it.
 */
public class DoorChimeBlock extends BaseEntityBlock {
    public static final MapCodec<DoorChimeBlock> CODEC = simpleCodec(DoorChimeBlock::new);
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final EnumProperty<Filter> FILTER = EnumProperty.create("filter", Filter.class);

    private static final VoxelShape HANGING_SHAPE = Block.box(5.0D, 6.0D, 5.0D, 11.0D, 16.0D, 11.0D);
    private static final VoxelShape NORTH = Block.box(5.0D, 6.0D, 10.0D, 11.0D, 16.0D, 16.0D);
    private static final VoxelShape SOUTH = Block.box(5.0D, 6.0D, 0.0D, 11.0D, 16.0D, 6.0D);
    private static final VoxelShape WEST = Block.box(10.0D, 6.0D, 5.0D, 16.0D, 16.0D, 11.0D);
    private static final VoxelShape EAST = Block.box(0.0D, 6.0D, 5.0D, 6.0D, 16.0D, 11.0D);

    /** Who sets the chime off. */
    public enum Filter implements StringRepresentable {
        ALL("all"), PLAYERS("players"), HOSTILES("hostiles"), NON_PLAYERS("non_players");
        private final String name;

        Filter(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public Filter next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public boolean matches(Entity e) {
            if (!(e instanceof LivingEntity living) || !living.isAlive() || e.isSpectator()) {
                return false;
            }
            return switch (this) {
                case ALL -> true;
                case PLAYERS -> e instanceof Player;
                case HOSTILES -> e instanceof Enemy;
                case NON_PLAYERS -> !(e instanceof Player);
            };
        }
    }

    public DoorChimeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HANGING, true)
                .setValue(POWERED, false).setValue(FILTER, Filter.ALL));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HANGING, POWERED, FILTER);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DoorChimeBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, CampanileRegistry.DOOR_CHIME_BE.get(), DoorChimeBlockEntity::serverTick);
    }

    /** The block holding the chime. */
    public static BlockPos support(BlockState state, BlockPos pos) {
        return state.getValue(HANGING) ? pos.above() : pos.relative(state.getValue(FACING).getOpposite());
    }

    /** The side of the support the chime sits against, as seen from the support. */
    private static Direction outward(BlockState state) {
        return state.getValue(HANGING) ? Direction.DOWN : state.getValue(FACING);
    }

    /** True when the chime hangs on a lintel from the mounts tag rather than plain stone or timber. */
    public static boolean onLintel(LevelReader level, BlockState state, BlockPos pos) {
        return level.getBlockState(support(state, pos)).is(DoorChimes.MOUNTS);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction face = ctx.getClickedFace();
        BlockState base = defaultBlockState();
        if (face.getAxis().isHorizontal()) {
            BlockState wall = base.setValue(HANGING, false).setValue(FACING, face);
            if (wall.canSurvive(ctx.getLevel(), ctx.getClickedPos())) {
                return wall;
            }
        }
        BlockState hung = base.setValue(HANGING, true).setValue(FACING, ctx.getHorizontalDirection());
        return hung.canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? hung : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos at = support(state, pos);
        BlockState held = level.getBlockState(at);
        if (held.is(DoorChimes.MOUNTS)) {
            return true;
        }
        return state.getValue(HANGING) ? Block.canSupportCenter(level, at, Direction.DOWN)
                : held.isFaceSturdy(level, at, state.getValue(FACING));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction dir, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        if (neighbourPos.equals(support(state, pos)) && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, dir, neighbourPos, neighbourState, random);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(HANGING)) {
            return HANGING_SHAPE;
        }
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!level.isClientSide()) {
            Filter next = state.getValue(FILTER).next();
            level.setBlock(pos, state.setValue(FILTER, next), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.5F, 1.4F);
            player.sendOverlayMessage(Component.translatable("message.campanile.door_chime.filter",
                    Component.translatable("jade.campanile.door_chime.filter." + next.getSerializedName())));
        }
        return InteractionResult.SUCCESS;
    }

    /** Lights the pulse and wakes the support and its neighbours. */
    static void pulse(ServerLevel level, BlockPos pos, BlockState state, DoorChimes table) {
        BlockState lit = state.setValue(POWERED, true);
        com.oculifelis.campanile.bell.SeriesLinks.chime(level, pos);
        level.setBlock(pos, lit, Block.UPDATE_ALL);
        updateSupport(level, pos, lit);
        level.scheduleTick(pos, lit.getBlock(), table.pulseTicks());
    }

    private static void updateSupport(Level level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        level.updateNeighborsAt(pos, block);
        level.updateNeighborsAt(support(state, pos), block);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED)) {
            BlockState off = state.setValue(POWERED, false);
            level.setBlock(pos, off, Block.UPDATE_ALL);
            updateSupport(level, pos, off);
        }
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWERED) ? DoorChimes.get().power() : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWERED) && direction == outward(state) ? DoorChimes.get().power() : 0;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        if (!moved && state.getValue(POWERED)) {
            updateSupport(level, pos, state);
        }
    }
}
