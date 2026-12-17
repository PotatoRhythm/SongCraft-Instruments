package com.stump.songcraft_instruments.client;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.block.blockentity.DrumsetBlockEntity;
import com.stump.songcraft_instruments.client.gui.instrument.drumset.DrumsetScreen;
import com.stump.songcraft_instruments.event.NoteSoundPlayedEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

/**
 * Hits the drums, cymbals and pedals of the drumset that notes are played on, for everyone that hears them,
 * and moves the player drumming along, see {@link DrummerMotion}.
 * Notes relayed through speakers or loopers come from those blocks instead, so they hit nothing.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(bus = Bus.FORGE, modid = SCInstrumentMod.MODID, value = Dist.CLIENT)
public class DrumsetHitListener {

    @SubscribeEvent
    public static void onNoteSoundPlayed(final NoteSoundPlayedEvent event) {
        if (!event.level().isClientSide || !DrumsetScreen.INSTRUMENT_ID.equals(event.soundMeta().instrumentId()))
            return;

        final int note = event.sound().index;
        if (!(event.level().getBlockEntity(event.soundMeta().pos()) instanceof DrumsetBlockEntity drumset)) {
            // A mob holding a drumset plays it in its hands
            HeldBlockInstruments.drumsPlayedOn(event).ifPresent((drums) -> drums.hit(note, event.volume()));
            return;
        }

        drumset.getMotion().hit(note, event.volume());

        if (event.isByPlayer())
            DrummerMotion.onHit((Player) event.entityInfo().get().entity, drumset, note, event.volume());
    }
}
