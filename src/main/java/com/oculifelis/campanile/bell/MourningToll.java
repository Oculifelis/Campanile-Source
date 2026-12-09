package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;

/**
 * The {@code campanile/mourning_toll} table: what one toll of the Heavy Iron Knell does.
 *
 * @param lullRadius     reach of the toll on undead, in blocks
 * @param lullTicks      how long each undead stays lulled
 * @param spawnerRadius  reach of the toll on monster spawners, in blocks
 * @param manualDelay    ticks added to a spawner's countdown by a hand or rope toll
 * @param redstoneDelay  ticks added by a redstone toll
 * @param cooldown       ticks before the knell tolls again
 * @param undead         the entity tag the toll lulls
 */
public record MourningToll(double lullRadius, int lullTicks, double spawnerRadius, int manualDelay,
                           int redstoneDelay, int cooldown, TagKey<EntityType<?>> undead) {
    public static final DataTable<MourningToll> TABLE = DataTables
            .register(Campanile.id("mourning_toll"), "campanile/mourning_toll", MourningToll::parse)
            .synced();
    public static final MourningToll DEFAULT = new MourningToll(12.0D, 140, 10.0D, 120, 60, 160,
            TagKey.create(Registries.ENTITY_TYPE, Identifier.withDefaultNamespace("undead")));

    public static void init() {
    }

    public static MourningToll get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }

    static MourningToll parse(JsonObject json) {
        TagKey<EntityType<?>> tag = DEFAULT.undead;
        if (json.has("affected_undead_tag")) {
            Identifier id = Identifier.tryParse(GsonHelper.getAsString(json, "affected_undead_tag")
                    .replace("#", ""));
            if (id != null) {
                tag = TagKey.create(Registries.ENTITY_TYPE, id);
            }
        }
        return new MourningToll(Math.max(0.0D, GsonHelper.getAsDouble(json, "undead_lull_radius", DEFAULT.lullRadius)),
                Math.max(0, GsonHelper.getAsInt(json, "undead_lull_ticks", DEFAULT.lullTicks)),
                Math.max(0.0D, GsonHelper.getAsDouble(json, "spawner_slow_radius", DEFAULT.spawnerRadius)),
                Math.max(0, GsonHelper.getAsInt(json, "manual_spawner_delay_add_ticks", DEFAULT.manualDelay)),
                Math.max(0, GsonHelper.getAsInt(json, "redstone_spawner_delay_add_ticks", DEFAULT.redstoneDelay)),
                Math.max(0, GsonHelper.getAsInt(json, "cooldown_ticks", DEFAULT.cooldown)), tag);
    }
}
