package com.oculifelis.campanile.api;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

/**
 * Posted on the NeoForge event bus when a Casting Crucible finishes pouring a bell, before anyone takes it out.
 * Listeners may change the stack (add components, stamps or blessings); the crucible keeps whatever stack is left.
 */
public class BellCastEvent extends Event {
    private final ServerLevel level;
    private final BlockPos pos;
    private final Identifier profile;
    private ItemStack bell;

    public BellCastEvent(ServerLevel level, BlockPos pos, Identifier profile, ItemStack bell) {
        this.level = level;
        this.pos = pos;
        this.profile = profile;
        this.bell = bell;
    }

    public ServerLevel level() {
        return level;
    }

    public BlockPos pos() {
        return pos;
    }

    /** The bell profile id the mold cast, such as {@code campanile:pagoda}. */
    public Identifier profile() {
        return profile;
    }

    public ItemStack bell() {
        return bell;
    }

    public void setBell(ItemStack bell) {
        this.bell = bell;
    }
}
