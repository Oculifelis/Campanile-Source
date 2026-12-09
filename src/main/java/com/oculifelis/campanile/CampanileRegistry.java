package com.oculifelis.campanile;

import com.fundamentum.guide.book.GuideBooks;
import com.fundamentum.port.FId;
import com.oculifelis.campanile.effect.DiscordEffect;
import com.oculifelis.campanile.bell.BellTune;
import com.oculifelis.campanile.block.BelfryChimeBlock;
import com.oculifelis.campanile.block.BelfryChimeBlockEntity;
import com.oculifelis.campanile.block.TuningAnvilBlock;
import com.oculifelis.campanile.block.TuningAnvilBlockEntity;
import com.oculifelis.campanile.block.mount.BellMountBlock;
import com.oculifelis.campanile.block.mount.BellMountBlockEntity;
import com.oculifelis.campanile.item.BellAccessoryItem;
import com.oculifelis.campanile.item.HandbellItem;
import com.oculifelis.campanile.item.TuningHammerItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.core.component.DataComponentType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

public final class CampanileRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Campanile.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Campanile.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Campanile.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Campanile.MOD_ID);
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Campanile.MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Campanile.MOD_ID);
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Campanile.MOD_ID);

    /** Items that fit on the Tuning Anvil. */
    public static final TagKey<Item> TUNABLE = TagKey.create(Registries.ITEM, Campanile.id("tunable"));
    public static final TagKey<Item> HANDBELLS = TagKey.create(Registries.ITEM, Campanile.id("handbells"));
    public static final TagKey<Item> WARDING_CAPS =TagKey.create(Registries.ITEM, Campanile.id("warding_caps"));

    /** The tuning a bell or accessory carries: its voices, its three notes and how far it is rung in. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BellTune>> TUNING =
            COMPONENTS.registerComponentType("tuning",
                    b -> b.persistent(BellTune.CODEC).networkSynchronized(BellTune.STREAM_CODEC));

    /** The clapper fitted to a bell at the Tuning Anvil (an item id from the clappers table). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Identifier>> CLAPPER =
            COMPONENTS.registerComponentType("clapper",
                    b -> b.persistent(Identifier.CODEC).networkSynchronized(Identifier.STREAM_CODEC));

    /** How many rings of a Hearthbell have called a pet: its ringing-in count. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CALLS =
            COMPONENTS.registerComponentType("calls",
                    b -> b.persistent(com.mojang.serialization.Codec.INT)
                            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));

    // week 13: carillon frame
    public static final DeferredBlock<com.oculifelis.campanile.block.CarillonFrameBlock> CARILLON_FRAME =
            BLOCKS.registerBlock("carillon_frame", com.oculifelis.campanile.block.CarillonFrameBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD)
                            .noOcclusion());
    public static final DeferredItem<?> CARILLON_FRAME_ITEM = ITEMS.registerSimpleBlockItem(CARILLON_FRAME);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.oculifelis.campanile.block.CarillonFrameBlockEntity>> CARILLON_FRAME_BE =
            BLOCK_ENTITIES.register("carillon_frame", () -> new BlockEntityType<>(
                    com.oculifelis.campanile.block.CarillonFrameBlockEntity::new, CARILLON_FRAME.get()));
    // week 14: mourning toll
    public static final DeferredBlock<com.oculifelis.campanile.block.IronKnellBlock> IRON_KNELL =
            BLOCKS.registerBlock("iron_knell", com.oculifelis.campanile.block.IronKnellBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.5F).sound(SoundType.ANVIL)
                            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredItem<?> IRON_KNELL_ITEM = ITEMS.registerSimpleBlockItem(IRON_KNELL);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.oculifelis.campanile.block.IronKnellBlockEntity>> IRON_KNELL_BE =
            BLOCK_ENTITIES.register("iron_knell", () -> new BlockEntityType<>(
                    com.oculifelis.campanile.block.IronKnellBlockEntity::new, IRON_KNELL.get()));
    // week 23: storm bell
    public static final DeferredBlock<com.oculifelis.campanile.block.StormBellBlock> STORM_BELL =
            BLOCKS.registerBlock("storm_bell", com.oculifelis.campanile.block.StormBellBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(4.0F).sound(SoundType.COPPER)
                            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredItem<?> STORM_BELL_ITEM = ITEMS.registerSimpleBlockItem(STORM_BELL);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.oculifelis.campanile.block.StormBellBlockEntity>> STORM_BELL_BE =
            BLOCK_ENTITIES.register("storm_bell", () -> new BlockEntityType<>(
                    com.oculifelis.campanile.block.StormBellBlockEntity::new, STORM_BELL.get()));
    // week 15: dinner bell
    public static final DeferredBlock<com.oculifelis.campanile.block.DinnerBellBlock> DINNER_BELL =
            BLOCKS.registerBlock("dinner_bell", com.oculifelis.campanile.block.DinnerBellBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F).sound(SoundType.LANTERN)
                            .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredItem<?> DINNER_BELL_ITEM = ITEMS.registerSimpleBlockItem(DINNER_BELL);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.oculifelis.campanile.block.DinnerBellBlockEntity>> DINNER_BELL_BE =
            BLOCK_ENTITIES.register("dinner_bell", () -> new BlockEntityType<>(
                    com.oculifelis.campanile.block.DinnerBellBlockEntity::new, DINNER_BELL.get()));
    // week 16: resonance cushion
    public static final DeferredBlock<com.oculifelis.campanile.block.ResonanceSoundboardBlock> RESONANCE_SOUNDBOARD =
            BLOCKS.registerBlock("resonance_soundboard", com.oculifelis.campanile.block.ResonanceSoundboardBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD)
                            .noOcclusion());
    public static final DeferredItem<?> RESONANCE_SOUNDBOARD_ITEM = ITEMS.registerSimpleBlockItem(RESONANCE_SOUNDBOARD);
    public static final DeferredBlock<com.oculifelis.campanile.block.AcousticWedgesBlock> ACOUSTIC_WEDGES =
            BLOCKS.registerBlock("acoustic_wedges", com.oculifelis.campanile.block.AcousticWedgesBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(1.0F).sound(SoundType.WOOL)
                            .noOcclusion());
    public static final DeferredItem<?> ACOUSTIC_WEDGES_ITEM = ITEMS.registerSimpleBlockItem(ACOUSTIC_WEDGES);
    // week 18: bell foundry mold
    public static final DeferredItem<Item> CLAY_MOLD_BLANK = ITEMS.registerItem("clay_mold_blank", Item::new, p -> p.stacksTo(16));
    public static final DeferredItem<Item> MOLD_FLARED = ITEMS.registerItem("mold_flared", Item::new, p -> p.stacksTo(16));
    public static final DeferredItem<Item> MOLD_BEEHIVE = ITEMS.registerItem("mold_beehive", Item::new, p -> p.stacksTo(16));
    public static final DeferredItem<Item> MOLD_PAGODA = ITEMS.registerItem("mold_pagoda", Item::new, p -> p.stacksTo(16));
    public static final DeferredBlock<com.oculifelis.campanile.block.CastingCrucibleBlock> CASTING_CRUCIBLE =
            BLOCKS.registerBlock("casting_crucible", com.oculifelis.campanile.block.CastingCrucibleBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.0F, 6.0F)
                            .sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredItem<?> CASTING_CRUCIBLE_ITEM = ITEMS.registerSimpleBlockItem(CASTING_CRUCIBLE);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.oculifelis.campanile.block.CastingCrucibleBlockEntity>> CASTING_CRUCIBLE_BE =
            BLOCK_ENTITIES.register("casting_crucible", () -> new BlockEntityType<>(
                    com.oculifelis.campanile.block.CastingCrucibleBlockEntity::new, CASTING_CRUCIBLE.get()));
    // week 19: echo chamber
    public static final DeferredBlock<net.minecraft.world.level.block.Block> ECHO_VAULT_BRICK = BLOCKS.registerBlock("echo_vault_brick", net.minecraft.world.level.block.Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(2.5F, 6.0F)
                    .sound(SoundType.CALCITE).requiresCorrectToolForDrops());
    public static final DeferredItem<?> ECHO_VAULT_BRICK_ITEM = ITEMS.registerSimpleBlockItem(ECHO_VAULT_BRICK);
    public static final DeferredBlock<com.oculifelis.campanile.block.EchoKeystoneBlock> ECHO_KEYSTONE =
            BLOCKS.registerBlock("echo_keystone", com.oculifelis.campanile.block.EchoKeystoneBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(2.5F, 6.0F)
                            .sound(SoundType.CALCITE).requiresCorrectToolForDrops());
    public static final DeferredItem<?> ECHO_KEYSTONE_ITEM = ITEMS.registerSimpleBlockItem(ECHO_KEYSTONE);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.oculifelis.campanile.block.EchoKeystoneBlockEntity>> ECHO_KEYSTONE_BE =
            BLOCK_ENTITIES.register("echo_keystone", () -> new BlockEntityType<>(
                    com.oculifelis.campanile.block.EchoKeystoneBlockEntity::new, ECHO_KEYSTONE.get()));
    // week 20: swaying censer bell
    public static final DeferredItem<com.oculifelis.campanile.item.CenserBellItem> CENSER_BELL = ITEMS.registerItem(
            "censer_bell", com.oculifelis.campanile.item.CenserBellItem::new,
            p -> p.durability(192).repairable(ItemTags.create(Identifier.fromNamespaceAndPath("c", "ingots/copper"))));
    // week 22: spirit bell
    public static final DeferredItem<HandbellItem> HOLLOW_CAST_BELL = ITEMS.registerItem("hollow_cast_bell",
            HandbellItem::new, p -> p.stacksTo(1));
    // week 21: wool muffler
    public static final DeferredItem<com.oculifelis.campanile.item.WoolMufflerItem> WOOL_MUFFLER = ITEMS.registerItem(
            "wool_muffler", com.oculifelis.campanile.item.WoolMufflerItem::new, p -> p.stacksTo(16));
    /** The Wool Muffler wrapped onto a worn bell. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.oculifelis.campanile.bell.Muffler.State>> MUFFLER =
            COMPONENTS.registerComponentType("muffler_state",
                    b -> b.persistent(com.oculifelis.campanile.bell.Muffler.State.CODEC)
                            .networkSynchronized(com.oculifelis.campanile.bell.Muffler.State.STREAM_CODEC));
    /** The bell profile a handbell was cast in at the Casting Crucible. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Identifier>> BELL_PROFILE =
            COMPONENTS.registerComponentType("bell_profile",
                    b -> b.persistent(Identifier.CODEC).networkSynchronized(Identifier.STREAM_CODEC));
    /** Rings a bell starts with when its first tuning is set, from a Votum blessing at the Casting Crucible. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RUNG_HEAD =
            COMPONENTS.registerComponentType("rung_head",
                    b -> b.persistent(com.mojang.serialization.Codec.INT)
                            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));
    /** A bell whose casting cracked from an over-strike on the Tuning Anvil. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> CRACKED =
            COMPONENTS.registerComponentType("cracked",
                    b -> b.persistent(com.mojang.serialization.Codec.BOOL)
                            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.BOOL));
    /** How many over-strikes a Master's Hammer has already caught on this bell. Kept on the bell, not the hammer. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> MASTER_SAVES =
            COMPONENTS.registerComponentType("master_saves",
                    b -> b.persistent(com.mojang.serialization.Codec.INT)
                            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));
    /** A cracked bell mended with flux and solder: a permanent seam. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> BRAZED =
            COMPONENTS.registerComponentType("brazed",
                    b -> b.persistent(com.mojang.serialization.Codec.BOOL)
                            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.BOOL));
    /** A Glass Harmonica blown from Perigee's brine-etched glass. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> LUNAR_BLOWN =
            COMPONENTS.registerComponentType("lunar_blown",
                    b -> b.persistent(com.mojang.serialization.Codec.BOOL)
                            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.BOOL));

    /** The drone voice steeped into a Silk Tassel. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.oculifelis.campanile.bell.ChordDrones.Drone>> DRONE =
            COMPONENTS.registerComponentType("drone_element",
                    b -> b.persistent(com.oculifelis.campanile.bell.ChordDrones.Drone.CODEC)
                            .networkSynchronized(com.oculifelis.campanile.bell.ChordDrones.Drone.STREAM_CODEC));
    /** The Silk Tassel tied under a bell. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.oculifelis.campanile.bell.ChordDrones.Tassel>> TASSEL =
            COMPONENTS.registerComponentType("tassel",
                    b -> b.persistent(com.oculifelis.campanile.bell.ChordDrones.Tassel.CODEC)
                            .networkSynchronized(com.oculifelis.campanile.bell.ChordDrones.Tassel.STREAM_CODEC));

    public static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Campanile.MOD_ID);
    public static final DeferredHolder<net.minecraft.world.item.crafting.RecipeSerializer<?>,
            net.minecraft.world.item.crafting.RecipeSerializer<com.oculifelis.campanile.recipe.TasselSteepingRecipe>>
            TASSEL_STEEPING = RECIPE_SERIALIZERS.register("tassel_steeping",
                    () -> com.oculifelis.campanile.recipe.TasselSteepingRecipe.SERIALIZER);
    public static final DeferredHolder<net.minecraft.world.item.crafting.RecipeSerializer<?>,
            net.minecraft.world.item.crafting.RecipeSerializer<com.oculifelis.campanile.recipe.HarmonicaRepairRecipe>>
            HARMONICA_REPAIR = RECIPE_SERIALIZERS.register("harmonica_repair",
                    () -> com.oculifelis.campanile.recipe.HarmonicaRepairRecipe.SERIALIZER);
    public static final DeferredHolder<net.minecraft.world.item.crafting.RecipeSerializer<?>,
            net.minecraft.world.item.crafting.RecipeSerializer<com.oculifelis.campanile.recipe.MufflerRecipe>>
            ATTACH_MUFFLER = RECIPE_SERIALIZERS.register("attach_muffler",
                    () -> com.oculifelis.campanile.recipe.MufflerRecipe.ATTACH_SERIALIZER);
    public static final DeferredHolder<net.minecraft.world.item.crafting.RecipeSerializer<?>,
            net.minecraft.world.item.crafting.RecipeSerializer<com.oculifelis.campanile.recipe.MufflerRecipe>>
            DETACH_MUFFLER = RECIPE_SERIALIZERS.register("detach_muffler",
                    () -> com.oculifelis.campanile.recipe.MufflerRecipe.DETACH_SERIALIZER);

    public static final List<String> METALS =List.of("copper", "iron", "gold", "amethyst", "prismarine");

    public static final DeferredHolder<SoundEvent, SoundEvent> RING_COPPER = sound("bell.copper");
    public static final DeferredHolder<SoundEvent, SoundEvent> RING_IRON = sound("bell.iron");
    public static final DeferredHolder<SoundEvent, SoundEvent> RING_GOLD = sound("bell.gold");
    public static final DeferredHolder<SoundEvent, SoundEvent> RING_AMETHYST = sound("bell.amethyst");
    public static final DeferredHolder<SoundEvent, SoundEvent> RING_PRISMARINE = sound("bell.prismarine");
    public static final DeferredHolder<SoundEvent, SoundEvent> RING_SMALL = sound("bell.small");
    public static final DeferredHolder<SoundEvent, SoundEvent> TUNE = sound("block.tuning_anvil.tune");

    public static final DeferredBlock<TuningAnvilBlock> TUNING_ANVIL = BLOCKS.registerBlock("tuning_anvil",
            TuningAnvilBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(5.0F, 1200.0F).sound(SoundType.ANVIL).requiresCorrectToolForDrops().noOcclusion()
                    .pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<BelfryChimeBlock> BELFRY_CHIME = BLOCKS.registerBlock("belfry_chime",
            BelfryChimeBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(1.5F).sound(SoundType.LANTERN).noOcclusion().pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<BellMountBlock> OAK_YOKE = BLOCKS.registerBlock("oak_yoke",
            p -> new BellMountBlock(p, true), () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(2.0F).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<BellMountBlock> IRON_BELL_STAND = BLOCKS.registerBlock("iron_bell_stand",
            p -> new BellMountBlock(p, false), () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(3.5F).sound(SoundType.LANTERN).requiresCorrectToolForDrops().noOcclusion()
                    .pushReaction(PushReaction.DESTROY));

    public static final DeferredItem<?> TUNING_ANVIL_ITEM = ITEMS.registerSimpleBlockItem(TUNING_ANVIL);
    public static final DeferredItem<?> BELFRY_CHIME_ITEM = ITEMS.registerSimpleBlockItem(BELFRY_CHIME);
    public static final DeferredItem<?> OAK_YOKE_ITEM = ITEMS.registerSimpleBlockItem(OAK_YOKE);
    public static final DeferredItem<?> IRON_BELL_STAND_ITEM = ITEMS.registerSimpleBlockItem(IRON_BELL_STAND);

    public static final DeferredItem<HandbellItem> COPPER_HANDBELL = handbell("copper", 128, Rarity.COMMON,
            ItemTags.create(Identifier.fromNamespaceAndPath("c", "ingots/copper")));
    public static final DeferredItem<HandbellItem> IRON_HANDBELL = handbell("iron", 250, Rarity.COMMON,
            ItemTags.create(Identifier.fromNamespaceAndPath("c", "ingots/iron")));
    public static final DeferredItem<HandbellItem> GOLD_HANDBELL = handbell("gold", 64, Rarity.COMMON,
            ItemTags.create(Identifier.fromNamespaceAndPath("c", "ingots/gold")));
    public static final DeferredItem<HandbellItem> AMETHYST_HANDBELL = handbell("amethyst", 200, Rarity.UNCOMMON,
            ItemTags.create(Identifier.fromNamespaceAndPath("c", "gems/amethyst")));
    public static final DeferredItem<HandbellItem> PRISMARINE_HANDBELL = handbell("prismarine", 300, Rarity.UNCOMMON,
            ItemTags.create(Identifier.fromNamespaceAndPath("c", "gems/prismarine")));

    public static final DeferredItem<BellAccessoryItem> CHIME_PIN = ITEMS.registerItem("chime_pin",
            BellAccessoryItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<BellAccessoryItem> BELL_ANKLET = ITEMS.registerItem("bell_anklet",
            BellAccessoryItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<TuningHammerItem> TUNING_HAMMER = ITEMS.registerItem("tuning_hammer",
            TuningHammerItem::new, p -> p.durability(160)
                    .repairable(ItemTags.create(Identifier.fromNamespaceAndPath("c", "ingots/iron"))));
    // week 24: Master's Hammer
    public static final DeferredItem<TuningHammerItem> MASTERS_HAMMER = ITEMS.registerItem("masters_hammer",
            TuningHammerItem::new, p -> p.durability(384)
                    .repairable(ItemTags.create(Identifier.fromNamespaceAndPath("c", "ingots/gold"))));
    // week 25: Processional Staff
    /** The two handbells on a Processional Staff, upper then lower. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.world.item.component.ItemContainerContents>> STAFF_BELLS =
            COMPONENTS.registerComponentType("staff_bells",
                    b -> b.persistent(net.minecraft.world.item.component.ItemContainerContents.CODEC)
                            .networkSynchronized(net.minecraft.world.item.component.ItemContainerContents.STREAM_CODEC));
    /** Each staff bell's ready time and the last bell rung, for the cadence. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.oculifelis.campanile.bell.ProcessionalStaff.Cadence>> STAFF_CADENCE =
            COMPONENTS.registerComponentType("staff_cadence",
                    b -> b.persistent(com.oculifelis.campanile.bell.ProcessionalStaff.Cadence.CODEC)
                            .networkSynchronized(com.oculifelis.campanile.bell.ProcessionalStaff.Cadence.STREAM_CODEC));
    public static final DeferredItem<com.oculifelis.campanile.item.ProcessionalStaffItem> PROCESSIONAL_STAFF =
            ITEMS.registerItem("processional_staff", com.oculifelis.campanile.item.ProcessionalStaffItem::new,
                    p -> p.stacksTo(1).attributes(net.minecraft.world.item.component.ItemAttributeModifiers.builder()
                            .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,
                                    new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                                            Item.BASE_ATTACK_DAMAGE_ID, 3.5D,
                                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
                                    net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                            .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED,
                                    new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                                            Item.BASE_ATTACK_SPEED_ID, -3.0D,
                                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
                                    net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                            .build()));
    // week 26: Grand Belfry Crown
    /** The bell block a Pitch Pipe or Master's Hammer has marked for a crown. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.GlobalPos>> BELFRY_LINK =
            COMPONENTS.registerComponentType("belfry_link",
                    b -> b.persistent(net.minecraft.core.GlobalPos.CODEC)
                            .networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC));
    public static final DeferredBlock<com.oculifelis.campanile.block.GrandBelfryCrownBlock> GRAND_BELFRY_CROWN =
            BLOCKS.registerBlock("grand_belfry_crown", com.oculifelis.campanile.block.GrandBelfryCrownBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(4.0F, 6.0F)
                            .sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredItem<?> GRAND_BELFRY_CROWN_ITEM = ITEMS.registerSimpleBlockItem(GRAND_BELFRY_CROWN);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity>> GRAND_BELFRY_CROWN_BE =
            BLOCK_ENTITIES.register("grand_belfry_crown", () -> new BlockEntityType<>(
                    com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity::new, GRAND_BELFRY_CROWN.get()));

    // week 2: clappers
    public static final DeferredItem<Item> BONE_CLAPPER = ITEMS.registerItem("bone_clapper", Item::new, p -> p.stacksTo(16));
    public static final DeferredItem<Item> FELT_CLAPPER = ITEMS.registerItem("felt_clapper", Item::new, p -> p.stacksTo(16));
    public static final DeferredItem<Item> QUARTZ_CLAPPER = ITEMS.registerItem("quartz_clapper", Item::new, p -> p.stacksTo(16));
    /** Week 17: a clapper that shatters mature amethyst clusters around the bell. */
    public static final DeferredItem<Item> AMETHYST_STRIKER = ITEMS.registerItem("amethyst_striker", Item::new, p -> p.stacksTo(16));

    // week 3: hearth bell
    public static final DeferredItem<HandbellItem> HEARTH_BELL = ITEMS.registerItem("hearth_bell", HandbellItem::new,
            p -> p.stacksTo(1));
    public static final DeferredItem<Item> WAXED_CORD = ITEMS.registerItem("waxed_cord", Item::new, p -> p.stacksTo(64));
    public static final DeferredItem<Item> BRAZING_FLUX = ITEMS.registerItem("brazing_flux", Item::new,
            p -> p.stacksTo(32));
    public static final DeferredItem<Item> SOLDER_WIRE = ITEMS.registerItem("solder_wire", Item::new,
            p -> p.stacksTo(32));

    // week 5: chord ribbons
    public static final DeferredItem<Item> SILK_TASSEL = ITEMS.registerItem("silk_tassel",
            com.oculifelis.campanile.item.SilkTasselItem::new,
            p -> p.stacksTo(16));
    public static final DeferredBlock<com.oculifelis.campanile.block.TasselLoomBlock> TASSEL_LOOM =
            BLOCKS.registerBlock("tassel_loom", com.oculifelis.campanile.block.TasselLoomBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD)
                            .noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredItem<?> TASSEL_LOOM_ITEM = ITEMS.registerSimpleBlockItem(TASSEL_LOOM);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.oculifelis.campanile.block.TasselLoomBlockEntity>> TASSEL_LOOM_BE =
            BLOCK_ENTITIES.register("tassel_loom", () -> new BlockEntityType<>(
                    com.oculifelis.campanile.block.TasselLoomBlockEntity::new, TASSEL_LOOM.get()));

    // week 6: watchman's rattle
    public static final DeferredItem<Item> BRASS_CLACKER = ITEMS.registerItem("brass_clacker", Item::new,
            p -> p.stacksTo(16));
    public static final DeferredItem<Item> WATCHMANS_RATTLE = ITEMS.registerItem("watchmans_rattle", Item::new,
            p -> p.durability(256).repairable(ItemTags.create(Identifier.fromNamespaceAndPath("c", "ingots/copper"))));

    // week 7: glass harmonica
    public static final DeferredItem<com.oculifelis.campanile.item.GlassHarmonicaItem> GLASS_HARMONICA =
            ITEMS.registerItem("glass_harmonica", com.oculifelis.campanile.item.GlassHarmonicaItem::new,
                    p -> p.durability(96).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> WET_FINGER_CLOTH = ITEMS.registerItem("wet_finger_cloth", Item::new,
            p -> p.stacksTo(16));

    // week 8: belfry rope
    public static final DeferredBlock<com.oculifelis.campanile.block.BelfryRopeBlock> BELFRY_ROPE =
            BLOCKS.registerBlock("belfry_rope", com.oculifelis.campanile.block.BelfryRopeBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.5F).sound(SoundType.WOOL)
                            .noCollision().noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<com.oculifelis.campanile.block.GuidePulleyBlock> GUIDE_PULLEY =
            BLOCKS.registerBlock("guide_pulley", com.oculifelis.campanile.block.GuidePulleyBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.0F)
                            .sound(SoundType.COPPER).requiresCorrectToolForDrops());
    public static final DeferredBlock<com.oculifelis.campanile.block.RopeCleatBlock> ROPE_CLEAT =
            BLOCKS.registerBlock("rope_cleat", com.oculifelis.campanile.block.RopeCleatBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5F)
                            .sound(SoundType.CHAIN).requiresCorrectToolForDrops().noOcclusion()
                            .pushReaction(PushReaction.DESTROY));
    public static final DeferredItem<?> BELFRY_ROPE_ITEM = ITEMS.registerSimpleBlockItem(BELFRY_ROPE);
    public static final DeferredItem<?> GUIDE_PULLEY_ITEM = ITEMS.registerSimpleBlockItem(GUIDE_PULLEY);
    public static final DeferredItem<?> ROPE_CLEAT_ITEM = ITEMS.registerSimpleBlockItem(ROPE_CLEAT);

    // week 9: tidebell
    public static final DeferredItem<HandbellItem> TIDEBELL = ITEMS.registerItem("tidebell", HandbellItem::new,
            p -> p.durability(300).rarity(Rarity.UNCOMMON)
                    .repairable(ItemTags.create(Identifier.fromNamespaceAndPath("c", "gems/prismarine"))));

    // week 10: shepherd's collar
    public static final DeferredRegister<net.neoforged.neoforge.attachment.AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.ATTACHMENT_TYPES, Campanile.MOD_ID);
    /** A Shepherd's Collar on an animal: the game tick of its last jingle, 0 before the first. */
    public static final java.util.function.Supplier<net.neoforged.neoforge.attachment.AttachmentType<Long>> COLLAR =
            ATTACHMENTS.register("collar_data", () -> net.neoforged.neoforge.attachment.AttachmentType.builder(() -> -1L)
                    .serialize(com.mojang.serialization.Codec.LONG.fieldOf("last_alert"), v -> v >= 0L)
                    .sync(net.minecraft.network.codec.ByteBufCodecs.VAR_LONG)
                    .build());
    /** The game tick a wearer's censer bells last rang, -1 before the first. One per wearer, so two worn bells share it. */
    public static final java.util.function.Supplier<net.neoforged.neoforge.attachment.AttachmentType<Long>> LAST_CENSER_RING =
            ATTACHMENTS.register("last_censer_ring_tick", () -> net.neoforged.neoforge.attachment.AttachmentType.builder(() -> -1L)
                    .serialize(com.mojang.serialization.Codec.LONG.fieldOf("tick"), v -> v >= 0L)
                    .build());
    /** The Pasture Post a calling bell sends collared herds to. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.GlobalPos>> MUSTER_POST =
            COMPONENTS.registerComponentType("muster_post",
                    b -> b.persistent(net.minecraft.core.GlobalPos.CODEC)
                            .networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC));
    public static final DeferredItem<com.oculifelis.campanile.item.ShepherdsCollarItem> SHEPHERDS_COLLAR =
            ITEMS.registerItem("shepherds_collar", com.oculifelis.campanile.item.ShepherdsCollarItem::new,
                    p -> p.stacksTo(16));
    public static final DeferredBlock<com.oculifelis.campanile.block.PasturePostBlock> PASTURE_POST =
            BLOCKS.registerBlock("pasture_post", com.oculifelis.campanile.block.PasturePostBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD)
                            .noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredItem<?> PASTURE_POST_ITEM = ITEMS.registerSimpleBlockItem(PASTURE_POST);

    // week 11: shopkeeper's bell
    public static final DeferredBlock<com.oculifelis.campanile.block.DoorChimeBlock> DOOR_CHIME =
            BLOCKS.registerBlock("door_chime", com.oculifelis.campanile.block.DoorChimeBlock::new,
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(1.5F)
                            .sound(SoundType.LANTERN).requiresCorrectToolForDrops().noOcclusion()
                            .pushReaction(PushReaction.DESTROY));
    public static final DeferredItem<?> DOOR_CHIME_ITEM = ITEMS.registerSimpleBlockItem(DOOR_CHIME);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.oculifelis.campanile.block.DoorChimeBlockEntity>> DOOR_CHIME_BE =
            BLOCK_ENTITIES.register("door_chime", () -> new BlockEntityType<>(
                    com.oculifelis.campanile.block.DoorChimeBlockEntity::new, DOOR_CHIME.get()));

    // week 12: pitch pipes
    public static final DeferredItem<Item> REED_STRIP = ITEMS.registerItem("reed_strip", Item::new, p -> p.stacksTo(32));
    public static final DeferredItem<com.oculifelis.campanile.item.PitchPipeItem> PITCH_PIPE =
            ITEMS.registerItem("pitch_pipe", com.oculifelis.campanile.item.PitchPipeItem::new, p -> p.stacksTo(1));
    /** The semitone a Pitch Pipe is set to, 0 to 11. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> PIPE_NOTE =
            COMPONENTS.registerComponentType("pipe_note",
                    b -> b.persistent(com.mojang.serialization.Codec.intRange(0, 11))
                            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));

    /** Lowers every element resistance while it lasts. */
    public static final DeferredHolder<MobEffect, MobEffect> DISCORD = EFFECTS.register("discord", DiscordEffect::new);
    /** Stops the mob picking a target while it lasts. */
    public static final DeferredHolder<MobEffect, MobEffect> LULLED = EFFECTS.register("lulled",
            () -> new CampanileEffect(MobEffectCategory.NEUTRAL, 0xB9D7E8));
    /** The next meal eaten gives bonus saturation, then this ends. */
    public static final DeferredHolder<MobEffect, MobEffect> CALLED_TO_TABLE = EFFECTS.register("called_to_table",
            () -> new CampanileEffect(MobEffectCategory.BENEFICIAL, 0xE0A040));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TuningAnvilBlockEntity>> TUNING_ANVIL_BE =
            BLOCK_ENTITIES.register("tuning_anvil", () -> new BlockEntityType<>(TuningAnvilBlockEntity::new, TUNING_ANVIL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BelfryChimeBlockEntity>> BELFRY_CHIME_BE =
            BLOCK_ENTITIES.register("belfry_chime", () -> new BlockEntityType<>(BelfryChimeBlockEntity::new, BELFRY_CHIME.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BellMountBlockEntity>> BELL_MOUNT_BE =
            BLOCK_ENTITIES.register("bell_mount", () -> new BlockEntityType<>(BellMountBlockEntity::new,
                    OAK_YOKE.get(), IRON_BELL_STAND.get()));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("campanile",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.campanile"))
                    .icon(() -> new ItemStack(IRON_HANDBELL.get()))
                    .displayItems((params, output) -> {
                        for (DeferredHolder<Item, ? extends Item> item : ITEMS.getEntries()) {
                            output.accept(item.get());
                        }
                        output.accept(GuideBooks.stack(FId.of(Campanile.MOD_ID, "notes")));
                    })
                    .build());

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        TABS.register(modBus);
        EFFECTS.register(modBus);
        SOUNDS.register(modBus);
        COMPONENTS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        ATTACHMENTS.register(modBus);
    }

    public static List<Item> handbells() {
        return List.of(COPPER_HANDBELL.get(), IRON_HANDBELL.get(), GOLD_HANDBELL.get(), AMETHYST_HANDBELL.get(),
                PRISMARINE_HANDBELL.get(), TIDEBELL.get());
    }

    public static List<Item> tunables() {
        List<Item> out = new ArrayList<>(handbells());
        out.add(CHIME_PIN.get());
        out.add(BELL_ANKLET.get());
        out.add(CENSER_BELL.get());
        return out;
    }

    private static DeferredItem<HandbellItem> handbell(String metal, int durability, Rarity rarity, TagKey<Item> repair) {
        return ITEMS.registerItem(metal + "_handbell", HandbellItem::new,
                p -> p.durability(durability).rarity(rarity).repairable(repair));
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Campanile.id(name)));
    }

    /** MobEffect's constructor is protected. */
    public static final class CampanileEffect extends MobEffect {
        public CampanileEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }

    private CampanileRegistry() {
    }
}
