package com.oculifelis.campanile.block.mount;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * One entry of the {@code campanile/bell_mounts} table: what a mount block holds and how it rings.
 *
 * @param block                 the mount block
 * @param acceptsTag            items it holds
 * @param rangeBonus            extra reach while it stands on {@code bonusBaseTag}
 * @param bonusBaseTag          blocks under the mount that give the bonus (null: none)
 * @param redstoneCooldown      fewest ticks between redstone rings
 * @param grantsRingIn          whether redstone rings ring the bell in (a hand ring always does)
 */
public record MountRule(Identifier block, TagKey<Item> acceptsTag, double rangeBonus,
                        @Nullable TagKey<Block> bonusBaseTag, int redstoneCooldown, boolean grantsRingIn) {
    public static final DataTable<MountRule> TABLE = DataTables
            .register(Campanile.id("bell_mounts"), "campanile/bell_mounts", MountRule::parse)
            .synced();

    public static void init() {
    }

    public static MountRule of(Block block) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        for (MountRule r : TABLE.entries().values()) {
            if (r.block.equals(id)) {
                return r;
            }
        }
        return new MountRule(id, TagKey.create(Registries.ITEM, Campanile.id("handbells")), 0.0D, null, 20, false);
    }

    public static MountRule parse(JsonObject json) {
        String base = GsonHelper.getAsString(json, "bonus_base_tag", "");
        return new MountRule(Identifier.parse(GsonHelper.getAsString(json, "block")),
                TagKey.create(Registries.ITEM, Identifier.parse(GsonHelper.getAsString(json, "accepts_tag"))),
                GsonHelper.getAsDouble(json, "range_bonus_blocks", 0.0D),
                base.isEmpty() ? null : TagKey.create(Registries.BLOCK, Identifier.parse(base)),
                Math.max(1, GsonHelper.getAsInt(json, "redstone_cooldown_ticks", 20)),
                GsonHelper.getAsBoolean(json, "grants_ring_in_xp", false));
    }
}
