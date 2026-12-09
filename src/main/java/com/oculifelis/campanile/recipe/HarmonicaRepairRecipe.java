package com.oculifelis.campanile.recipe;

import com.mojang.serialization.MapCodec;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.GlassHarmonica;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** A worn Glass Harmonica and one Wet-Finger Cloth: the harmonica back with the table's repair amount restored. */
public class HarmonicaRepairRecipe extends CustomRecipe {
    public static final HarmonicaRepairRecipe INSTANCE = new HarmonicaRepairRecipe();
    public static final MapCodec<HarmonicaRepairRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, HarmonicaRepairRecipe> STREAM_CODEC =
            StreamCodec.<ByteBuf, HarmonicaRepairRecipe>unit(INSTANCE).cast();
    public static final RecipeSerializer<HarmonicaRepairRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private static @Nullable ItemStack find(CraftingInput input) {
        if (input.ingredientCount() != 2) {
            return null;
        }
        ItemStack harmonica = ItemStack.EMPTY;
        boolean cloth = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) {
                continue;
            }
            if (s.is(CampanileRegistry.WET_FINGER_CLOTH.get()) && !cloth) {
                cloth = true;
            } else if (GlassHarmonica.of(s) != null && harmonica.isEmpty()) {
                harmonica = s;
            } else {
                return null;
            }
        }
        return cloth && !harmonica.isEmpty() && harmonica.isDamaged() ? harmonica : null;
    }

    /** The harmonica with one cloth's repair applied. */
    public static ItemStack repaired(ItemStack harmonica) {
        GlassHarmonica g = GlassHarmonica.of(harmonica);
        ItemStack out = harmonica.copyWithCount(1);
        out.setDamageValue(Math.max(0, out.getDamageValue() - (g == null ? 24 : g.clothRepair())));
        return out;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return find(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack h = find(input);
        return h == null ? ItemStack.EMPTY : repaired(h);
    }

    @Override
    public RecipeSerializer<HarmonicaRepairRecipe> getSerializer() {
        return SERIALIZER;
    }
}
