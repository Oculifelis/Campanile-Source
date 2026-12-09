package com.oculifelis.campanile.gametest;

import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.BellParts;
import com.oculifelis.campanile.bell.BellTune;
import com.oculifelis.campanile.bell.HearthRule;
import com.oculifelis.campanile.bell.BrazingRule;
import com.oculifelis.campanile.bell.ChordDrones;
import net.minecraft.world.entity.animal.wolf.Wolf;
import com.oculifelis.campanile.bell.Ring;
import com.oculifelis.campanile.bell.TuneAction;
import com.oculifelis.campanile.block.TuningAnvilBlockEntity;
import com.oculifelis.campanile.block.TuningAnvilBlock;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.state.properties.SculkSensorPhase;
import com.oculifelis.campanile.block.mount.BellMountBlock;
import com.oculifelis.campanile.block.mount.BellMountBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** GameTests for the content added week by week on top of the first release. */
final class WeekTests {
    static void addAll(Map<String, Consumer<GameTestHelper>> t) {
        LinkTests.addAll(t);
        t.put("mount_and_ring_preserves_data", WeekTests::mountRing);
        t.put("resonant_base_range_bonus", WeekTests::baseBonus);
        t.put("redstone_cooldown_no_ring_in", WeekTests::redstoneCooldown);
        t.put("felt_clapper_quiet_and_long_lull", WeekTests::feltClapper);
        t.put("quartz_clapper_discord_and_cooldown", WeekTests::quartzClapper);
        t.put("clapper_swap_returns_old", WeekTests::clapperSwap);
        t.put("striker_selective_harvest", WeekTests::strikerHarvest);
        t.put("striker_range_cutoff", WeekTests::strikerRange);
        t.put("foundry_pagoda_cast", WeekTests::foundryPagoda);
        t.put("foundry_beehive_cooldown_floor", WeekTests::foundryFloor);
        t.put("foundry_cold_pauses_pour", WeekTests::foundryCold);
        t.put("echo_half_strength_after_delay", WeekTests::echoHalf);
        t.put("echo_needs_formed_vault", WeekTests::echoIncomplete);
        t.put("echo_is_never_echoed", WeekTests::echoNoLoop);
        t.put("censer_parry_lulls_undead", WeekTests::censerParry);
        t.put("censer_parry_cooldown", WeekTests::censerCooldown);
        t.put("censer_ignores_zero_damage", WeekTests::censerZero);
        t.put("censer_element_discord", WeekTests::censerElement);
        t.put("muffler_mute_silences_anklet", WeekTests::mufflerMute);
        t.put("muffler_unmuted_rings_softer", WeekTests::mufflerSoft);
        t.put("muffler_shadow_auto_mute", WeekTests::mufflerShadow);
        t.put("muffler_shears_detach", WeekTests::mufflerShears);
        t.put("spirit_bell_reveals_invisible", WeekTests::spiritReveal);
        t.put("spirit_bell_lulls_ethereal", WeekTests::spiritLull);
        t.put("spirit_bell_room_answers_once", WeekTests::spiritRoom);
        t.put("storm_bell_lightning_tolls_and_primes", WeekTests::stormLightning);
        t.put("storm_bell_clear_manual_skips_prime", WeekTests::stormManual);
        t.put("storm_bell_lightning_cooldown", WeekTests::stormCooldown);
        t.put("masters_hammer_crack_save_once", WeekTests::masterSave);
        t.put("masters_hammer_brazed_refused", WeekTests::masterBrazed);
        t.put("masters_hammer_cents_readout", WeekTests::masterCents);
        t.put("staff_cadence_distinct", WeekTests::staffCadence);
        t.put("staff_same_tuning_no_cadence", WeekTests::staffSameTuning);
        t.put("staff_unmount_keeps_components", WeekTests::staffUnmount);
        t.put("belfry_analog_channels", WeekTests::belfryAnalogChannels);
        t.put("belfry_feedback_guard", WeekTests::belfryFeedbackGuard);
        t.put("belfry_perigee_zenith", WeekTests::belfryPerigeeZenith);
        t.put("hearth_owner_filtered_recall", WeekTests::hearthRecall);
        t.put("hearth_sitting_pet_stays", WeekTests::hearthSitting);
        t.put("hearth_heal_immunity_cap", WeekTests::hearthHealCap);
        t.put("brazing_mends_cracked_bell", WeekTests::mendCracked);
        t.put("brazed_reach_and_discord", WeekTests::brazedModifiers);
        t.put("brazed_ring_in_cap", WeekTests::brazedRingInCap);
        t.put("plain_tassel_cooldown_cap", WeekTests::tasselCooldown);
        t.put("fulgurum_salt_drone_bonus", WeekTests::saltDrone);
        t.put("tassel_shears_removal", WeekTests::tasselShears);
        t.put("rattle_rear_detection", h -> rattle(h, 0.0F, false, true));
        t.put("rattle_front_ignored", h -> rattle(h, 180.0F, false, false));
        t.put("rattle_wall_blocks_sight", h -> rattle(h, 0.0F, true, false));
        t.put("harmonica_true_tune_and_discord", WeekTests::harmonicaDiscord);
        t.put("harmonica_ring_wear", WeekTests::harmonicaWear);
        t.put("harmonica_anvil_refuses_hammer", WeekTests::harmonicaAnvil);
        t.put("harmonica_cloth_repair", WeekTests::harmonicaCloth);
        t.put("rope_pull_rings_after_tug", WeekTests::ropePull);
        t.put("rope_pulley_corner", WeekTests::ropeCorner);
        t.put("rope_cleat_ties_off", WeekTests::ropeCleat);
        t.put("tidebell_high_vs_low_tide", WeekTests::tideRange);
        t.put("tidebell_underwater_full_range", WeekTests::tideUnderwater);
        t.put("tidebell_nether_fallback_and_aquatic", WeekTests::tideFallback);
        t.put("collar_doubles_call_range", WeekTests::collarRange);
        t.put("collar_alert_cooldown", WeekTests::collarAlert);
        t.put("collar_shears_recovery", WeekTests::collarShears);
        t.put("door_chime_hostile_filter_pulse", WeekTests::doorFilter);
        t.put("door_chime_standing_rings_once", WeekTests::doorStanding);
        t.put("pitch_pipe_guided_readout", WeekTests::pipeReadout);
        t.put("pitch_pipe_guided_save_capped", WeekTests::pipeSave);
        t.put("pitch_pipe_semitone_cycle_and_room", WeekTests::pipeCycle);
        t.put("carillon_sequential_stepping", WeekTests::carillonSequence);
        t.put("carillon_analog_slot_select", WeekTests::carillonAnalog);
        t.put("carillon_rope_steps", WeekTests::carillonRope);
        t.put("knell_lulls_undead", WeekTests::knellLull);
        t.put("knell_delays_spawners", WeekTests::knellSpawner);
        t.put("knell_spares_bosses", WeekTests::knellBoss);
        t.put("dinner_bell_meal_bonus_once", WeekTests::dinnerMeal);
        t.put("dinner_bell_player_cooldown", WeekTests::dinnerCooldown);
        t.put("dinner_bell_spares_trading_villager", WeekTests::dinnerTrading);
        t.put("soundboard_forward_cone", WeekTests::boardCone);
        t.put("soundboard_no_double_stack", WeekTests::boardStack);
        t.put("soundboard_lateral_cutoff", WeekTests::boardLateral);
    }

    // ------------------------------------------------------------ week 12
    private static void pipeReadout(GameTestHelper helper) {
        BlockPos at = new BlockPos(1, 1, 1);
        helper.setBlock(at, CampanileRegistry.TUNING_ANVIL.get());
        TuningAnvilBlockEntity anvil = helper.getBlockEntity(at, TuningAnvilBlockEntity.class);
        long now = helper.getLevel().getGameTime();
        helper.assertTrue(com.oculifelis.campanile.block.TuningAnvilBlock.guide(anvil, helper.getLevel()) == null,
                "an empty anvil gave a reading");
        ItemStack rough = new ItemStack(CampanileRegistry.COPPER_HANDBELL.get());
        rough.set(CampanileRegistry.TUNING.get(), BellTune.root(Campanile.id("undead")));
        anvil.setHeld(rough);
        net.minecraft.network.chat.Component line =
                com.oculifelis.campanile.block.TuningAnvilBlock.guide(anvil, helper.getLevel());
        helper.assertTrue(line != null, "a tuned bell gave no reading");
        helper.assertTrue(anvil.isGuided(now) && anvil.isGuided(now + 199) && !anvil.isGuided(now + 200),
                "the guided window is not 200 ticks");
        BellTune t = anvil.held().get(CampanileRegistry.TUNING.get());
        int[] o = com.oculifelis.campanile.bell.PitchPipe.offsets(t);
        Object[] args = ((net.minecraft.network.chat.contents.TranslatableContents) line.getContents()).getArgs();
        for (int p = 0; p < 3; p++) {
            helper.assertTrue(o[p] == t.note(p) - t.target(p), "offset " + p + " does not match the partial");
            String want = o[p] > 0 ? "+" + o[p] : Integer.toString(o[p]);
            helper.assertTrue(want.equals(args[p]), "the readout shows " + args[p] + " for partial " + p + ", wanted " + want);
        }
        helper.succeed();
    }

    private static void pipeSave(GameTestHelper helper) {
        BlockPos at = new BlockPos(1, 1, 1);
        helper.setBlock(at, CampanileRegistry.TUNING_ANVIL.get());
        TuningAnvilBlockEntity anvil = helper.getBlockEntity(at, TuningAnvilBlockEntity.class);
        anvil.setHeld(tunedBell(CampanileRegistry.COPPER_HANDBELL.get(), "undead", 0));
        com.oculifelis.campanile.block.TuningAnvilBlock.guide(anvil, helper.getLevel());
        helper.assertTrue(anvil.strike(BellTune.NOMINAL, 1, 0.9F) == TuningAnvilBlockEntity.Strike.SAVED,
                "a guided over-strike above the crack chance was not spared");
        helper.assertTrue(!BrazingRule.cracked(anvil.held()), "the spared strike cracked the bell");
        helper.assertTrue(!anvil.isGuided(helper.getLevel().getGameTime()), "the window stayed open after a save");
        helper.assertTrue(anvil.strike(BellTune.NOMINAL, 1, 0.9F) == TuningAnvilBlockEntity.Strike.CRACKED,
                "a second reckless strike did not crack");
        anvil.setHeld(tunedBell(CampanileRegistry.COPPER_HANDBELL.get(), "undead", 0));
        com.oculifelis.campanile.block.TuningAnvilBlock.guide(anvil, helper.getLevel());
        helper.assertTrue(anvil.strike(BellTune.HUM, 1, 0.1F) == TuningAnvilBlockEntity.Strike.CRACKED,
                "a guided over-strike under the crack chance did not crack");
        helper.succeed();
    }

    private static void pipeCycle(GameTestHelper helper) {
        ItemStack pipe = new ItemStack(CampanileRegistry.PITCH_PIPE.get());
        helper.assertTrue(com.oculifelis.campanile.item.PitchPipeItem.note(pipe) == 0, "a new pipe is not at 0");
        for (int i = 1; i <= 3; i++) {
            int n = com.oculifelis.campanile.item.PitchPipeItem.cycle(pipe);
            helper.assertTrue(n == i, "cycle " + i + " gave semitone " + n);
        }
        pipe.set(CampanileRegistry.PIPE_NOTE.get(), 11);
        helper.assertTrue(com.oculifelis.campanile.item.PitchPipeItem.cycle(pipe) == 0, "the note did not wrap after 11");
        net.minecraft.nbt.CompoundTag heart = new net.minecraft.nbt.CompoundTag();
        heart.putInt("display_form", 0);
        heart.putInt("breaths", 7);
        Object[] args = ((net.minecraft.network.chat.contents.TranslatableContents)
                com.oculifelis.campanile.bell.PitchPipe.roomLine(heart).getContents()).getArgs();
        helper.assertTrue(((net.minecraft.network.chat.Component) args[0]).getContents()
                        instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                        && tc.getKey().equals("form.lararium.nook"), "the room line does not name a Keeper");
        helper.assertTrue(Integer.valueOf(7).equals(args[1]), "the room line shows " + args[1] + " breaths, wanted 7");
        helper.succeed();
    }

    // ------------------------------------------------------------ week 11
    private static BlockPos doorChime(GameTestHelper helper, com.oculifelis.campanile.block.DoorChimeBlock.Filter f) {
        BlockPos chime = new BlockPos(2, 3, 2);
        helper.setBlock(chime.above(), Blocks.STONE);
        helper.setBlock(chime.above().east(), Blocks.REDSTONE_LAMP);
        helper.setBlock(chime, CampanileRegistry.DOOR_CHIME.get().defaultBlockState()
                .setValue(com.oculifelis.campanile.block.DoorChimeBlock.FILTER, f));
        return chime;
    }

    private static void doorFilter(GameTestHelper helper) {
        BlockPos chime = doorChime(helper, com.oculifelis.campanile.block.DoorChimeBlock.Filter.HOSTILES);
        BlockPos lamp = chime.above().east();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(!com.oculifelis.campanile.block.DoorChimeBlock.Filter.HOSTILES.matches(player),
                "the hostiles filter let a player through");
        still(helper, net.minecraft.world.entity.EntityTypes.COW, new Vec3(2.5D, 1.5D, 2.5D));
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(helper.getBlockEntity(chime, com.oculifelis.campanile.block.DoorChimeBlockEntity.class)
                    .rings() == 0, "a cow set off a hostiles-only chime");
            helper.assertTrue(!helper.getBlockState(lamp).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT),
                    "the lamp lit with no hostile in the doorway");
            still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(2.5D, 1.0D, 2.5D));
        });
        helper.runAfterDelay(9, () -> {
            BlockState s = helper.getBlockState(chime);
            helper.assertTrue(s.getValue(com.oculifelis.campanile.block.DoorChimeBlock.POWERED),
                    "the chime sent no pulse for a zombie");
            int direct = s.getDirectSignal(helper.getLevel(), helper.absolutePos(chime), Direction.DOWN);
            helper.assertTrue(direct == 15, "the pulse into the header was " + direct + ", wanted 15");
            helper.assertTrue(helper.getBlockState(lamp).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT),
                    "the pulse did not power through the header");
            helper.succeed();
        });
    }

    private static void doorStanding(GameTestHelper helper) {
        BlockPos chime = doorChime(helper, com.oculifelis.campanile.block.DoorChimeBlock.Filter.ALL);
        still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(2.5D, 1.0D, 2.5D));
        helper.runAfterDelay(60, () -> {
            com.oculifelis.campanile.block.DoorChimeBlockEntity be =
                    helper.getBlockEntity(chime, com.oculifelis.campanile.block.DoorChimeBlockEntity.class);
            helper.assertTrue(be.rings() == 1, "a zombie standing 60 ticks rang the chime " + be.rings() + " times");
            helper.assertTrue(!helper.getBlockState(chime).getValue(com.oculifelis.campanile.block.DoorChimeBlock.POWERED),
                    "the pulse never cleared");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------ week 10
    private static void collarRange(GameTestHelper helper) {
        com.oculifelis.campanile.bell.ShepherdCollar sc = com.oculifelis.campanile.bell.ShepherdCollar.get();
        double rad = 6.0D * com.oculifelis.campanile.bell.TuneRules.get().stageRadius()[0];
        double off = rad * Math.min(1.5D, (1.0D + sc.callRangeMultiplier()) / 2.0D);
        Vec3 c = helper.absoluteVec(new Vec3(3.5D, 2.0D, 3.5D));
        Mob collared = still(helper, net.minecraft.world.entity.EntityTypes.SHEEP, new Vec3(3.5D, 2.0D + off, 3.5D));
        Mob bare = still(helper, net.minecraft.world.entity.EntityTypes.SHEEP, new Vec3(4.5D, 2.0D + off, 3.5D));
        helper.assertTrue(com.oculifelis.campanile.bell.ShepherdCollar.fit(collared), "the sheep took no collar");
        helper.assertTrue(com.oculifelis.campanile.bell.ShepherdCollar.collared(collared)
                && !com.oculifelis.campanile.bell.ShepherdCollar.collared(bare), "collar state is wrong");
        ItemStack bell = tunedBell(CampanileRegistry.COPPER_HANDBELL.get(), "livestock", 0);
        int n = Ring.ringStack(helper.getLevel(), c, null, 6.0D, 1.0D, bell, Campanile.id("bell.copper"), 1.0F);
        helper.assertTrue(n == 1, "the call reached " + n + " sheep " + String.format("%.1f", off)
                + " blocks off, expected only the collared one");
        com.oculifelis.campanile.bell.ShepherdCollar.remove(collared);
        n = Ring.ringStack(helper.getLevel(), c, null, 6.0D, 1.0D, bell, Campanile.id("bell.copper"), 1.0F);
        helper.assertTrue(n == 0, "the call still reached " + n + " sheep after the collar came off");
        helper.succeed();
    }

    private static void collarAlert(GameTestHelper helper) {
        com.oculifelis.campanile.bell.ShepherdCollar sc = com.oculifelis.campanile.bell.ShepherdCollar.get();
        Mob sheep = still(helper, net.minecraft.world.entity.EntityTypes.SHEEP, new Vec3(1.5D, 2.0D, 1.5D));
        helper.assertTrue(!sc.alert(helper.getLevel(), sheep), "a bare sheep jingled");
        com.oculifelis.campanile.bell.ShepherdCollar.fit(sheep);
        helper.assertTrue(!sc.alert(helper.getLevel(), sheep), "the collar jingled with no threat near");
        still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(4.5D, 2.0D, 1.5D));
        helper.assertTrue(sc.alert(helper.getLevel(), sheep), "the collar stayed quiet with a zombie 3 blocks off");
        helper.assertTrue(!sc.alert(helper.getLevel(), sheep), "the collar jingled again inside its cooldown");
        helper.succeed();
    }

    private static void collarShears(GameTestHelper helper) {
        Mob cow = still(helper, net.minecraft.world.entity.EntityTypes.COW, new Vec3(1.5D, 2.0D, 1.5D));
        Mob zombie = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(3.5D, 2.0D, 1.5D));
        helper.assertTrue(!com.oculifelis.campanile.bell.ShepherdCollar.fit(zombie), "a zombie took a collar");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack collar = new ItemStack(CampanileRegistry.SHEPHERDS_COLLAR.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, collar);
        CampanileRegistry.SHEPHERDS_COLLAR.get().interactLivingEntity(collar, player, cow,
                net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertTrue(com.oculifelis.campanile.bell.ShepherdCollar.collared(cow) && collar.isEmpty(),
                "using the collar on a cow did not fit it");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                new ItemStack(net.minecraft.world.item.Items.SHEARS));
        player.setShiftKeyDown(true);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player
                .PlayerInteractEvent.EntityInteract(player, net.minecraft.world.InteractionHand.MAIN_HAND, cow, cow.position()));
        helper.assertTrue(!com.oculifelis.campanile.bell.ShepherdCollar.collared(cow), "shears left the collar on");
        helper.assertTrue(player.getInventory().countItem(CampanileRegistry.SHEPHERDS_COLLAR.get()) == 1,
                "the collar did not come back");
        helper.succeed();
    }

    // ------------------------------------------------------------ week 9
    private static ItemStack tidebell() {
        ItemStack bell = tunedBell(CampanileRegistry.TIDEBELL.get(), "undead", 0);
        return bell;
    }

    private static void tideRange(GameTestHelper helper) {
        com.oculifelis.campanile.bell.Tidebell tb = com.oculifelis.campanile.bell.Tidebell.get();
        com.oculifelis.campanile.bell.Tidebell.testPerigee = false;
        try {
            com.oculifelis.campanile.bell.Tidebell.Reach high = tb.reach(1.0D, false);
            com.oculifelis.campanile.bell.Tidebell.Reach low = tb.reach(0.0D, false);
            com.oculifelis.campanile.bell.Tidebell.Reach peri = tb.reach(1.0D, true);
            helper.assertTrue(Math.abs(high.radius() - 14.0D) < 1.0E-6D && Math.abs(high.knockback() - 0.95D) < 1.0E-6D,
                    "full tide gives " + high);
            helper.assertTrue(Math.abs(low.radius() - 8.0D) < 1.0E-6D && Math.abs(low.knockback() - 0.4D) < 1.0E-6D,
                    "low tide gives " + low);
            helper.assertTrue(Math.abs(peri.radius() - 16.0D) < 1.0E-6D && Math.abs(peri.knockback() - 1.1D) < 1.0E-6D,
                    "full Perigee tide gives " + peri);
            double stage = com.oculifelis.campanile.bell.TuneRules.get().stageRadius()[0];
            Vec3 c = helper.absoluteVec(new Vec3(3.5D, 2.0D, 3.5D));
            Mob mid = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(3.5D, 2.0D + stage * 11.0D, 3.5D));
            com.oculifelis.campanile.bell.Tidebell.testTide = 0.0D;
            Ring.ringStack(helper.getLevel(), c, null, 8.0D, 1.0D, tidebell(), Campanile.id("bell.prismarine"), 0.8F);
            helper.assertTrue(!mid.hasEffect(MobEffects.WEAKNESS), "the low-tide ring reached 11 blocks");
            com.oculifelis.campanile.bell.Tidebell.testTide = 1.0D;
            Ring.ringStack(helper.getLevel(), c, null, 8.0D, 1.0D, tidebell(), Campanile.id("bell.prismarine"), 0.8F);
            helper.assertTrue(mid.hasEffect(MobEffects.WEAKNESS), "the full-tide ring missed 11 blocks");
        } finally {
            com.oculifelis.campanile.bell.Tidebell.testTide = null;
            com.oculifelis.campanile.bell.Tidebell.testPerigee = null;
        }
        helper.succeed();
    }

    private static void tideUnderwater(GameTestHelper helper) {
        com.oculifelis.campanile.item.HandbellItem item = CampanileRegistry.TIDEBELL.get();
        helper.assertTrue(item.bell().waterMultiplier() >= 1.0D,
                "the Tidebell loses range underwater: x" + item.bell().waterMultiplier());
        for (int x = 1; x <= 6; x++) {
            for (int y = 1; y <= 3; y++) {
                helper.setBlock(new BlockPos(x, y, 2), Blocks.WATER);
            }
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(helper.absoluteVec(new Vec3(1.5D, 1.0D, 2.5D)));
        Mob drowned = still(helper, net.minecraft.world.entity.EntityTypes.DROWNED, new Vec3(6.5D, 1.0D, 2.5D));
        com.oculifelis.campanile.bell.Tidebell.testTide = 0.0D;
        try {
            ItemStack bell = tidebell();
            double r = item.bell().radius() * (player.isUnderWater() ? item.bell().waterMultiplier() : 1.0D);
            Ring.ringStack(helper.getLevel(), player.position().add(0.0D, 1.0D, 0.0D), player, r,
                    item.bell().strength(), bell, Campanile.id("bell.prismarine"), 0.8F);
        } finally {
            com.oculifelis.campanile.bell.Tidebell.testTide = null;
        }
        helper.assertTrue(drowned.hasEffect(MobEffects.WEAKNESS), "the underwater ring missed a drowned 5 blocks off");
        helper.succeed();
    }

    private static void tideFallback(GameTestHelper helper) {
        com.oculifelis.campanile.bell.Tidebell tb = com.oculifelis.campanile.bell.Tidebell.get();
        double nether = com.oculifelis.campanile.bell.Tidebell.tideFor(net.minecraft.world.level.Level.NETHER, 18000L);
        double end = com.oculifelis.campanile.bell.Tidebell.tideFor(net.minecraft.world.level.Level.END, 18000L);
        helper.assertTrue(nether == 0.0D && end == 0.0D, "Nether tide " + nether + ", End tide " + end);
        com.oculifelis.campanile.bell.Tidebell.Reach r = tb.reach(nether, true);
        helper.assertTrue(Math.abs(r.radius() - 8.0D) < 1.0E-6D && Math.abs(r.knockback() - 0.4D) < 1.0E-6D,
                "the Nether falls back to " + r);
        double full = com.oculifelis.campanile.bell.Tidebell.tideFor(net.minecraft.world.level.Level.OVERWORLD, 18000L);
        helper.assertTrue(full >= 0.0D && full <= 1.0D, "Overworld tide " + full + " is out of range");
        Mob cod = still(helper, net.minecraft.world.entity.EntityTypes.COD, new Vec3(2.5D, 2.0D, 2.5D));
        Mob zombie = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(5.5D, 2.0D, 5.5D));
        helper.assertTrue(Math.abs(com.oculifelis.campanile.bell.Tidebell.aquaticFactor(cod, tb.aquaticBonus()) - 1.15D)
                < 1.0E-6D, "a cod got no aquatic bonus");
        helper.assertTrue(com.oculifelis.campanile.bell.Tidebell.aquaticFactor(zombie, tb.aquaticBonus()) == 1.0D,
                "a zombie got the aquatic bonus");
        helper.assertTrue(com.oculifelis.campanile.bell.Tidebell.aquaticFactor(cod) == 1.0D,
                "the aquatic bonus leaked outside a ring");
        helper.succeed();
    }

    // ------------------------------------------------------------ week 8
    /** A chime with a bell hung under stone at {@code chime}; returns its absolute position. */
    private static BlockPos ropeChime(GameTestHelper helper, BlockPos chime) {
        helper.setBlock(chime.above(), Blocks.STONE);
        helper.setBlock(chime, CampanileRegistry.BELFRY_CHIME.get());
        helper.getBlockEntity(chime, com.oculifelis.campanile.block.BelfryChimeBlockEntity.class)
                .setBell(new ItemStack(CampanileRegistry.IRON_HANDBELL.get()));
        BlockPos abs = helper.absolutePos(chime);
        helper.getLevel().setBlock(abs, helper.getLevel().getBlockState(abs)
                .setValue(com.oculifelis.campanile.block.BelfryChimeBlock.HAS_BELL, true), Block.UPDATE_ALL);
        return abs;
    }

    private static BlockState rope(Direction.Axis axis) {
        return CampanileRegistry.BELFRY_ROPE.get().defaultBlockState()
                .setValue(com.oculifelis.campanile.block.BelfryRopeBlock.AXIS, axis);
    }

    private static boolean ringing(GameTestHelper helper, BlockPos abs) {
        return helper.getLevel().getBlockState(abs).getValue(com.oculifelis.campanile.block.BelfryChimeBlock.RINGING);
    }

    private static void ropePull(GameTestHelper helper) {
        BlockPos chime = ropeChime(helper, new BlockPos(2, 3, 2));
        helper.setBlock(new BlockPos(2, 2, 2), rope(Direction.Axis.Y));
        helper.setBlock(new BlockPos(2, 1, 2), rope(Direction.Axis.Y));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        com.oculifelis.campanile.block.RopeLine.Trace tr = com.oculifelis.campanile.block.RopeLine.pull(
                helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 2)), player);
        helper.assertTrue(chime.equals(tr.bell()) && tr.length() == 2, "the rope traced " + tr);
        helper.assertTrue(!ringing(helper, chime), "the bell rang before the tug reached it");
        helper.succeedWhen(() -> helper.assertTrue(ringing(helper, chime), "the bell never rang"));
    }

    private static void ropeCorner(GameTestHelper helper) {
        BlockPos chime = ropeChime(helper, new BlockPos(1, 3, 1));
        helper.setBlock(new BlockPos(1, 2, 1), CampanileRegistry.GUIDE_PULLEY.get());
        for (int x = 2; x <= 6; x++) {
            helper.setBlock(new BlockPos(x, 2, 1), rope(Direction.Axis.X));
        }
        helper.setBlock(new BlockPos(7, 2, 1), CampanileRegistry.GUIDE_PULLEY.get());
        helper.setBlock(new BlockPos(7, 1, 1), rope(Direction.Axis.Y));
        com.oculifelis.campanile.block.RopeLine.Trace tr = com.oculifelis.campanile.block.RopeLine.pull(
                helper.getLevel(), helper.absolutePos(new BlockPos(7, 1, 1)), null);
        helper.assertTrue(chime.equals(tr.bell()), "the line did not reach the bell round two pulleys: " + tr);
        helper.succeedWhen(() -> helper.assertTrue(ringing(helper, chime), "the bell never rang"));
    }

    private static void ropeCleat(GameTestHelper helper) {
        BlockPos chime = ropeChime(helper, new BlockPos(2, 3, 2));
        helper.setBlock(new BlockPos(2, 2, 2), rope(Direction.Axis.Y));
        helper.setBlock(new BlockPos(2, 1, 2), rope(Direction.Axis.Y));
        BlockPos cleat = new BlockPos(3, 1, 2);
        helper.setBlock(cleat, CampanileRegistry.ROPE_CLEAT.get().defaultBlockState()
                .setValue(com.oculifelis.campanile.block.RopeCleatBlock.FACING, Direction.EAST));
        BlockPos abs = helper.absolutePos(cleat);
        com.oculifelis.campanile.block.RopeCleatBlock.toggle(helper.getLevel(), abs, helper.getLevel().getBlockState(abs));
        com.oculifelis.campanile.block.RopeLine.Trace tr = com.oculifelis.campanile.block.RopeLine.pull(
                helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 2)), null);
        helper.assertTrue(tr.locked(), "the tied cleat did not hold the line");
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(!ringing(helper, chime), "a tied-off line rang the bell");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------ week 6
    /** A zombie at z 1.5 and a player at z 6 with the given yaw; yaw 0 looks away from the zombie. */
    private static void rattle(GameTestHelper helper, float yaw, boolean wall, boolean expect) {
        if (wall) {
            for (int x = 1; x <= 5; x++) {
                for (int y = 1; y <= 4; y++) {
                    helper.setBlock(new BlockPos(x, y, 3), Blocks.STONE);
                }
            }
        }
        Mob zombie = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(3.5D, 1.0D, 1.5D));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(3.5D, 1.0D, 6.0D));
        player.snapTo(at.x, at.y, at.z, yaw, 0.0F);
        ItemStack rattle = new ItemStack(CampanileRegistry.WATCHMANS_RATTLE.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, rattle);
        boolean fired = com.oculifelis.campanile.bell.RattleRule.get().scan(helper.getLevel(), player,
                com.oculifelis.campanile.event.CampanileEvents.rattle(player));
        helper.assertTrue(fired == expect, "the rattle fired " + fired + ", expected " + expect);
        helper.assertTrue(zombie.hasEffect(CampanileRegistry.LULLED) == expect, "Lulled on the zombie is wrong");
        helper.assertTrue(rattle.getDamageValue() == (expect ? 1 : 0), "rattle wear is " + rattle.getDamageValue());
        if (expect) {
            helper.assertTrue(!com.oculifelis.campanile.bell.RattleRule.get().scan(helper.getLevel(), player, rattle),
                    "the rattle clacked again inside its cooldown");
        }
        helper.succeed();
    }

    static ItemStack withClapper(ItemStack bell, String clapper) {
        bell.set(CampanileRegistry.CLAPPER.get(), Campanile.id(clapper));
        return bell;
    }

    // ------------------------------------------------------------ helpers
    /** A bell tuned to {@code voice} with every note true and rung {@code rung} times. */
    static ItemStack tunedBell(Item item, String voice, int rung) {
        BellTune t = BellTune.root(Campanile.id(voice));
        for (int p = 0; p < 3; p++) {
            t = t.withNote(p, t.target(p));
        }
        ItemStack bell = new ItemStack(item);
        bell.set(CampanileRegistry.TUNING.get(), new BellTune(t.voices(), t.notes(), rung));
        return bell;
    }

    static BellMountBlockEntity mount(GameTestHelper helper, BlockPos pos, BlockState state, ItemStack bell) {
        helper.setBlock(pos, state);
        BellMountBlockEntity be = helper.getBlockEntity(pos, BellMountBlockEntity.class);
        be.setBell(bell);
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(pos);
        level.setBlock(abs, level.getBlockState(abs).setValue(BellMountBlock.HAS_BELL, true), Block.UPDATE_ALL);
        return be;
    }

    static <T extends Mob> T still(GameTestHelper helper, EntityType<T> type, Vec3 relative) {
        T mob = helper.spawn(type, relative);
        mob.setNoAi(true);
        mob.setNoGravity(true);
        return mob;
    }

    // ------------------------------------------------------------ week 1
    private static void mountRing(GameTestHelper helper) {
        BlockPos yoke = new BlockPos(1, 2, 2);
        helper.setBlock(yoke.west(), Blocks.STONE);
        ItemStack bell = tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "undead", 20);
        bell.setDamageValue(7);
        BellMountBlockEntity be = mount(helper, yoke, CampanileRegistry.OAK_YOKE.get().defaultBlockState()
                .setValue(BellMountBlock.FACING, Direction.EAST), bell);
        Mob skeleton = helper.spawn(net.minecraft.world.entity.EntityTypes.SKELETON, new BlockPos(4, 1, 2));
        Vec3 c = helper.absoluteVec(new Vec3(1.5D, 2.5D, 2.5D));
        double before = skeleton.position().distanceTo(c);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(be.handRing(helper.getLevel(), player), "the yoke did not ring by hand");
        helper.runAfterDelay(10, () -> {
            double after = skeleton.position().distanceTo(c);
            helper.assertTrue(after > before + 0.5D, "the skeleton did not flee, " + before + " to " + after);
            ItemStack back = be.takeBell();
            BellTune tune = back.get(CampanileRegistry.TUNING.get());
            helper.assertTrue(tune != null && tune.voices().equals(List.of(Campanile.id("undead"))),
                    "the tuning was lost on the yoke");
            helper.assertTrue(tune.rung() == 21, "a hand ring on the yoke did not ring in, rung " + tune.rung());
            helper.assertTrue(back.getDamageValue() == 7, "the yoke changed the bell's wear");
            helper.succeed();
        });
    }

    private static void baseBonus(GameTestHelper helper) {
        BlockPos stand = new BlockPos(3, 2, 3);
        helper.setBlock(stand.below(), net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("copper_block")));
        BellMountBlockEntity be = mount(helper, stand, CampanileRegistry.IRON_BELL_STAND.get().defaultBlockState(),
                tunedBell(CampanileRegistry.GOLD_HANDBELL.get(), "undead", 0));
        helper.assertTrue(Math.abs(be.reach() - 12.0D) < 1.0E-6D, "copper base reach is " + be.reach());
        Mob zombie = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(3.5D, 2.5D + 11.5D, 3.5D));
        be.handRing(helper.getLevel(), null);
        helper.assertTrue(zombie.hasEffect(MobEffects.WEAKNESS), "the bonus reach missed a zombie at 11.5");
        zombie.removeAllEffects();
        helper.setBlock(stand.below(), Blocks.DIRT);
        helper.assertTrue(Math.abs(be.reach() - 10.0D) < 1.0E-6D, "dirt base reach is " + be.reach());
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(be.handRing(helper.getLevel(), null), "the stand did not ring again");
            helper.assertTrue(!zombie.hasEffect(MobEffects.WEAKNESS), "a dirt base still reached 11.5");
            helper.succeed();
        });
    }

    private static void redstoneCooldown(GameTestHelper helper) {
        BlockPos stand = new BlockPos(3, 2, 3);
        helper.setBlock(stand.below(), Blocks.STONE);
        BellMountBlockEntity be = mount(helper, stand, CampanileRegistry.IRON_BELL_STAND.get().defaultBlockState(),
                tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "undead", 5));
        helper.spawn(net.minecraft.world.entity.EntityTypes.ZOMBIE, new BlockPos(5, 1, 3));
        BlockPos power = stand.east();
        for (int t = 0; t < 40; t += 5) {
            int at = t;
            helper.runAfterDelay(at + 1, () -> helper.setBlock(power, Blocks.REDSTONE_BLOCK));
            helper.runAfterDelay(at + 3, () -> helper.setBlock(power, Blocks.AIR));
        }
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(be.rings == 2, "redstone rang " + be.rings + " times in 40 ticks, wanted 2");
            BellTune tune = be.bell().get(CampanileRegistry.TUNING.get());
            helper.assertTrue(tune.rung() == 5, "redstone rings rang the bell in to " + tune.rung());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------ week 2
    private static void feltClapper(GameTestHelper helper) {
        BlockPos sensor = new BlockPos(3, 1, 3);
        helper.setBlock(sensor, Blocks.SCULK_SENSOR);
        ServerLevel level = helper.getLevel();
        Vec3 c = helper.absoluteVec(new Vec3(3.5D, 2.5D, 5.5D));
        ItemStack felt = withClapper(new ItemStack(CampanileRegistry.IRON_HANDBELL.get()), "felt_clapper");
        ItemStack plain = new ItemStack(CampanileRegistry.IRON_HANDBELL.get());
        Identifier sound = Campanile.id("bell.iron");

        Ring.Mods fm = BellParts.shape(felt, 10.0D).mods();
        helper.assertTrue(Math.abs(BellParts.shape(felt, 10.0D).radius() - 7.0D) < 1.0E-6D, "felt reach is not 0.7x");
        helper.assertTrue(Math.abs(BellParts.shape(felt, 3.0D).radius() - 3.0D) < 1.0E-6D, "felt cut a short reach");
        Mob zombie = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(1.5D, 2.0D, 1.5D));
        new TuneAction.Pacify(30.0D).apply(zombie, new Ring.Context(level, c, null, 8.0D, 1.0D, null, null));
        int base = zombie.getEffect(CampanileRegistry.LULLED).getDuration();
        zombie.removeAllEffects();
        new TuneAction.Pacify(30.0D).apply(zombie, new Ring.Context(level, c, null, 8.0D, 1.0D, null, null, fm));
        int longer = zombie.getEffect(CampanileRegistry.LULLED).getDuration();
        helper.assertTrue(Math.abs(longer - base * 2) <= 1, "felt Lulled lasted " + longer + " against " + base);
        zombie.discard();
        helper.setBlock(sensor, Blocks.AIR);
        helper.setBlock(sensor, Blocks.SCULK_SENSOR);

        Ring.ringStack(level, c, null, 8.0D, 1.0D, felt, sound, 1.0F);
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(helper.getBlockState(sensor).getValue(SculkSensorBlock.PHASE) == SculkSensorPhase.INACTIVE,
                    "a felt ring woke a sculk sensor");
            Ring.ringStack(level, c, null, 8.0D, 1.0D, plain, sound, 1.0F);
        });
        helper.runAfterDelay(26, () -> {
            helper.assertTrue(helper.getBlockState(sensor).getValue(SculkSensorBlock.PHASE) != SculkSensorPhase.INACTIVE,
                    "a plain ring did not wake the sculk sensor (the felt check proves nothing)");
            helper.succeed();
        });
    }

    private static void quartzClapper(GameTestHelper helper) {
        ItemStack quartz = withClapper(new ItemStack(CampanileRegistry.IRON_HANDBELL.get()), "quartz_clapper");
        BellParts.Shape s = BellParts.shape(quartz, 10.0D);
        helper.assertTrue(Math.abs(s.mods().discord() - 1.4D) < 1.0E-6D, "quartz Discord is x" + s.mods().discord());
        helper.assertTrue(s.mods().strip() == 1, "quartz strips " + s.mods().strip() + " extra tiers");
        helper.assertTrue(BellParts.cooldownDelta(quartz) == 10, "quartz cooldown delta " + BellParts.cooldownDelta(quartz));
        helper.assertTrue(s.pitch() > 1.0F, "quartz did not raise the pitch");
        ItemStack bone = withClapper(new ItemStack(CampanileRegistry.IRON_HANDBELL.get()), "bone_clapper");
        helper.assertTrue(Math.abs(BellParts.shape(bone, 10.0D).radius() - 13.0D) < 1.0E-6D, "bone reach is not +3");
        helper.assertTrue(BellParts.extraWear(bone) == 1, "bone wears " + BellParts.extraWear(bone) + " extra");
        helper.succeed();
    }

    private static void clapperSwap(GameTestHelper helper) {
        BlockPos at = new BlockPos(1, 1, 1);
        helper.setBlock(at, CampanileRegistry.TUNING_ANVIL.get());
        TuningAnvilBlockEntity anvil = helper.getBlockEntity(at, TuningAnvilBlockEntity.class);
        helper.assertTrue(anvil.fitClapper(new ItemStack(CampanileRegistry.FELT_CLAPPER.get())) == null,
                "a clapper fitted to an empty anvil");
        anvil.setHeld(tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "undead", 3));
        ItemStack first = anvil.fitClapper(new ItemStack(CampanileRegistry.FELT_CLAPPER.get()));
        helper.assertTrue(first != null && first.isEmpty(), "the first clapper gave something back");
        helper.assertTrue(anvil.fitClapper(new ItemStack(CampanileRegistry.FELT_CLAPPER.get())) == null,
                "the same clapper fitted twice");
        ItemStack back = anvil.fitClapper(new ItemStack(CampanileRegistry.BONE_CLAPPER.get()));
        helper.assertTrue(back != null && back.is(CampanileRegistry.FELT_CLAPPER.get()), "the felt clapper was not returned");
        ItemStack bell = anvil.take();
        helper.assertTrue(Campanile.id("bone_clapper").equals(bell.get(CampanileRegistry.CLAPPER.get())),
                "the bone clapper is not fitted");
        helper.assertTrue(bell.get(CampanileRegistry.TUNING.get()).rung() == 3, "fitting a clapper changed the tuning");
        helper.succeed();
    }

    // ------------------------------------------------------------ week 3
    private static Wolf pet(GameTestHelper helper, Player owner, Vec3 at) {
        Wolf wolf = helper.spawn(net.minecraft.world.entity.EntityTypes.WOLF, at);
        wolf.tame(owner);
        return wolf;
    }

    private static void hearthRecall(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player mine = helper.makeMockPlayer(GameType.SURVIVAL);
        Player other = helper.makeMockPlayer(GameType.SURVIVAL);
        Wolf own = pet(helper, mine, new Vec3(1.5D, 1.0D, 1.5D));
        Wolf stray = pet(helper, other, new Vec3(5.5D, 1.0D, 1.5D));
        stray.setNoAi(true);
        helper.setBlock(new BlockPos(3, 1, 8), Blocks.CAMPFIRE);
        ItemStack bell = new ItemStack(CampanileRegistry.HEARTH_BELL.get());
        Vec3 c = helper.absoluteVec(new Vec3(3.5D, 2.0D, 8.5D));
        // Ground navigation only plans once the wolf has landed, so ring after the pets settle.
        helper.runAfterDelay(10, () -> {
            int called = Ring.ringStack(level, c, mine, 16.0D, 1.0D, bell, Campanile.id("bell.gold"), 1.0F);
            helper.assertTrue(called == 1, "the hearthbell called " + called + " pets, wanted 1");
            helper.assertTrue(own.hasEffect(CampanileRegistry.LULLED) && own.hasEffect(MobEffects.REGENERATION),
                    "the ringer's wolf was not calmed and healed");
            helper.assertTrue(own.getNavigation().isInProgress(), "the ringer's wolf is not walking home");
            helper.assertTrue(!stray.hasEffect(CampanileRegistry.LULLED), "another player's wolf answered the bell");
            helper.assertTrue(bell.getOrDefault(CampanileRegistry.CALLS.get(), 0) == 1, "the call did not ring the bell in");
            Ring.ringStack(level, c, null, 16.0D, 1.0D, bell, Campanile.id("bell.gold"), 1.0F);
            helper.assertTrue(stray.hasEffect(CampanileRegistry.LULLED), "a redstone ring skipped another player's wolf");
            helper.succeed();
        });
    }

    private static void hearthSitting(GameTestHelper helper) {
        Player mine = helper.makeMockPlayer(GameType.SURVIVAL);
        Wolf wolf = pet(helper, mine, new Vec3(1.5D, 1.0D, 1.5D));
        wolf.setOrderedToSit(true);
        wolf.setInSittingPose(true);
        ItemStack bell = new ItemStack(CampanileRegistry.HEARTH_BELL.get());
        int called = Ring.ringStack(helper.getLevel(), helper.absoluteVec(new Vec3(3.5D, 2.0D, 8.5D)), mine, 16.0D,
                1.0D, bell, Campanile.id("bell.gold"), 1.0F);
        helper.assertTrue(called == 0, "a sitting wolf was called");
        helper.assertTrue(wolf.isOrderedToSit() && !wolf.getNavigation().isInProgress(), "the sitting wolf stood up");
        helper.assertTrue(wolf.hasEffect(CampanileRegistry.LULLED), "the sitting wolf was not calmed");
        helper.succeed();
    }

    private static void hearthHealCap(GameTestHelper helper) {
        HearthRule rule = HearthRule.of(new ItemStack(CampanileRegistry.HEARTH_BELL.get()));
        helper.assertTrue(rule != null, "no hearth rule for the hearthbell");
        Mob villager = still(helper, net.minecraft.world.entity.EntityTypes.VILLAGER, new Vec3(2.5D, 1.0D, 2.5D));
        long now = helper.getLevel().getGameTime();
        helper.assertTrue(rule.heal(villager, now), "the first heal was refused");
        helper.assertTrue(villager.getEffect(MobEffects.REGENERATION).getDuration() == rule.healTicks(),
                "Regeneration did not last " + rule.healTicks() + " ticks");
        villager.removeAllEffects();
        helper.assertTrue(!rule.heal(villager, now + rule.healImmunity() - 1), "a second heal inside the window");
        helper.assertTrue(!villager.hasEffect(MobEffects.REGENERATION), "the refused heal still healed");
        helper.assertTrue(rule.heal(villager, now + rule.healImmunity()), "the heal never came back");
        helper.succeed();
    }

    // ------------------------------------------------------------ week 4
    private static void mendCracked(GameTestHelper helper) {
        BlockPos at = new BlockPos(1, 1, 1);
        helper.setBlock(at, CampanileRegistry.TUNING_ANVIL.get());
        TuningAnvilBlockEntity anvil = helper.getBlockEntity(at, TuningAnvilBlockEntity.class);
        anvil.setHeld(tunedBell(CampanileRegistry.COPPER_HANDBELL.get(), "undead", 0));
        helper.assertTrue(anvil.strike(BellTune.NOMINAL, 1) == TuningAnvilBlockEntity.Strike.CRACKED,
                "the over-strike did not crack the bell");
        helper.assertTrue(BrazingRule.cracked(anvil.held()), "the crack left no cracked mark");
        helper.assertTrue(!anvil.mend(), "a bell mended with nothing loaded");
        helper.assertTrue(anvil.load(new ItemStack(CampanileRegistry.BRAZING_FLUX.get())), "the flux did not load");
        helper.assertTrue(!anvil.load(new ItemStack(CampanileRegistry.BRAZING_FLUX.get())), "a second flux loaded");
        helper.assertTrue(!anvil.mendReady(), "mend ready without solder");
        helper.assertTrue(anvil.load(new ItemStack(CampanileRegistry.SOLDER_WIRE.get())), "the solder did not load");
        helper.assertTrue(anvil.mend(), "the loaded anvil did not mend");
        ItemStack bell = anvil.held();
        helper.assertTrue(!BrazingRule.cracked(bell) && BrazingRule.brazed(bell), "the bell is not brazed");
        helper.assertTrue(anvil.flux().isEmpty() && anvil.solder().isEmpty(), "the mend left flux or solder");
        helper.assertTrue(bell.get(CampanileRegistry.TUNING.get()).voices().equals(List.of(Campanile.id("undead"))),
                "the mend lost the undead tuning");
        anvil.setHeld(bell.copy());
        for (int p = 0; p < 3; p++) {
            while (anvil.strike(p, 1) == TuningAnvilBlockEntity.Strike.MOVED) {
                // raise the note back to its target
            }
        }
        helper.assertTrue(anvil.strike(BellTune.NOMINAL, 1) == TuningAnvilBlockEntity.Strike.NONE,
                "a brazed bell cracked again");
        helper.assertTrue(!BrazingRule.cracked(anvil.held()), "a brazed bell took a crack mark");
        helper.succeed();
    }

    private static void brazedModifiers(GameTestHelper helper) {
        ItemStack bell = tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "undead", 0);
        bell.set(CampanileRegistry.BRAZED.get(), true);
        BellParts.Shape s = BellParts.shape(bell, 10.0D);
        helper.assertTrue(Math.abs(s.radius() - 8.5D) < 1.0E-6D, "brazed reach is " + s.radius());
        helper.assertTrue(Math.abs(s.mods().discord() - 1.25D) < 1.0E-6D, "brazed Discord is x" + s.mods().discord());
        double rad = 10.0D * com.oculifelis.campanile.bell.TuneRules.get().stageRadius()[0];
        Vec3 c = helper.absoluteVec(new Vec3(3.5D, 2.0D, 3.5D));
        Mob far = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(3.5D, 2.0D + rad * 0.9D, 3.5D));
        Mob near = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(3.5D, 2.0D + rad * 0.7D, 3.5D));
        Ring.ringStack(helper.getLevel(), c, null, 10.0D, 1.0D, bell, Campanile.id("bell.iron"), 1.0F);
        helper.assertTrue(!far.hasEffect(MobEffects.WEAKNESS), "the brazed ring reached 0.9x");
        helper.assertTrue(near.hasEffect(MobEffects.WEAKNESS), "the brazed ring missed 0.7x");
        ItemStack cracked = tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "undead", 0);
        cracked.set(CampanileRegistry.CRACKED.get(), true);
        helper.assertTrue(BellParts.shape(cracked, 10.0D).radius() < 8.5D && !BellParts.shape(cracked, 10.0D).mods().ringIn(),
                "a cracked bell rings as far as a brazed one or still rings in");
        helper.succeed();
    }

    private static void brazedRingInCap(GameTestHelper helper) {
        com.oculifelis.campanile.bell.TuneRules r = com.oculifelis.campanile.bell.TuneRules.get();
        ItemStack bell = tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "undead", r.perfectAt() + 3);
        BrazingRule.mend(bell);
        helper.assertTrue(bell.get(CampanileRegistry.TUNING.get()).rung() == r.trueAt(), "the mend kept a perfect rung count");
        bell.set(CampanileRegistry.TUNING.get(), withRung(bell.get(CampanileRegistry.TUNING.get()), r.trueAt() - 1));
        still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(3.5D, 3.0D, 3.5D));
        Vec3 c = helper.absoluteVec(new Vec3(3.5D, 2.0D, 3.5D));
        for (int i = 0; i < r.perfectAt() + 2; i++) {
            Ring.ringStack(helper.getLevel(), c, null, 10.0D, 1.0D, bell, Campanile.id("bell.iron"), 1.0F);
        }
        BellTune t = bell.get(CampanileRegistry.TUNING.get());
        helper.assertTrue(t.rung() == r.trueAt() && t.stage() == 1, "the brazed bell reached rung " + t.rung());
        helper.succeed();
    }

    // ------------------------------------------------------------ week 5
    private static void tasselCooldown(GameTestHelper helper) {
        ItemStack plain = new ItemStack(CampanileRegistry.COPPER_HANDBELL.get());
        ItemStack tied = plain.copy();
        tied.set(CampanileRegistry.TASSEL.get(), new ChordDrones.Tassel(-1, java.util.Optional.empty()));
        int base = 20;
        helper.assertTrue(ChordDrones.cooldown(plain, base) == 20, "an untied bell cooldown changed");
        helper.assertTrue(ChordDrones.cooldown(tied, base) == 17, "a tassel took " + (20 - ChordDrones.cooldown(tied, base)));
        helper.assertTrue(ChordDrones.cooldown(tied, 16) == 15, "the tassel went under 15 ticks");
        helper.assertTrue(ChordDrones.cooldown(tied, 10) == 10, "the tassel raised a short cooldown");
        helper.succeed();
    }

    private static int discordTicks(GameTestHelper helper, ItemStack bell, double x) {
        Mob z = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(x, 2.0D, 1.5D));
        z.getAttribute(com.fundamentum.damage.Elements.FIRE.resistance()).setBaseValue(0.5D);
        Ring.ringStack(helper.getLevel(), helper.absoluteVec(new Vec3(x, 2.0D, 1.5D)), null, 1.5D, 1.0D, bell,
                Campanile.id("bell.iron"), 1.0F);
        net.minecraft.world.effect.MobEffectInstance d = z.getEffect(CampanileRegistry.DISCORD);
        return d == null ? 0 : d.getDuration();
    }

    private static ItemStack fireBell() {
        BellTune t = BellTune.root(com.fundamentum.damage.Elements.FIRE.id());
        for (int p = 0; p < 3; p++) {
            t = t.withNote(p, t.target(p));
        }
        ItemStack bell = new ItemStack(CampanileRegistry.IRON_HANDBELL.get());
        bell.set(CampanileRegistry.TUNING.get(), new BellTune(t.voices(), t.notes(), 0));
        return bell;
    }

    private static void saltDrone(GameTestHelper helper) {
        ItemStack plain = fireBell();
        ItemStack salted = fireBell();
        salted.set(CampanileRegistry.TASSEL.get(), new ChordDrones.Tassel(0xB02E26, java.util.Optional.of(
                new ChordDrones.Drone(com.fundamentum.damage.Elements.FIRE.id(), true))));
        int a = discordTicks(helper, plain, 1.5D);
        int b = discordTicks(helper, salted, 6.5D);
        helper.assertTrue(a > 0, "the fire bell gave no Discord");
        helper.assertTrue(b - a == ChordDrones.get().saltedBonus(), "salted drone added " + (b - a) + " ticks");
        helper.succeed();
    }

    private static void tasselShears(GameTestHelper helper) {
        BlockPos at = new BlockPos(1, 1, 1);
        helper.setBlock(at, CampanileRegistry.TUNING_ANVIL.get());
        TuningAnvilBlockEntity anvil = helper.getBlockEntity(at, TuningAnvilBlockEntity.class);
        anvil.setHeld(tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "undead", 2));
        ItemStack tassel = new ItemStack(CampanileRegistry.SILK_TASSEL.get());
        tassel.set(net.minecraft.core.component.DataComponents.DYED_COLOR,
                new net.minecraft.world.item.component.DyedItemColor(0x3C44AA));
        tassel.set(CampanileRegistry.DRONE.get(), new ChordDrones.Drone(com.fundamentum.damage.Elements.ICE.id(), false));
        ItemStack old = anvil.fitTassel(tassel);
        helper.assertTrue(old != null && old.isEmpty(), "the first tassel gave something back");
        ItemStack cut = anvil.cutTassel();
        helper.assertTrue(cut != null && cut.is(CampanileRegistry.SILK_TASSEL.get()), "shears gave no tassel");
        net.minecraft.world.item.component.DyedItemColor dye = cut.get(net.minecraft.core.component.DataComponents.DYED_COLOR);
        helper.assertTrue(dye != null && (dye.rgb() & 0xFFFFFF) == 0x3C44AA, "the dye was lost");
        ChordDrones.Drone d = cut.get(CampanileRegistry.DRONE.get());
        helper.assertTrue(d != null && d.element().equals(com.fundamentum.damage.Elements.ICE.id()), "the drone was lost");
        helper.assertTrue(!anvil.held().has(CampanileRegistry.TASSEL.get()), "the bell kept its tassel");
        helper.assertTrue(anvil.cutTassel() == null, "a bare bell gave a tassel");
        helper.succeed();
    }

    // ------------------------------------------------------------ week 7
    static ItemStack fireHarmonica() {
        ItemStack h = new ItemStack(CampanileRegistry.GLASS_HARMONICA.get());
        com.oculifelis.campanile.item.GlassHarmonicaItem.tune(h, com.fundamentum.damage.Elements.FIRE.id());
        return h;
    }

    private static void harmonicaDiscord(GameTestHelper helper) {
        ItemStack h = fireHarmonica();
        BellTune t = h.get(CampanileRegistry.TUNING.get());
        helper.assertTrue(t != null && t.voices().size() == 1, "the harmonica did not take the fire tuning");
        for (int p = 0; p < 3; p++) {
            helper.assertTrue(t.note(p) == t.target(p), "harmonica note " + p + " is not true");
        }
        double glass = BellParts.shape(h, 9.0D).mods().discord();
        double iron = BellParts.shape(tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "undead", 0), 9.0D).mods().discord();
        helper.assertTrue(Math.abs(glass - 1.5D * iron) < 1.0E-6D, "harmonica Discord is x" + glass + " against " + iron);
        com.oculifelis.campanile.bell.GlassHarmonica g = com.oculifelis.campanile.bell.GlassHarmonica.get();
        helper.assertTrue(Math.abs(g.discordFor(true) - 1.7D) < 1.0E-6D, "lunar Discord is x" + g.discordFor(true));
        double lunar = g.mods().times(g.lunarMods()).discord();
        helper.assertTrue(Math.abs(lunar - 1.7D) < 1.0E-6D, "lunar ring mods give x" + lunar);
        helper.assertTrue(!com.oculifelis.campanile.bell.GlassHarmonica.accepts(Campanile.id("undead")),
                "glass took a creature tuning");
        helper.succeed();
    }

    private static void harmonicaWear(GameTestHelper helper) {
        ItemStack h = fireHarmonica();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(helper.absoluteVec(new Vec3(2.5D, 1.0D, 2.5D)));
        com.oculifelis.campanile.item.GlassHarmonicaItem item =
                (com.oculifelis.campanile.item.GlassHarmonicaItem) h.getItem();
        boolean lunar = com.oculifelis.campanile.item.GlassHarmonicaItem.ring(helper.getLevel(), player, h, item.bell());
        helper.assertTrue(!lunar, "a plain harmonica rang lunar");
        helper.assertTrue(h.getMaxDamage() == 96 && h.getDamageValue() == 1,
                "harmonica wear is " + h.getDamageValue() + " of " + h.getMaxDamage());
        helper.succeed();
    }

    private static void harmonicaAnvil(GameTestHelper helper) {
        BlockPos at = new BlockPos(1, 1, 1);
        helper.setBlock(at, CampanileRegistry.TUNING_ANVIL.get());
        TuningAnvilBlockEntity anvil = helper.getBlockEntity(at, TuningAnvilBlockEntity.class);
        anvil.setHeld(fireHarmonica());
        BellTune before = anvil.held().get(CampanileRegistry.TUNING.get());
        helper.assertTrue(anvil.strike(0, 1) == TuningAnvilBlockEntity.Strike.GLASS, "the hammer struck glass");
        helper.assertTrue(before.equals(anvil.held().get(CampanileRegistry.TUNING.get())), "a strike moved a glass note");
        helper.assertTrue(anvil.held().getDamageValue() == 0, "a strike wore the harmonica");
        helper.assertTrue(anvil.tune(new ItemStack(net.minecraft.world.item.Items.BONE), false) == null,
                "the anvil tuned glass to a creature");
        helper.assertTrue(before.equals(anvil.held().get(CampanileRegistry.TUNING.get())), "a bone changed the tuning");
        helper.succeed();
    }

    private static void harmonicaCloth(GameTestHelper helper) {
        ItemStack h = fireHarmonica();
        h.setDamageValue(30);
        ItemStack out = com.oculifelis.campanile.recipe.HarmonicaRepairRecipe.repaired(h);
        helper.assertTrue(out.getDamageValue() == 6, "a cloth left wear " + out.getDamageValue());
        helper.assertTrue(h.getDamageValue() == 30, "the input stack was changed");
        h.setDamageValue(10);
        helper.assertTrue(com.oculifelis.campanile.recipe.HarmonicaRepairRecipe.repaired(h).getDamageValue() == 0,
                "a cloth repaired past full");
        helper.assertTrue(out.get(CampanileRegistry.TUNING.get()) != null, "the cloth wiped the tuning");
        helper.succeed();
    }

    private static BellTune withRung(BellTune t, int rung) {
        return new BellTune(t.voices(), t.notes(), rung);
    }

    // ------------------------------------------------------------ week 13
    private static com.oculifelis.campanile.block.CarillonFrameBlockEntity frame(GameTestHelper helper, BlockPos pos,
                                                                              int bells) {
        helper.setBlock(pos, CampanileRegistry.CARILLON_FRAME.get());
        com.oculifelis.campanile.block.CarillonFrameBlockEntity be =
                helper.getBlockEntity(pos, com.oculifelis.campanile.block.CarillonFrameBlockEntity.class);
        net.minecraft.world.item.Item[] kinds = {CampanileRegistry.IRON_HANDBELL.get(),
                CampanileRegistry.COPPER_HANDBELL.get(), CampanileRegistry.GOLD_HANDBELL.get(),
                CampanileRegistry.IRON_HANDBELL.get()};
        for (int i = 0; i < bells; i++) {
            helper.assertTrue(be.insert(new ItemStack(kinds[i])), "bell " + i + " would not hang");
        }
        return be;
    }

    private static void carillonSequence(GameTestHelper helper) {
        com.oculifelis.campanile.block.CarillonFrameBlockEntity be = frame(helper, new BlockPos(1, 1, 1), 3);
        long now = helper.getLevel().getGameTime();
        int[] got = new int[4];
        for (int i = 0; i < 4; i++) {
            got[i] = be.step(helper.getLevel(), now + 15L * i);
        }
        helper.assertTrue(got[0] == 0 && got[1] == 1 && got[2] == 2 && got[3] == 0,
                "slots rang " + java.util.Arrays.toString(got));
        helper.assertTrue(be.step(helper.getLevel(), now + 50L) == -1, "a pulse inside the step cooldown rang");
        helper.assertTrue(be.cursor() == 1, "the throttled pulse moved the cursor to " + be.cursor());
        helper.assertTrue(!be.insert(new ItemStack(CampanileRegistry.IRON_HANDBELL.get()))
                || be.count() == 4, "the frame took a fifth bell");
        helper.succeed();
    }

    private static void carillonAnalog(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 1, 1);
        com.oculifelis.campanile.block.CarillonFrameBlockEntity be = frame(helper, rel, 4);
        be.toggleMode();
        long now = helper.getLevel().getGameTime();
        helper.assertTrue(be.signal(helper.getLevel(), 9, now) == 2, "power 9 did not ring slot 2");
        helper.assertTrue(be.rung.equals(java.util.List.of(2)), "slots rung " + be.rung);
        BlockPos abs = helper.absolutePos(rel);
        int out = helper.getLevel().getBlockState(abs).getAnalogOutputSignal(helper.getLevel(), abs, Direction.NORTH);
        helper.assertTrue(out == 11, "comparator read " + out);
        helper.assertTrue(be.signal(helper.getLevel(), 14, now + 20) == 3, "power 14 did not ring slot 3");
        helper.assertTrue(be.signal(helper.getLevel(), 14, now + 40) == -1, "an unchanged signal rang again");
        helper.succeed();
    }

    private static void carillonRope(GameTestHelper helper) {
        com.oculifelis.campanile.block.CarillonFrameBlockEntity be = frame(helper, new BlockPos(2, 3, 2), 3);
        helper.setBlock(new BlockPos(2, 2, 2), rope(Direction.Axis.Y));
        helper.setBlock(new BlockPos(2, 1, 2), rope(Direction.Axis.Y));
        BlockPos start = helper.absolutePos(new BlockPos(2, 1, 2));
        com.oculifelis.campanile.block.RopeLine.Trace tr =
                com.oculifelis.campanile.block.RopeLine.pull(helper.getLevel(), start, null);
        helper.assertTrue(tr.bell() != null, "the rope did not reach the frame");
        helper.runAfterDelay(15, () -> com.oculifelis.campanile.block.RopeLine.pull(helper.getLevel(), start, null));
        helper.succeedWhen(() -> helper.assertTrue(be.rung.equals(java.util.List.of(0, 1)), "slots rung " + be.rung));
    }

    private static com.oculifelis.campanile.block.IronKnellBlockEntity knell(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 4, 1), net.minecraft.world.level.block.Blocks.STONE);
        helper.setBlock(new BlockPos(1, 3, 1), CampanileRegistry.IRON_KNELL.get());
        return helper.getBlockEntity(new BlockPos(1, 3, 1), com.oculifelis.campanile.block.IronKnellBlockEntity.class);
    }

    private static void knellLull(GameTestHelper helper) {
        com.oculifelis.campanile.block.IronKnellBlockEntity be = knell(helper);
        net.minecraft.world.entity.monster.skeleton.Skeleton skeleton =
                helper.spawn(net.minecraft.world.entity.EntityTypes.SKELETON, new BlockPos(7, 1, 1));
        net.minecraft.world.entity.animal.cow.Cow cow =
                helper.spawn(net.minecraft.world.entity.EntityTypes.COW, new BlockPos(7, 1, 7));
        skeleton.setTarget(cow);
        helper.assertTrue(skeleton.getTarget() == cow, "the skeleton never took its target");
        helper.assertTrue(be.toll(helper.getLevel(), null, false), "the knell did not toll");
        helper.assertTrue(skeleton.hasEffect(CampanileRegistry.LULLED), "the skeleton was not lulled");
        helper.assertTrue(skeleton.getTarget() == null, "the skeleton kept its target");
        helper.assertTrue(!cow.hasEffect(CampanileRegistry.LULLED), "the cow was lulled");
        helper.assertTrue(!be.toll(helper.getLevel(), null, false), "the knell tolled inside its cooldown");
        helper.succeed();
    }

    private static void knellSpawner(GameTestHelper helper) {
        com.oculifelis.campanile.block.IronKnellBlockEntity be = knell(helper);
        helper.setBlock(new BlockPos(4, 1, 4), net.minecraft.world.level.block.Blocks.SPAWNER);
        net.minecraft.world.level.block.entity.SpawnerBlockEntity sp = helper.getBlockEntity(new BlockPos(4, 1, 4),
                net.minecraft.world.level.block.entity.SpawnerBlockEntity.class);
        net.minecraft.world.level.Level level = helper.getLevel();
        com.oculifelis.campanile.block.IronKnellBlockEntity.setDelay(level, sp, 50);
        helper.assertTrue(be.toll(helper.getLevel(), null, false), "the knell did not toll");
        int d = com.oculifelis.campanile.block.IronKnellBlockEntity.delayOf(level, sp);
        helper.assertTrue(d == 170, "spawner delay after a toll was " + d);
        int max = com.oculifelis.campanile.block.IronKnellBlockEntity.maxDelayOf(level, sp);
        com.oculifelis.campanile.block.IronKnellBlockEntity.setDelay(level, sp, max - 10);
        be.delaySpawners(helper.getLevel(), com.oculifelis.campanile.bell.MourningToll.get(), 60);
        d = com.oculifelis.campanile.block.IronKnellBlockEntity.delayOf(level, sp);
        helper.assertTrue(d == max, "spawner delay went to " + d + " past its longest " + max);
        helper.succeed();
    }

    private static void knellBoss(GameTestHelper helper) {
        com.oculifelis.campanile.block.IronKnellBlockEntity be = knell(helper);
        net.minecraft.world.entity.boss.wither.WitherBoss wither =
                helper.spawn(net.minecraft.world.entity.EntityTypes.WITHER, new BlockPos(5, 1, 5));
        wither.setNoAi(true);
        helper.assertTrue(be.toll(helper.getLevel(), null, false), "the knell did not toll");
        helper.assertTrue(!wither.hasEffect(CampanileRegistry.LULLED), "the wither was lulled");
        wither.discard();
        helper.succeed();
    }

    private static com.oculifelis.campanile.block.DinnerBellBlockEntity dinnerBell(GameTestHelper helper, BlockPos at) {
        helper.setBlock(at.north(), net.minecraft.world.level.block.Blocks.OAK_FENCE);
        helper.setBlock(at, CampanileRegistry.DINNER_BELL.get().defaultBlockState()
                .setValue(com.oculifelis.campanile.block.DinnerBellBlock.FACING, Direction.SOUTH));
        return helper.getBlockEntity(at, com.oculifelis.campanile.block.DinnerBellBlockEntity.class);
    }

    private static void dinnerMeal(GameTestHelper helper) {
        com.oculifelis.campanile.block.DinnerBellBlockEntity be = dinnerBell(helper, new BlockPos(1, 2, 1));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(5.5D, 1.0D, 1.5D)));
        player.getFoodData().setFoodLevel(15);
        player.getFoodData().setSaturation(0.0F);
        helper.assertTrue(be.ring(helper.getLevel()), "the bell did not ring");
        // A mock player is not in the level, so the ring's player search cannot find it: call it the way the ring does.
        helper.assertTrue(com.oculifelis.campanile.bell.DinnerBell.get().callToTable(helper.getLevel(), player),
                "the player was not called to table");
        helper.assertTrue(player.hasEffect(CampanileRegistry.CALLED_TO_TABLE), "the player was not called to table");
        ItemStack bread = new ItemStack(net.minecraft.world.item.Items.BREAD);
        bread.finishUsingItem(helper.getLevel(), player);
        float plain = player.getFoodData().getSaturationLevel();
        helper.assertTrue(com.oculifelis.campanile.bell.DinnerBell.onMealEaten(player, new ItemStack(net.minecraft.world.item.Items.BREAD)), "no meal bonus");
        float got = player.getFoodData().getSaturationLevel() - plain;
        helper.assertTrue(Math.abs(got - 2.0F) < 0.01F, "the meal gave " + got + " extra saturation");
        helper.assertTrue(!player.hasEffect(CampanileRegistry.CALLED_TO_TABLE), "Called to Table did not clear");
        helper.assertTrue(!com.oculifelis.campanile.bell.DinnerBell.onMealEaten(player, new ItemStack(net.minecraft.world.item.Items.BREAD)), "a second bonus");
        helper.succeed();
    }

    private static void dinnerCooldown(GameTestHelper helper) {
        com.oculifelis.campanile.block.DinnerBellBlockEntity be = dinnerBell(helper, new BlockPos(1, 2, 1));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5D, 1.0D, 1.5D)));
        com.oculifelis.campanile.bell.DinnerBell rule = com.oculifelis.campanile.bell.DinnerBell.get();
        helper.assertTrue(be.ring(helper.getLevel()), "the bell did not ring");
        helper.assertTrue(!be.ring(helper.getLevel()), "the bell rang again inside its cooldown");
        helper.assertTrue(rule.callToTable(helper.getLevel(), player), "the player was not called to table");
        helper.assertTrue(com.oculifelis.campanile.bell.DinnerBell.onMealEaten(player,
                new ItemStack(net.minecraft.world.item.Items.BREAD)), "no meal bonus");
        com.oculifelis.campanile.bell.DinnerBell.onMealEaten(player, new ItemStack(net.minecraft.world.item.Items.BREAD));
        long ate = helper.getLevel().getGameTime();
        helper.assertTrue(!rule.callToTable(helper.getLevel(), player), "called again right after a bonus meal");
        player.getPersistentData().putLong(com.oculifelis.campanile.bell.DinnerBell.LAST_BONUS,
                ate - rule.playerCooldown() + 120);
        helper.assertTrue(!rule.callToTable(helper.getLevel(), player), "called again before the cooldown ended");
        player.getPersistentData().putLong(com.oculifelis.campanile.bell.DinnerBell.LAST_BONUS,
                ate - rule.playerCooldown());
        helper.assertTrue(rule.callToTable(helper.getLevel(), player), "not called once the cooldown ended");
        helper.succeed();
    }

    private static void dinnerTrading(GameTestHelper helper) {
        com.oculifelis.campanile.block.DinnerBellBlockEntity be = dinnerBell(helper, new BlockPos(1, 2, 1));
        net.minecraft.world.entity.npc.villager.Villager idle =
                helper.spawn(net.minecraft.world.entity.EntityTypes.VILLAGER, new BlockPos(7, 1, 7));
        net.minecraft.world.entity.npc.villager.Villager busy =
                helper.spawn(net.minecraft.world.entity.EntityTypes.VILLAGER, new BlockPos(7, 1, 3));
        busy.setTradingPlayer(helper.makeMockPlayer(GameType.SURVIVAL));
        helper.assertTrue(be.ring(helper.getLevel()), "the bell did not ring");
        helper.assertTrue(be.rallied.contains(idle), "the idle villager was not called");
        helper.assertTrue(!be.rallied.contains(busy), "the trading villager was called");
        net.minecraft.world.phys.Vec3 bell = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5D, 1.0D, 1.5D));
        double start = idle.position().distanceTo(bell);
        helper.succeedWhen(() -> helper.assertTrue(idle.position().distanceTo(bell) < start - 2.0D,
                "the idle villager stayed " + idle.position().distanceTo(bell) + " away"));
    }

    // ------------------------------------------------------------ week 16
    private static BellMountBlockEntity boardStand(GameTestHelper helper, BlockPos stand) {
        helper.setBlock(stand.below(), Blocks.STONE);
        BellMountBlockEntity be = mount(helper, stand, CampanileRegistry.IRON_BELL_STAND.get().defaultBlockState(),
                tunedBell(CampanileRegistry.GOLD_HANDBELL.get(), "undead", 0));
        helper.setBlock(stand.south(), CampanileRegistry.RESONANCE_SOUNDBOARD.get().defaultBlockState()
                .setValue(com.oculifelis.campanile.block.ResonanceSoundboardBlock.FACING, Direction.NORTH));
        return be;
    }

    private static void boardCone(GameTestHelper helper) {
        BlockPos stand = new BlockPos(3, 2, 3);
        BellMountBlockEntity be = boardStand(helper, stand);
        double reach = be.reach() * com.oculifelis.campanile.bell.Soundboard.get().forwardMult();
        Mob ahead = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(3.5D, 2.5D, 3.5D - (reach - 1.0D)));
        Mob behind = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(3.5D, 2.5D, 6.5D));
        helper.assertTrue(be.handRing(helper.getLevel(), null), "the stand did not ring");
        helper.assertTrue(ahead.hasEffect(MobEffects.WEAKNESS), "the cone missed a zombie " + (reach - 1.0D) + " ahead");
        helper.assertTrue(!behind.hasEffect(MobEffects.WEAKNESS), "a zombie behind the board was reached");
        helper.succeed();
    }

    private static void boardStack(GameTestHelper helper) {
        BlockPos stand = new BlockPos(3, 2, 3);
        BellMountBlockEntity be = boardStand(helper, stand);
        helper.setBlock(stand.east(), CampanileRegistry.RESONANCE_SOUNDBOARD.get().defaultBlockState()
                .setValue(com.oculifelis.campanile.block.ResonanceSoundboardBlock.FACING, Direction.WEST));
        double reach = be.reach() * com.oculifelis.campanile.bell.Soundboard.get().forwardMult();
        Mob inside = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(3.5D, 2.5D, 3.5D - (reach - 0.5D)));
        Mob past = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(3.5D, 2.5D, 3.5D - (reach + 1.5D)));
        helper.assertTrue(be.handRing(helper.getLevel(), null), "the stand did not ring");
        helper.assertTrue(inside.hasEffect(MobEffects.WEAKNESS), "one board's reach was not given");
        helper.assertTrue(!past.hasEffect(MobEffects.WEAKNESS), "two boards stacked past one board's reach");
        helper.succeed();
    }

    private static void boardLateral(GameTestHelper helper) {
        BlockPos stand = new BlockPos(3, 2, 3);
        BellMountBlockEntity be = boardStand(helper, stand);
        Mob side = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(11.5D, 2.5D, 3.5D));
        Mob ahead = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(3.5D, 2.5D, -4.5D));
        helper.assertTrue(be.handRing(helper.getLevel(), null), "the stand did not ring");
        helper.assertTrue(ahead.hasEffect(MobEffects.WEAKNESS), "the cone missed a zombie 8 ahead");
        helper.assertTrue(!side.hasEffect(MobEffects.WEAKNESS), "a zombie 8 to the side was reached");
        helper.succeed();
    }

    private static int shards(GameTestHelper helper) {
        int n = 0;
        for (net.minecraft.world.entity.item.ItemEntity e : helper.getLevel().getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(
                        helper.absolutePos(BlockPos.ZERO)).inflate(16.0D))) {
            if (e.getItem().is(net.minecraft.world.item.Items.AMETHYST_SHARD)) {
                n += e.getItem().getCount();
            }
        }
        return n;
    }

    private static void strikerHarvest(GameTestHelper helper) {
        BlockPos budding = new BlockPos(5, 2, 1);
        BlockPos bud = new BlockPos(5, 3, 1);
        BlockPos cluster = new BlockPos(5, 2, 2);
        helper.setBlock(budding, net.minecraft.world.level.block.Blocks.BUDDING_AMETHYST);
        helper.setBlock(bud, net.minecraft.world.level.block.Blocks.LARGE_AMETHYST_BUD);
        helper.setBlock(new BlockPos(5, 2, 3), net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK);
        helper.setBlock(cluster, net.minecraft.world.level.block.Blocks.AMETHYST_CLUSTER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING, Direction.NORTH));
        ItemStack bell = withClapper(new ItemStack(CampanileRegistry.IRON_HANDBELL.get()), "amethyst_striker");
        Vec3 c = helper.absoluteVec(new Vec3(1.5D, 2.5D, 2.5D));
        Ring.ringStack(helper.getLevel(), c, null, 8.0D, 1.0D, bell, Campanile.id("bell.iron"), 1.0F);
        helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.AIR, cluster);
        helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.BUDDING_AMETHYST, budding);
        helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.LARGE_AMETHYST_BUD, bud);
        int got = shards(helper);
        helper.assertTrue(got == 4, "the cluster gave " + got + " shards");
        helper.succeed();
    }

    private static void strikerRange(GameTestHelper helper) {
        BlockPos cluster = new BlockPos(9, 2, 1);
        helper.setBlock(cluster.below(), net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK);
        helper.setBlock(cluster, net.minecraft.world.level.block.Blocks.AMETHYST_CLUSTER);
        ItemStack bell = withClapper(new ItemStack(CampanileRegistry.IRON_HANDBELL.get()), "amethyst_striker");
        Vec3 c = helper.absoluteVec(new Vec3(1.5D, 2.5D, 1.5D));
        Ring.ringStack(helper.getLevel(), c, null, 8.0D, 1.0D, bell, Campanile.id("bell.iron"), 1.0F);
        helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.AMETHYST_CLUSTER, cluster);
        helper.assertTrue(shards(helper) == 0, "shards dropped from out of range");
        helper.succeed();
    }

    // ------------------------------------------------------------ week 18
    private static com.oculifelis.campanile.block.CastingCrucibleBlockEntity crucible(GameTestHelper helper,
                                                                                      BlockPos pos, Block under) {
        helper.setBlock(pos.below(), under);
        helper.setBlock(pos, CampanileRegistry.CASTING_CRUCIBLE.get());
        com.oculifelis.campanile.block.CastingCrucibleBlockEntity be =
                helper.getBlockEntity(pos, com.oculifelis.campanile.block.CastingCrucibleBlockEntity.class);
        return be;
    }

    private static void foundryPagoda(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3);
        com.oculifelis.campanile.block.CastingCrucibleBlockEntity be = crucible(helper, pos, Blocks.CAMPFIRE);
        helper.assertTrue(be.insertMold(new ItemStack(CampanileRegistry.MOLD_PAGODA.get())), "the mold did not go in");
        helper.assertTrue(be.insertMetal(new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 6)) == 4,
                "the crucible did not take 4 iron");
        be.setProgress(190);
        helper.succeedWhen(() -> {
            ItemStack out = be.output();
            helper.assertTrue(out.is(CampanileRegistry.IRON_HANDBELL.get()), "no iron bell was cast");
            helper.assertTrue(Campanile.id("pagoda").equals(out.get(CampanileRegistry.BELL_PROFILE.get())),
                    "the bell has no pagoda profile");
            helper.assertTrue(be.mold().isEmpty() && be.metal().isEmpty(), "the mold or metal was left");
            BellParts.Shape s = BellParts.shape(out, 10.0D);
            helper.assertTrue(Math.abs(s.radius() - 11.5D) < 1.0E-6D, "pagoda reach is " + s.radius());
            helper.assertTrue(Math.abs(s.pitch() - Math.pow(2.0D, -3.0D / 12.0D)) < 1.0E-4D, "pagoda pitch is " + s.pitch());
            helper.assertTrue(ChordDrones.cooldown(out, 50) == 60, "pagoda cooldown is " + ChordDrones.cooldown(out, 50));
        });
    }

    private static void foundryFloor(GameTestHelper helper) {
        ItemStack bell = new ItemStack(CampanileRegistry.COPPER_HANDBELL.get());
        bell.set(CampanileRegistry.BELL_PROFILE.get(), Campanile.id("beehive"));
        bell.set(CampanileRegistry.TASSEL.get(), new ChordDrones.Tassel(-1, java.util.Optional.empty()));
        helper.assertTrue(ChordDrones.cooldown(bell, 40) == 29, "beehive and tassel gave " + ChordDrones.cooldown(bell, 40));
        helper.assertTrue(ChordDrones.cooldown(bell, 16) == 15, "a cast bell went under 15 ticks");
        ItemStack pagoda = new ItemStack(CampanileRegistry.GOLD_HANDBELL.get());
        pagoda.set(CampanileRegistry.BELL_PROFILE.get(), Campanile.id("pagoda"));
        helper.assertTrue(Math.abs(BellParts.shape(pagoda, 30.0D).radius() - 24.0D) < 1.0E-6D, "reach passed 24");
        helper.assertTrue(BellParts.shape(bell, 10.0D).mods().push() > 1.1D, "beehive push is not raised");
        helper.succeed();
    }

    private static void foundryCold(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3);
        com.oculifelis.campanile.block.CastingCrucibleBlockEntity be = crucible(helper, pos, Blocks.STONE);
        be.insertMold(new ItemStack(CampanileRegistry.MOLD_FLARED.get()));
        be.insertMetal(new ItemStack(net.minecraft.world.item.Items.COPPER_INGOT, 4));
        be.setProgress(100);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(be.progress() == 100, "a cold pour moved to " + be.progress());
            helper.assertTrue(be.output().isEmpty() && be.metal().getCount() == 4, "a cold pour lost metal");
            helper.assertTrue(!be.lit(), "stone counted as heat");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------ week 19
    /** A keystone at {@code key} with {@code bricks} vault bricks in a ring beside it, air under it. */
    private static com.oculifelis.campanile.block.EchoKeystoneBlockEntity vault(GameTestHelper helper, BlockPos key,
                                                                                int bricks) {
        helper.setBlock(key, CampanileRegistry.ECHO_KEYSTONE.get());
        int n = 0;
        for (int dx = -1; dx <= 1 && n < bricks; dx++) {
            for (int dz = -1; dz <= 1 && n < bricks; dz++) {
                if (dx != 0 || dz != 0) {
                    helper.setBlock(key.offset(dx, 0, dz), CampanileRegistry.ECHO_VAULT_BRICK.get());
                    n++;
                }
            }
        }
        return helper.getBlockEntity(key, com.oculifelis.campanile.block.EchoKeystoneBlockEntity.class);
    }

    private static Mob fireTarget(GameTestHelper helper, Vec3 at) {
        Mob z = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, at);
        z.getAttribute(com.fundamentum.damage.Elements.FIRE.resistance()).setBaseValue(0.5D);
        return z;
    }

    private static int discordOf(Mob z) {
        net.minecraft.world.effect.MobEffectInstance d = z.getEffect(CampanileRegistry.DISCORD);
        return d == null ? 0 : d.getDuration();
    }

    private static void echoHalf(GameTestHelper helper) {
        vault(helper, new BlockPos(4, 4, 4), 8);
        Vec3 spot = new Vec3(4.5D, 2.0D, 4.5D);
        Mob first = fireTarget(helper, spot);
        Ring.ringStack(helper.getLevel(), helper.absoluteVec(spot), null, 5.0D, 1.0D, fireBell(),
                Campanile.id("bell.iron"), 1.0F);
        int direct = discordOf(first);
        helper.assertTrue(direct > 0, "the fire bell gave no Discord");
        first.discard();
        Mob[] late = new Mob[1];
        helper.runAfterDelay(20, () -> late[0] = fireTarget(helper, spot));
        helper.runAfterDelay(30, () -> {
            int echoed = discordOf(late[0]);
            helper.assertTrue(echoed > 0, "the echo gave no Discord");
            int elapsed = 30 - com.oculifelis.campanile.bell.Echo.get().delay();
            helper.assertTrue(Math.abs(echoed + elapsed - direct / 2) <= 2,
                    "echo Discord " + echoed + " (+" + elapsed + " ticks) against direct " + direct);
            helper.succeed();
        });
    }

    private static void echoIncomplete(GameTestHelper helper) {
        com.oculifelis.campanile.block.EchoKeystoneBlockEntity key = vault(helper, new BlockPos(4, 4, 4), 6);
        Ring.ringStack(helper.getLevel(), helper.absoluteVec(new Vec3(4.5D, 2.0D, 4.5D)), null, 5.0D, 1.0D,
                fireBell(), Campanile.id("bell.iron"), 1.0F);
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(key.fired() == 0, "a six-brick vault echoed");
            helper.succeed();
        });
    }

    private static void echoNoLoop(GameTestHelper helper) {
        com.oculifelis.campanile.block.EchoKeystoneBlockEntity a = vault(helper, new BlockPos(2, 4, 2), 8);
        com.oculifelis.campanile.block.EchoKeystoneBlockEntity b = vault(helper, new BlockPos(6, 4, 6), 8);
        Ring.ringStack(helper.getLevel(), helper.absoluteVec(new Vec3(0.5D, 2.5D, 0.5D)), null, 3.0D, 1.0D,
                fireBell(), Campanile.id("bell.iron"), 1.0F);
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(a.fired() == 1, "keystone A echoed " + a.fired() + " times");
            helper.assertTrue(b.fired() == 0, "keystone B echoed the echo " + b.fired() + " times");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------ week 20
    private static ItemStack censer(net.minecraft.resources.Identifier tuning) {
        ItemStack s = new ItemStack(CampanileRegistry.CENSER_BELL.get());
        s.set(CampanileRegistry.TUNING.get(), BellTune.root(tuning));
        return s;
    }

    private static Player censerWearer(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(helper.absoluteVec(new Vec3(2.5D, 2.0D, 4.5D)));
        return player;
    }

    private static void censerParry(GameTestHelper helper) {
        Player player = censerWearer(helper);
        Mob zombie = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(4.5D, 2.0D, 4.5D));
        ItemStack bell = censer(Campanile.id("undead"));
        int n = com.oculifelis.campanile.bell.Censer.parried(helper.getLevel(), player, 4.0F, java.util.List.of(bell));
        helper.assertTrue(n == 1, "the parry reached " + n + " mobs, wanted 1");
        net.minecraft.world.effect.MobEffectInstance lull = zombie.getEffect(CampanileRegistry.LULLED);
        helper.assertTrue(lull != null && lull.getDuration() == 60, "the zombie was not lulled for 60 ticks");
        helper.assertTrue(zombie.getDeltaMovement().x > 0.1D, "the zombie was not pushed away");
        helper.assertTrue(bell.getDamageValue() == 1, "the censer bell wore by " + bell.getDamageValue());
        helper.succeed();
    }

    private static void censerCooldown(GameTestHelper helper) {
        Player player = censerWearer(helper);
        still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(4.5D, 2.0D, 4.5D));
        ItemStack bell = censer(Campanile.id("undead"));
        java.util.List<ItemStack> worn = java.util.List.of(bell);
        com.oculifelis.campanile.bell.Censer.parried(helper.getLevel(), player, 4.0F, worn);
        helper.runAfterDelay(20, () -> {
            int n = com.oculifelis.campanile.bell.Censer.parried(helper.getLevel(), player, 4.0F, worn);
            helper.assertTrue(n == 0 && bell.getDamageValue() == 1, "the censer bell rang inside its cooldown");
        });
        helper.runAfterDelay(82, () -> {
            int n = com.oculifelis.campanile.bell.Censer.parried(helper.getLevel(), player, 4.0F, worn);
            helper.assertTrue(n == 1 && bell.getDamageValue() == 2, "the censer bell did not ring after its cooldown");
            helper.succeed();
        });
    }

    private static void censerZero(GameTestHelper helper) {
        Player player = censerWearer(helper);
        Mob zombie = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(4.5D, 2.0D, 4.5D));
        ItemStack bell = censer(Campanile.id("undead"));
        int n = com.oculifelis.campanile.bell.Censer.parried(helper.getLevel(), player, 0.0F, java.util.List.of(bell));
        helper.assertTrue(n == 0 && !zombie.hasEffect(CampanileRegistry.LULLED), "a zero-damage block rang the bell");
        helper.assertTrue(bell.getDamageValue() == 0, "a zero-damage block wore the bell");
        helper.succeed();
    }

    private static void censerElement(GameTestHelper helper) {
        Player player = censerWearer(helper);
        Mob hot = fireTarget(helper, new Vec3(4.5D, 2.0D, 4.5D));
        Mob far = fireTarget(helper, new Vec3(8.5D, 2.0D, 4.5D));
        ItemStack bell = censer(com.fundamentum.damage.Elements.FIRE.id());
        com.oculifelis.campanile.bell.Censer.parried(helper.getLevel(), player, 4.0F, java.util.List.of(bell));
        helper.assertTrue(discordOf(hot) == 60, "the near fire zombie got " + discordOf(hot) + " Discord ticks");
        helper.assertTrue(discordOf(far) == 0, "a zombie 6 blocks off got Discord");
        helper.assertTrue(!hot.hasEffect(CampanileRegistry.LULLED), "an element-tuned censer lulled");
        helper.succeed();
    }

    // ------------------------------------------------------------ week 21
    private static ItemStack muffledAnklet(boolean muted) {
        ItemStack s = new ItemStack(CampanileRegistry.BELL_ANKLET.get());
        s.set(CampanileRegistry.TUNING.get(), BellTune.root(Campanile.id("undead")));
        s.set(CampanileRegistry.MUFFLER.get(), new com.oculifelis.campanile.bell.Muffler.State(-1, muted));
        return s;
    }

    private static void mufflerMute(GameTestHelper helper) {
        BlockPos sensor = new BlockPos(3, 1, 3);
        helper.setBlock(sensor, Blocks.SCULK_SENSOR);
        Player player = censerWearer(helper);
        ItemStack anklet = muffledAnklet(true);
        boolean rang = com.oculifelis.campanile.event.CampanileEvents.ringWorn(helper.getLevel(), player, anklet,
                helper.getLevel().damageSources().fall());
        helper.assertTrue(!rang, "a muted anklet rang on a fall");
        helper.assertTrue(!player.getCooldowns().isOnCooldown(anklet), "a muted anklet went on cooldown");
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(helper.getBlockState(sensor).getValue(SculkSensorBlock.PHASE) == SculkSensorPhase.INACTIVE,
                    "a muted anklet woke a sculk sensor");
            helper.succeed();
        });
    }

    private static void mufflerSoft(GameTestHelper helper) {
        Player player = censerWearer(helper);
        ItemStack anklet = muffledAnklet(false);
        boolean rang = com.oculifelis.campanile.event.CampanileEvents.ringWorn(helper.getLevel(), player, anklet,
                helper.getLevel().damageSources().fall());
        helper.assertTrue(rang, "an armed muffled anklet did not ring on a fall");
        float v = com.oculifelis.campanile.bell.Muffler.volumeOf(anklet);
        helper.assertTrue(Math.abs(v - 0.6F) < 1.0E-4F, "a muffled anklet rings at volume x" + v);
        helper.assertTrue(com.oculifelis.campanile.bell.Muffler.volumeOf(new ItemStack(CampanileRegistry.BELL_ANKLET.get())) == 1.0F,
                "a bare anklet rings softer");
        Boolean muted = com.oculifelis.campanile.bell.Muffler.toggle(List.of(anklet));
        helper.assertTrue(Boolean.TRUE.equals(muted) && com.oculifelis.campanile.bell.Muffler.of(anklet).muted(),
                "the hand toggle did not mute the anklet");
        com.oculifelis.campanile.bell.Muffler.toggle(List.of(anklet));
        helper.assertTrue(!com.oculifelis.campanile.bell.Muffler.of(anklet).muted(), "the hand toggle did not arm it again");
        helper.succeed();
    }

    private static void mufflerShadow(GameTestHelper helper) {
        // a closed stone box around (2, 2, 2) for the dark half
        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 4; y++) {
                for (int z = 1; z <= 3; z++) {
                    boolean inside = x == 2 && z == 2 && (y == 2 || y == 3);
                    helper.setBlock(new BlockPos(x, y, z), inside ? Blocks.AIR : Blocks.STONE);
                }
            }
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(helper.absoluteVec(new Vec3(2.5D, 2.0D, 2.5D)));
        com.oculifelis.campanile.bell.Muffler rule = com.oculifelis.campanile.bell.Muffler.DEFAULT;
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(com.oculifelis.campanile.bell.Muffler.shadowed(player, rule, true),
                    "a lens wearer in a dark box was not in shadow");
            helper.assertTrue(!com.oculifelis.campanile.bell.Muffler.shadowed(player, rule, false),
                    "shadow muting worked without a lens");
            helper.setBlock(new BlockPos(2, 4, 2), Blocks.GLOWSTONE);
        });
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(!com.oculifelis.campanile.bell.Muffler.shadowed(player, rule, true),
                    "a lens wearer beside glowstone was still in shadow");
            helper.succeed();
        });
    }

    private static void mufflerShears(GameTestHelper helper) {
        ItemStack pin = new ItemStack(CampanileRegistry.CHIME_PIN.get());
        ItemStack muffler = new ItemStack(CampanileRegistry.WOOL_MUFFLER.get());
        muffler.set(net.minecraft.core.component.DataComponents.DYED_COLOR,
                new net.minecraft.world.item.component.DyedItemColor(0xB02E26));
        var attach = com.oculifelis.campanile.recipe.MufflerRecipe.ATTACH;
        var detach = com.oculifelis.campanile.recipe.MufflerRecipe.DETACH;
        var in = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, List.of(pin, muffler));
        helper.assertTrue(attach.matches(in, helper.getLevel()), "a chime pin and a muffler did not match");
        ItemStack wrapped = attach.assemble(in);
        var st = com.oculifelis.campanile.bell.Muffler.of(wrapped);
        helper.assertTrue(st != null && st.color() == 0xB02E26 && !st.muted(), "the wrapped pin lost the dye or came muted");
        var cut = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, List.of(wrapped, new ItemStack(net.minecraft.world.item.Items.SHEARS)));
        helper.assertTrue(detach.matches(cut, helper.getLevel()) && !attach.matches(cut, helper.getLevel()),
                "the shears recipe did not match a wrapped pin");
        ItemStack back = detach.assemble(cut);
        helper.assertTrue(back.is(CampanileRegistry.WOOL_MUFFLER.get()), "shears did not give the muffler back");
        var dye = back.get(net.minecraft.core.component.DataComponents.DYED_COLOR);
        helper.assertTrue(dye != null && (dye.rgb() & 0xFFFFFF) == 0xB02E26, "the recovered muffler lost its dye");
        var left = detach.getRemainingItems(cut);
        helper.assertTrue(left.get(0).is(CampanileRegistry.CHIME_PIN.get())
                && com.oculifelis.campanile.bell.Muffler.of(left.get(0)) == null, "the pin did not come back bare");
        helper.assertTrue(left.get(1).is(net.minecraft.world.item.Items.SHEARS) && left.get(1).getDamageValue() == 1,
                "the shears were not kept and worn by 1");
        helper.assertTrue(!detach.matches(net.minecraft.world.item.crafting.CraftingInput.of(2, 1,
                List.of(pin, new ItemStack(net.minecraft.world.item.Items.SHEARS))), helper.getLevel()),
                "shears matched a bare pin");
        helper.succeed();
    }

    // ------------------------------------------------------------ week 22
    /** Stand-in spirit rooms for the week 22 tests: absolute heart positions and the tick each last answered. */
    private static final Map<BlockPos, Long> SPIRIT_ROOMS = new java.util.HashMap<>();
    private static boolean spiritListening;

    private static void listenForSpiritBell() {
        if (spiritListening) {
            return;
        }
        spiritListening = true;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (com.oculifelis.campanile.api.SpiritBellEvent e) -> {
                    for (Map.Entry<BlockPos, Long> room : SPIRIT_ROOMS.entrySet()) {
                        if (room.getKey().distSqr(e.pos()) > e.roomRadius() * e.roomRadius()) {
                            continue;
                        }
                        long now = e.level().getGameTime();
                        if (now - room.getValue() >= e.roomCooldown()) {
                            room.setValue(now);
                            e.answer();
                        }
                        return;
                    }
                });
    }

    private static int ringSpirit(GameTestHelper helper, Vec3 at) {
        return Ring.ringStack(helper.getLevel(), helper.absoluteVec(at), null, 12.0D, 1.0D,
                new ItemStack(CampanileRegistry.HOLLOW_CAST_BELL.get()), Campanile.id("bell.amethyst"), 1.1F);
    }

    private static void spiritReveal(GameTestHelper helper) {
        Mob witch = still(helper, net.minecraft.world.entity.EntityTypes.WITCH, new Vec3(8.5D, 2.0D, 1.5D));
        witch.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.INVISIBILITY, 400));
        Mob far = still(helper, net.minecraft.world.entity.EntityTypes.WITCH, new Vec3(0.5D, 2.0D, 15.5D));
        far.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.INVISIBILITY, 400));
        ringSpirit(helper, new Vec3(0.5D, 2.0D, 1.5D));
        var glow = witch.getEffect(MobEffects.GLOWING);
        helper.assertTrue(glow != null && glow.getDuration() > 50 && glow.getDuration() <= 60,
                "an invisible witch 8 blocks away did not glow for 60 ticks");
        helper.assertTrue(!far.hasEffect(MobEffects.GLOWING), "an invisible witch 15 blocks away glowed");
        helper.succeed();
    }

    private static void spiritLull(GameTestHelper helper) {
        Mob blaze = still(helper, net.minecraft.world.entity.EntityTypes.BLAZE, new Vec3(5.5D, 2.0D, 1.5D));
        Mob zombie = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(5.5D, 2.0D, 3.5D));
        ringSpirit(helper, new Vec3(0.5D, 2.0D, 1.5D));
        var lull = blaze.getEffect(CampanileRegistry.LULLED);
        helper.assertTrue(lull != null && lull.getDuration() > 100, "a blaze was not lulled for 120 ticks");
        helper.assertTrue(!zombie.hasEffect(CampanileRegistry.LULLED), "a zombie was lulled by the spirit bell");
        helper.assertTrue(!zombie.hasEffect(MobEffects.GLOWING), "a visible zombie was made to glow");
        helper.succeed();
    }

    private static void spiritRoom(GameTestHelper helper) {
        listenForSpiritBell();
        BlockPos heart = helper.absolutePos(new BlockPos(2, 2, 2));
        SPIRIT_ROOMS.put(heart, Long.MIN_VALUE / 2);
        Mob blaze = still(helper, net.minecraft.world.entity.EntityTypes.BLAZE, new Vec3(4.5D, 2.0D, 2.5D));
        int first = ringSpirit(helper, new Vec3(1.5D, 2.0D, 1.5D));
        helper.assertTrue(first == 1 && !blaze.hasEffect(CampanileRegistry.LULLED),
                "a nearby spirit room did not take the first ring");
        helper.runAfterDelay(20, () -> {
            int second = ringSpirit(helper, new Vec3(1.5D, 2.0D, 1.5D));
            helper.assertTrue(blaze.hasEffect(CampanileRegistry.LULLED) && second >= 1,
                    "the room answered again inside its 120 tick cooldown");
            SPIRIT_ROOMS.remove(heart);
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- week 23: Storm Bell
    private static final List<com.oculifelis.campanile.api.StormBellTollEvent> STORM_TOLLS =
            new java.util.concurrent.CopyOnWriteArrayList<>();
    private static boolean stormListening;

    private static void listenForStormBell() {
        if (stormListening) {
            return;
        }
        stormListening = true;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (com.oculifelis.campanile.api.StormBellTollEvent e) -> STORM_TOLLS.add(e));
    }

    private static List<com.oculifelis.campanile.api.StormBellTollEvent> tollsAt(BlockPos abs) {
        return STORM_TOLLS.stream().filter(e -> e.pos().equals(abs)).toList();
    }

    /** Hangs a Storm Bell under a stone block at (2, 3, 2), open sky beside it. Returns its absolute position. */
    private static BlockPos hangStormBell(GameTestHelper helper) {
        listenForStormBell();
        helper.setBlock(new BlockPos(2, 4, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 3, 2), CampanileRegistry.STORM_BELL.get());
        BlockPos abs = helper.absolutePos(new BlockPos(2, 3, 2));
        STORM_TOLLS.removeIf(e -> e.pos().equals(abs));
        return abs;
    }

    private static void strike(GameTestHelper helper, Vec3 relative) {
        ServerLevel level = helper.getLevel();
        net.minecraft.world.entity.LightningBolt bolt =
                new net.minecraft.world.entity.LightningBolt(net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT, level);
        Vec3 at = helper.absoluteVec(relative);
        bolt.setPos(at.x, at.y, at.z);
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
    }

    private static int discordTicks(Mob mob) {
        var fx = mob.getEffect(CampanileRegistry.DISCORD);
        return fx == null ? 0 : fx.getDuration();
    }

    private static void stormLightning(GameTestHelper helper) {
        BlockPos bell = hangStormBell(helper);
        Mob pig = still(helper, net.minecraft.world.entity.EntityTypes.PIG, new Vec3(4.5D, 2.0D, 2.5D));
        Mob zombie = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(1.5D, 2.0D, 4.5D));
        helper.runAfterDelay(2, () -> {
            strike(helper, new Vec3(14.5D, 2.0D, 2.5D));
            helper.runAfterDelay(2, () -> {
                List<com.oculifelis.campanile.api.StormBellTollEvent> tolls = tollsAt(bell);
                helper.assertTrue(tolls.size() == 1, "a lightning strike 12 blocks away did not toll the bell once");
                helper.assertTrue(tolls.get(0).thunder() && tolls.get(0).primed(),
                        "the lightning toll was not a thunder toll with the prime pulse");
                helper.assertTrue(pig.hasEffect(CampanileRegistry.LULLED), "the storm toll did not lull the pig");
                helper.assertTrue(discordTicks(zombie) > 80, "the storm toll did not give the zombie long Discord");
                helper.succeed();
            });
        });
    }

    private static void stormManual(GameTestHelper helper) {
        BlockPos bell = hangStormBell(helper);
        Mob zombie = still(helper, net.minecraft.world.entity.EntityTypes.ZOMBIE, new Vec3(1.5D, 2.0D, 4.5D));
        helper.runAfterDelay(2, () -> {
            helper.getLevel().getBlockEntity(bell, CampanileRegistry.STORM_BELL_BE.get())
                    .ifPresent(be -> be.ring(helper.getLevel(), null));
            List<com.oculifelis.campanile.api.StormBellTollEvent> tolls = tollsAt(bell);
            helper.assertTrue(tolls.size() == 1 && !tolls.get(0).thunder(), "a hand toll did not toll once");
            var toll = tolls.get(0);
            helper.assertTrue(toll.primed() == toll.storm(), "a toll outside a storm sent the prime pulse");
            if (!toll.storm()) {
                int d = discordTicks(zombie);
                helper.assertTrue(d > 0 && d <= 80, "a clear sky toll gave the wrong Discord length: " + d);
            }
            helper.succeed();
        });
    }

    private static void stormCooldown(GameTestHelper helper) {
        BlockPos bell = hangStormBell(helper);
        helper.runAfterDelay(2, () -> {
            strike(helper, new Vec3(10.5D, 2.0D, 2.5D));
            helper.runAfterDelay(25, () -> {
                strike(helper, new Vec3(10.5D, 2.0D, 6.5D));
                helper.runAfterDelay(2, () -> {
                    List<com.oculifelis.campanile.api.StormBellTollEvent> tolls = tollsAt(bell);
                    helper.assertTrue(tolls.size() == 1 && tolls.get(0).primed(),
                            "a second strike inside the prime cooldown tolled again: " + tolls.size());
                    helper.succeed();
                });
            });
        });
    }

    // ------------------------------------------------------------ week 24
    private static void masterSave(GameTestHelper helper) {
        BlockPos at = new BlockPos(1, 1, 1);
        helper.setBlock(at, CampanileRegistry.TUNING_ANVIL.get());
        TuningAnvilBlockEntity anvil = helper.getBlockEntity(at, TuningAnvilBlockEntity.class);
        anvil.setHeld(tunedBell(CampanileRegistry.COPPER_HANDBELL.get(), "undead", 0));
        int target = anvil.held().get(CampanileRegistry.TUNING.get()).target(BellTune.NOMINAL);
        helper.assertTrue(anvil.masterStrike(BellTune.NOMINAL, 1, 1) == TuningAnvilBlockEntity.Strike.MASTER_SAVED,
                "the first over-strike was not caught");
        helper.assertTrue(!BrazingRule.cracked(anvil.held()), "the caught over-strike cracked the bell");
        helper.assertTrue(anvil.held().get(CampanileRegistry.TUNING.get()).note(BellTune.NOMINAL) == target,
                "the caught over-strike moved the note");
        helper.assertTrue(anvil.held().getOrDefault(CampanileRegistry.MASTER_SAVES.get(), 0) == 1,
                "the bell did not record its used save");
        helper.assertTrue(!TuningAnvilBlock.saveLeft(anvil.held()), "the bell still shows a save left");
        helper.assertTrue(anvil.masterStrike(BellTune.NOMINAL, 1, 1) == TuningAnvilBlockEntity.Strike.CRACKED,
                "the second over-strike did not crack the bell");
        ItemStack fresh = tunedBell(CampanileRegistry.COPPER_HANDBELL.get(), "undead", 0);
        helper.assertTrue(TuningAnvilBlock.saveLeft(fresh), "a fresh bell has no save");
        helper.succeed();
    }

    private static void masterBrazed(GameTestHelper helper) {
        BlockPos at = new BlockPos(1, 1, 1);
        helper.setBlock(at, CampanileRegistry.TUNING_ANVIL.get());
        TuningAnvilBlockEntity anvil = helper.getBlockEntity(at, TuningAnvilBlockEntity.class);
        ItemStack bell = tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "undead", 0);
        helper.assertTrue(!TuningAnvilBlock.masterRefuses(bell), "the hammer refused a plain bell");
        bell.set(CampanileRegistry.BRAZED.get(), true);
        helper.assertTrue(TuningAnvilBlock.masterRefuses(bell), "the hammer took a brazed bell");
        anvil.setHeld(bell);
        helper.assertTrue(anvil.masterStrike(BellTune.NOMINAL, 1, 1) == TuningAnvilBlockEntity.Strike.NONE,
                "an over-strike on a brazed bell did something");
        helper.assertTrue(anvil.held().getOrDefault(CampanileRegistry.MASTER_SAVES.get(), 0) == 0,
                "a brazed bell spent its save");
        helper.succeed();
    }

    private static void masterCents(GameTestHelper helper) {
        com.oculifelis.campanile.bell.MastersHammer rule = com.oculifelis.campanile.bell.MastersHammer.get();
        helper.assertTrue(rule.stepCents() == 12 && rule.maxSaves() == 1 && rule.costSave() == 8
                && !rule.allowBrazedRetune(), "the masters_hammer table did not load its defaults");
        helper.assertTrue(rule.cents(-2) == -24 && rule.cents(0) == 0, "cents per step is off");
        BlockPos at = new BlockPos(1, 1, 1);
        helper.setBlock(at, CampanileRegistry.TUNING_ANVIL.get());
        TuningAnvilBlockEntity anvil = helper.getBlockEntity(at, TuningAnvilBlockEntity.class);
        anvil.setHeld(tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "undead", 0));
        helper.assertTrue(anvil.masterStrike(BellTune.HUM, -1, 1) == TuningAnvilBlockEntity.Strike.MOVED,
                "striking down failed");
        int[] off = com.oculifelis.campanile.bell.PitchPipe.offsets(anvil.held().get(CampanileRegistry.TUNING.get()));
        helper.assertTrue(rule.cents(off[0]) == -12 && off[1] == 0 && off[2] == 0, "the hum does not read -12 cents");
        helper.assertTrue(anvil.masterStrike(BellTune.HUM, 1, 1) == TuningAnvilBlockEntity.Strike.TRUE,
                "raising the hum back was not true");
        helper.assertTrue(anvil.held().getOrDefault(CampanileRegistry.MASTER_SAVES.get(), 0) == 0,
                "an ordinary strike spent the save");
        helper.succeed();
    }

    // ------------------------------------------------------------ week 25: Processional Staff
    private static ItemStack staffWith(ItemStack upper, ItemStack lower) {
        ItemStack staff = new ItemStack(CampanileRegistry.PROCESSIONAL_STAFF.get());
        com.oculifelis.campanile.bell.ProcessionalStaff.mount(staff, upper);
        com.oculifelis.campanile.bell.ProcessionalStaff.mount(staff, lower);
        return staff;
    }

    private static void staffCadence(GameTestHelper helper) {
        com.oculifelis.campanile.bell.ProcessionalStaff rule = com.oculifelis.campanile.bell.ProcessionalStaff.get();
        helper.assertTrue(rule.window() == 40 && rule.minCooldown() == 15 && rule.distinct(),
                "the processional_staff table did not load its defaults");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5D, 1.0D, 1.5D)));
        ItemStack staff = staffWith(tunedBell(CampanileRegistry.COPPER_HANDBELL.get(), "undead", 0),
                tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "livestock", 0));
        helper.assertTrue(com.oculifelis.campanile.bell.ProcessionalStaff.distinctTunings(staff),
                "two tunings did not read as distinct");
        com.oculifelis.campanile.item.HandbellItem iron = CampanileRegistry.IRON_HANDBELL.get();
        int base = iron.cooldownOf(com.oculifelis.campanile.bell.ProcessionalStaff.bell(staff, 1));
        int first = com.oculifelis.campanile.bell.ProcessionalStaff.ring(helper.getLevel(), player, staff, 0);
        helper.assertTrue(first > 0, "the upper bell did not ring");
        helper.assertTrue(com.oculifelis.campanile.bell.ProcessionalStaff.ring(helper.getLevel(), player, staff, 0) < 0,
                "the upper bell rang again while cooling down");
        helper.runAfterDelay(10, () -> {
            int cd = com.oculifelis.campanile.bell.ProcessionalStaff.ring(helper.getLevel(), player, staff, 1);
            int want = Math.min(base, Math.max(15, Math.round(base * 0.75F)));
            helper.assertTrue(cd == want, "the cadence cooldown was " + cd + ", expected " + want);
            ItemStack upper = com.oculifelis.campanile.bell.ProcessionalStaff.bell(staff, 0);
            helper.assertTrue(upper.get(CampanileRegistry.TUNING.get()) != null, "the upper bell lost its tuning");
            helper.succeed();
        });
    }

    private static void staffSameTuning(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5D, 1.0D, 1.5D)));
        ItemStack staff = staffWith(tunedBell(CampanileRegistry.COPPER_HANDBELL.get(), "undead", 0),
                tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "undead", 0));
        helper.assertTrue(!com.oculifelis.campanile.bell.ProcessionalStaff.distinctTunings(staff),
                "one tuning read as distinct");
        int base = CampanileRegistry.IRON_HANDBELL.get()
                .cooldownOf(com.oculifelis.campanile.bell.ProcessionalStaff.bell(staff, 1));
        com.oculifelis.campanile.bell.ProcessionalStaff.ring(helper.getLevel(), player, staff, 0);
        helper.runAfterDelay(10, () -> {
            int cd = com.oculifelis.campanile.bell.ProcessionalStaff.ring(helper.getLevel(), player, staff, 1);
            helper.assertTrue(cd == base, "a same-tuning ring got " + cd + " instead of the full " + base);
            helper.succeed();
        });
    }

    private static void staffUnmount(GameTestHelper helper) {
        ItemStack bell = tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "arthropod", 7);
        bell.set(CampanileRegistry.CLAPPER.get(), Campanile.id("felt_clapper"));
        ItemStack staff = new ItemStack(CampanileRegistry.PROCESSIONAL_STAFF.get());
        helper.assertTrue(com.oculifelis.campanile.bell.ProcessionalStaff.mount(staff, bell), "the bell did not mount");
        helper.assertTrue(!com.oculifelis.campanile.bell.ProcessionalStaff.mount(staff,
                new ItemStack(net.minecraft.world.item.Items.STICK)), "a stick mounted on the staff");
        ItemStack back = com.oculifelis.campanile.bell.ProcessionalStaff.unmount(staff);
        helper.assertTrue(ItemStack.isSameItemSameComponents(back, bell), "unmounting changed the bell");
        helper.assertTrue(back.get(CampanileRegistry.TUNING.get()).rung() == 7, "the rung count was lost");
        helper.assertTrue(com.oculifelis.campanile.bell.ProcessionalStaff.bell(staff, 0).isEmpty()
                && !staff.has(CampanileRegistry.STAFF_BELLS.get()), "the staff still holds a bell");
        helper.succeed();
    }

    // ------------------------------------------------------------ week 26
    static com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity crown(GameTestHelper helper,
                                                                                    BlockPos pos) {
        helper.setBlock(pos, CampanileRegistry.GRAND_BELFRY_CROWN.get().defaultBlockState());
        return helper.getBlockEntity(pos, com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity.class);
    }

    static BellMountBlockEntity belfryStand(GameTestHelper helper, BlockPos pos, boolean bell) {
        helper.setBlock(pos.below(), Blocks.STONE);
        if (!bell) {
            helper.setBlock(pos, CampanileRegistry.IRON_BELL_STAND.get().defaultBlockState());
            return helper.getBlockEntity(pos, BellMountBlockEntity.class);
        }
        return mount(helper, pos, CampanileRegistry.IRON_BELL_STAND.get().defaultBlockState(),
                tunedBell(CampanileRegistry.IRON_HANDBELL.get(), "undead", 0));
    }

    static int link(GameTestHelper helper, com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity be,
                            BlockPos rel, com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity.LinkResult want) {
        int[] ch = {-1};
        com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity.LinkResult r =
                be.addLink(helper.getLevel(), helper.absolutePos(rel), ch);
        helper.assertTrue(r == want, "linking " + rel + " gave " + r + ", wanted " + want);
        return ch[0];
    }

    private static void belfryAnalogChannels(GameTestHelper helper) {
        com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity be = crown(helper, new BlockPos(1, 2, 3));
        BlockPos[] at = {new BlockPos(3, 2, 1), new BlockPos(5, 2, 1), new BlockPos(3, 2, 3), new BlockPos(5, 2, 3)};
        BellMountBlockEntity[] stands = new BellMountBlockEntity[4];
        for (int i = 0; i < 4; i++) {
            stands[i] = belfryStand(helper, at[i], true);
            int ch = link(helper, be, at[i], com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity.LinkResult.LINKED);
            helper.assertTrue(ch == i, "bell " + i + " took channel " + ch);
        }
        link(helper, be, at[0], com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity.LinkResult.ALREADY);
        belfryStand(helper, new BlockPos(5, 2, 5), false);
        link(helper, be, new BlockPos(5, 2, 5), com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity.LinkResult.FULL);
        helper.assertTrue(be.linkedCount() == 4, "the crown counts " + be.linkedCount() + " links");
        int[] powers = {2, 5, 9, 14};
        for (int i = 0; i < 4; i++) {
            be.signal(helper.getLevel(), powers[i]);
            for (int j = 0; j < 4; j++) {
                int want = j <= i ? 1 : 0;
                helper.assertTrue(stands[j].rings == want, "after power " + powers[i] + " bell " + j + " rang "
                        + stands[j].rings + " times");
            }
        }
        helper.assertTrue(be.lastChannel() == 3, "the last channel reads " + be.lastChannel());
        be.signal(helper.getLevel(), 0);
        helper.runAfterDelay(60, () -> helper.setBlock(new BlockPos(1, 2, 4), Blocks.REDSTONE_BLOCK));
        helper.runAfterDelay(63, () -> {
            helper.assertTrue(stands[3].rings == 2, "a redstone block did not ring channel 4, rings "
                    + stands[3].rings);
            helper.assertTrue(stands[0].rings == 1 && stands[1].rings == 1 && stands[2].rings == 1,
                    "full power rang another channel");
            helper.succeed();
        });
    }

    private static void belfryFeedbackGuard(GameTestHelper helper) {
        com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity be = crown(helper, new BlockPos(1, 2, 3));
        BellMountBlockEntity a = belfryStand(helper, new BlockPos(3, 2, 1), true);
        BellMountBlockEntity b = belfryStand(helper, new BlockPos(5, 2, 1), true);
        ServerLevel level = helper.getLevel();
        link(helper, be, new BlockPos(3, 2, 1), com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity.LinkResult.LINKED);
        helper.assertTrue(be.conduct(level, 0), "channel 1 did not conduct");
        helper.assertTrue(!be.conduct(level, 0), "channel 1 conducted twice in one tick");
        be.clearLinks();
        link(helper, be, new BlockPos(5, 2, 1), com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity.LinkResult.LINKED);
        helper.assertTrue(!be.conduct(level, 0), "a fresh bell on a cooling channel rang");
        helper.assertTrue(a.rings == 1 && b.rings == 0, "rings were " + a.rings + " and " + b.rings);
        helper.runAfterDelay(22, () -> {
            helper.assertTrue(be.conduct(level, 0), "the channel stayed locked past its cooldown");
            helper.assertTrue(b.rings == 1 && be.conducted == 2, "the crown conducted " + be.conducted + " rings");
            helper.succeed();
        });
    }

    private static void belfryPerigeeZenith(GameTestHelper helper) {
        com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity be = crown(helper, new BlockPos(1, 2, 3));
        BellMountBlockEntity dusk = belfryStand(helper, new BlockPos(3, 2, 1), true);
        BellMountBlockEntity zenith = belfryStand(helper, new BlockPos(5, 2, 1), true);
        ServerLevel level = helper.getLevel();
        link(helper, be, new BlockPos(3, 2, 1), com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity.LinkResult.LINKED);
        link(helper, be, new BlockPos(5, 2, 1), com.oculifelis.campanile.block.GrandBelfryCrownBlockEntity.LinkResult.LINKED);
        be.dayTick(level, 17990L, 18010L);
        helper.assertTrue(zenith.rings == 0, "the zenith rang with no Perigee bridge");
        be.setBridges(com.oculifelis.campanile.bell.GrandBelfry.PERIGEE);
        be.dayTick(level, 17990L, 18010L);
        helper.assertTrue(zenith.rings == 1 && dusk.rings == 0, "the zenith rang " + zenith.rings
                + " and dusk " + dusk.rings);
        be.dayTick(level, 24000L + 12490L, 24000L + 12510L);
        helper.assertTrue(dusk.rings == 1, "dusk on the next day did not ring channel 1");
        helper.assertTrue(com.oculifelis.campanile.bell.GrandBelfry.crossed(23990L, 24010L, 0)
                && !com.oculifelis.campanile.bell.GrandBelfry.crossed(100L, 200L, 18000), "the day crossing is wrong");
        helper.succeed();
    }

    private WeekTests() {
    }
}
