package com.oculifelis.campanile.block;

import com.mojang.serialization.MapCodec;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.BellTune;
import com.oculifelis.campanile.bell.ChordDrones;
import com.oculifelis.campanile.item.HandbellItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A tabletop spindle. A Silk Tassel goes on the spindle; a dye colours it and a reagent from the chord drones table
 * steeps a drone into it. A handbell used on the loom shows its chord voices and tassel. An empty hand takes the tassel.
 */
public class TasselLoomBlock extends BaseEntityBlock {
    public static final MapCodec<TasselLoomBlock> CODEC = simpleCodec(TasselLoomBlock::new);
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1.0D, 0.0D, 3.0D, 15.0D, 3.0D, 13.0D),
            Block.box(2.0D, 3.0D, 7.0D, 4.0D, 12.0D, 9.0D), Block.box(12.0D, 3.0D, 7.0D, 14.0D, 12.0D, 9.0D),
            Block.box(4.0D, 9.0D, 7.5D, 12.0D, 11.0D, 8.5D));

    public TasselLoomBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TasselLoomBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** What a held stack does on the loom; also used by tests. */
    public enum Use { NONE, PLACED, DYED, STEEPED, SHOWN }

    public static Use use(TasselLoomBlockEntity be, ItemStack stack, @Nullable Player player) {
        ItemStack t = be.tassel();
        if (stack.is(CampanileRegistry.HANDBELLS)) {
            if (player != null) {
                player.sendOverlayMessage(voicing(stack));
            }
            return Use.SHOWN;
        }
        if (t.isEmpty()) {
            if (!stack.is(CampanileRegistry.SILK_TASSEL.get())) {
                return Use.NONE;
            }
            be.setTassel(stack.consumeAndReturn(1, player));
            return Use.PLACED;
        }
        DyeColor c = stack.getItem() instanceof DyeItem ? stack.get(DataComponents.DYE) : null;
        if (c != null) {
            t.set(DataComponents.DYED_COLOR, new DyedItemColor(c.getTextureDiffuseColor() & 0xFFFFFF));
            stack.consume(1, player);
            be.changed();
            return Use.DYED;
        }
        if (!t.has(CampanileRegistry.DRONE.get())) {
            ChordDrones.Drone d = ChordDrones.get().droneFor(stack);
            if (d != null) {
                t.set(CampanileRegistry.DRONE.get(), d);
                stack.consume(1, player);
                be.changed();
                return Use.STEEPED;
            }
        }
        return Use.NONE;
    }

    /** The bell's chord voices and its tassel on one line. */
    public static Component voicing(ItemStack bell) {
        BellTune tune = bell.get(CampanileRegistry.TUNING.get());
        MutableComponent line = Component.empty();
        if (tune == null || tune.voices().isEmpty()) {
            line.append(Component.translatable("tooltip.campanile.untuned"));
        } else {
            for (int i = 0; i < tune.voices().size(); i++) {
                if (i > 0) {
                    line.append(" + ");
                }
                line.append(HandbellItem.targetName(tune.voices().get(i)));
            }
        }
        ChordDrones.Tassel tassel = ChordDrones.of(bell);
        if (tassel != null) {
            line.append(", ").append(HandbellItem.tasselLine(tassel));
        }
        return line;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TasselLoomBlockEntity be) || stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        Use r = use(be, stack, player);
        if (r == Use.NONE) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (r != Use.SHOWN) {
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, r == Use.STEEPED ? 1.3F : 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TasselLoomBlockEntity be) || be.tassel().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack out = be.take();
            if (!player.addItem(out)) {
                player.drop(out, false);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
