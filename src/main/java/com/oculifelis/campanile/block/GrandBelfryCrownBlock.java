package com.oculifelis.campanile.block;

import com.mojang.serialization.MapCodec;
import com.oculifelis.campanile.CampanileRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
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
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Week 26: the Grand Belfry Crown. A tool carrying a marked bell links it to the next free channel; an analog
 * redstone signal rings the matching channel; Sneak-use with an empty hand clears every link.
 */
public class GrandBelfryCrownBlock extends BaseEntityBlock {
    public static final MapCodec<GrandBelfryCrownBlock> CODEC = simpleCodec(GrandBelfryCrownBlock::new);
    private static final VoxelShape SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D);

    public GrandBelfryCrownBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GrandBelfryCrownBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                            BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, CampanileRegistry.GRAND_BELFRY_CROWN_BE.get(),
                GrandBelfryCrownBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        GlobalPos mark = stack.get(CampanileRegistry.BELFRY_LINK.get());
        if (mark == null || !(level.getBlockEntity(pos) instanceof GrandBelfryCrownBlockEntity be)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level instanceof ServerLevel server) {
            int[] ch = {-1};
            GrandBelfryCrownBlockEntity.LinkResult r = !mark.dimension().equals(server.dimension())
                    ? GrandBelfryCrownBlockEntity.LinkResult.TOO_FAR : be.addLink(server, mark.pos(), ch);
            if (r == GrandBelfryCrownBlockEntity.LinkResult.LINKED) {
                stack.remove(CampanileRegistry.BELFRY_LINK.get());
                server.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.6F,
                        1.0F + 0.15F * ch[0]);
                player.sendOverlayMessage(Component.translatable("message.campanile.belfry.linked", ch[0] + 1));
            } else {
                player.sendOverlayMessage(Component.translatable("message.campanile.belfry."
                        + r.name().toLowerCase(java.util.Locale.ROOT)));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof GrandBelfryCrownBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            if (player.isShiftKeyDown()) {
                be.clearLinks();
                server.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 0.6F, 1.2F);
                player.sendOverlayMessage(Component.translatable("message.campanile.belfry.cleared"));
            } else {
                player.sendOverlayMessage(Component.translatable("jade.campanile.belfry.channels", be.linkedCount(),
                        com.oculifelis.campanile.bell.GrandBelfry.get().channels()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                   @Nullable Orientation orientation, boolean movedByPiston) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof GrandBelfryCrownBlockEntity be) {
            be.signal(server, level.getBestNeighborSignal(pos));
        }
    }
}
