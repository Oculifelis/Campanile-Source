package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.fundamentum.damage.Elements;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The {@code campanile/chord_drones} table: what a Silk Tassel tied under a bell does, and which reagents steep a drone
 * voice into it.
 *
 * @param cooldownReduction  ticks a tassel takes off a handbell's cooldown
 * @param minCooldown        a tassel never takes the cooldown below this
 * @param saltedBonus        extra Discord ticks from a drone steeped in Fulgurum Reaction Salt
 * @param proxyBonus         extra Discord ticks from a drone steeped in a vanilla reagent
 * @param proxyReagents      element id to the item that steeps it
 * @param saltItem           the reaction salt item, looked up by id only when present
 * @param saltComponent      the salt's reaction id component, looked up by id only when present
 * @param reactionElements   reaction id to the element its drone takes
 */
public record ChordDrones(int cooldownReduction, int minCooldown, int saltedBonus, int proxyBonus,
                          Map<Identifier, Identifier> proxyReagents, Identifier saltItem, Identifier saltComponent,
                          Map<Identifier, Identifier> reactionElements) {
    public static final DataTable<ChordDrones> TABLE = DataTables
            .register(Campanile.id("chord_drones"), "campanile/chord_drones", ChordDrones::parse)
            .synced();

    /** The drone voice steeped into a tassel. */
    public record Drone(Identifier element, boolean salted) {
        public static final Codec<Drone> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("element").forGetter(Drone::element),
                Codec.BOOL.optionalFieldOf("salted", false).forGetter(Drone::salted)).apply(i, Drone::new));
        public static final StreamCodec<ByteBuf, Drone> STREAM_CODEC = StreamCodec.composite(
                Identifier.STREAM_CODEC, Drone::element, ByteBufCodecs.BOOL, Drone::salted, Drone::new);
    }

    /** The tassel tied under a bell: its dye (-1 when plain) and its drone, if steeped. */
    public record Tassel(int color, Optional<Drone> drone) {
        public static final Codec<Tassel> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("color", -1).forGetter(Tassel::color),
                Drone.CODEC.optionalFieldOf("drone").forGetter(Tassel::drone)).apply(i, Tassel::new));
        public static final StreamCodec<ByteBuf, Tassel> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, Tassel::color, ByteBufCodecs.optional(Drone.STREAM_CODEC), Tassel::drone,
                Tassel::new);
    }

    public static void init() {
    }

    public static ChordDrones get() {
        for (ChordDrones r : TABLE.entries().values()) {
            return r;
        }
        return defaults();
    }

    private static ChordDrones defaults() {
        Map<Identifier, Identifier> proxies = new LinkedHashMap<>();
        proxies.put(Elements.FIRE.id(), Identifier.withDefaultNamespace("blaze_powder"));
        proxies.put(Elements.ICE.id(), Identifier.withDefaultNamespace("snowball"));
        proxies.put(Elements.ELECTRIC.id(), Identifier.withDefaultNamespace("redstone"));
        proxies.put(Elements.WATER.id(), Identifier.withDefaultNamespace("prismarine_crystals"));
        return new ChordDrones(3, 15, 20, 10, proxies, Identifier.fromNamespaceAndPath("fulgurum", "reaction_salt"),
                Identifier.fromNamespaceAndPath("fulgurum", "reaction_id"), Map.of());
    }

    public static @Nullable Tassel of(ItemStack bell) {
        return bell.get(CampanileRegistry.TASSEL.get());
    }

    /** A handbell's cooldown with its clapper and tassel. */
    public static int cooldown(ItemStack bell, int base) {
        int cd = Math.max(1, base + BellParts.cooldownDelta(bell));
        BellProfile profile = BellProfile.of(bell);
        if (profile != null) {
            cd = Math.max(1, (int) Math.round(cd * profile.cooldownMul()));
        }
        if (of(bell) != null) {
            ChordDrones r = get();
            int floor = Math.min(cd, r.minCooldown);
            cd = Math.max(floor, cd - r.cooldownReduction);
        }
        if (profile != null) {
            cd = Math.max(cd, Foundry.get().minCooldown());
        }
        return cd;
    }

    /** Extra Discord ticks the tassel's drone adds for one element, or 0. */
    public int bonus(Tassel tassel) {
        return tassel.drone().map(d -> d.salted() ? saltedBonus : proxyBonus).orElse(0);
    }

    /** The drone a reagent steeps, or null when it is no reagent. */
    public @Nullable Drone droneFor(ItemStack reagent) {
        if (reagent.isEmpty()) {
            return null;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(reagent.getItem());
        if (id.equals(saltItem)) {
            DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(saltComponent);
            Object reaction = type == null ? null : reagent.get(type);
            if (reaction instanceof Identifier rid) {
                Identifier element = reactionElements.get(rid);
                if (element != null) {
                    return new Drone(element, true);
                }
            }
            return null;
        }
        for (Map.Entry<Identifier, Identifier> e : proxyReagents.entrySet()) {
            if (e.getValue().equals(id)) {
                return new Drone(e.getKey(), false);
            }
        }
        return null;
    }

    /** The tassel stack this bell's tassel came from, dye and drone kept. */
    public static ItemStack tasselStack(Tassel tassel) {
        ItemStack out = new ItemStack(CampanileRegistry.SILK_TASSEL.get());
        if (tassel.color() >= 0) {
            out.set(DataComponents.DYED_COLOR, new DyedItemColor(tassel.color()));
        }
        tassel.drone().ifPresent(d -> out.set(CampanileRegistry.DRONE.get(), d));
        return out;
    }

    /** What a tassel stack becomes once tied under a bell. */
    public static Tassel fromStack(ItemStack tassel) {
        DyedItemColor dye = tassel.get(DataComponents.DYED_COLOR);
        return new Tassel(dye == null ? -1 : dye.rgb() & 0xFFFFFF,
                Optional.ofNullable(tassel.get(CampanileRegistry.DRONE.get())));
    }

    /** The vanilla dye whose colour is nearest, for names. */
    public static DyeColor nearestDye(int rgb) {
        DyeColor best = DyeColor.WHITE;
        long bestD = Long.MAX_VALUE;
        for (DyeColor c : DyeColor.values()) {
            int o = c.getTextureDiffuseColor();
            long dr = ((o >> 16) & 0xFF) - ((rgb >> 16) & 0xFF);
            long dg = ((o >> 8) & 0xFF) - ((rgb >> 8) & 0xFF);
            long db = (o & 0xFF) - (rgb & 0xFF);
            long d = dr * dr + dg * dg + db * db;
            if (d < bestD) {
                bestD = d;
                best = c;
            }
        }
        return best;
    }

    private static Map<Identifier, Identifier> idMap(JsonObject json, String key) {
        Map<Identifier, Identifier> out = new LinkedHashMap<>();
        JsonObject m = GsonHelper.getAsJsonObject(json, key, new JsonObject());
        for (Map.Entry<String, JsonElement> e : m.entrySet()) {
            JsonElement v = e.getValue();
            String item = v.isJsonObject() ? GsonHelper.getAsString(v.getAsJsonObject(), "item") : v.getAsString();
            out.put(Identifier.parse(e.getKey()), Identifier.parse(item));
        }
        return out;
    }

    public static ChordDrones parse(JsonObject json) {
        return new ChordDrones(
                GsonHelper.getAsInt(json, "cooldown_reduction_ticks", 3),
                GsonHelper.getAsInt(json, "min_cooldown_ticks", 15),
                GsonHelper.getAsInt(json, "salted_discord_bonus_ticks", 20),
                GsonHelper.getAsInt(json, "vanilla_reagent_discord_bonus_ticks", 10),
                idMap(json, "proxy_reagents"),
                Identifier.parse(GsonHelper.getAsString(json, "salt_item", "fulgurum:reaction_salt")),
                Identifier.parse(GsonHelper.getAsString(json, "salt_reaction_component", "fulgurum:reaction_id")),
                idMap(json, "reaction_elements"));
    }
}
