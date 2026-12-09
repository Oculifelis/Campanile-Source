package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The {@code campanile/foundry} table: what the Casting Crucible pours and the bounds every cast bell keeps.
 *
 * @param metals       bell metal item to the handbell it casts
 * @param metalCount   metal items one pour takes
 * @param heaters      blocks under the crucible that heat it (a block with a lit property must be lit)
 * @param minCooldown  a cast bell's cooldown never drops under this
 * @param maxRange     a cast bell's reach never goes past this
 */
public record Foundry(Map<Identifier, Identifier> metals, int metalCount, TagKey<Block> heaters, int minCooldown,
                      double maxRange) {
    public static final DataTable<Foundry> TABLE = DataTables
            .register(Campanile.id("foundry"), "campanile/foundry", Foundry::parse)
            .synced();
    public static final TagKey<Block> DEFAULT_HEATERS = TagKey.create(Registries.BLOCK, Campanile.id("foundry_heaters"));
    public static final Foundry DEFAULT = new Foundry(defaultMetals(), 4, DEFAULT_HEATERS, 15, 24.0D);

    public static void init() {
    }

    public static Foundry get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }

    private static Map<Identifier, Identifier> defaultMetals() {
        Map<Identifier, Identifier> m = new LinkedHashMap<>();
        m.put(Identifier.withDefaultNamespace("copper_ingot"), Campanile.id("copper_handbell"));
        m.put(Identifier.withDefaultNamespace("iron_ingot"), Campanile.id("iron_handbell"));
        m.put(Identifier.withDefaultNamespace("gold_ingot"), Campanile.id("gold_handbell"));
        m.put(Identifier.withDefaultNamespace("amethyst_shard"), Campanile.id("amethyst_handbell"));
        m.put(Identifier.withDefaultNamespace("prismarine_shard"), Campanile.id("prismarine_handbell"));
        return m;
    }

    /** The handbell a metal casts, or null when it is no bell metal. */
    public @Nullable Identifier bellFor(ItemStack metal) {
        return metal.isEmpty() ? null : metals.get(BuiltInRegistries.ITEM.getKey(metal.getItem()));
    }

    public boolean heats(BlockState below) {
        if (!below.is(heaters)) {
            return false;
        }
        return !below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT);
    }

    static Foundry parse(JsonObject json) {
        Map<Identifier, Identifier> metals = new LinkedHashMap<>();
        if (json.has("metals")) {
            for (Map.Entry<String, com.google.gson.JsonElement> e : GsonHelper.getAsJsonObject(json, "metals").entrySet()) {
                metals.put(Identifier.parse(e.getKey()), Identifier.parse(e.getValue().getAsString()));
            }
        } else {
            metals.putAll(defaultMetals());
        }
        String tag = GsonHelper.getAsString(json, "heaters_tag", DEFAULT_HEATERS.location().toString());
        Identifier id = Identifier.tryParse(tag.startsWith("#") ? tag.substring(1) : tag);
        return new Foundry(metals, Math.max(1, GsonHelper.getAsInt(json, "metal_count", 4)),
                id == null ? DEFAULT_HEATERS : TagKey.create(Registries.BLOCK, id),
                Math.max(1, GsonHelper.getAsInt(json, "min_cooldown_ticks", 15)),
                Math.max(1.0D, GsonHelper.getAsDouble(json, "max_range", 24.0D)));
    }
}
