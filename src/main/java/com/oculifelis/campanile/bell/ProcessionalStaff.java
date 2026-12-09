package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.item.HandbellItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Week 25: the {@code campanile/processional_staff} table and the two bells carried on a Processional Staff.
 * Side 0 is the upper bell (plain use), side 1 the lower bell (sneak-use).
 *
 * @param window        ticks after one bell in which ringing the other counts as a cadence
 * @param multiplier    cooldown multiplier of a cadence ring
 * @param minCooldown   a cadence never brings a cooldown below this
 * @param distinct      whether the cadence needs two different tunings
 * @param ringIn        whether staff rings count toward ringing the bells in
 * @param excluded      item tag of bells that never mount on a staff
 */
public record ProcessionalStaff(int window, float multiplier, int minCooldown, boolean distinct, boolean ringIn,
                                TagKey<Item> excluded) {
    public static final DataTable<ProcessionalStaff> TABLE = DataTables
            .register(Campanile.id("processional_staff"), "campanile/processional_staff", ProcessionalStaff::parse)
            .synced();
    public static final ProcessionalStaff DEFAULT = new ProcessionalStaff(40, 0.75F, 15, true, true,
            TagKey.create(Registries.ITEM, Campanile.id("staff_excluded_bells")));
    public static final int UPPER = 0;
    public static final int LOWER = 1;

    /** When each bell is ready again and which bell rang last, in game ticks. */
    public record Cadence(long upperReady, long lowerReady, int lastSide, long lastTick) {
        public static final Cadence NONE = new Cadence(0L, 0L, -1, 0L);
        public static final Codec<Cadence> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.optionalFieldOf("upper_ready", 0L).forGetter(Cadence::upperReady),
                Codec.LONG.optionalFieldOf("lower_ready", 0L).forGetter(Cadence::lowerReady),
                Codec.INT.optionalFieldOf("last_side", -1).forGetter(Cadence::lastSide),
                Codec.LONG.optionalFieldOf("last_tick", 0L).forGetter(Cadence::lastTick)).apply(i, Cadence::new));
        public static final StreamCodec<ByteBuf, Cadence> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, Cadence::upperReady, ByteBufCodecs.VAR_LONG, Cadence::lowerReady,
                ByteBufCodecs.VAR_INT, Cadence::lastSide, ByteBufCodecs.VAR_LONG, Cadence::lastTick, Cadence::new);

        public long ready(int side) {
            return side == UPPER ? upperReady : lowerReady;
        }

        public Cadence rung(int side, long now, long readyAt) {
            return side == UPPER ? new Cadence(readyAt, lowerReady, side, now)
                    : new Cadence(upperReady, readyAt, side, now);
        }
    }

    public static void init() {
        // loads the class so the table registers
    }

    public static ProcessionalStaff get() {
        return TABLE.entries().values().stream().findFirst().orElse(DEFAULT);
    }

    public static ProcessionalStaff parse(JsonObject json) {
        Identifier tag = Identifier.tryParse(GsonHelper.getAsString(json, "excluded_bells_tag",
                "campanile:staff_excluded_bells"));
        return new ProcessionalStaff(
                Math.max(0, GsonHelper.getAsInt(json, "cadence_window_ticks", DEFAULT.window)),
                Math.max(0.0F, GsonHelper.getAsFloat(json, "cadence_cooldown_multiplier", DEFAULT.multiplier)),
                Math.max(0, GsonHelper.getAsInt(json, "min_clamped_cooldown_ticks", DEFAULT.minCooldown)),
                GsonHelper.getAsBoolean(json, "require_distinct_tunings_for_cadence", DEFAULT.distinct),
                GsonHelper.getAsBoolean(json, "allow_ring_in_xp", DEFAULT.ringIn),
                TagKey.create(Registries.ITEM, tag == null ? DEFAULT.excluded.location() : tag));
    }

    /** Whether a stack can go on a staff bracket. */
    public static boolean mountable(ItemStack bell) {
        return !bell.isEmpty() && bell.getItem() instanceof HandbellItem && bell.is(CampanileRegistry.HANDBELLS)
                && !bell.is(get().excluded);
    }

    public static ItemStack bell(ItemStack staff, int side) {
        ItemContainerContents c = staff.getOrDefault(CampanileRegistry.STAFF_BELLS.get(), ItemContainerContents.EMPTY);
        return side < c.getSlots() ? c.getStackInSlot(side).copy() : ItemStack.EMPTY;
    }

    public static void set(ItemStack staff, int side, ItemStack bell) {
        NonNullList<ItemStack> list = NonNullList.withSize(2, ItemStack.EMPTY);
        staff.getOrDefault(CampanileRegistry.STAFF_BELLS.get(), ItemContainerContents.EMPTY).copyInto(list);
        list.set(side, bell.copy());
        if (list.get(0).isEmpty() && list.get(1).isEmpty()) {
            staff.remove(CampanileRegistry.STAFF_BELLS.get());
        } else {
            staff.set(CampanileRegistry.STAFF_BELLS.get(), ItemContainerContents.fromItems(list));
        }
    }

    /** Puts a bell on the first empty bracket, upper first. False when it does not fit or both are full. */
    public static boolean mount(ItemStack staff, ItemStack bell) {
        if (!mountable(bell)) {
            return false;
        }
        for (int side = UPPER; side <= LOWER; side++) {
            if (bell(staff, side).isEmpty()) {
                set(staff, side, bell.copyWithCount(1));
                return true;
            }
        }
        return false;
    }

    /** Takes the lower bell off, or the upper one when the lower bracket is empty. */
    public static ItemStack unmount(ItemStack staff) {
        for (int side = LOWER; side >= UPPER; side--) {
            ItemStack b = bell(staff, side);
            if (!b.isEmpty()) {
                set(staff, side, ItemStack.EMPTY);
                return b;
            }
        }
        return ItemStack.EMPTY;
    }

    /** What the cadence compares: the root tuning, or the item for an untuned bell. */
    private static String voice(ItemStack bell) {
        Identifier t = HandbellItem.tuning(bell);
        return t != null ? "t:" + t : "i:" + BuiltInRegistries.ITEM.getKey(bell.getItem());
    }

    /** Whether the two mounted bells carry different tunings. */
    public static boolean distinctTunings(ItemStack staff) {
        ItemStack a = bell(staff, UPPER);
        ItemStack b = bell(staff, LOWER);
        return !a.isEmpty() && !b.isEmpty() && !voice(a).equals(voice(b));
    }

    /**
     * Rings one bracket of the staff.
     *
     * @return the cooldown put on that bell, or -1 when the bracket is empty or its bell is still cooling down
     */
    public static int ring(ServerLevel level, LivingEntity ringer, ItemStack staff, int side) {
        ItemStack b = bell(staff, side);
        if (b.isEmpty() || !(b.getItem() instanceof HandbellItem item)) {
            return -1;
        }
        Cadence c = staff.getOrDefault(CampanileRegistry.STAFF_CADENCE.get(), Cadence.NONE);
        long now = level.getGameTime();
        if (now < c.ready(side)) {
            return -1;
        }
        ProcessionalStaff rule = get();
        int base = item.cooldownOf(b);
        boolean cadence = c.lastSide() == 1 - side && now - c.lastTick() <= rule.window
                && (!rule.distinct || distinctTunings(staff));
        float mult = rule.multiplier * SeriesLinks.staffCap(ringer);
        int cd = cadence ? Math.min(base, Math.max(rule.minCooldown, Math.round(base * mult))) : base;
        item.ringBy(level, ringer, b, rule.ringIn ? Ring.Mods.NONE : Ring.Mods.NONE.noRingIn());
        set(staff, side, b);
        staff.set(CampanileRegistry.STAFF_CADENCE.get(), c.rung(side, now, now + cd));
        if (cadence) {
            level.playSound(null, ringer.getX(), ringer.getY() + 1.0D, ringer.getZ(), SoundEvents.NOTE_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.6F, side == UPPER ? 1.5F : 1.2F);
        }
        return cd;
    }
}
