package com.oculifelis.campanile.recipe;

import com.mojang.serialization.MapCodec;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.ChordDrones;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * One plain Silk Tassel and one reagent from the chord drones table steep a drone voice into the tassel. Fulgurum's
 * Reaction Salt is matched by id, so the recipe is harmless without Fulgurum.
 */
public class TasselSteepingRecipe extends CustomRecipe {
    public static final TasselSteepingRecipe INSTANCE = new TasselSteepingRecipe();
    public static final MapCodec<TasselSteepingRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, TasselSteepingRecipe> STREAM_CODEC =
            StreamCodec.<ByteBuf, TasselSteepingRecipe>unit(INSTANCE).cast();
    public static final RecipeSerializer<TasselSteepingRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private record Pair(ItemStack tassel, ChordDrones.Drone drone) {
    }

    private static @Nullable Pair find(CraftingInput input) {
        if (input.ingredientCount() != 2) {
            return null;
        }
        ItemStack tassel = ItemStack.EMPTY;
        ItemStack reagent = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) {
                continue;
            }
            if (s.is(CampanileRegistry.SILK_TASSEL.get()) && tassel.isEmpty()) {
                tassel = s;
            } else if (reagent.isEmpty()) {
                reagent = s;
            } else {
                return null;
            }
        }
        if (tassel.isEmpty() || tassel.has(CampanileRegistry.DRONE.get())) {
            return null;
        }
        ChordDrones.Drone drone = ChordDrones.get().droneFor(reagent);
        return drone == null ? null : new Pair(tassel, drone);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return find(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        Pair p = find(input);
        if (p == null) {
            return ItemStack.EMPTY;
        }
        ItemStack out = p.tassel().copyWithCount(1);
        out.set(CampanileRegistry.DRONE.get(), p.drone());
        return out;
    }

    @Override
    public RecipeSerializer<TasselSteepingRecipe> getSerializer() {
        return SERIALIZER;
    }
}
