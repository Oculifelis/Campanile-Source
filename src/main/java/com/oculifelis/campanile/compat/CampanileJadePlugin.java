package com.oculifelis.campanile.compat;

import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.block.BellHolder;
import com.oculifelis.campanile.block.BelfryChimeBlock;
import com.oculifelis.campanile.block.BelfryChimeBlockEntity;
import com.oculifelis.campanile.block.TuningAnvilBlock;
import com.oculifelis.campanile.block.TuningAnvilBlockEntity;
import com.oculifelis.campanile.item.HandbellItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Shows what sits on the Tuning Anvil or hangs in a Belfry Chime, with its voices, notes and stage. */
@WailaPlugin
public class CampanileJadePlugin implements IWailaPlugin {
    private static final Identifier BELLS = Campanile.id("bells");
    private static final String KEY = "CPLines";

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(Data.INSTANCE, TuningAnvilBlockEntity.class);
        registration.registerBlockDataProvider(Data.INSTANCE, BelfryChimeBlockEntity.class);
        registration.registerBlockDataProvider(Data.INSTANCE, com.oculifelis.campanile.block.TasselLoomBlockEntity.class);
        registration.registerBlockDataProvider(Data.INSTANCE, com.oculifelis.campanile.block.DoorChimeBlockEntity.class);
        registration.registerBlockDataProvider(Data.INSTANCE, com.oculifelis.campanile.block.CarillonFrameBlockEntity.class);
        registration.registerBlockDataProvider(Data.INSTANCE, com.oculifelis.campanile.block.IronKnellBlockEntity.class);
        registration.registerBlockDataProvider(Data.INSTANCE, com.oculifelis.campanile.block.StormBellBlockEntity.class);
        registration.registerBlockDataProvider(Data.INSTANCE, com.oculifelis.campanile.block.DinnerBellBlockEntity.class);
        registration.registerBlockDataProvider(Data.INSTANCE, com.oculifelis.campanile.block.CastingCrucibleBlockEntity.class);
        registration.registerBlockDataProvider(Data.INSTANCE, com.oculifelis.campanile.block.EchoKeystoneBlockEntity.class);
        registration.registerBlockDataProvider(Data.INSTANCE, com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity.class);
        for (Class<? extends net.minecraft.world.level.block.entity.BlockEntity> c : HOLDER_ENTITIES) {
            registration.registerBlockDataProvider(Data.INSTANCE, c);
        }
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Provider.INSTANCE, TuningAnvilBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, BelfryChimeBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, com.oculifelis.campanile.block.TasselLoomBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, com.oculifelis.campanile.block.DoorChimeBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, com.oculifelis.campanile.block.CarillonFrameBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, com.oculifelis.campanile.block.IronKnellBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, com.oculifelis.campanile.block.StormBellBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, com.oculifelis.campanile.block.DinnerBellBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, com.oculifelis.campanile.block.CastingCrucibleBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, com.oculifelis.campanile.block.EchoKeystoneBlock.class);
        registration.registerBlockComponent(Provider.INSTANCE, com.oculifelis.campanile.block.GrandBelfryCrownBlock.class);
        for (Class<? extends net.minecraft.world.level.block.Block> c : HOLDER_BLOCKS) {
            registration.registerBlockComponent(Provider.INSTANCE, c);
        }
        registration.registerBlockComponent(Rope.INSTANCE, com.oculifelis.campanile.block.BelfryRopeBlock.class);
        registration.registerBlockComponent(Post.INSTANCE, com.oculifelis.campanile.block.PasturePostBlock.class);
        registration.registerBlockComponent(Board.INSTANCE, com.oculifelis.campanile.block.ResonanceSoundboardBlock.class);
        registration.registerEntityComponent(Collar.INSTANCE, net.minecraft.world.entity.Mob.class);
    }

    /** Names a Shepherd's Collar on an animal and its call range. */
    public enum Collar implements snownee.jade.api.IEntityComponentProvider {
        INSTANCE;
        private static final Identifier UID = Campanile.id("collar");

        @Override
        public void appendTooltip(ITooltip tooltip, snownee.jade.api.EntityAccessor accessor, IPluginConfig config) {
            if (com.oculifelis.campanile.bell.ShepherdCollar.collared(accessor.getEntity())) {
                tooltip.add(Component.translatable("jade.campanile.collared", String.format("%.0f",
                        com.oculifelis.campanile.bell.ShepherdCollar.get().callRangeMultiplier())));
            }
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }

    /** Shows how far a Pasture Post gathers collared herds from. */
    public enum Post implements IBlockComponentProvider {
        INSTANCE;
        private static final Identifier UID = Campanile.id("pasture_post");

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            tooltip.add(Component.translatable("jade.campanile.muster", String.format("%.0f",
                    com.oculifelis.campanile.bell.ShepherdCollar.get().musterRadius())));
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }

    /** Names a soundboard's facing, the bell it backs and the cone it gives. */
    public enum Board implements IBlockComponentProvider {
        INSTANCE;
        private static final Identifier UID = Campanile.id("soundboard");

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            net.minecraft.core.Direction facing = accessor.getBlockState()
                    .getValue(com.oculifelis.campanile.block.ResonanceSoundboardBlock.FACING);
            tooltip.add(Component.translatable("jade.campanile.soundboard.facing",
                    Component.translatable("jade.campanile.direction." + facing.getSerializedName())));
            net.minecraft.core.BlockPos bell = accessor.getPosition().relative(facing);
            com.oculifelis.campanile.bell.Soundboard rule = com.oculifelis.campanile.bell.Soundboard.get();
            if (accessor.getPosition().equals(com.oculifelis.campanile.bell.Soundboard.board(accessor.getLevel(), bell))) {
                tooltip.add(Component.translatable("jade.campanile.soundboard.bell",
                        accessor.getLevel().getBlockState(bell).getBlock().getName()));
                tooltip.add(Component.translatable("jade.campanile.soundboard.reach",
                        String.format("%.2f", rule.forwardMult()), String.format("%.0f", rule.coneAngle())));
            } else {
                tooltip.add(Component.translatable("jade.campanile.soundboard.none"));
            }
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }

    /** Walks a pull line on the client and names the bell it reaches. */
    public enum Rope implements IBlockComponentProvider {
        INSTANCE;
        private static final Identifier UID = Campanile.id("rope");

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            com.oculifelis.campanile.block.RopeLine.Trace t =
                    com.oculifelis.campanile.block.RopeLine.trace(accessor.getLevel(), accessor.getPosition());
            if (t.bell() == null) {
                tooltip.add(Component.translatable("jade.campanile.rope.unattached"));
            } else {
                tooltip.add(Component.translatable("jade.campanile.rope.linked",
                        accessor.getLevel().getBlockState(t.bell()).getBlock().getName(), t.length()));
            }
            if (t.locked()) {
                tooltip.add(Component.translatable("jade.campanile.rope.tied_off"));
            }
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }

    /** Block entities that implement {@link BellHolder}. */
    private static final List<Class<? extends net.minecraft.world.level.block.entity.BlockEntity>> HOLDER_ENTITIES =
            List.of(com.oculifelis.campanile.block.mount.BellMountBlockEntity.class);
    /** Their blocks. */
    private static final List<Class<? extends net.minecraft.world.level.block.Block>> HOLDER_BLOCKS =
            List.of(com.oculifelis.campanile.block.mount.BellMountBlock.class);

    private static List<Component> lines(ItemStack stack) {
        List<Component> out = new ArrayList<>();
        if (stack.isEmpty()) {
            return out;
        }
        out.add(stack.getHoverName());
        com.oculifelis.campanile.bell.HearthRule hearth = com.oculifelis.campanile.bell.HearthRule.of(stack);
        if (hearth != null) {
            out.add(Component.translatable("jade.campanile.hearth", (int) hearth.range(stack)));
        } else {
            HandbellItem.tuningLine(stack, out::add);
        }
        HandbellItem.clapperLine(stack, out::add);
        return out;
    }

    public enum Data implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            ItemStack stack = ItemStack.EMPTY;
            if (accessor.getBlockEntity() instanceof TuningAnvilBlockEntity anvil) {
                stack = anvil.held();
            } else if (accessor.getBlockEntity() instanceof BelfryChimeBlockEntity chime) {
                stack = chime.bell();
            } else if (accessor.getBlockEntity() instanceof BellHolder holder) {
                stack = holder.heldBell();
            }
            ListTag list = new ListTag();
            if (accessor.getBlockEntity() instanceof com.oculifelis.campanile.block.TasselLoomBlockEntity loom
                    && !loom.tassel().isEmpty()) {
                list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, HandbellItem.tasselLine(
                        com.oculifelis.campanile.bell.ChordDrones.fromStack(loom.tassel()))));
            }
            for (Component line : lines(stack)) {
                list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, line));
            }
            if (accessor.getBlockEntity() instanceof TuningAnvilBlockEntity anvil && anvil.mendReady()) {
                list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC,
                        Component.translatable("jade.campanile.mend_ready")));
            }
            if (accessor.getBlockEntity() instanceof TuningAnvilBlockEntity anvil
                    && anvil.isGuided(accessor.getLevel().getGameTime())
                    && anvil.held().get(com.oculifelis.campanile.CampanileRegistry.TUNING.get()) instanceof
                    com.oculifelis.campanile.bell.BellTune t && !t.voices().isEmpty()) {
                list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, Component.translatable(
                        "jade.campanile.guided").append(" ").append(TuningAnvilBlock.offsetsLine(t))));
            }
            if (accessor.getBlockEntity() instanceof TuningAnvilBlockEntity anvil && accessor.getPlayer() != null
                    && (accessor.getPlayer().getMainHandItem().is(com.oculifelis.campanile.CampanileRegistry.MASTERS_HAMMER.get())
                    || accessor.getPlayer().getOffhandItem().is(com.oculifelis.campanile.CampanileRegistry.MASTERS_HAMMER.get()))
                    && anvil.held().get(com.oculifelis.campanile.CampanileRegistry.TUNING.get()) instanceof
                    com.oculifelis.campanile.bell.BellTune mt && !mt.voices().isEmpty()) {
                list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, TuningAnvilBlock.centsLine(mt)));
                list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, Component.translatable(
                        TuningAnvilBlock.saveLeft(anvil.held()) ? "jade.campanile.masters_hammer.save_ready"
                                : "jade.campanile.masters_hammer.save_used")));
            }
            com.oculifelis.campanile.bell.Tidebell tide = com.oculifelis.campanile.bell.Tidebell.of(stack);
            if (tide != null && accessor.getBlockEntity() instanceof BellHolder) {
                com.oculifelis.campanile.bell.Tidebell.Reach r = tide.reach(accessor.getLevel());
                list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC,
                        Component.translatable("jade.campanile.tide", String.format("%.1f", r.radius()),
                                String.format("%.2f", r.knockback()))));
            }
            if (accessor.getBlockEntity() instanceof BellHolder holder) {
                holder.extraLines(line -> list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, line)));
            }
            if (accessor.getBlockEntity() instanceof BelfryChimeBlockEntity chime && !chime.cap().isEmpty()) {
                list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC,
                        Component.translatable("jade.campanile.warding")));
            }
            if (accessor.getBlockEntity() instanceof BelfryChimeBlockEntity chime && chime.waxed()) {
                list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC,
                        Component.translatable("jade.campanile.waxed")));
            }
            if (accessor.getBlockEntity() instanceof com.oculifelis.campanile.block.DoorChimeBlockEntity door) {
                door.lines(line -> list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, line)));
            }
            if (accessor.getBlockEntity() instanceof com.oculifelis.campanile.block.CarillonFrameBlockEntity frame) {
                frame.lines(line -> list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, line)));
            }
            if (accessor.getBlockEntity() instanceof com.oculifelis.campanile.block.StormBellBlockEntity storm) {
                storm.lines(line -> list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, line)));
            }
            if (accessor.getBlockEntity() instanceof com.oculifelis.campanile.block.IronKnellBlockEntity knell) {
                knell.lines(line -> list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, line)));
            }
            if (accessor.getBlockEntity() instanceof com.oculifelis.campanile.block.CastingCrucibleBlockEntity crucible) {
                crucible.lines(line -> list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, line)));
            }
            if (accessor.getBlockEntity() instanceof com.oculifelis.campanile.block.EchoKeystoneBlockEntity key) {
                key.lines(line -> list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, line)));
            }
            if (accessor.getBlockEntity() instanceof com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity crown) {
                crown.lines(line -> list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, line)));
            }
            if (accessor.getBlockEntity() instanceof com.oculifelis.campanile.block.DinnerBellBlockEntity dinner) {
                dinner.lines(line -> list.add(accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, line)));
            }
            data.put(KEY, list);
        }

        @Override
        public Identifier getUid() {
            return BELLS;
        }
    }

    public enum Provider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            Tag raw = accessor.getServerData().get(KEY);
            if (raw instanceof ListTag list) {
                for (Tag tag : list) {
                    accessor.decodeFromNbt(ComponentSerialization.STREAM_CODEC, tag).ifPresent(tooltip::add);
                }
            }
        }

        @Override
        public Identifier getUid() {
            return BELLS;
        }
    }
}
