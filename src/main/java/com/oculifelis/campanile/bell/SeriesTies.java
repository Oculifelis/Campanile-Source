package com.oculifelis.campanile.bell;

import com.fundamentum.element.ElementAuras;
import com.fundamentum.element.ElementEvents;
import com.fundamentum.element.ElementRef;
import com.oculifelis.campanile.CampanileRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;

import java.util.Optional;

/**
 * Ties to the other series mods. With Tempestas installed, a bell rung under open sky in a thunderstorm leaves the
 * storm element (an electric aura by default) on every mob it acts on. Discord makes element reactions on its mob
 * hit harder, which Fulgurum turns into more and bigger shards. Both numbers are in the tuning rules.
 */
public final class SeriesTies {
    private static Boolean tempestas;

    public static void init() {
        NeoForge.EVENT_BUS.addListener(SeriesTies::onReaction);
        SeriesLinks.init();
    }

    private static boolean tempestas() {
        if (tempestas == null) {
            tempestas = ModList.get().isLoaded("tempestas");
        }
        return tempestas;
    }

    /** Whether a ring here carries the storm: Tempestas is installed, it is thundering and the bell sees the sky. */
    public static boolean stormy(ServerLevel level, Vec3 center) {
        return tempestas() && (level.isThundering() || SeriesLinks.squall(level, BlockPos.containing(center)))
                && level.canSeeSky(BlockPos.containing(center).above());
    }

    /** Leaves the storm element's aura on a mob. Does nothing when the rules name no element. */
    public static void chargeStorm(Mob mob) {
        TuneRules r = TuneRules.get();
        if (r.stormElement().isEmpty()) {
            return;
        }
        ElementRef key = ElementRef.read(r.stormElement()).result().orElse(null);
        if (key == null) {
            return;
        }
        ElementAuras.apply(mob, key, new ElementAuras.AuraDef(Optional.empty(), 1.0F, r.stormSeconds() * 20, 0.0F, 1,
                0.0F), null);
    }

    /** How much harder a reaction hits a mob with this much Discord. */
    public static float discordMultiplier(LivingEntity target) {
        MobEffectInstance discord = target.getEffect(CampanileRegistry.DISCORD);
        if (discord == null) {
            return 1.0F;
        }
        return (float) (1.0D + TuneRules.get().discordReaction() * (discord.getAmplifier() + 1));
    }

    private static void onReaction(ElementEvents.Reaction event) {
        float m = discordMultiplier(event.getTarget());
        if (m != 1.0F) {
            event.setAmount(event.getAmount() * m);
        }
    }

    private SeriesTies() {
    }
}
