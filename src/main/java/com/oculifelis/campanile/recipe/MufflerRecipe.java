package com.oculifelis.campanile.recipe;

import com.mojang.serialization.MapCodec;
import com.oculifelis.campanile.CampanileRegistry;
import com.oculifelis.campanile.bell.Muffler;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Week 21: a worn bell from {@code #campanile:muffler_compatible} and a Wool Muffler wrap the bell (attach), and a
 * muffled worn bell with shears unwraps it (detach). Detaching gives the muffler back as the result and leaves the
 * bare bell and the shears in the grid.
 */
public class MufflerRecipe extends CustomRecipe {
    public static final MufflerRecipe ATTACH = new MufflerRecipe(true);
    public static final MufflerRecipe DETACH = new MufflerRecipe(false);
    public static final RecipeSerializer<MufflerRecipe> ATTACH_SERIALIZER = new RecipeSerializer<>(
            MapCodec.unit(ATTACH), StreamCodec.<ByteBuf, MufflerRecipe>unit(ATTACH).<RegistryFriendlyByteBuf>cast());
    public static final RecipeSerializer<MufflerRecipe> DETACH_SERIALIZER = new RecipeSerializer<>(
            MapCodec.unit(DETACH), StreamCodec.<ByteBuf, MufflerRecipe>unit(DETACH).<RegistryFriendlyByteBuf>cast());

    private final boolean attach;

    private MufflerRecipe(boolean attach) {
        this.attach = attach;
    }

    /** Grid slot of the bell and of the other ingredient, or null when the grid does not match. */
    private @Nullable int[] find(CraftingInput input) {
        if (input.ingredientCount() != 2) {
            return null;
        }
        int bell = -1;
        int other = -1;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) {
                continue;
            }
            if (s.is(Muffler.COMPATIBLE) && bell < 0 && (Muffler.of(s) == null) == attach) {
                bell = i;
            } else if (other < 0 && (attach ? s.is(CampanileRegistry.WOOL_MUFFLER.get()) : s.is(Items.SHEARS))) {
                other = i;
            } else {
                return null;
            }
        }
        return bell >= 0 && other >= 0 ? new int[] {bell, other} : null;
    }

    /** The bell wrapped in this muffler, unmuted, keeping the muffler's dye. */
    public static ItemStack wrapped(ItemStack bell, ItemStack muffler) {
        ItemStack out = bell.copyWithCount(1);
        DyedItemColor dye = muffler.get(DataComponents.DYED_COLOR);
        out.set(CampanileRegistry.MUFFLER.get(), new Muffler.State(dye == null ? -1 : dye.rgb() & 0xFFFFFF, false));
        return out;
    }

    /** The muffler cut from a wrapped bell, its dye kept. */
    public static ItemStack recovered(ItemStack bell) {
        ItemStack out = new ItemStack(CampanileRegistry.WOOL_MUFFLER.get());
        Muffler.State s = Muffler.of(bell);
        if (s != null && s.color() >= 0) {
            out.set(DataComponents.DYED_COLOR, new DyedItemColor(s.color()));
        }
        return out;
    }

    /** The wrapped bell with its muffler removed. */
    public static ItemStack bare(ItemStack bell) {
        ItemStack out = bell.copyWithCount(1);
        out.remove(CampanileRegistry.MUFFLER.get());
        return out;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return find(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        int[] f = find(input);
        if (f == null) {
            return ItemStack.EMPTY;
        }
        ItemStack bell = input.getItem(f[0]);
        return attach ? wrapped(bell, input.getItem(f[1])) : recovered(bell);
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> out = super.getRemainingItems(input);
        int[] f = attach ? null : find(input);
        if (f != null) {
            out.set(f[0], bare(input.getItem(f[0])));
            ItemStack shears = input.getItem(f[1]).copyWithCount(1);
            shears.setDamageValue(shears.getDamageValue() + 1);
            out.set(f[1], shears.getDamageValue() >= shears.getMaxDamage() ? ItemStack.EMPTY : shears);
        }
        return out;
    }

    @Override
    public RecipeSerializer<MufflerRecipe> getSerializer() {
        return attach ? ATTACH_SERIALIZER : DETACH_SERIALIZER;
    }
}
