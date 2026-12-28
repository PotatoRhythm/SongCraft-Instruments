package com.stump.songcraft_instruments.client.animation.parts;

import com.stump.songcraft_instruments.block.blockentity.DrumsetBlockEntity;
import com.stump.songcraft_instruments.client.animation.DrummerMotion;
import com.stump.songcraft_instruments.client.gui.instrument.drumset.DrumsetScreen;
import com.stump.songcraft_instruments.event.NoteSoundPlayedEvent;
import net.minecraft.world.entity.player.Player;

/**
 * Hits the drums, cymbals and pedals of the drumset that notes are played on, for everyone that hears them,
 * and moves the player drumming along, see {@link DrummerMotion}.
 * Notes relayed through speakers or loopers come from those blocks instead, so they hit nothing.
 */
public class DrumsetHitListener {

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
