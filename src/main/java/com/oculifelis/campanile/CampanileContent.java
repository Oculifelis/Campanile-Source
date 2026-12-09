package com.oculifelis.campanile;

import com.oculifelis.campanile.block.mount.MountRule;
import net.neoforged.bus.api.IEventBus;

/** Starts the data tables and listeners added on top of the bells, anvil and chime. */
public final class CampanileContent {
    public static void init(IEventBus modBus) {
        MountRule.init();
        com.oculifelis.campanile.bell.ClapperRule.init();
        com.oculifelis.campanile.bell.HearthRule.init();
        com.oculifelis.campanile.bell.BrazingRule.init();
        com.oculifelis.campanile.bell.ChordDrones.init();
        com.oculifelis.campanile.bell.RattleRule.init();
        com.oculifelis.campanile.bell.GlassHarmonica.init();
        com.oculifelis.campanile.bell.BelfryRopes.init();
        com.oculifelis.campanile.bell.Tidebell.init();
        com.oculifelis.campanile.bell.ShepherdCollar.init();
        com.oculifelis.campanile.bell.DoorChimes.init();
        com.oculifelis.campanile.bell.PitchPipe.init();
        com.oculifelis.campanile.bell.Carillon.init();
        com.oculifelis.campanile.bell.MourningToll.init();
        com.oculifelis.campanile.bell.DinnerBell.init();
        com.oculifelis.campanile.bell.Soundboard.init();
        com.oculifelis.campanile.bell.BellProfile.init();
        com.oculifelis.campanile.bell.Foundry.init();
        com.oculifelis.campanile.bell.Echo.init();
        com.oculifelis.campanile.bell.Censer.init();
        com.oculifelis.campanile.bell.Muffler.init();
        com.oculifelis.campanile.bell.SpiritBell.init();
        com.oculifelis.campanile.bell.StormBell.init();
        com.oculifelis.campanile.bell.MastersHammer.init();
        com.oculifelis.campanile.bell.GrandBelfry.init();
    }

    private CampanileContent() {
    }
}
