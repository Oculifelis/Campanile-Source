package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;

/**
 * The {@code campanile/dinner_bell} table: what the Cast-Iron Dinner Bell calls and how much the next meal gives.
 *
 * @param callRadius          reach of the call on villagers and pets, in blocks
 * @param buffRadius          reach of Called to Table on players, in blocks
 * @param cooldown            ticks between rings
 * @param buffTicks           how long Called to Table lasts
 * @param bonusSaturation     saturation added to the next meal, never past the food level
 * @param playerCooldown      ticks after a bonus meal before a player can be called to table again
 * @param rallyVillagers      whether villagers answer the call
 * @param rallyTicks          how long called mobs keep walking to the bell
 * @param collarRadius        reach for collared animals and pets when the call reaches them through a collar
 */
public record DinnerBell(double callRadius, double buffRadius, int cooldown, int buffTicks, float bonusSaturation,
                         int playerCooldown, boolean rallyVillagers, int rallyTicks, double collarRadius) {
    public static final DataTable<DinnerBell> TABLE = DataTables
            .register(Campanile.id("dinner_bell"), "campanile/dinner_bell", DinnerBell::parse)
            .synced();
    public static final DinnerBell DEFAULT = new DinnerBell(20.0D, 12.0D, 100, 600, 2.0F, 2400, true, 200, 40.0D);
    /** Player data key: the game time of the last bonus meal. */
    public static final String LAST_BONUS = "campanile_last_dinner_bonus";

    public static void init() {
    }

    public static DinnerBell get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }

    static DinnerBell parse(JsonObject json) {
        return new DinnerBell(Math.max(0.0D, GsonHelper.getAsDouble(json, "call_radius", DEFAULT.callRadius)),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "diner_buff_radius", DEFAULT.buffRadius)),
                Math.max(0, GsonHelper.getAsInt(json, "ring_cooldown_ticks", DEFAULT.cooldown)),
                Math.max(0, GsonHelper.getAsInt(json, "called_to_table_duration_ticks", DEFAULT.buffTicks)),
                Math.max(0.0F, GsonHelper.getAsFloat(json, "bonus_meal_saturation", DEFAULT.bonusSaturation)),
                Math.max(0, GsonHelper.getAsInt(json, "player_meal_bonus_cooldown_ticks", DEFAULT.playerCooldown)),
                GsonHelper.getAsBoolean(json, "rally_villagers", DEFAULT.rallyVillagers),
                Math.max(0, GsonHelper.getAsInt(json, "rally_duration_ticks", DEFAULT.rallyTicks)),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "collar_call_radius", DEFAULT.collarRadius)));
    }

    /** Calls a player to table unless a bonus meal was eaten inside the cooldown. Returns true when it applied. */
    public boolean callToTable(ServerLevel level, Player player) {
        long last = player.getPersistentData().getLongOr(LAST_BONUS, Long.MIN_VALUE / 2);
        if (level.getGameTime() - last < playerCooldown) {
            return false;
        }
        player.addEffect(new MobEffectInstance(CampanileRegistry.CALLED_TO_TABLE, buffTicks, 0, false, true));
        return true;
    }

    /** The meal bonus: called from the finished-eating event. Returns true when it paid out. */
    public static boolean onMealEaten(Player player, ItemStack food) {
        if (!(player.level() instanceof ServerLevel level) || !player.hasEffect(CampanileRegistry.CALLED_TO_TABLE)
                || food.get(net.minecraft.core.component.DataComponents.FOOD) == null) {
            return false;
        }
        DinnerBell rule = get();
        FoodData data = player.getFoodData();
        data.setSaturation(Math.min(data.getFoodLevel(), data.getSaturationLevel() + rule.bonusSaturation));
        player.removeEffect(CampanileRegistry.CALLED_TO_TABLE);
        player.getPersistentData().putLong(LAST_BONUS, level.getGameTime());
        return true;
    }
}
