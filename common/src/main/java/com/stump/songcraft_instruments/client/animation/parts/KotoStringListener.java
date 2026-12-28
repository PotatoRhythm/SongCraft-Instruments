package com.stump.songcraft_instruments.client.animation.parts;

import com.stump.songcraft_instruments.block.blockentity.KotoBlockEntity;
import com.stump.songcraft_instruments.block.blockentity.koto.KotoStrings;
import com.stump.songcraft_instruments.client.gui.instrument.koto.KotoScreen;
import com.stump.songcraft_instruments.event.HeldNoteSoundPlayedEvent;
import com.stump.songcraft_instruments.event.InstrumentPlayedEvent;
import com.stump.songcraft_instruments.event.NoteSoundPlayedEvent;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;

import java.util.Optional;

/**
 * Plucks the strings of the koto that notes are played on, for everyone that hears them
 */
public class KotoStringListener {

    public static void onNoteSoundPlayed(final NoteSoundPlayedEvent event) {
        getStrings(event).ifPresent((strings) ->
            strings.pluck(KotoStrings.stringOf(event.sound().index, event.soundMeta().pitch()))
        );
    }

    public static void onHeldNoteSoundPlayed(final HeldNoteSoundPlayedEvent event) {
        if (event.phase != HeldSoundPhase.ATTACK)
            return;

        getStrings(event).ifPresent((strings) ->
            strings.pluck(KotoStrings.stringOf(event.sound().index(), event.soundMeta().pitch()))
        );
    }


    /**
     * @return The strings of the koto the event's note was played on, if it was played on one, placed or held by a mob.
     * Notes relayed through speakers or loopers come from those blocks instead, so they pluck no strings.
     */
    private static Optional<KotoStrings> getStrings(final InstrumentPlayedEvent<?> event) {
        if (!event.level().isClientSide || !KotoScreen.INSTRUMENT_ID.equals(event.soundMeta().instrumentId()))
            return Optional.empty();

        // A mob holding a koto plays it in its hands
        return (event.level().getBlockEntity(event.soundMeta().pos()) instanceof KotoBlockEntity koto)
            ? Optional.of(koto.getKotoStrings())
            : HeldBlockInstruments.stringsPlayedOn(event);
    }
}
