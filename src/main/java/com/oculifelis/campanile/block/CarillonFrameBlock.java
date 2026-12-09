package com.oculifelis.campanile.block;

import com.mojang.serialization.MapCodec;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.Carillon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * An open timber rack for up to four handbells. Rising pulses ring them in turn (Sequential) or the signal strength
 * picks one (Analog Select); a Tuning Hammer switches the mode. A comparator reads the slot that rang last.
 */
public class CarillonFrameBlock extends BaseEntityBlock {
    public static final MapCodec<CarillonFrameBlock> CODEC = simpleCodec(CarillonFrameBlock::new);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final BooleanProperty ANALOG = BooleanProperty.create("analog");
    public static final IntegerProperty BELLS = IntegerProperty.create("bells", 0, 4);
    public static final TagKey<Item> HANDBELLS = TagKey.create(Registries.ITEM,
            com.oculifelis.campanile.Campanile.id("handbells"));
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 2, 16), Block.box(0, 14, 0, 16, 16, 16),
            Block.box(0, 2, 0, 2, 14, 2), Block.box(14, 2, 0, 16, 14, 2), Block.box(0, 2, 14, 2, 14, 16),
            Block.box(14, 2, 14, 16, 14, 16), Block.box(3, 5, 3, 13, 13, 13));

    public CarillonFrameBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false).setValue(ANALOG, false).setValue(BELLS, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED, ANALOG, BELLS);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CarillonFrameBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CarillonFrameBlockEntity be)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (stack.getItem() instanceof com.oculifelis.campanile.item.TuningHammerItem) {
            if (!level.isClientSide()) {
                be.toggleMode();
                level.setBlock(pos, state.setValue(ANALOG, be.analog()), Block.UPDATE_ALL);
                player.sendOverlayMessage(Component.translatable("message.campanile.carillon.mode",
                        Component.translatable(be.analog() ? "jade.campanile.carillon.analog"
                                : "jade.campanile.carillon.sequential")));
                level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.6F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        if (!stack.is(HANDBELLS) || be.count() >= Carillon.get().maxBells()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide() && be.insert(stack.copyWithCount(1))) {
            stack.consume(1, player);
            level.setBlock(pos, state.setValue(BELLS, be.count()), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.6F, 1.3F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CarillonFrameBlockEntity be) || be.count() == 0) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            if (player.isShiftKeyDown()) {
                ItemStack out = be.takeLast();
                if (!player.addItem(out)) {
                    player.drop(out, false);
                }
                level.setBlock(pos, state.setValue(BELLS, be.count()), Block.UPDATE_ALL);
            } else {
                be.step(server, server.getGameTime());
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                   @Nullable Orientation orientation, boolean movedByPiston) {
        if (!(level instanceof ServerLevel server) || !(level.getBlockEntity(pos) instanceof CarillonFrameBlockEntity be)) {
            return;
        }
        int power = level.getBestNeighborSignal(pos);
        be.signal(server, power, server.getGameTime());
        if ((power > 0) != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, power > 0), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof CarillonFrameBlockEntity be ? Carillon.comparatorFor(be.active()) : 0;
    }
}
