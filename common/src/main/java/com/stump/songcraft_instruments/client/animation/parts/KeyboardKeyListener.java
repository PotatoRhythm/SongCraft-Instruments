package com.stump.songcraft_instruments.client.animation.parts;

import com.stump.songcraft_instruments.block.blockentity.keyboard.KeyboardKeys;
import com.stump.songcraft_instruments.block.blockentity.keyboard.KeyboardKeysHolder;
import com.stump.songcraft_instruments.client.gui.instrument.keyboard.KeyboardScreen;
import com.stump.songcraft_instruments.event.HeldNoteSoundPlayedEvent;
import com.stump.songcraft_instruments.event.InstrumentPlayedEvent;
import com.stump.songcraft_instruments.event.NoteSoundPlayedEvent;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;

import java.util.Optional;

/**
 * Presses the keys of the keyboard that notes are played on, for everyone that hears them
 */
public class KeyboardKeyListener {

    public static void onNoteSoundPlayed(final NoteSoundPlayedEvent event) {
        getKeys(event).ifPresent((keys) -> keys.tap(getKey(event, event.sound().gridIndex())));
    }

    public static void onHeldNoteSoundPlayed(final HeldNoteSoundPlayedEvent event) {
        getKeys(event).ifPresent((keys) -> {
            final int key = getKey(event, event.sound().index());

            if (event.phase == HeldSoundPhase.ATTACK)
                keys.hold(key, event.noteID());
            else
                keys.release(key, event.noteID());
        });
    }


    private static int getKey(final InstrumentPlayedEvent<?> event, final int soundIndex) {
        return KeyboardKeys.keyOf(soundIndex, event.soundMeta().pitch());
    }

    /**
     * @return The keys of the keyboard the event's note was played on, if it was played on one, placed or held by a mob.
     * Notes relayed through speakers or loopers come from those blocks instead, so they press no keys.
     */
    private static Optional<KeyboardKeys> getKeys(final InstrumentPlayedEvent<?> event) {
        if (!event.level().isClientSide || !KeyboardScreen.INSTRUMENT_ID.equals(event.soundMeta().instrumentId()))
            return Optional.empty();

        // A mob holding a keyboard plays it in its hands
        return (event.level().getBlockEntity(event.soundMeta().pos()) instanceof KeyboardKeysHolder holder)
                && holder.hasKeyboard()
            ? Optional.of(holder.getKeyboardKeys())
            : HeldBlockInstruments.keysPlayedOn(event);
    }
}
