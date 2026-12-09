package com.oculifelis.campanile.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * An iron tie-down set beside a pull line. Using it ties the line off or frees it again; a tied line rings nothing,
 * whether pulled by hand or worked by redstone.
 */
public class RopeCleatBlock extends Block {
    public static final MapCodec<RopeCleatBlock> CODEC = simpleCodec(RopeCleatBlock::new);
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LOCKED = BooleanProperty.create("locked");
    private static final VoxelShape NORTH = Block.box(4.0D, 5.0D, 13.0D, 12.0D, 11.0D, 16.0D);
    private static final VoxelShape SOUTH = Block.box(4.0D, 5.0D, 0.0D, 12.0D, 11.0D, 3.0D);
    private static final VoxelShape WEST = Block.box(13.0D, 5.0D, 4.0D, 16.0D, 11.0D, 12.0D);
    private static final VoxelShape EAST = Block.box(0.0D, 5.0D, 4.0D, 3.0D, 11.0D, 12.0D);

    public RopeCleatBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LOCKED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LOCKED);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction face = ctx.getClickedFace();
        Direction facing = face.getAxis().isHorizontal() ? face : ctx.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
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
            toggle(level, pos, state);
            player.sendOverlayMessage(Component.translatable(state.getValue(LOCKED)
                    ? "message.campanile.rope.untied" : "message.campanile.rope.tied"));
        }
        return InteractionResult.SUCCESS;
    }

    /** Ties or frees the cleat; also used by tests. */
    public static void toggle(Level level, BlockPos pos, BlockState state) {
        boolean locked = !state.getValue(LOCKED);
        level.setBlock(pos, state.setValue(LOCKED, locked), Block.UPDATE_ALL);
        level.playSound(null, pos, locked ? SoundEvents.CHAIN_PLACE : SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS,
                0.7F, 1.2F);
    }
}
