package com.oculifelis.campanile.block;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/** A block entity that holds a bell; Jade shows the bell and any extra lines. */
public interface BellHolder {
    ItemStack heldBell();

    default void extraLines(Consumer<Component> out) {
    }
}
