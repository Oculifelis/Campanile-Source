package com.oculifelis.campanile.bell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.campanile.Campanile;
import com.oculifelis.campanile.CampanileRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One entry of the {@code campanile/special_bells} table: a bell that does its own thing instead of a tuning. The
 * Brass Hearthbell calls tamed pets home and calms pets and villagers.
 *
 * @param item           the bell item
 * @param ranges         call reach at rough, rung in and perfect
 * @param anchorRadius   how far from the bell a lit hearth anchor is looked for
 * @param anchors        blocks pets are called to instead of the ringer
 * @param healTicks      Regeneration I length
 * @param healImmunity   ticks before the same mob can be healed again
 * @param lulledTicks    Lulled length
 * @param speed          walking speed pets are called at
 */
public record HearthRule(Identifier item, double[] ranges, int anchorRadius, TagKey<Block> anchors, int healTicks,
                         int healImmunity, int lulledTicks, double speed) {
    public static final DataTable<HearthRule> TABLE = DataTables
            .register(Campanile.id("special_bells"), "campanile/special_bells", HearthRule::parse)
            .synced();
    public static final String LAST_HEAL = "campanile:last_hearth_heal";

    public static void init() {
    }

    @Nullable
    public static HearthRule of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (HearthRule r : TABLE.entries().values()) {
            if (r.item.equals(id)) {
                return r;
            }
        }
        return null;
    }

    /** 0 rough, 1 rung in, 2 perfect, from the calls counted on the stack. */
    public static int stage(ItemStack stack) {
        int calls = stack.getOrDefault(CampanileRegistry.CALLS.get(), 0);
        TuneRules r = TuneRules.get();
        return calls >= r.perfectAt() ? 2 : calls >= r.trueAt() ? 1 : 0;
    }

    public double range(ItemStack stack) {
        return ranges[Math.min(ranges.length - 1, stage(stack))];
    }

    /**
     * Rings the hearth bell. {@code scale} carries the mount, chime and clapper changes to reach. With a ringer only
     * that player's pets come; rung by redstone (no ringer) every tamed pet does. Sitting pets stay put but are still
     * calmed.
     *
     * @return how many pets were called
     */
    public int ring(ServerLevel level, Vec3 center, @Nullable LivingEntity ringer, double scale, ItemStack stack,
                    Ring.Mods mods) {
        double radius = range(stack) * scale;
        double r2 = radius * radius;
        Vec3 goal = anchor(level, BlockPos.containing(center));
        if (goal == null) {
            goal = ringer != null ? ringer.position() : center;
        }
        int called = 0;
        long now = level.getGameTime();
        ShepherdCollar collar = ShepherdCollar.get();
        double wide = radius * collar.callRangeMultiplier();
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(center, center).inflate(wide),
                m -> m.isAlive() && m.distanceToSqr(center) <= (ShepherdCollar.collared(m) ? wide * wide : r2))) {
            boolean pet = mob instanceof TamableAnimal t && t.isTame() && t.getOwnerReference() != null
                    && (ringer == null || ringer.getUUID().equals(t.getOwnerReference().getUUID()));
            if (!pet && !(mob instanceof AbstractVillager)) {
                continue;
            }
            mob.addEffect(new MobEffectInstance(CampanileRegistry.LULLED,
                    Math.max(1, (int) Math.round(lulledTicks * mods.lulled()))), ringer);
            heal(mob, now);
            if (pet && !((TamableAnimal) mob).isOrderedToSit()) {
                mob.getNavigation().moveTo(goal.x, goal.y, goal.z, speed);
                called++;
            }
        }
        if (mods.ringIn() && called > 0 && stage(stack) < 2) {
            stack.set(CampanileRegistry.CALLS.get(), stack.getOrDefault(CampanileRegistry.CALLS.get(), 0) + 1);
        }
        return called;
    }

    /** Regeneration I, at most once per immunity window per mob. */
    public boolean heal(Mob mob, long now) {
        CompoundTag data = mob.getPersistentData();
        long last = data.getLongOr(LAST_HEAL, Long.MIN_VALUE / 2);
        if (now - last < healImmunity) {
            return false;
        }
        data.putLong(LAST_HEAL, now);
        mob.addEffect(new MobEffectInstance(MobEffects.REGENERATION, healTicks, 0));
        return true;
    }

    /** The nearest lit hearth anchor within the anchor radius, or null. */
    @Nullable
    public Vec3 anchor(ServerLevel level, BlockPos at) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-anchorRadius, -2, -anchorRadius),
                at.offset(anchorRadius, 2, anchorRadius))) {
            BlockState s = level.getBlockState(p);
            if (!s.is(anchors) || (s.hasProperty(BlockStateProperties.LIT) && !s.getValue(BlockStateProperties.LIT))) {
                continue;
            }
            double dd = p.distSqr(at);
            if (dd < bestD) {
                bestD = dd;
                best = p.immutable();
            }
        }
        return best == null ? null : Vec3.atBottomCenterOf(best);
    }

    public static HearthRule parse(JsonObject json) {
        JsonObject r = GsonHelper.getAsJsonObject(json, "ranges_by_stage", new JsonObject());
        double[] ranges = {GsonHelper.getAsDouble(r, "rough", 16.0D), GsonHelper.getAsDouble(r, "rung_in", 20.0D),
                GsonHelper.getAsDouble(r, "perfect", 24.0D)};
        return new HearthRule(Identifier.parse(GsonHelper.getAsString(json, "item")), ranges,
                GsonHelper.getAsInt(json, "anchor_search_radius", 5),
                TagKey.create(Registries.BLOCK, Identifier.parse(GsonHelper.getAsString(json, "anchor_tag",
                        "campanile:hearth_anchors"))),
                GsonHelper.getAsInt(json, "pet_heal_duration_ticks", 60),
                GsonHelper.getAsInt(json, "pet_heal_immunity_ticks", 1200),
                GsonHelper.getAsInt(json, "lulled_duration_ticks", 160),
                GsonHelper.getAsDouble(json, "call_speed", 1.1D));
    }
}
