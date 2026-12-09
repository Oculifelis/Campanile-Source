package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.List;

/**
 * Week 21: the {@code campanile/muffler_rules} table and the Wool Muffler wrapped onto a worn bell.
 *
 * @param volume           ring volume of a wrapped bell that is not muted
 * @param shadowAutoMute   when true, a wrapped bell worn with a Perigee shadow-sight lens stays silent in shadow
 * @param lensTag          item tag of the lenses that count, read only when Perigee is loaded
 * @param manualToggle     when false, sneak-using a Wool Muffler does not mute worn bells
 * @param shadowLight      light level below which the wearer stands in shadow
 */
public record Muffler(float volume, boolean shadowAutoMute, Identifier lensTag, boolean manualToggle, int shadowLight) {
    public static final DataTable<Muffler> TABLE = DataTables
            .register(Campanile.id("muffler_rules"), "campanile/muffler_rules", Muffler::parse)
            .synced();
    public static final Muffler DEFAULT = new Muffler(0.6F, true, Identifier.fromNamespaceAndPath("perigee",
            "shadow_sight_lenses"), true, 7);
    public static final TagKey<Item> COMPATIBLE = TagKey.create(Registries.ITEM, Campanile.id("muffler_compatible"));
    private static final ThreadLocal<float[]> VOLUME = ThreadLocal.withInitial(() -> new float[] {1.0F});

    /** A fitted muffler: its wool colour (-1 for plain) and whether the bell is muted. */
    public record State(int color, boolean muted) {
        public static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("color", -1).forGetter(State::color),
                Codec.BOOL.optionalFieldOf("muted", false).forGetter(State::muted)).apply(i, State::new));
        public static final StreamCodec<ByteBuf, State> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, State::color, ByteBufCodecs.BOOL, State::muted, State::new);

        public State withMuted(boolean m) {
            return new State(color, m);
        }
    }

    public static void init() {
    }

    public static Muffler get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }

    public static Muffler parse(JsonObject json) {
        Identifier tag = Identifier.tryParse(GsonHelper.getAsString(json, "perigee_lenses_tag", "perigee:shadow_sight_lenses"));
        return new Muffler(GsonHelper.getAsFloat(json, "unmuted_volume_multiplier", DEFAULT.volume()),
                GsonHelper.getAsBoolean(json, "perigee_shadow_auto_mute", DEFAULT.shadowAutoMute()),
                tag == null ? DEFAULT.lensTag() : tag,
                GsonHelper.getAsBoolean(json, "allow_manual_toggle", DEFAULT.manualToggle()),
                GsonHelper.getAsInt(json, "shadow_light_threshold", DEFAULT.shadowLight()));
    }

    public static @Nullable State of(ItemStack stack) {
        return stack.get(CampanileRegistry.MUFFLER.get());
    }

    /** True when a worn bell must not ring on its own: muted by hand, or wrapped and hidden in shadow by a lens. */
    public static boolean silenced(LivingEntity wearer, ItemStack bell) {
        State s = of(bell);
        if (s == null) {
            return false;
        }
        return s.muted() || shadowed(wearer, get(), lensWorn(wearer, get()));
    }

    /** The shadow half of {@link #silenced}: the lens is worn and the wearer stands below the light threshold. */
    public static boolean shadowed(LivingEntity wearer, Muffler rule, boolean lens) {
        return rule.shadowAutoMute() && lens
                && wearer.level().getMaxLocalRawBrightness(wearer.blockPosition()) < rule.shadowLight();
    }

    /**
     * True when Perigee is loaded and the wearer holds, wears or carries in a worn medallion a lens from the lens tag.
     * A medallion keeps its lens as an item id in Perigee's {@code perigee:lens} component, read without linking to it.
     */
    public static boolean lensWorn(LivingEntity wearer, Muffler rule) {
        if (!ModList.get().isLoaded("perigee")) {
            return false;
        }
        TagKey<Item> tag = TagKey.create(Registries.ITEM, rule.lensTag());
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (isLens(wearer.getItemBySlot(slot), tag)) {
                return true;
            }
        }
        List<SlotResult> found = CuriosApi.getCuriosInventory(wearer)
                .map(inv -> inv.findCurios(s -> isLens(s, tag))).orElse(List.of());
        return !found.isEmpty();
    }

    private static boolean isLens(ItemStack stack, TagKey<Item> tag) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(tag)) {
            return true;
        }
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE
                .getValue(Identifier.fromNamespaceAndPath("perigee", "lens"));
        if (type != null && stack.get(type) instanceof Identifier lens) {
            return BuiltInRegistries.ITEM.getOptional(lens).map(i -> i.builtInRegistryHolder().is(tag)).orElse(false);
        }
        return false;
    }

    /** Volume multiplier for a ring of this bell: the table's softening when wrapped, else 1. */
    public static float volumeOf(ItemStack bell) {
        return of(bell) == null ? 1.0F : get().volume();
    }

    /** Runs a ring with every bell sound inside it scaled by {@code volume}. */
    public static <T> T softened(float volume, java.util.function.Supplier<T> body) {
        float[] v = VOLUME.get();
        float old = v[0];
        v[0] = old * volume;
        try {
            return body.get();
        } finally {
            v[0] = old;
        }
    }

    /** The current softening, 1 outside a muffled ring. */
    public static float softening() {
        return VOLUME.get()[0];
    }

    /**
     * Mutes or arms every muffled bell the wearer has in Curios slots: mutes them all unless all are muted already.
     *
     * @return the new muted state, or null when no worn bell carries a muffler
     */
    public static @Nullable Boolean toggle(LivingEntity wearer) {
        List<SlotResult> found = CuriosApi.getCuriosInventory(wearer)
                .map(inv -> inv.findCurios(s -> of(s) != null)).orElse(List.of());
        return toggle(found.stream().map(SlotResult::stack).toList());
    }

    /** {@link #toggle(LivingEntity)} over the given stacks. */
    public static @Nullable Boolean toggle(List<ItemStack> bells) {
        if (bells.isEmpty()) {
            return null;
        }
        boolean mute = bells.stream().anyMatch(s -> !of(s).muted());
        for (ItemStack s : bells) {
            s.set(CampanileRegistry.MUFFLER.get(), of(s).withMuted(mute));
        }
        return mute;
    }
}
