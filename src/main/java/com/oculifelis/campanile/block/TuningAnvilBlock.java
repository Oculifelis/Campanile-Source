package com.oculifelis.campanile.block;

import com.mojang.serialization.MapCodec;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.BellTune;
import com.oculifelis.campanile.item.HandbellItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
 * A bell or accessory goes on top. A reagent sets its tuning (sneak to start over), a second or third reagent adds chord
 * voices, and the tuning hammer moves one note per strike: the base for the hum, the waist for the tierce, the top for
 * the nominal (sneak to strike down). An empty hand takes the item back. Comparators read 5 per true note.
 */
public class TuningAnvilBlock extends BaseEntityBlock {
    public static final MapCodec<TuningAnvilBlock> CODEC = simpleCodec(TuningAnvilBlock::new);
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(2.0D, 0.0D, 2.0D, 14.0D, 4.0D, 14.0D),
            Block.box(4.0D, 4.0D, 4.0D, 12.0D, 9.0D, 12.0D), Block.box(1.0D, 9.0D, 3.0D, 15.0D, 14.0D, 13.0D));

    public TuningAnvilBlock(BlockBehaviour.Properties properties) {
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
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getClockWise());
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TuningAnvilBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TuningAnvilBlockEntity be) || stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        com.oculifelis.campanile.bell.BrazingRule brazing = com.oculifelis.campanile.bell.BrazingRule.get();
        if (brazing.flux().test(stack) || brazing.solder().test(stack)) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            if (!be.load(stack)) {
                return InteractionResult.TRY_WITH_EMPTY_HAND;
            }
            stack.consume(1, player);
            level.playSound(null, pos, CampanileRegistry.TUNE.get(), SoundSource.BLOCKS, 0.6F, 0.6F);
            if (be.mendReady()) {
                player.sendOverlayMessage(Component.translatable("message.campanile.mend_ready"));
            }
            return InteractionResult.SUCCESS;
        }
        if (be.held().isEmpty()) {
            if (!stack.is(CampanileRegistry.TUNABLE)) {
                return InteractionResult.TRY_WITH_EMPTY_HAND;
            }
            if (!level.isClientSide()) {
                be.setHeld(stack.consumeAndReturn(1, player));
            }
            return InteractionResult.SUCCESS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (stack.is(CampanileRegistry.MASTERS_HAMMER.get())) {
            return masterStrike(be, stack, level, pos, player, hand, hit);
        }
        if (stack.is(CampanileRegistry.TUNING_HAMMER.get())) {
            return strike(be, stack, level, pos, player, hand, hit);
        }
        if (stack.is(CampanileRegistry.PITCH_PIPE.get())) {
            Component read = guide(be, level);
            if (read == null) {
                return InteractionResult.TRY_WITH_EMPTY_HAND;
            }
            com.oculifelis.campanile.item.PitchPipeItem.blow(level, player, stack);
            Component room = com.oculifelis.campanile.bell.PitchPipe.larariumLine(level, pos);
            player.sendOverlayMessage(room == null ? read : read.copy().append(" · ").append(room));
            return InteractionResult.SUCCESS;
        }
        boolean glass = com.oculifelis.campanile.bell.GlassHarmonica.of(be.held()) != null;
        if (glass && com.oculifelis.campanile.bell.ClapperRule.forStack(stack) != null) {
            player.sendOverlayMessage(Component.translatable("message.campanile.harmonica.no_clapper"));
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (glass) {
            net.minecraft.resources.Identifier want = com.oculifelis.campanile.bell.Tunings.byReagent(stack);
            if (want != null && !com.oculifelis.campanile.bell.GlassHarmonica.accepts(want)) {
                player.sendOverlayMessage(Component.translatable("message.campanile.harmonica.element_only"));
                return InteractionResult.TRY_WITH_EMPTY_HAND;
            }
        }
        if (com.oculifelis.campanile.bell.ClapperRule.forStack(stack) != null) {
            ItemStack old = be.fitClapper(stack);
            if (old == null) {
                return InteractionResult.TRY_WITH_EMPTY_HAND;
            }
            stack.consume(1, player);
            if (!old.isEmpty() && !player.addItem(old)) {
                player.drop(old, false);
            }
            level.playSound(null, pos, CampanileRegistry.TUNE.get(), SoundSource.BLOCKS, 1.0F, 0.8F);
            player.sendOverlayMessage(Component.translatable("message.campanile.clapper", stack.getHoverName()));
            return InteractionResult.SUCCESS;
        }
        if (stack.is(CampanileRegistry.SILK_TASSEL.get())) {
            ItemStack old = be.fitTassel(stack);
            if (old == null) {
                return InteractionResult.TRY_WITH_EMPTY_HAND;
            }
            stack.consume(1, player);
            if (!old.isEmpty() && !player.addItem(old)) {
                player.drop(old, false);
            }
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            player.sendOverlayMessage(Component.translatable("message.campanile.tassel"));
            return InteractionResult.SUCCESS;
        }
        if (stack.getItem() instanceof net.minecraft.world.item.ShearsItem) {
            ItemStack cut = be.cutTassel();
            if (cut == null) {
                return InteractionResult.TRY_WITH_EMPTY_HAND;
            }
            stack.hurtAndBreak(1, player, hand);
            if (!player.addItem(cut)) {
                player.drop(cut, false);
            }
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.8F, 1.2F);
            return InteractionResult.SUCCESS;
        }
        TuningAnvilBlockEntity.Tuned set = be.tune(stack, player.isShiftKeyDown());
        if (set == null) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        stack.consume(1, player);
        level.playSound(null, pos, CampanileRegistry.TUNE.get(), SoundSource.BLOCKS, 1.0F, set.chord() ? 1.2F : 1.0F);
        player.sendOverlayMessage(Component.translatable(set.chord() ? "message.campanile.chord"
                : "message.campanile.tuned", HandbellItem.targetName(set.id())));
        return InteractionResult.SUCCESS;
    }

    /** Which partial a hit height picks: the base is the hum, the waist the tierce, the top the nominal. */
    public static int partialAt(double y) {
        if (y < 0.28D) {
            return BellTune.HUM;
        }
        return y < 0.56D ? BellTune.TIERCE : BellTune.NOMINAL;
    }

    /**
     * A Pitch Pipe read of the held bell: opens the guided window and returns the offsets line, or null when the anvil
     * holds nothing tuned.
     */
    @Nullable
    public static Component guide(TuningAnvilBlockEntity be, Level level) {
        BellTune t = be.held().isEmpty() ? null : be.held().get(CampanileRegistry.TUNING.get());
        if (t == null || t.voices().isEmpty()) {
            return null;
        }
        be.guide(level.getGameTime(), com.oculifelis.campanile.bell.PitchPipe.get().guidedTicks());
        return offsetsLine(t);
    }

    /** "Hum -2 · Tierce 0 · Nominal -1", then the partial the next safe strike should raise. */
    public static Component offsetsLine(BellTune t) {
        int[] o = com.oculifelis.campanile.bell.PitchPipe.offsets(t);
        int next = com.oculifelis.campanile.bell.PitchPipe.nextSafe(t);
        Component nextPart = next < 0 ? Component.translatable("message.campanile.pitch_pipe.all_true")
                : Component.translatable("message.campanile.pitch_pipe.next",
                        Component.translatable("partial.campanile." + BellTune.PARTIALS[next]));
        return Component.translatable("message.campanile.pitch_pipe.offsets", signed(o[0]), signed(o[1]),
                signed(o[2]), nextPart);
    }

    private static String signed(int v) {
        return v > 0 ? "+" + v : Integer.toString(v);
    }

    /** "Hum -24¢ · Tierce 0¢ · Nominal -12¢", then the partial the next safe strike should raise. */
    public static Component centsLine(BellTune t) {
        com.oculifelis.campanile.bell.MastersHammer rule = com.oculifelis.campanile.bell.MastersHammer.get();
        int[] o = com.oculifelis.campanile.bell.PitchPipe.offsets(t);
        int next = com.oculifelis.campanile.bell.PitchPipe.nextSafe(t);
        Component nextPart = next < 0 ? Component.translatable("message.campanile.pitch_pipe.all_true")
                : Component.translatable("message.campanile.pitch_pipe.next",
                        Component.translatable("partial.campanile." + BellTune.PARTIALS[next]));
        return Component.translatable("message.campanile.masters_hammer.cents", signed(rule.cents(o[0])),
                signed(rule.cents(o[1])), signed(rule.cents(o[2])), nextPart);
    }

    /** Whether the held bell still has a Master's Hammer crack save left. */
    public static boolean saveLeft(ItemStack bell) {
        return bell.getOrDefault(CampanileRegistry.MASTER_SAVES.get(), 0)
                < com.oculifelis.campanile.bell.MastersHammer.get().maxSaves();
    }

    /** A brazed bell, which the Master's Hammer will not strike unless the table allows it. */
    public static boolean masterRefuses(ItemStack bell) {
        return !com.oculifelis.campanile.bell.MastersHammer.get().allowBrazedRetune()
                && com.oculifelis.campanile.bell.BrazingRule.brazed(bell);
    }

    private static void creditTuning(TuningAnvilBlockEntity be, Level level, BlockPos pos, Player player) {
        if (!(player instanceof net.minecraft.server.level.ServerPlayer smith) || !(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        BellTune tune = be.held().get(CampanileRegistry.TUNING.get());
        if (tune == null || tune.voices().isEmpty() || be.signal() != 15) return;
        var id = com.fundamentum.port.FId.of("campanile", "bell_tuned");
        com.fundamentum.link.Signals.post(com.fundamentum.link.Signal.of(id, server, pos).by(smith)
                .with("cents", 0).with("master_saves", be.held().getOrDefault(CampanileRegistry.MASTER_SAVES.get(), 0)));
    }

    private static InteractionResult masterStrike(TuningAnvilBlockEntity be, ItemStack hammer, Level level,
                                                  BlockPos pos, Player player, InteractionHand hand,
                                                  BlockHitResult hit) {
        com.oculifelis.campanile.bell.MastersHammer rule = com.oculifelis.campanile.bell.MastersHammer.get();
        if (be.mend()) {
            hammer.hurtAndBreak(com.oculifelis.campanile.bell.BrazingRule.get().hammerCost(), player, hand);
            level.playSound(null, pos, CampanileRegistry.TUNE.get(), SoundSource.BLOCKS, 1.0F, 0.55F);
            player.sendOverlayMessage(Component.translatable("message.campanile.mended"));
            return InteractionResult.SUCCESS;
        }
        if (masterRefuses(be.held())) {
            player.sendOverlayMessage(Component.translatable("message.campanile.masters_hammer.brazed"));
            return InteractionResult.SUCCESS;
        }
        int partial = partialAt(hit.getLocation().y - pos.getY());
        TuningAnvilBlockEntity.Strike r = be.masterStrike(partial, player.isShiftKeyDown() ? -1 : 1, rule.maxSaves());
        if (r == TuningAnvilBlockEntity.Strike.TRUE) creditTuning(be, level, pos, player);
        if (r == TuningAnvilBlockEntity.Strike.NONE) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (r == TuningAnvilBlockEntity.Strike.GLASS) {
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1.0F, 1.8F);
            player.sendOverlayMessage(Component.translatable("message.campanile.harmonica.no_hammer"));
            return InteractionResult.SUCCESS;
        }
        Component part = Component.translatable("partial.campanile." + BellTune.PARTIALS[partial]);
        if (r == TuningAnvilBlockEntity.Strike.MASTER_SAVED) {
            hammer.hurtAndBreak(rule.costSave(), player, hand);
            level.playSound(null, pos, CampanileRegistry.TUNE.get(), SoundSource.BLOCKS, 0.7F, 0.4F);
            player.sendOverlayMessage(Component.translatable("message.campanile.masters_hammer.saved", part));
            return InteractionResult.SUCCESS;
        }
        if (r == TuningAnvilBlockEntity.Strike.SAVED) {
            hammer.hurtAndBreak(rule.costStandard(), player, hand);
            level.playSound(null, pos, CampanileRegistry.TUNE.get(), SoundSource.BLOCKS, 0.5F, 0.5F);
            player.sendOverlayMessage(Component.translatable("message.campanile.pitch_pipe.saved", part));
            return InteractionResult.SUCCESS;
        }
        hammer.hurtAndBreak(rule.costStandard(), player, hand);
        level.playSound(null, pos, CampanileRegistry.TUNE.get(), SoundSource.BLOCKS, 0.8F, 0.8F + 0.2F * partial);
        BellTune t = be.held().isEmpty() ? null : be.held().get(CampanileRegistry.TUNING.get());
        if (r == TuningAnvilBlockEntity.Strike.CRACKED || r == TuningAnvilBlockEntity.Strike.BROKE || t == null) {
            player.sendOverlayMessage(Component.translatable(r == TuningAnvilBlockEntity.Strike.BROKE
                    ? "message.campanile.broke" : "message.campanile.cracked", part,
                    t == null ? 0 : t.note(partial), t == null ? 0 : t.target(partial)));
        } else {
            player.sendOverlayMessage(centsLine(t));
        }
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult strike(TuningAnvilBlockEntity be, ItemStack hammer, Level level, BlockPos pos,
                                            Player player, InteractionHand hand, BlockHitResult hit) {
        if (be.mend()) {
            hammer.hurtAndBreak(com.oculifelis.campanile.bell.BrazingRule.get().hammerCost(), player, hand);
            level.playSound(null, pos, CampanileRegistry.TUNE.get(), SoundSource.BLOCKS, 1.0F, 0.55F);
            player.sendOverlayMessage(Component.translatable("message.campanile.mended"));
            return InteractionResult.SUCCESS;
        }
        int partial = partialAt(hit.getLocation().y - pos.getY());
        TuningAnvilBlockEntity.Strike r = be.strike(partial, player.isShiftKeyDown() ? -1 : 1);
        if (r == TuningAnvilBlockEntity.Strike.TRUE) creditTuning(be, level, pos, player);
        if (r == TuningAnvilBlockEntity.Strike.NONE) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (r == TuningAnvilBlockEntity.Strike.GLASS) {
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1.0F, 1.8F);
            player.sendOverlayMessage(Component.translatable("message.campanile.harmonica.no_hammer"));
            return InteractionResult.SUCCESS;
        }
        if (r == TuningAnvilBlockEntity.Strike.SAVED) {
            hammer.hurtAndBreak(1, player, hand);
            level.playSound(null, pos, CampanileRegistry.TUNE.get(), SoundSource.BLOCKS, 0.5F, 0.5F);
            player.sendOverlayMessage(Component.translatable("message.campanile.pitch_pipe.saved",
                    Component.translatable("partial.campanile." + BellTune.PARTIALS[partial])));
            return InteractionResult.SUCCESS;
        }
        hammer.hurtAndBreak(1, player, hand);
        level.playSound(null, pos, CampanileRegistry.TUNE.get(), SoundSource.BLOCKS, 0.8F, 0.8F + 0.2F * partial);
        Component part = Component.translatable("partial.campanile." + BellTune.PARTIALS[partial]);
        String key = switch (r) {
            case CRACKED -> "message.campanile.cracked";
            case BROKE -> "message.campanile.broke";
            case TRUE -> "message.campanile.note_true";
            default -> "message.campanile.note";
        };
        BellTune t = be.held().get(CampanileRegistry.TUNING.get());
        int note = t == null ? 0 : t.note(partial);
        int target = t == null ? 0 : t.target(partial);
        player.sendOverlayMessage(Component.translatable(key, part, note, target));
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof TuningAnvilBlockEntity be ? be.signal() : 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TuningAnvilBlockEntity be) || be.held().isEmpty()) {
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
