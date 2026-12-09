package com.oculifelis.campanile.block;

import com.mojang.serialization.MapCodec;
import com.oculifelis.campanile.bell.ShepherdCollar;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A fence post with a copper cap that marks a field point. Using a calling bell on it binds the bell: collared animals
 * that hear that bell walk to the post instead of the ringer while they are within the muster radius.
 */
public class PasturePostBlock extends Block {
    public static final MapCodec<PasturePostBlock> CODEC = simpleCodec(PasturePostBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(Block.box(6.0D, 0.0D, 6.0D, 10.0D, 14.0D, 10.0D),
            Block.box(5.0D, 14.0D, 5.0D, 11.0D, 16.0D, 11.0D));

    public PasturePostBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!ShepherdCollar.calls(stack)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level instanceof ServerLevel server && ShepherdCollar.bind(stack, server, pos)) {
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.6F, 1.4F);
            player.sendOverlayMessage(Component.translatable("message.campanile.post.bound",
                    pos.getX(), pos.getY(), pos.getZ()));
        }
        return InteractionResult.SUCCESS;
    }
}
