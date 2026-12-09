package com.oculifelis.campanile.event;

import com.fundamentum.damage.Elements;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.Accessories;
import com.oculifelis.campanile.bell.Accessory;
import com.oculifelis.campanile.bell.Ring;
import com.oculifelis.campanile.bell.Tuning;
import com.oculifelis.campanile.bell.Tunings;
import com.oculifelis.campanile.item.BellAccessoryItem;
import com.oculifelis.campanile.item.HandbellItem;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import com.oculifelis.campanile.bell.RattleRule;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.Optional;

/** Lulled stops mobs choosing targets; worn bells ring when their wearer is hurt. */
public final class CampanileEvents {
    public static void init() {
        NeoForge.EVENT_BUS.addListener(CampanileEvents::onChangeTarget);
        NeoForge.EVENT_BUS.addListener(CampanileEvents::onDamaged);
        NeoForge.EVENT_BUS.addListener(CampanileEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(CampanileEvents::onFinishEating);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, CampanileEvents::onShieldBlock);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level) || player.isSpectator()) {
            return;
        }
        RattleRule rule = RattleRule.get();
        if ((level.getGameTime() + player.getId()) % rule.scanInterval() != 0) {
            return;
        }
        ItemStack rattle = rattle(player);
        if (!rattle.isEmpty()) {
            rule.scan(level, player, rattle);
        }
    }

    /** The rattle in the offhand, else the one in a Curios belt slot. */
    public static ItemStack rattle(Player player) {
        Item item = CampanileRegistry.WATCHMANS_RATTLE.get();
        if (player.getOffhandItem().is(item)) {
            return player.getOffhandItem();
        }
        return CuriosApi.getCuriosInventory(player).flatMap(inv -> inv.findFirstCurio(item))
                .map(SlotResult::stack).orElse(ItemStack.EMPTY);
    }

    private static void onFinishEating(net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof Player player) {
            com.oculifelis.campanile.bell.DinnerBell.onMealEaten(player, event.getItem());
        }
    }

    /** Week 20: a clean shield block rings the wearer's Swaying Censer Bell. */
    private static void onShieldBlock(net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent event) {
        if (event.getBlocked() && event.getEntity().level() instanceof ServerLevel level) {
            com.oculifelis.campanile.bell.Censer.parried(level, event.getEntity(), event.getBlockedDamage());
        }
    }

    private static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && event.getEntity().hasEffect(CampanileRegistry.LULLED)) {
            event.setCanceled(true);
        }
    }

    private static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Player player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        for (Item item : CampanileRegistry.tunables()) {
            if (item instanceof BellAccessoryItem) {
                tryRing(level, player, item, event.getSource());
            }
        }
    }

    private static void tryRing(ServerLevel level, Player player, Item item, DamageSource source) {
        Optional<SlotResult> found = CuriosApi.getCuriosInventory(player).flatMap(inv -> inv.findFirstCurio(item));
        if (found.isEmpty()) {
            return;
        }
        ringWorn(level, player, found.get().stack(), source);
    }

    /**
     * Rings a worn bell stack hit by {@code source} when its accessory row triggers on it, it is off cooldown and no
     * muffler silences it. A wrapped bell that does ring sounds softer.
     *
     * @return true when it rang
     */
    public static boolean ringWorn(ServerLevel level, Player player, ItemStack stack, DamageSource source) {
        Accessory acc = Accessories.of(stack.getItem());
        Identifier tuningId = HandbellItem.tuning(stack);
        if (acc == null || tuningId == null || player.getCooldowns().isOnCooldown(stack)
                || com.oculifelis.campanile.bell.Muffler.silenced(player, stack)) {
            return false;
        }
        Tuning tuning = Tunings.get(tuningId);
        if (tuning == null || !triggered(acc, tuning, source)) {
            return false;
        }
        com.oculifelis.campanile.bell.Muffler.softened(com.oculifelis.campanile.bell.Muffler.volumeOf(stack),
                () -> Ring.ringStack(level, player.position().add(0.0D, 0.5D, 0.0D), player, acc.radius(),
                        acc.strength(), stack, acc.sound(), acc.pitch()));
        player.getCooldowns().addCooldown(stack, acc.cooldown());
        return true;
    }

    public static boolean triggered(Accessory acc, Tuning tuning, DamageSource source) {
        if (acc.triggers().contains(Accessory.Trigger.MOB_HIT) && source.getEntity() instanceof Mob) {
            return true;
        }
        if (acc.triggers().contains(Accessory.Trigger.FALL) && source.is(DamageTypeTags.IS_FALL)) {
            return true;
        }
        if (acc.triggers().contains(Accessory.Trigger.ELEMENT) && tuning.target() instanceof Tuning.ElementTarget et) {
            Elements.Element want = et.resolve();
            if (want != null) {
                for (Elements.Element e : Elements.of(source)) {
                    if (e.isA(want)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private CampanileEvents() {
    }
}
